package com.example.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class AppReleaseInfo(
    val versionCode: Int,
    val versionName: String,
    val tagName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long
)

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class Available(val release: AppReleaseInfo) : UpdateUiState
    data class Downloading(
        val release: AppReleaseInfo,
        val progress: Float, // 0f..1f (-1f = indeterminate)
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : UpdateUiState

    data class ReadyToInstall(
        val release: AppReleaseInfo,
        val apkFile: File,
        val needsUnknownSourcesPermission: Boolean = false
    ) : UpdateUiState

    data class UpToDate(val currentVersionName: String) : UpdateUiState
    data class Error(val message: String, val retryRelease: AppReleaseInfo? = null) : UpdateUiState
}

/**
 * Non-blocking GitHub Releases self-updater.
 *
 * - Checks `releases/latest` on Dispatchers.IO without ever blocking the UI thread.
 * - Streams APK downloads into `cacheDir/updates/` with throttled progress (~120ms) so the
 *   user can keep painting at 60fps while only seeing a slim top progress bar.
 * - Launches Android's system PackageInstaller via FileProvider so updates overwrite the
 *   existing installation in-place (preserving login, Firestore cache, and local progress).
 */
class AppUpdateManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    private var activeDownloadJob: Job? = null
    private var dismissedVersionCode: Int? = null

    init {
        cleanupStaleApksAsync()
    }

    fun getConfiguredRepo(): String {
        val override = prefs.getString(KEY_CUSTOM_REPO, null)?.trim().orEmpty()
        if (override.isNotBlank()) return normalizeRepoSlug(override)
        return normalizeRepoSlug(BuildConfig.GITHUB_REPO)
    }

    fun setConfiguredRepo(rawInput: String) {
        val cleaned = normalizeRepoSlug(rawInput)
        prefs.edit().putString(KEY_CUSTOM_REPO, cleaned).apply()
    }

    fun currentVersionLabel(): String = "v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})"

    fun checkForUpdates(manual: Boolean = false) {
        val repo = getConfiguredRepo()
        if (repo.isBlank()) {
            if (manual) {
                _state.value = UpdateUiState.Error(
                    "Informe o repositório GitHub (ex: usuario/PintaNum) para verificar atualizações."
                )
            }
            return
        }

        // Never interrupt an active download or ready-to-install prompt on automatic checks
        val current = _state.value
        if (!manual && (current is UpdateUiState.Downloading || current is UpdateUiState.ReadyToInstall)) {
            return
        }

        scope.launch {
            if (manual) {
                _state.value = UpdateUiState.Checking
            }
            try {
                val release = fetchLatestGitHubRelease(repo)
                if (release == null) {
                    if (manual) {
                        _state.value = UpdateUiState.UpToDate(BuildConfig.VERSION_NAME)
                    }
                    return@launch
                }

                val isNewer = isRemoteNewer(
                    remoteCode = release.versionCode,
                    remoteVersionName = release.versionName,
                    localCode = BuildConfig.VERSION_CODE,
                    localVersionName = BuildConfig.VERSION_NAME
                )

                if (!isNewer) {
                    if (manual) {
                        _state.value = UpdateUiState.UpToDate(BuildConfig.VERSION_NAME)
                    }
                    return@launch
                }

                if (!manual && dismissedVersionCode == release.versionCode) {
                    return@launch
                }

                // If this exact APK was already downloaded earlier, go straight to ReadyToInstall!
                val cachedApk = apkFileFor(release.versionCode)
                if (cachedApk.exists() && cachedApk.length() > 100_000L &&
                    (release.apkSizeBytes <= 0L || cachedApk.length() == release.apkSizeBytes)
                ) {
                    _state.value = UpdateUiState.ReadyToInstall(
                        release = release,
                        apkFile = cachedApk,
                        needsUnknownSourcesPermission = !canInstallPackages()
                    )
                } else {
                    _state.value = UpdateUiState.Available(release)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Falha ao verificar atualizações no GitHub ($repo)", e)
                if (manual) {
                    _state.value = UpdateUiState.Error(
                        "Não foi possível conectar ao GitHub agora. Verifique sua internet ou o nome do repositório."
                    )
                }
            }
        }
    }

    fun dismissUpdatePrompt() {
        val current = _state.value
        if (current is UpdateUiState.Available) {
            dismissedVersionCode = current.release.versionCode
        }
        _state.value = UpdateUiState.Idle
    }

    fun clearStatusMessage() {
        val current = _state.value
        if (current is UpdateUiState.UpToDate || current is UpdateUiState.Error) {
            _state.value = UpdateUiState.Idle
        }
    }

    fun startBackgroundDownload(release: AppReleaseInfo) {
        activeDownloadJob?.cancel()
        activeDownloadJob = scope.launch {
            val updatesDir = File(appContext.cacheDir, UPDATES_DIR).apply { mkdirs() }
            val tempFile = File(updatesDir, "pintanum_v${release.versionCode}.apk.tmp")
            val finalFile = apkFileFor(release.versionCode)

            _state.value = UpdateUiState.Downloading(
                release = release,
                progress = if (release.apkSizeBytes > 0L) 0f else -1f,
                downloadedBytes = 0L,
                totalBytes = release.apkSizeBytes
            )

            var conn: HttpURLConnection? = null
            try {
                conn = openFollowingRedirects(release.apkDownloadUrl)
                val code = conn.responseCode
                if (code !in 200..299) {
                    throw IllegalStateException("HTTP $code ao baixar atualização")
                }
                val contentLength = conn.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes

                BufferedInputStream(conn.inputStream, 16384).use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16384)
                        var downloaded = 0L
                        var lastEmitMs = 0L

                        while (isActive) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read

                            val now = System.currentTimeMillis()
                            if (now - lastEmitMs >= 140L || (contentLength > 0L && downloaded >= contentLength)) {
                                lastEmitMs = now
                                val fraction = if (contentLength > 0L) {
                                    (downloaded.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    -1f
                                }
                                _state.value = UpdateUiState.Downloading(
                                    release = release,
                                    progress = fraction,
                                    downloadedBytes = downloaded,
                                    totalBytes = contentLength
                                )
                            }
                        }
                        output.flush()
                    }
                }

                if (!isActive) {
                    tempFile.delete()
                    _state.value = UpdateUiState.Idle
                    return@launch
                }

                if (finalFile.exists()) finalFile.delete()
                if (!tempFile.renameTo(finalFile)) {
                    tempFile.copyTo(finalFile, overwrite = true)
                    tempFile.delete()
                }

                _state.value = UpdateUiState.ReadyToInstall(
                    release = release,
                    apkFile = finalFile,
                    needsUnknownSourcesPermission = !canInstallPackages()
                )
            } catch (e: CancellationException) {
                tempFile.delete()
                _state.value = UpdateUiState.Idle
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Erro ao baixar APK", e)
                tempFile.delete()
                _state.value = UpdateUiState.Error(
                    message = "Falha no download da atualização. Tente novamente.",
                    retryRelease = release
                )
            } finally {
                conn?.disconnect()
            }
        }
    }

    fun cancelDownload() {
        activeDownloadJob?.cancel()
        activeDownloadJob = null
        _state.value = UpdateUiState.Idle
    }

    fun canInstallPackages(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appContext.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun refreshInstallPermissionState() {
        val current = _state.value
        if (current is UpdateUiState.ReadyToInstall) {
            val needsPerm = !canInstallPackages()
            if (needsPerm != current.needsUnknownSourcesPermission) {
                _state.value = current.copy(needsUnknownSourcesPermission = needsPerm)
            }
        }
    }

    /**
     * Triggers Android's native PackageInstaller to overwrite the current app in-place
     * without erasing login credentials or user progress.
     */
    fun triggerInstall(activityContext: Context): Boolean {
        val current = _state.value as? UpdateUiState.ReadyToInstall ?: return false
        if (!current.apkFile.exists()) {
            _state.value = UpdateUiState.Available(current.release)
            return false
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !canInstallPackages()) {
            _state.value = current.copy(needsUnknownSourcesPermission = true)
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${appContext.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            activityContext.startActivity(permIntent)
            return false
        }

        val apkUri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            current.apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        activityContext.startActivity(installIntent)
        return true
    }

    private fun apkFileFor(versionCode: Int): File {
        val dir = File(appContext.cacheDir, UPDATES_DIR).apply { mkdirs() }
        return File(dir, "pintanum_v$versionCode.apk")
    }

    private fun cleanupStaleApksAsync() {
        scope.launch {
            runCatching {
                val dir = File(appContext.cacheDir, UPDATES_DIR)
                if (!dir.isDirectory) return@launch
                val files = dir.listFiles() ?: return@launch
                for (file in files) {
                    if (file.name.endsWith(".tmp")) {
                        file.delete()
                        continue
                    }
                    val match = Regex("pintanum_v(\\d+)\\.apk").find(file.name)
                    val cachedCode = match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
                    if (cachedCode <= BuildConfig.VERSION_CODE) {
                        file.delete()
                    }
                }
            }
        }
    }

    private suspend fun fetchLatestGitHubRelease(repo: String): AppReleaseInfo? = withContext(Dispatchers.IO) {
        val apiUrl = "https://api.github.com/repos/$repo/releases/latest"
        val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "PintaNum-Android/${BuildConfig.VERSION_NAME}")
        }
        try {
            if (conn.responseCode == 404) return@withContext null
            if (conn.responseCode !in 200..299) {
                throw IllegalStateException("GitHub API HTTP ${conn.responseCode}")
            }
            val bodyText = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(bodyText)
            parseGitHubReleaseJson(json)
        } finally {
            conn.disconnect()
        }
    }

    private fun openFollowingRedirects(startUrl: String): HttpURLConnection {
        var currentUrl = startUrl
        repeat(6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 12000
                readTimeout = 20000
                setRequestProperty("User-Agent", "PintaNum-Android/${BuildConfig.VERSION_NAME}")
            }
            val status = conn.responseCode
            if (status in 301..308) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) throw IllegalStateException("Redirect sem Location")
                currentUrl = location
            } else {
                return conn
            }
        }
        throw IllegalStateException("Muitos redirecionamentos ao baixar APK")
    }

    companion object {
        private const val TAG = "AppUpdateManager"
        private const val PREFS_NAME = "pintanum_updater_prefs"
        private const val KEY_CUSTOM_REPO = "custom_github_repo"
        private const val UPDATES_DIR = "updates"

        fun normalizeRepoSlug(raw: String): String {
            var s = raw.trim()
            s = s.removePrefix("https://github.com/")
                .removePrefix("http://github.com/")
                .removePrefix("github.com/")
                .removeSuffix(".git")
                .trim('/')
            val parts = s.split('/').filter { it.isNotBlank() }
            return if (parts.size >= 2) "${parts[0]}/${parts[1]}" else ""
        }

        fun parseGitHubReleaseJson(json: JSONObject): AppReleaseInfo? {
            if (json.optBoolean("draft", false)) return null
            val tagName = json.optString("tag_name", "").trim()
            val versionName = tagName.removePrefix("v").removePrefix("V").ifBlank {
                json.optString("name", "Nova versão").trim()
            }
            val rawBody = json.optString("body", "")

            // Find APK asset in release assets
            val assets = json.optJSONArray("assets") ?: return null
            var apkUrl: String? = null
            var apkSize = 0L
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.optString("browser_download_url", "").takeIf { it.isNotBlank() }
                    apkSize = asset.optLong("size", 0L)
                    break
                }
            }
            if (apkUrl == null) return null

            // Extract embedded `<!-- versionCode:42 -->` or `[versionCode:42]`
            val codeMatch = Regex("versionCode\\s*[:=]\\s*(\\d+)", RegexOption.IGNORE_CASE).find(rawBody)
            val parsedCode = codeMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0

            // Clean friendly notes for the user (strip HTML comments & markdown headers)
            val cleanNotes = rawBody
                .replace(Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL), "")
                .replace(Regex("^#+\\s*", RegexOption.MULTILINE), "")
                .replace(Regex("---[\\s\\S]*$"), "")
                .trim()
                .ifBlank { "Melhorias de desempenho, novidades e correções no PintaNum." }
                .take(420)

            return AppReleaseInfo(
                versionCode = parsedCode,
                versionName = versionName,
                tagName = tagName.ifBlank { "v$versionName" },
                releaseNotes = cleanNotes,
                apkDownloadUrl = apkUrl,
                apkSizeBytes = apkSize
            )
        }

        fun isRemoteNewer(
            remoteCode: Int,
            remoteVersionName: String,
            localCode: Int,
            localVersionName: String
        ): Boolean {
            if (remoteCode > 0 && localCode > 0) {
                return remoteCode > localCode
            }
            return compareSemVer(remoteVersionName, localVersionName) > 0
        }

        fun compareSemVer(a: String, b: String): Int {
            val pa = a.removePrefix("v").removePrefix("V").split('.', '-', '+').mapNotNull { it.toIntOrNull() }
            val pb = b.removePrefix("v").removePrefix("V").split('.', '-', '+').mapNotNull { it.toIntOrNull() }
            val maxLen = maxOf(pa.size, pb.size)
            for (i in 0 until maxLen) {
                val va = pa.getOrElse(i) { 0 }
                val vb = pb.getOrElse(i) { 0 }
                if (va != vb) return va.compareTo(vb)
            }
            return 0
        }
    }
}

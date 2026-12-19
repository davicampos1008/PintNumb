package com.example.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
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
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean
import javax.net.ssl.SSLException

data class AppReleaseInfo(
    val versionCode: Int,
    val versionName: String,
    val tagName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val signingSha256: String = "",
    val publishedAt: String = ""
)

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class Available(
        val release: AppReleaseInfo,
        val hasSigningConflict: Boolean = false
    ) : UpdateUiState

    data class Downloading(
        val release: AppReleaseInfo,
        val progress: Float, // 0f..1f (-1f = indeterminate)
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : UpdateUiState

    data class ReadyToInstall(
        val release: AppReleaseInfo,
        val apkFile: File,
        val needsUnknownSourcesPermission: Boolean = false,
        val hasSigningConflict: Boolean = false,
        val installedCertShort: String = "",
        val updateCertShort: String = ""
    ) : UpdateUiState

    data class UpToDate(val currentVersionName: String) : UpdateUiState
    data class Error(val message: String, val retryRelease: AppReleaseInfo? = null) : UpdateUiState
}

/**
 * Non-blocking GitHub Releases self-updater with a silent 5-second update sensor.
 *
 * - Polls `releases/latest` every 5 seconds on Dispatchers.IO using `If-None-Match` ETag
 *   so 304 Not Modified checks are instantaneous, silent, and respect GitHub rate limits.
 * - Streams APK downloads into `cacheDir/updates/` with throttled progress (~140ms) so the
 *   user can keep painting at 60fps while only seeing a slim top progress bar.
 * - Verifies downloaded APK package name, versionCode, and signing certificate before
 *   invoking Android's system PackageInstaller, preventing cryptic package-conflict failures.
 */
class AppUpdateManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    private var activeDownloadJob: Job? = null
    private var sensorJob: Job? = null
    private val isCheckInFlight = AtomicBoolean(false)

    @Volatile
    private var lastVersionJsonEtag: String? = null

    @Volatile
    private var lastApiEtag: String? = null

    @Volatile
    private var lastFetchedRepo: String? = null

    @Volatile
    private var apiRateLimitResetEpochSec: Long = 0L

    private var dismissedReleaseKey: String? = prefs.getString(KEY_DISMISSED_RELEASE, null)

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
        lastVersionJsonEtag = null
        lastApiEtag = null
        lastFetchedRepo = null
        apiRateLimitResetEpochSec = 0L
    }

    fun currentVersionLabel(): String = "v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})"

    /**
     * Starts the silent background update sensor that checks GitHub every 5 seconds
     * while the app is in the foreground.
     */
    fun startUpdateSensor() {
        if (sensorJob?.isActive == true) return
        sensorJob = scope.launch {
            while (isActive) {
                runUpdateCheck(manual = false)
                kotlinx.coroutines.delay(SENSOR_INTERVAL_MS)
            }
        }
    }

    fun stopUpdateSensor() {
        sensorJob?.cancel()
        sensorJob = null
    }

    fun checkForUpdates(manual: Boolean = false) {
        scope.launch {
            runUpdateCheck(manual = manual)
        }
    }

    private suspend fun runUpdateCheck(manual: Boolean) {
        val repo = getConfiguredRepo()
        if (repo.isBlank()) {
            if (manual) {
                _state.value = UpdateUiState.Error(
                    "Informe o repositório GitHub (ex: usuario/PintaNum) para verificar atualizações."
                )
            }
            return
        }

        // Never interrupt an active download or in-flight check during silent polling;
        // if an older prompt is open and an even newer release appears, upgrade cleanly below.
        val current = _state.value
        if (!manual && (
                current is UpdateUiState.Downloading ||
                    current is UpdateUiState.Checking
                )
        ) {
            return
        }

        if (!isCheckInFlight.compareAndSet(false, true)) {
            return
        }

        try {
            if (manual) {
                _state.value = UpdateUiState.Checking
            }
            val fetchResult = fetchLatestGitHubRelease(repo, useEtag = !manual)
            if (fetchResult is ReleaseFetchResult.NotModified) {
                return
            }

            val release = (fetchResult as? ReleaseFetchResult.Success)?.release
            if (release == null) {
                if (manual) {
                    _state.value = UpdateUiState.UpToDate(BuildConfig.VERSION_NAME)
                }
                return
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
                return
            }

            val relKey = releaseKeyFor(release)
            if (!manual && dismissedReleaseKey == relKey) {
                return
            }

            // If we are already displaying or holding this exact latest release (or an even newer one), keep state intact
            val existingShownRelease = when (val nowState = _state.value) {
                is UpdateUiState.Available -> nowState.release
                is UpdateUiState.ReadyToInstall -> nowState.release
                else -> null
            }
            if (!manual && existingShownRelease != null && compareReleases(release, existingShownRelease) <= 0) {
                return
            }

            val installedCerts = getInstalledSigningSha256s()
            val preCheckConflict = release.signingSha256.isNotBlank() &&
                hasCertificateMismatch(setOf(release.signingSha256), installedCerts)

            // If this exact APK was already downloaded earlier, validate it before offering ReadyToInstall
            val cachedApk = apkFileFor(release.versionCode, release.tagName)
            if (cachedApk.exists() && cachedApk.length() > 100_000L &&
                (release.apkSizeBytes <= 0L || cachedApk.length() == release.apkSizeBytes)
            ) {
                when (val verification = inspectDownloadedApk(cachedApk, installedCerts)) {
                    is ApkVerificationResult.Valid -> {
                        _state.value = UpdateUiState.ReadyToInstall(
                            release = release,
                            apkFile = cachedApk,
                            needsUnknownSourcesPermission = !canInstallPackages(),
                            hasSigningConflict = verification.hasSigningConflict,
                            installedCertShort = verification.installedCertShort,
                            updateCertShort = verification.updateCertShort
                        )
                        return
                    }

                    is ApkVerificationResult.Invalid -> {
                        cachedApk.delete()
                    }
                }
            }

            _state.value = UpdateUiState.Available(
                release = release,
                hasSigningConflict = preCheckConflict
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (manual) {
                Log.w(TAG, "Falha ao verificar atualizações no GitHub ($repo)", e)
                _state.value = UpdateUiState.Error(
                    mapUpdateErrorMessage(e, repo)
                )
            }
        } finally {
            isCheckInFlight.set(false)
        }
    }

    fun dismissUpdatePrompt() {
        val current = _state.value
        val release = when (current) {
            is UpdateUiState.Available -> current.release
            is UpdateUiState.ReadyToInstall -> current.release
            else -> null
        }
        if (release != null) {
            val key = releaseKeyFor(release)
            dismissedReleaseKey = key
            prefs.edit().putString(KEY_DISMISSED_RELEASE, key).apply()
        }
        _state.value = UpdateUiState.Idle
    }

    fun clearStatusMessage() {
        val current = _state.value
        if (current is UpdateUiState.UpToDate || current is UpdateUiState.Error) {
            _state.value = UpdateUiState.Idle
        }
    }

    private fun releaseKeyFor(release: AppReleaseInfo): String =
        "${release.versionCode}:${release.tagName}"

    fun startBackgroundDownload(release: AppReleaseInfo) {
        activeDownloadJob?.cancel()
        activeDownloadJob = scope.launch {
            val updatesDir = File(appContext.cacheDir, UPDATES_DIR).apply { mkdirs() }
            val safeFileName = apkFileName(release.versionCode, release.tagName)
            // Remove older cached APKs so only the newest release remains
            updatesDir.listFiles()?.forEach { existing ->
                if (existing.name != safeFileName) {
                    existing.delete()
                }
            }
            val tempFile = File(updatesDir, "$safeFileName.tmp")
            val finalFile = File(updatesDir, safeFileName)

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

                val installedCerts = getInstalledSigningSha256s()
                when (val verification = inspectDownloadedApk(finalFile, installedCerts)) {
                    is ApkVerificationResult.Valid -> {
                        val remoteMismatch = release.signingSha256.isNotBlank() &&
                            hasCertificateMismatch(setOf(release.signingSha256), installedCerts)
                        _state.value = UpdateUiState.ReadyToInstall(
                            release = release,
                            apkFile = finalFile,
                            needsUnknownSourcesPermission = !canInstallPackages(),
                            hasSigningConflict = verification.hasSigningConflict || remoteMismatch,
                            installedCertShort = verification.installedCertShort,
                            updateCertShort = verification.updateCertShort
                        )
                    }

                    is ApkVerificationResult.Invalid -> {
                        finalFile.delete()
                        _state.value = UpdateUiState.Error(
                            message = verification.reason,
                            retryRelease = release
                        )
                    }
                }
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
            _state.value = UpdateUiState.Available(current.release, current.hasSigningConflict)
            return false
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !canInstallPackages()) {
            _state.value = current.copy(needsUnknownSourcesPermission = true)
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${appContext.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { activityContext.startActivity(permIntent) }
            return false
        }

        return runCatching {
            val apkUri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                current.apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
            }
            activityContext.startActivity(installIntent)
            true
        }.getOrElse { error ->
            Log.w(TAG, "Falha ao abrir instalador de pacotes", error)
            _state.value = UpdateUiState.Error(
                message = "Não foi possível abrir o instalador do sistema. Tente baixar pelo navegador.",
                retryRelease = current.release
            )
            false
        }
    }

    fun openReleaseApkInBrowser(activityContext: Context, release: AppReleaseInfo) {
        val uri = runCatching { Uri.parse(release.apkDownloadUrl) }.getOrNull() ?: return
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { activityContext.startActivity(intent) }
    }

    fun requestUninstallCurrentApp(activityContext: Context) {
        val uninstallIntent = Intent(
            Intent.ACTION_DELETE,
            Uri.parse("package:${appContext.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { activityContext.startActivity(uninstallIntent) }
    }

    private sealed interface ApkVerificationResult {
        data class Valid(
            val hasSigningConflict: Boolean,
            val installedCertShort: String,
            val updateCertShort: String
        ) : ApkVerificationResult

        data class Invalid(val reason: String) : ApkVerificationResult
    }

    private fun inspectDownloadedApk(
        apkFile: File,
        installedCerts: Set<String>
    ): ApkVerificationResult {
        val pm = appContext.packageManager
        val archiveInfo = readPackageArchiveInfoCompat(pm, apkFile.absolutePath)
            ?: return ApkVerificationResult.Invalid(
                "O arquivo APK baixado está corrompido ou incompleto. Tente baixar novamente."
            )

        val pkgName = archiveInfo.packageName.orEmpty()
        if (pkgName.isNotBlank() && pkgName != appContext.packageName) {
            return ApkVerificationResult.Invalid(
                "O APK baixado pertence a outro pacote ($pkgName) e foi bloqueado."
            )
        }

        val archiveVersionCode = readVersionCodeCompat(archiveInfo)
        val installedVersionCode = getInstalledVersionCodeCompat()
        if (installedVersionCode > 0L && archiveVersionCode in 1L until installedVersionCode) {
            return ApkVerificationResult.Invalid(
                "O APK baixado (build $archiveVersionCode) é mais antigo que o instalado (build $installedVersionCode)."
            )
        }

        val archiveCerts = extractSigningSha256s(archiveInfo)
        val conflict = hasCertificateMismatch(archiveCerts, installedCerts)
        return ApkVerificationResult.Valid(
            hasSigningConflict = conflict,
            installedCertShort = formatShortCert(installedCerts),
            updateCertShort = formatShortCert(archiveCerts)
        )
    }

    private fun getInstalledVersionCodeCompat(): Long {
        return runCatching {
            val info = appContext.packageManager.getPackageInfo(appContext.packageName, 0)
            readVersionCodeCompat(info)
        }.getOrElse { BuildConfig.VERSION_CODE.toLong() }
    }

    private fun getInstalledSigningSha256s(): Set<String> {
        return runCatching {
            val pm = appContext.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageInfo(appContext.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(appContext.packageName, PackageManager.GET_SIGNATURES)
            }
            extractSigningSha256s(info)
        }.getOrElse { emptySet() }
    }

    private fun readPackageArchiveInfoCompat(pm: PackageManager, archivePath: String): PackageInfo? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val modern = runCatching {
                pm.getPackageArchiveInfo(archivePath, PackageManager.GET_SIGNING_CERTIFICATES)
            }.getOrNull()
            if (modern != null && extractSigningSha256s(modern).isNotEmpty()) {
                return modern
            }
            @Suppress("DEPRECATION")
            val combined = runCatching {
                pm.getPackageArchiveInfo(
                    archivePath,
                    PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES
                )
            }.getOrNull()
            if (combined != null) return combined
            return modern
        }
        @Suppress("DEPRECATION")
        return runCatching {
            pm.getPackageArchiveInfo(archivePath, PackageManager.GET_SIGNATURES)
        }.getOrNull()
    }

    private fun readVersionCodeCompat(info: PackageInfo): Long {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
    }

    private fun extractSigningSha256s(info: PackageInfo): Set<String> {
        val signatures: List<Signature> = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val signingInfo = info.signingInfo
                if (signingInfo != null) {
                    val certs = if (signingInfo.hasMultipleSigners()) {
                        signingInfo.apkContentsSigners
                    } else {
                        signingInfo.signingCertificateHistory
                    }
                    certs?.forEach { add(it) }
                }
            }
            if (isEmpty()) {
                @Suppress("DEPRECATION")
                info.signatures?.forEach { add(it) }
            }
        }
        return signatures.mapNotNull { sig ->
            runCatching { sha256Hex(sig.toByteArray()) }.getOrNull()
        }.toSet()
    }

    private fun apkFileFor(versionCode: Int, tagName: String): File {
        val dir = File(appContext.cacheDir, UPDATES_DIR).apply { mkdirs() }
        return File(dir, apkFileName(versionCode, tagName))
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
                    val match = Regex("pintanum_v(\\d+)(?:_[^.]+)?\\.apk").find(file.name)
                    val cachedCode = match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
                    if (cachedCode <= BuildConfig.VERSION_CODE) {
                        file.delete()
                    }
                }
            }
        }
    }

    private sealed interface ReleaseFetchResult {
        data object NotModified : ReleaseFetchResult
        data class Success(val release: AppReleaseInfo?) : ReleaseFetchResult
    }

    internal class GitHubFetchException(
        val httpCode: Int? = null,
        val userMessage: String,
        cause: Throwable? = null
    ) : Exception(userMessage, cause)

    private suspend fun fetchLatestGitHubRelease(
        repo: String,
        useEtag: Boolean = false
    ): ReleaseFetchResult = withContext(Dispatchers.IO) {
        if (lastFetchedRepo != repo) {
            lastVersionJsonEtag = null
            lastApiEtag = null
            lastFetchedRepo = repo
        }

        var lastError: Throwable? = null

        // Tier 1 (Primary, zero API rate limit): direct CDN download of latest release's version.json
        try {
            val jsonUrl = "https://github.com/$repo/releases/latest/download/version.json"
            val cachedTag = if (useEtag) lastVersionJsonEtag else null
            val conn = openFollowingRedirects(
                startUrl = jsonUrl,
                ifNoneMatch = cachedTag,
                connectTimeoutMs = 10_000,
                readTimeoutMs = 12_000
            )
            try {
                val code = conn.responseCode
                if (code == HttpURLConnection.HTTP_NOT_MODIFIED) {
                    return@withContext ReleaseFetchResult.NotModified
                }
                if (code in 200..299) {
                    lastVersionJsonEtag = conn.getHeaderField("ETag")
                    val bodyText = conn.inputStream.bufferedReader().use { it.readText() }.trim()
                    val parsed = parseVersionJson(JSONObject(bodyText), repo)
                    if (parsed != null) {
                        return@withContext ReleaseFetchResult.Success(parsed)
                    }
                } else if (code != HttpURLConnection.HTTP_NOT_FOUND) {
                    lastError = GitHubFetchException(
                        httpCode = code,
                        userMessage = "GitHub retornou HTTP $code ao consultar version.json."
                    )
                }
            } finally {
                conn.disconnect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: UnknownHostException) {
            // Offline or DNS unreachable: no point waiting on 2 more GitHub hosts
            throw e
        } catch (e: Exception) {
            Log.d(TAG, "Tier 1 version.json fallback for $repo: ${e.message}")
            lastError = e
        }

        // Tier 2 (GitHub REST API): picks the single highest valid APK release even if multiple exist
        val nowEpochSec = System.currentTimeMillis() / 1000L
        val apiCooldownActive = useEtag && nowEpochSec < apiRateLimitResetEpochSec
        if (!apiCooldownActive) {
            try {
                val apiUrl = "https://api.github.com/repos/$repo/releases?per_page=20"
                val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 12_000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                    setRequestProperty("User-Agent", "PintaNum-Android/${BuildConfig.VERSION_NAME}")
                    val cachedTag = if (useEtag) lastApiEtag else null
                    if (!cachedTag.isNullOrBlank()) {
                        setRequestProperty("If-None-Match", cachedTag)
                    }
                }
                try {
                    val code = conn.responseCode
                    if (code == HttpURLConnection.HTTP_NOT_MODIFIED) {
                        return@withContext ReleaseFetchResult.NotModified
                    }
                    if (code in 200..299) {
                        lastApiEtag = conn.getHeaderField("ETag")
                        val bodyText = conn.inputStream.bufferedReader().use { it.readText() }.trim()
                        val newestRelease = if (bodyText.startsWith("[")) {
                            parseGitHubReleasesArray(JSONArray(bodyText))
                        } else {
                            parseGitHubReleaseJson(JSONObject(bodyText))
                        }
                        return@withContext ReleaseFetchResult.Success(newestRelease)
                    }
                    if (code == HttpURLConnection.HTTP_FORBIDDEN || code == 429) {
                        val resetHeader = conn.getHeaderField("X-RateLimit-Reset")?.toLongOrNull()
                        apiRateLimitResetEpochSec = resetHeader ?: (nowEpochSec + 300L)
                        lastError = GitHubFetchException(
                            httpCode = code,
                            userMessage = "Limite temporário da API do GitHub atingido nesta rede. Aguarde alguns minutos e tente novamente."
                        )
                    } else if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                        lastError = GitHubFetchException(
                            httpCode = 404,
                            userMessage = "Repositório '$repo' não encontrado ou privado no GitHub. Confira o nome em usuario/repositorio."
                        )
                    } else {
                        lastError = GitHubFetchException(
                            httpCode = code,
                            userMessage = "GitHub respondeu com código HTTP $code. Tente novamente em instantes."
                        )
                    }
                } finally {
                    conn.disconnect()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.d(TAG, "Tier 2 GitHub API fallback for $repo: ${e.message}")
                lastError = e
            }
        }

        // Tier 3 (Zero-Rate-Limit Web Redirect Fallback): inspect `releases/latest` Location header
        try {
            val latestWebUrl = "https://github.com/$repo/releases/latest"
            val conn = (URL(latestWebUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("User-Agent", "PintaNum-Android/${BuildConfig.VERSION_NAME}")
            }
            try {
                val code = conn.responseCode
                if (code in 301..308) {
                    val location = conn.getHeaderField("Location").orEmpty()
                    val tag = extractTagFromRedirectLocation(location)
                    if (!tag.isNullOrBlank()) {
                        return@withContext ReleaseFetchResult.Success(
                            buildReleaseFromLatestTag(repo, tag)
                        )
                    }
                    // Redirected to /releases (repo exists, no releases published yet)
                    if (location.endsWith("/releases", ignoreCase = true)) {
                        return@withContext ReleaseFetchResult.Success(null)
                    }
                } else if (code == HttpURLConnection.HTTP_OK) {
                    return@withContext ReleaseFetchResult.Success(null)
                } else if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                    throw GitHubFetchException(
                        httpCode = 404,
                        userMessage = "Repositório '$repo' não encontrado ou privado no GitHub. Confira o nome em usuario/repositorio."
                    )
                }
            } finally {
                conn.disconnect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GitHubFetchException) {
            throw e
        } catch (e: Exception) {
            if (lastError == null) lastError = e
        }

        throw (lastError ?: GitHubFetchException(
            userMessage = "Não foi possível consultar o GitHub agora. Verifique sua internet ou o repositório '$repo'."
        ))
    }

    private fun openFollowingRedirects(
        startUrl: String,
        ifNoneMatch: String? = null,
        connectTimeoutMs: Int = 12_000,
        readTimeoutMs: Int = 20_000
    ): HttpURLConnection {
        var currentUrl = startUrl
        repeat(6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                setRequestProperty("User-Agent", "PintaNum-Android/${BuildConfig.VERSION_NAME}")
                if (!ifNoneMatch.isNullOrBlank()) {
                    setRequestProperty("If-None-Match", ifNoneMatch)
                }
            }
            val status = conn.responseCode
            if (status in 301..308) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) throw IllegalStateException("Redirect sem Location")
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return conn
            }
        }
        throw IllegalStateException("Muitos redirecionamentos ao acessar o GitHub")
    }

    companion object {
        private const val TAG = "AppUpdateManager"
        private const val PREFS_NAME = "pintanum_updater_prefs"
        private const val KEY_CUSTOM_REPO = "custom_github_repo"
        private const val KEY_DISMISSED_RELEASE = "dismissed_release_key"
        private const val UPDATES_DIR = "updates"
        const val SENSOR_INTERVAL_MS = 5_000L

        fun apkFileName(versionCode: Int, tagName: String): String {
            val safeTag = tagName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .trim('_')
                .ifBlank { "latest" }
            return "pintanum_v${versionCode}_${safeTag}.apk"
        }

        fun normalizeSha256(raw: String): String =
            raw.lowercase().replace(":", "").replace(Regex("\\s+"), "").trim()

        fun sha256Hex(bytes: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            return digest.joinToString(separator = "") { "%02x".format(it) }
        }

        fun hasCertificateMismatch(
            candidateCerts: Set<String>,
            installedCerts: Set<String>
        ): Boolean {
            if (candidateCerts.isEmpty() || installedCerts.isEmpty()) return false
            val normCandidate = candidateCerts.map(::normalizeSha256).filter { it.isNotBlank() }.toSet()
            val normInstalled = installedCerts.map(::normalizeSha256).filter { it.isNotBlank() }.toSet()
            if (normCandidate.isEmpty() || normInstalled.isEmpty()) return false
            return normCandidate.intersect(normInstalled).isEmpty()
        }

        private fun formatShortCert(certs: Set<String>): String {
            val first = certs.firstOrNull()?.let(::normalizeSha256).orEmpty()
            return if (first.length >= 12) "${first.take(6)}…${first.takeLast(6)}" else first
        }

        fun normalizeRepoSlug(raw: String): String {
            var s = raw.trim()
                .substringBefore('?')
                .substringBefore('#')
                .trim()
            s = s.removePrefix("https://www.github.com/")
                .removePrefix("http://www.github.com/")
                .removePrefix("https://github.com/")
                .removePrefix("http://github.com/")
                .removePrefix("www.github.com/")
                .removePrefix("github.com/")
                .removeSuffix(".git")
                .trim('/')
            val parts = s.split('/').filter { it.isNotBlank() }
            if (parts.size < 2) return ""
            val owner = parts[0]
            val repoName = parts[1].removeSuffix(".git")
            return if (owner.isNotBlank() && repoName.isNotBlank()) "$owner/$repoName" else ""
        }

        fun parseVersionJson(json: JSONObject, repo: String): AppReleaseInfo? {
            val tagName = json.optString("tagName", "").trim()
            val rawVersionName = json.optString("versionName", "").trim()
            val versionName = rawVersionName.removePrefix("v").removePrefix("V").ifBlank {
                tagName.removePrefix("v").removePrefix("V")
            }
            val effectiveTag = tagName.ifBlank {
                if (versionName.isNotBlank()) "v$versionName" else return null
            }
            val versionCode = json.optInt("versionCode", 0)
            val apkName = json.optString("apkName", "").trim()
            val apkUrl = json.optString("apkUrl", "").trim().ifBlank {
                val fallbackFile = apkName.ifBlank { "PintaNum-v$versionName.apk" }
                "https://github.com/$repo/releases/download/$effectiveTag/$fallbackFile"
            }
            if (apkUrl.isBlank()) return null

            val apkSizeBytes = json.optLong("apkSizeBytes", 0L)
            val signingSha256 = normalizeSha256(json.optString("signingSha256", ""))
            val publishedAt = json.optString("publishedAt", "").trim()
            val notes = json.optString("releaseNotes", "")
                .trim()
                .ifBlank { "Nova atualização disponível com melhorias e correções no PintaNum." }
                .take(420)

            return AppReleaseInfo(
                versionCode = versionCode,
                versionName = versionName.ifBlank { effectiveTag },
                tagName = effectiveTag,
                releaseNotes = notes,
                apkDownloadUrl = apkUrl,
                apkSizeBytes = apkSizeBytes,
                signingSha256 = signingSha256,
                publishedAt = publishedAt
            )
        }

        fun extractTagFromRedirectLocation(location: String): String? {
            val marker = "/releases/tag/"
            val idx = location.indexOf(marker, ignoreCase = true)
            if (idx < 0) return null
            return location.substring(idx + marker.length)
                .substringBefore('?')
                .substringBefore('#')
                .trim('/')
                .takeIf { it.isNotBlank() }
        }

        fun buildReleaseFromLatestTag(repo: String, tagName: String): AppReleaseInfo {
            val cleanTag = tagName.trim()
            val versionName = cleanTag.removePrefix("v").removePrefix("V").ifBlank { cleanTag }
            val apkFileName = "PintaNum-v$versionName.apk"
            return AppReleaseInfo(
                versionCode = 0,
                versionName = versionName,
                tagName = cleanTag,
                releaseNotes = "Nova versão $versionName publicada no GitHub.",
                apkDownloadUrl = "https://github.com/$repo/releases/download/$cleanTag/$apkFileName",
                apkSizeBytes = 0L,
                signingSha256 = "",
                publishedAt = ""
            )
        }

        fun mapUpdateErrorMessage(error: Throwable, repo: String): String {
            return when (error) {
                is GitHubFetchException -> error.userMessage
                is UnknownHostException ->
                    "Sem acesso ao GitHub (DNS/internet indisponível). Verifique seu Wi-Fi ou 4G e tente novamente."
                is SocketTimeoutException ->
                    "O GitHub demorou demais para responder. Verifique sua internet e tente novamente."
                is ConnectException ->
                    "Não foi possível estabelecer conexão com o GitHub. Verifique sua rede e tente novamente."
                is SSLException ->
                    "Erro de conexão segura (SSL) ao acessar o GitHub. Verifique a data/hora do aparelho."
                else -> {
                    val detail = error.message?.takeIf { it.isNotBlank() }
                    if (detail != null) {
                        "Não foi possível verificar atualizações em '$repo': $detail"
                    } else {
                        "Não foi possível conectar ao GitHub agora. Verifique sua internet ou o repositório '$repo'."
                    }
                }
            }
        }

        fun parseGitHubReleasesArray(jsonArray: JSONArray): AppReleaseInfo? {
            val stableCandidates = mutableListOf<AppReleaseInfo>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.optJSONObject(i) ?: continue
                if (obj.optBoolean("draft", false) || obj.optBoolean("prerelease", false)) continue
                parseGitHubReleaseJson(obj)?.let { stableCandidates.add(it) }
            }
            return selectLatestRelease(stableCandidates)
        }

        fun selectLatestRelease(releases: List<AppReleaseInfo>): AppReleaseInfo? =
            releases.maxWithOrNull(::compareReleases)

        fun compareReleases(a: AppReleaseInfo, b: AppReleaseInfo): Int {
            if (a.versionCode > 0 && b.versionCode > 0 && a.versionCode != b.versionCode) {
                return a.versionCode.compareTo(b.versionCode)
            }
            val semVerCmp = compareSemVer(a.versionName, b.versionName)
            if (semVerCmp != 0) return semVerCmp
            if (a.versionCode != b.versionCode) {
                return a.versionCode.compareTo(b.versionCode)
            }
            return a.publishedAt.compareTo(b.publishedAt)
        }

        fun parseGitHubReleaseJson(json: JSONObject): AppReleaseInfo? {
            if (json.optBoolean("draft", false)) return null
            val tagName = json.optString("tag_name", "").trim()
            val versionName = tagName.removePrefix("v").removePrefix("V").ifBlank {
                json.optString("name", "Nova versão").trim()
            }
            val rawBody = json.optString("body", "")
            val publishedAt = json.optString("published_at", "")
                .ifBlank { json.optString("created_at", "") }
                .trim()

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

            // Extract embedded `<!-- versionCode:42 signingSha256:... -->`
            val codeMatch = Regex("versionCode\\s*[:=]\\s*(\\d+)", RegexOption.IGNORE_CASE).find(rawBody)
            val parsedCode = codeMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
            val shaMatch = Regex("signingSha256\\s*[:=]\\s*([a-fA-F0-9:]{32,96})", RegexOption.IGNORE_CASE).find(rawBody)
            val parsedSha256 = shaMatch?.groupValues?.getOrNull(1)?.let(::normalizeSha256).orEmpty()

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
                apkSizeBytes = apkSize,
                signingSha256 = parsedSha256,
                publishedAt = publishedAt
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

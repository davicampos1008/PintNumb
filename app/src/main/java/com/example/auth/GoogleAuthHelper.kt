package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.MutableContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.annotation.VisibleForTesting
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialCustomException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Checks safely whether FirebaseApp is initialized (via google-services.json).
 * Prevents crashes if an APK was built without google-services.json configured yet.
 */
fun isFirebaseAvailable(context: Context): Boolean = runCatching {
    val appCtx = context.applicationContext
    FirebaseApp.getApps(appCtx).isNotEmpty() || FirebaseApp.initializeApp(appCtx) != null
}.getOrDefault(false)

/**
 * Checks whether FirebaseAuth is available in this APK build for Google Sign-In
 * (native Credential Manager or federated browser Google OAuth fallback).
 */
fun isGoogleLoginConfigured(context: Context): Boolean = isFirebaseAvailable(context)

fun createCredentialManagerOrNull(context: Context): CredentialManager? = runCatching {
    CredentialManager.create(context)
}.onFailure {
    Log.w("Auth", "CredentialManager unavailable on this device: ${it.message}")
}.getOrNull()

/**
 * Reads the SHA-1 fingerprint (formatted AA:BB:CC:...) of the running APK signing certificate
 * so users installing CI/GitHub APKs can immediately verify or add it in Firebase Console.
 */
fun getAppSigningSha1(context: Context): String? = runCatching {
    val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_SIGNING_CERTIFICATES
        )
    } else {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_SIGNATURES
        )
    }

    val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val signingInfo = pkgInfo.signingInfo
        val certs = if (signingInfo?.hasMultipleSigners() == true) {
            signingInfo.apkContentsSigners
        } else {
            signingInfo?.signingCertificateHistory
        }
        certs?.firstOrNull()?.toByteArray()
    } else {
        @Suppress("DEPRECATION")
        pkgInfo.signatures?.firstOrNull()?.toByteArray()
    } ?: return null

    val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
    digest.joinToString(":") { "%02X".format(it) }
}.getOrNull()

fun getAppSigningSha256(context: Context): String? = runCatching {
    val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_SIGNING_CERTIFICATES
        )
    } else {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_SIGNATURES
        )
    }

    val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val signingInfo = pkgInfo.signingInfo
        val certs = if (signingInfo?.hasMultipleSigners() == true) {
            signingInfo.apkContentsSigners
        } else {
            signingInfo?.signingCertificateHistory
        }
        certs?.firstOrNull()?.toByteArray()
    } else {
        @Suppress("DEPRECATION")
        pkgInfo.signatures?.firstOrNull()?.toByteArray()
    } ?: return null

    val digest = MessageDigest.getInstance("SHA-256").digest(certBytes)
    digest.joinToString(":") { "%02X".format(it) }
}.getOrNull()

fun getFirebaseProjectId(context: Context): String? = runCatching {
    if (!isFirebaseAvailable(context)) return null
    FirebaseApp.getInstance().options.projectId?.takeIf { it.isNotBlank() }
}.getOrNull()

/**
 * Resolves `default_web_client_id` dynamically at runtime so compilation never fails
 * if `app/google-services.json` is excluded from a remote Git build environment.
 */
@Suppress("DiscouragedApi")
private fun resolveDefaultWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier(
        "default_web_client_id",
        "string",
        context.packageName
    )
    if (resId == 0) return null
    return runCatching { context.getString(resId) }
        .getOrNull()
        ?.takeIf { it.isNotBlank() }
}

/**
 * Recovers a completed browser Google OAuth sign-in if Android recreated the Activity
 * while Chrome Custom Tabs was in the foreground.
 */
fun checkPendingGoogleWebSignIn(
    context: Context,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope
): Job? {
    if (!isFirebaseAvailable(context)) return null
    val pendingTask = runCatching { Firebase.auth.pendingAuthResult }.getOrNull() ?: return null
    val sha1 = getAppSigningSha1(context)
    return scope.launch {
        try {
            val result = withContext(NonCancellable) { pendingTask.await() }
            val user = result?.user ?: Firebase.auth.currentUser
            if (user != null) {
                withContext(Dispatchers.Main) { onAuthSuccess() }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.w("Auth", "Pending Google web OAuth failed", e)
            if (!isWebOAuthUserCancellation(e)) {
                onAuthError(mapAuthFailureMessage(e, sha1))
            }
        }
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager?,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
): Job? {
    if (!isFirebaseAvailable(context) || credentialManager == null) {
        onUnauthenticated()
        return null
    }
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return null
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return null
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        onUnauthenticated()
        return null
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    return scope.launch {
        try {
            val activityCtx = MutableContextWrapper(activity)
            val cred = credentialManager.getCredential(activityCtx, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                if (token.isNotBlank()) {
                    withContext(NonCancellable) {
                        Firebase.auth.signInWithCredential(
                            GoogleAuthProvider.getCredential(token, null)
                        ).await()
                    }
                }
                if (Firebase.auth.currentUser != null) {
                    onAuthSuccess()
                } else {
                    onUnauthenticated()
                }
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

/**
 * Federated Google Sign-In via Firebase Auth's web OAuth provider (`google.com` in Chrome Custom Tabs).
 * Works with ANY Google account and saves progress directly to Cloud Firestore, even on CI/GitHub APKs
 * whose SHA-1 certificate has not yet been registered in Google Play Services / Firebase Console.
 */
private suspend fun signInWithGoogleWebProvider(activity: Activity): FirebaseUser? {
    val provider = OAuthProvider.newBuilder("google.com")
        .addCustomParameter("prompt", "select_account")
        .build()
    return withContext(Dispatchers.Main + NonCancellable) {
        val authResult = Firebase.auth
            .startActivityForSignInWithProvider(activity, provider)
            .await()
        authResult.user ?: Firebase.auth.currentUser
    }
}

fun onGoogleWebSignInClicked(
    context: Context,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: (String?) -> Unit = {},
    autoSignInJob: Job? = null
): Job? {
    autoSignInJob?.cancel()

    if (!isFirebaseAvailable(context)) {
        onAuthError(
            "Este APK foi compilado sem o arquivo google-services.json.\n" +
                "Adicione o secret GOOGLE_SERVICES_JSON no GitHub ou entre no Modo Teste abaixo."
        )
        return null
    }
    val activity = context.findActivity() ?: run {
        onAuthError("Não foi possível abrir o navegador de login Google neste contexto.")
        return null
    }
    val sha1 = getAppSigningSha1(activity)

    return scope.launch {
        try {
            val signedInUser = signInWithGoogleWebProvider(activity)
            if (signedInUser != null) {
                withContext(Dispatchers.Main) {
                    onAuthSuccess()
                }
            } else {
                onAuthError("O Firebase não confirmou a sessão após o login Google. Tente novamente.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.w("Auth", "Google Web OAuth sign-in failed", e)
            if (isWebOAuthUserCancellation(e)) {
                onAuthCancelled("A tela de login Google no navegador foi fechada antes de concluir. Toque novamente para escolher sua conta.")
            } else {
                onAuthError(mapAuthFailureMessage(e, sha1))
            }
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager?,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: (String?) -> Unit = {},
    autoSignInJob: Job? = null
): Job? {
    autoSignInJob?.cancel()

    if (!isFirebaseAvailable(context)) {
        onAuthError(
            "Este APK foi compilado sem o arquivo google-services.json.\n" +
                "Adicione o secret GOOGLE_SERVICES_JSON nas configurações do repositório no GitHub ou toque em \"Entrar sem logar (Modo Teste)\" abaixo."
        )
        return null
    }
    val activity = context.findActivity() ?: run {
        onAuthError("Não foi possível abrir o seletor de conta Google neste contexto.")
        return null
    }

    val sha1 = getAppSigningSha1(activity)
    val clientId = resolveDefaultWebClientId(context)
    val manager = credentialManager ?: createCredentialManagerOrNull(activity)

    // If native CredentialManager or Web Client ID is unavailable, go straight to Google Web OAuth
    if (clientId == null || manager == null) {
        return onGoogleWebSignInClicked(
            context = activity,
            onAuthSuccess = onAuthSuccess,
            onAuthError = onAuthError,
            scope = scope,
            onAuthCancelled = onAuthCancelled,
            autoSignInJob = autoSignInJob
        )
    }

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val primaryRequest = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    return scope.launch {
        try {
            // Wrap Activity with MutableContextWrapper per Android Credential Manager guidance
            val activityContext = MutableContextWrapper(activity)
            val result = try {
                manager.getCredential(activityContext, primaryRequest)
            } catch (primaryError: GetCredentialException) {
                if (primaryError is GetCredentialCancellationException || primaryError is GetCredentialInterruptedException) {
                    throw primaryError
                }
                // Single-option GetGoogleIdOption fallback for OEM / Play Services Sign-In-With-Google quirks
                Log.w("Auth", "Primary GetSignInWithGoogle failed (${primaryError::class.simpleName}: ${primaryError.message}), trying GetGoogleIdOption fallback")
                val fallbackOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(clientId)
                    .setAutoSelectEnabled(false)
                    .build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(fallbackOption)
                    .build()
                manager.getCredential(activityContext, fallbackRequest)
            }

            val cred = result.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdCred = GoogleIdTokenCredential.createFrom(cred.data)
                val token = googleIdCred.idToken
                if (token.isBlank()) {
                    onAuthError("O Google não retornou um token de identificação válido. Tente entrar pelo navegador ou use o Modo Teste.")
                    return@launch
                }
                val signedInUser = withContext(NonCancellable) {
                    val authResult = Firebase.auth.signInWithCredential(
                        GoogleAuthProvider.getCredential(token, null)
                    ).await()
                    authResult.user ?: Firebase.auth.currentUser
                }
                if (signedInUser != null) {
                    withContext(Dispatchers.Main) {
                        onAuthSuccess()
                    }
                } else {
                    onAuthError("O Firebase não confirmou a sessão após o login Google. Tente novamente.")
                }
            } else {
                onAuthError("Tipo de credencial Google inesperado (${cred.type}). Tente entrar pelo navegador ou use o Modo Teste.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            // If Play Services rejected the APK (e.g. GitHub Actions SHA-1 mismatch / NoCredential / unsupported),
            // automatically seamlessly fall back to Firebase Google Web OAuth so ANY Google account works!
            if (shouldAutoFallbackToGoogleWebOAuth(e, sha1)) {
                Log.w("Auth", "Native CredentialManager rejected sign-in (${e::class.simpleName}: ${e.message}); falling back to Google Web OAuth")
                try {
                    val webUser = signInWithGoogleWebProvider(activity)
                    if (webUser != null) {
                        withContext(Dispatchers.Main) {
                            onAuthSuccess()
                        }
                        return@launch
                    } else {
                        onAuthError("O Firebase não confirmou a sessão após o login Google. Tente novamente.")
                        return@launch
                    }
                } catch (webCancel: CancellationException) {
                    throw webCancel
                } catch (webError: Throwable) {
                    Log.w("Auth", "Google Web OAuth fallback failed", webError)
                    if (isWebOAuthUserCancellation(webError)) {
                        onAuthCancelled("O login Google pelo navegador foi fechado antes de concluir. Toque novamente para escolher qualquer conta Google.")
                    } else {
                        onAuthError(mapAuthFailureMessage(webError, sha1))
                    }
                    return@launch
                }
            }

            if (e is GetCredentialCancellationException) {
                Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
                val diagnostic = classifyCancellationDiagnostic(e.message, sha1)
                onAuthCancelled(diagnostic.userMessage)
            } else {
                Log.e("Auth", "Google Sign-In failed", e)
                onAuthError(mapAuthFailureMessage(e, sha1))
            }
        }
    }
}

@VisibleForTesting
internal data class CancellationDiagnostic(
    val isTechnicalFailure: Boolean,
    val userMessage: String
)

@VisibleForTesting
internal fun shouldAutoFallbackToGoogleWebOAuth(error: Throwable, sha1: String? = null): Boolean {
    if (error is FirebaseNetworkException) return false
    if (error is GetCredentialInterruptedException) return false
    if (error is FirebaseAuthException && error.errorCode == "ERROR_INVALID_CERT_HASH") return false
    if (error is GetCredentialCancellationException) {
        return classifyCancellationDiagnostic(error.message, sha1).isTechnicalFailure
    }
    if (error is NoCredentialException ||
        error is GetCredentialProviderConfigurationException ||
        error is GetCredentialUnsupportedException ||
        error is GetCredentialCustomException ||
        error is FirebaseAuthInvalidCredentialsException
    ) {
        return true
    }
    val messageChain = generateSequence(error) { it.cause }
        .mapNotNull { it.message }
        .joinToString(" | ")
    return listOf(
        "DEVELOPER_ERROR",
        "Caller not whitelisted",
        "28444",
        "10:",
        "16:",
        "reauth failed",
        "Cannot find a matching credential",
        "SHA-1",
        "sha1",
        "invalid_client"
    ).any { keyword -> messageChain.contains(keyword, ignoreCase = true) }
}

@VisibleForTesting
internal fun isWebOAuthUserCancellation(error: Throwable): Boolean {
    val authCode = (error as? FirebaseAuthException)?.errorCode.orEmpty()
    if (authCode == "ERROR_WEB_CONTEXT_CANCELED") return true
    val messageChain = generateSequence(error) { it.cause }
        .mapNotNull { it.message }
        .joinToString(" | ")
    return messageChain.contains("canceled by the user", ignoreCase = true) ||
        messageChain.contains("cancelled by the user", ignoreCase = true) ||
        messageChain.contains("web operation was canceled", ignoreCase = true)
}

@VisibleForTesting
internal fun classifyCancellationDiagnostic(rawMessage: String?, sha1: String?): CancellationDiagnostic {
    val msg = rawMessage.orEmpty()
    val isTechnical = listOf(
        "28444", "10:", "16:", "developer", "whitelist", "reauth",
        "credential", "token", "sha", "config", "failed", "error",
        "blocked", "sync", "play", "network", "apiexception"
    ).any { keyword -> msg.contains(keyword, ignoreCase = true) }

    val sha1Line = if (!sha1.isNullOrBlank()) "\n\nSHA-1 deste APK: $sha1" else ""

    return if (isTechnical) {
        CancellationDiagnostic(
            isTechnicalFailure = true,
            userMessage = "O Google Play Services recusou o login nativo neste APK. " +
                "Toque em \"Entrar com Google pelo navegador\" abaixo para conectar qualquer conta Google e salvar na nuvem." +
                sha1Line
        )
    } else {
        CancellationDiagnostic(
            isTechnicalFailure = false,
            userMessage = "A janela de login Google foi fechada antes de concluir. " +
                "Se você escolheu uma conta e a tela fechou sozinha, toque em \"Entrar com Google pelo navegador\" abaixo — funciona com qualquer conta Google e salva tudo na nuvem!" +
                sha1Line
        )
    }
}

@VisibleForTesting
internal fun mapAuthFailureMessage(error: Throwable, sha1: String? = null): String {
    val messageChain = generateSequence(error) { it.cause }
        .mapNotNull { it.message }
        .joinToString(" | ")
    val sha1Line = if (!sha1.isNullOrBlank()) "\n\nSHA-1 deste APK: $sha1" else ""

    if (
        messageChain.contains("DEVELOPER_ERROR", ignoreCase = true) ||
        messageChain.contains("Caller not whitelisted", ignoreCase = true) ||
        messageChain.contains("10:", ignoreCase = true) ||
        messageChain.contains("28444", ignoreCase = true) ||
        messageChain.contains("reauth failed", ignoreCase = true) ||
        (messageChain.contains("Cannot find a matching credential", ignoreCase = true) &&
            messageChain.contains("developer", ignoreCase = true))
    ) {
        return "O login nativo do Google Play Services exigiu o SHA-1 deste APK. " +
            "Use o botão \"Entrar com Google pelo navegador\" abaixo para conectar qualquer conta Google e salvar na nuvem." +
            sha1Line
    }

    return when (error) {
        is NoCredentialException ->
            "Nenhuma conta Google nativa encontrada neste aparelho. Use \"Entrar com Google pelo navegador\" abaixo para conectar qualquer conta Google."

        is GetCredentialProviderConfigurationException,
        is GetCredentialUnsupportedException ->
            "O Google Play Services não respondeu ao login nativo. Use \"Entrar com Google pelo navegador\" abaixo para entrar normalmente."

        is GetCredentialInterruptedException ->
            "A janela de login foi interrompida. Toque em Entrar com o Google novamente."

        is GoogleIdTokenParsingException ->
            "Não foi possível validar os dados da conta Google selecionada. Tente entrar pelo navegador abaixo."

        is FirebaseNetworkException ->
            "Sem conexão estável com a internet. Verifique seu Wi-Fi ou 4G e tente novamente."

        is FirebaseAuthInvalidCredentialsException ->
            "As credenciais do Google expiraram ou foram recusadas. Tente entrar com Google pelo navegador abaixo."

        is FirebaseAuthException -> when (error.errorCode) {
            "ERROR_USER_DISABLED" ->
                "Esta conta Google foi desativada para este aplicativo."

            "ERROR_OPERATION_NOT_ALLOWED" ->
                "O provedor de Login Google não está ativado no Firebase Authentication do projeto."

            "ERROR_NETWORK_REQUEST_FAILED" ->
                "Falha de rede ao conectar com o servidor de autenticação. Verifique sua internet."

            "ERROR_TOO_MANY_REQUESTS" ->
                "Muitas tentativas seguidas. Aguarde alguns instantes e tente novamente."

            "ERROR_WEB_CONTEXT_ALREADY_PRESENTED" ->
                "Já existe uma tela de login aberta. Aguarde um instante e tente novamente."

            "ERROR_INVALID_CERT_HASH" ->
                "O Firebase bloqueou o login porque a assinatura SHA-1 deste APK do GitHub ainda não está cadastrada no Firebase Console (Configurações do Projeto > Seus apps Android > Adicionar impressão digital). " +
                    "Assim que cadastrar o SHA-1 abaixo, qualquer conta Google funciona na hora sem precisar reinstalar o app.$sha1Line"

            "ERROR_INVALID_CREDENTIAL" ->
                "Credencial inválida ou recusada pelo servidor. Tente entrar com Google pelo navegador abaixo."

            else ->
                "Falha no Firebase Auth (${error.errorCode}). Tente entrar pelo navegador ou use o Modo Teste."
        }

        else ->
            (error.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Não foi possível entrar com o Google agora. Tente entrar pelo navegador ou use o Modo Teste.") +
                if (messageChain.contains("16:") || messageChain.contains("sha", ignoreCase = true)) sha1Line else ""
    }
}

fun signOutUser(
    context: Context,
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager?.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                if (isFirebaseAvailable(context)) {
                    runCatching { Firebase.auth.signOut() }
                }
                onSignOutComplete()
            }
        }
    }
}

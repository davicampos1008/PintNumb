package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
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
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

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
 * Checks whether both FirebaseApp and Google OAuth Web Client ID (`default_web_client_id`)
 * generated from `app/google-services.json` are present in this APK build.
 */
fun isGoogleLoginConfigured(context: Context): Boolean =
    isFirebaseAvailable(context) && resolveDefaultWebClientId(context) != null

fun createCredentialManagerOrNull(context: Context): CredentialManager? = runCatching {
    CredentialManager.create(context)
}.onFailure {
    Log.w("Auth", "CredentialManager unavailable on this device: ${it.message}")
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

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager?,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (!isFirebaseAvailable(context) || credentialManager == null) {
        onUnauthenticated()
        return
    }
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(token, null)
                ).await()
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

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager?,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    if (!isFirebaseAvailable(context)) {
        onAuthError(
            "Este APK foi compilado sem o arquivo google-services.json.\n" +
                "Adicione o secret GOOGLE_SERVICES_JSON nas configurações do repositório no GitHub ou toque em \"Entrar sem logar (Modo Teste)\" abaixo."
        )
        return
    }
    val activity = context.findActivity() ?: run {
        onAuthError("Não foi possível abrir o seletor de conta Google neste contexto.")
        return
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        onAuthError(
            "O identificador OAuth (default_web_client_id) está ausente neste APK.\n" +
                "Verifique o secret GOOGLE_SERVICES_JSON no GitHub ou entre no Modo Teste."
        )
        return
    }
    val manager = credentialManager ?: createCredentialManagerOrNull(activity) ?: run {
        onAuthError(
            "O gerenciador de credenciais do Android não está disponível neste aparelho. Use o Modo Teste para jogar normalmente."
        )
        return
    }

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val primaryRequest = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val result = try {
                manager.getCredential(activity, primaryRequest)
            } catch (primaryError: GetCredentialException) {
                when (primaryError) {
                    is GetCredentialCancellationException -> throw primaryError
                    is GetCredentialUnsupportedException,
                    is GetCredentialProviderConfigurationException,
                    is NoCredentialException -> {
                        // Single-option fallback for older Android / OEM Play Services quirks
                        Log.w("Auth", "Primary GetSignInWithGoogle failed (${primaryError::class.simpleName}), trying GetGoogleIdOption fallback")
                        val fallbackOption = GetGoogleIdOption.Builder()
                            .setFilterByAuthorizedAccounts(false)
                            .setServerClientId(clientId)
                            .setAutoSelectEnabled(false)
                            .build()
                        val fallbackRequest = GetCredentialRequest.Builder()
                            .addCredentialOption(fallbackOption)
                            .build()
                        manager.getCredential(activity, fallbackRequest)
                    }
                    else -> throw primaryError
                }
            }

            val cred = result.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdCred = GoogleIdTokenCredential.createFrom(cred.data)
                val token = googleIdCred.idToken
                Firebase.auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(token, null)
                ).await()
                if (Firebase.auth.currentUser != null) {
                    onAuthSuccess()
                } else {
                    onAuthError("O Firebase não confirmou a sessão após o login Google. Tente novamente.")
                }
            } else {
                onAuthError("Tipo de credencial Google inesperado. Tente outra conta ou use o Modo Teste.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(mapAuthFailureMessage(e))
        }
    }
}

private fun mapAuthFailureMessage(error: Throwable): String {
    val messageChain = generateSequence(error) { it.cause }
        .mapNotNull { it.message }
        .joinToString(" | ")

    if (
        messageChain.contains("DEVELOPER_ERROR", ignoreCase = true) ||
        messageChain.contains("Caller not whitelisted", ignoreCase = true) ||
        messageChain.contains("10:", ignoreCase = true) ||
        messageChain.contains("reauth failed", ignoreCase = true) ||
        messageChain.contains("Cannot find a matching credential", ignoreCase = true) &&
        messageChain.contains("developer", ignoreCase = true)
    ) {
        return "Assinatura SHA-1 deste APK não corresponde à cadastrada no Firebase Console. Se usou uma KEYSTORE_BASE64 própria, adicione o SHA-1 dela no Firebase (ou recompile com o debug.keystore padrão)."
    }

    return when (error) {
        is NoCredentialException ->
            "Nenhuma conta Google encontrada neste aparelho. Adicione uma conta Google nas Configurações do Android ou Play Store e tente novamente."

        is GetCredentialProviderConfigurationException,
        is GetCredentialUnsupportedException ->
            "O Login Google (Google Play Services) não está disponível ou precisa ser atualizado neste aparelho. Você pode usar o Modo Teste normalmente."

        is GetCredentialInterruptedException ->
            "A janela de login foi interrompida. Toque em Entrar com o Google novamente."

        is GoogleIdTokenParsingException ->
            "Não foi possível validar os dados da conta Google selecionada. Tente novamente."

        is FirebaseNetworkException ->
            "Sem conexão estável com a internet. Verifique seu Wi-Fi ou 4G e tente novamente."

        is FirebaseAuthInvalidCredentialsException ->
            "As credenciais do Google expiraram ou não correspondem ao projeto Firebase. Verifique o google-services.json e tente novamente."

        is FirebaseAuthException -> when (error.errorCode) {
            "ERROR_USER_DISABLED" ->
                "Esta conta Google foi desativada para este aplicativo."

            "ERROR_OPERATION_NOT_ALLOWED" ->
                "O provedor de Login Google não está ativado no Firebase Authentication do projeto."

            "ERROR_NETWORK_REQUEST_FAILED" ->
                "Falha de rede ao conectar com o servidor de autenticação. Verifique sua internet."

            "ERROR_TOO_MANY_REQUESTS" ->
                "Muitas tentativas seguidas. Aguarde alguns instantes e tente novamente."

            "ERROR_INVALID_CREDENTIAL" ->
                "Credencial inválida ou assinatura SHA-1 não autorizada no Firebase Console."

            else ->
                "Falha no Firebase Auth (${error.errorCode}). Tente novamente ou entre no Modo Teste."
        }

        else ->
            error.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Não foi possível entrar com o Google agora. Tente novamente ou use o Modo Teste."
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

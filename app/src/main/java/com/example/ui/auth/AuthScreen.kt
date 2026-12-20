package com.example.ui.auth

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.checkPendingGoogleWebSignIn
import com.example.auth.createCredentialManagerOrNull
import com.example.auth.getAppSigningSha1
import com.example.auth.getFirebaseProjectId
import com.example.auth.isGoogleLoginConfigured
import com.example.auth.onGoogleSignInClicked
import com.example.auth.onGoogleWebSignInClicked
import com.example.ui.theme.LocalAtelierColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay

@Composable
fun AuthScreen(
    skipAutoSignIn: Boolean = false,
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    onAuthSuccess: () -> Unit,
    onEnterGuestMode: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { createCredentialManagerOrNull(context) }
    val googleConfigured = remember(context) { isGoogleLoginConfigured(context) }
    val appSha1 = remember(context) { getAppSigningSha1(context) }
    val firebaseProjectId = remember(context) { getFirebaseProjectId(context) }
    val extraColors = LocalAtelierColors.current
    val latestOnAuthSuccess by rememberUpdatedState(onAuthSuccess)

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isWarningNotice by remember { mutableStateOf(false) }
    var autoSignInJob by remember { mutableStateOf<Job?>(null) }

    // Recover any pending browser Google OAuth sign-in if Activity was recreated
    LaunchedEffect(googleConfigured) {
        if (googleConfigured) {
            checkPendingGoogleWebSignIn(
                context = context,
                onAuthSuccess = {
                    isLoading = false
                    latestOnAuthSuccess()
                },
                onAuthError = { msg ->
                    isLoading = false
                    isWarningNotice = false
                    errorMessage = msg
                },
                scope = scope
            )
        }
    }

    // Attempt silent authorized sign-in once on launch unless user explicitly signed out
    LaunchedEffect(skipAutoSignIn) {
        if (!skipAutoSignIn && googleConfigured) {
            autoSignInJob = attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { latestOnAuthSuccess() },
                onUnauthenticated = { /* Stay on welcome screen for interactive Google Sign-In */ },
                scope = scope
            )
        }
    }

    fun launchGoogleSignIn() {
        errorMessage = null
        isWarningNotice = false
        isLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                latestOnAuthSuccess()
            },
            onAuthError = { msg ->
                isLoading = false
                isWarningNotice = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = { diagnosticMsg ->
                isLoading = false
                if (!diagnosticMsg.isNullOrBlank()) {
                    isWarningNotice = true
                    errorMessage = diagnosticMsg
                }
            },
            autoSignInJob = autoSignInJob
        )
    }

    fun launchGoogleWebSignIn() {
        errorMessage = null
        isWarningNotice = false
        isLoading = true
        onGoogleWebSignInClicked(
            context = context,
            onAuthSuccess = {
                isLoading = false
                latestOnAuthSuccess()
            },
            onAuthError = { msg ->
                isLoading = false
                isWarningNotice = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = { diagnosticMsg ->
                isLoading = false
                if (!diagnosticMsg.isNullOrBlank()) {
                    isWarningNotice = true
                    errorMessage = diagnosticMsg
                }
            },
            autoSignInJob = autoSignInJob
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.surfaceContainer
                        )
                    )
                )
                .padding(innerPadding)
        ) {
            // Dedicated non-overlapping top header bar so the Day/Night pill never covers scrolled content
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Surface(
                    onClick = onToggleTheme,
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("auth_theme_toggle_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = null,
                            tint = if (isDarkTheme) extraColors.coinAccent else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isDarkTheme) "Modo Dia" else "Modo Noite",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val isWideTablet = maxWidth >= 780.dp

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = if (isWideTablet) 36.dp else 24.dp,
                            vertical = 12.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isWideTablet) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 980.dp),
                            horizontalArrangement = Arrangement.spacedBy(32.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                HeroAtelierCard()
                                FeatureHighlightRow()
                            }

                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                tonalElevation = 2.dp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    AuthFormContent(
                                        googleConfigured = googleConfigured,
                                        isLoading = isLoading,
                                        errorMessage = errorMessage,
                                        isWarningNotice = isWarningNotice,
                                        appSha1 = appSha1,
                                        firebaseProjectId = firebaseProjectId,
                                        onGoogleClick = ::launchGoogleSignIn,
                                        onGoogleWebClick = ::launchGoogleWebSignIn,
                                        onEnterGuestMode = onEnterGuestMode
                                    )
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 520.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            HeroAtelierCard()
                            Spacer(Modifier.height(20.dp))
                            AuthFormContent(
                                googleConfigured = googleConfigured,
                                isLoading = isLoading,
                                errorMessage = errorMessage,
                                isWarningNotice = isWarningNotice,
                                appSha1 = appSha1,
                                firebaseProjectId = firebaseProjectId,
                                showHighlightsInside = true,
                                onGoogleClick = ::launchGoogleSignIn,
                                onGoogleWebClick = ::launchGoogleWebSignIn,
                                onEnterGuestMode = onEnterGuestMode
                            )
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroAtelierCard() {
    Surface(
        shape = RoundedCornerShape(28.dp),
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box {
            Image(
                painter = painterResource(id = R.drawable.img_hero_atelier_1797501692968),
                contentDescription = "Ilustração do ateliê de pintura Color by Number",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Color by Number",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureHighlightRow() {
    val extraColors = LocalAtelierColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HighlightPill(
            icon = Icons.Rounded.Palette,
            tint = MaterialTheme.colorScheme.primary,
            label = "5 Categorias",
            modifier = Modifier.weight(1f)
        )
        HighlightPill(
            icon = Icons.Rounded.AutoAwesome,
            tint = extraColors.coinAccent,
            label = "Recompensas",
            modifier = Modifier.weight(1f)
        )
        HighlightPill(
            icon = Icons.Rounded.CloudDone,
            tint = MaterialTheme.colorScheme.secondary,
            label = "Salvo na Nuvem",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun AuthFormContent(
    googleConfigured: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    isWarningNotice: Boolean,
    appSha1: String?,
    firebaseProjectId: String?,
    showHighlightsInside: Boolean = false,
    onGoogleClick: () -> Unit,
    onGoogleWebClick: () -> Unit,
    onEnterGuestMode: () -> Unit
) {
    val context = LocalContext.current
    val extraColors = LocalAtelierColors.current
    val clipboard = LocalClipboardManager.current
    var sha1Copied by remember(errorMessage) { mutableStateOf(false) }

    LaunchedEffect(sha1Copied) {
        if (sha1Copied) {
            delay(2000L)
            sha1Copied = false
        }
    }

    Text(
        text = stringResource(R.string.auth_title),
        style = MaterialTheme.typography.headlineMedium,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onBackground
    )

    Spacer(Modifier.height(10.dp))

    Text(
        text = stringResource(R.string.auth_subtitle),
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    if (showHighlightsInside) {
        Spacer(Modifier.height(20.dp))
        FeatureHighlightRow()
    }

    if (!googleConfigured && errorMessage == null) {
        Spacer(Modifier.height(16.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = extraColors.warningContainer,
            border = BorderStroke(1.dp, extraColors.warningAccent.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = extraColors.warningAccent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "APK sem google-services.json: para ativar o Login Google nos builds do GitHub, adicione o secret GOOGLE_SERVICES_JSON no repositório — ou entre direto no Modo Teste abaixo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extraColors.onWarningContainer
                )
            }
        }
    }

    Spacer(Modifier.height(22.dp))

    Button(
        onClick = onGoogleClick,
        enabled = !isLoading,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("google_sign_in_button")
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.5.dp
            )
        } else {
            Text(
                text = stringResource(R.string.auth_sign_in_google),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }

    if (googleConfigured) {
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onGoogleWebClick,
            enabled = !isLoading,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("google_web_sign_in_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.auth_sign_in_google_browser),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
        }
    }

    Spacer(Modifier.height(10.dp))

    OutlinedButton(
        onClick = onEnterGuestMode,
        enabled = !isLoading,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag("guest_test_mode_button")
    ) {
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.auth_guest_test_mode),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }

    Spacer(Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.auth_guest_test_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )

    if (errorMessage != null) {
        Spacer(Modifier.height(14.dp))
        val bannerBg = if (isWarningNotice) {
            extraColors.warningContainer
        } else {
            MaterialTheme.colorScheme.errorContainer
        }
        val bannerFg = if (isWarningNotice) {
            extraColors.onWarningContainer
        } else {
            MaterialTheme.colorScheme.onErrorContainer
        }
        val isCertHashBlocked = errorMessage.contains("assinatura SHA-1 deste APK", ignoreCase = true) ||
            errorMessage.contains("ERROR_INVALID_CERT_HASH", ignoreCase = true)
        val showCopySha1 = !appSha1.isNullOrBlank() &&
            (errorMessage.contains("SHA-1", ignoreCase = true) || isCertHashBlocked)

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = bannerBg,
            border = if (isWarningNotice) {
                BorderStroke(1.dp, extraColors.warningAccent.copy(alpha = 0.45f))
            } else {
                null
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_error_banner")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = bannerFg,
                    textAlign = TextAlign.Center
                )

                if (googleConfigured && !isCertHashBlocked) {
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onGoogleWebClick,
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("auth_error_web_cta")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Entrar com Google pelo navegador",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (showCopySha1 && appSha1 != null) {
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            clipboard.setText(AnnotatedString(appSha1))
                            sha1Copied = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("copy_sha1_button")
                    ) {
                        Icon(
                            imageVector = if (sha1Copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (sha1Copied) "SHA-1 copiado!" else "Copiar SHA-1 deste APK",
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (!firebaseProjectId.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                val url = "https://console.firebase.google.com/project/$firebaseProjectId/settings/general"
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, bannerFg.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("open_firebase_console_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = bannerFg,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Abrir Firebase Console",
                                fontWeight = FontWeight.SemiBold,
                                color = bannerFg
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = onEnterGuestMode,
                    modifier = Modifier.testTag("auth_error_guest_cta")
                ) {
                    Text(
                        text = "Continuar no Modo Teste agora",
                        fontWeight = FontWeight.SemiBold,
                        color = bannerFg
                    )
                }
            }
        }
    }
}

@Composable
private fun HighlightPill(
    icon: ImageVector,
    tint: Color,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

package com.example.ui.update

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CoralRose
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.RoyalAmethyst
import com.example.update.AppReleaseInfo
import com.example.update.UpdateUiState
import java.util.Locale

/**
 * Slim, unobtrusive top bar shown during background APK download or once ready to install.
 * Leaves the entire app below 100% interactive while downloading!
 */
@Composable
fun UpdateTopBanner(
    state: UpdateUiState,
    onCancelDownload: () -> Unit,
    onInstallNow: () -> Unit,
    onRetryDownload: (AppReleaseInfo) -> Unit,
    onDismissMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = state is UpdateUiState.Downloading ||
        state is UpdateUiState.ReadyToInstall ||
        state is UpdateUiState.Error ||
        state is UpdateUiState.UpToDate

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(),
        exit = shrinkVertically(),
        modifier = modifier
    ) {
        when (state) {
            is UpdateUiState.Downloading -> {
                val pctText = if (state.progress >= 0f) {
                    "${(state.progress * 100).toInt()}%"
                } else {
                    "..."
                }
                val sizeDetail = if (state.totalBytes > 0L) {
                    " (${formatMb(state.downloadedBytes)} / ${formatMb(state.totalBytes)})"
                } else {
                    ""
                }
                Surface(
                    color = Color(0xFF251D2C),
                    contentColor = Color.White,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("update_downloading_banner")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = CoralRose,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Baixando v${state.release.versionName} • $pctText$sizeDetail",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onCancelDownload,
                                modifier = Modifier.testTag("update_cancel_download_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Cancelar download",
                                    tint = Color.White.copy(alpha = 0.8f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (state.progress >= 0f) {
                            LinearProgressIndicator(
                                progress = { state.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.5.dp),
                                color = CoralRose,
                                trackColor = Color.White.copy(alpha = 0.18f)
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.5.dp),
                                color = CoralRose,
                                trackColor = Color.White.copy(alpha = 0.18f)
                            )
                        }
                    }
                }
            }

            is UpdateUiState.ReadyToInstall -> {
                Surface(
                    color = EmeraldMint,
                    contentColor = Color.White,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("update_ready_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Versão v${state.release.versionName} pronta!",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (state.needsUnknownSourcesPermission) {
                                    "Permita instalar atualizações e toque para atualizar"
                                } else {
                                    "Atualiza mantendo seu login e progresso salvos"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.92f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = onInstallNow,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF135C46)
                            ),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.testTag("update_install_now_button")
                        ) {
                            Text(
                                text = "Atualizar",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            is UpdateUiState.Error -> {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (state.retryRelease != null) {
                            TextButton(onClick = { onRetryDownload(state.retryRelease) }) {
                                Text("Tentar")
                            }
                        }
                        IconButton(onClick = onDismissMessage) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Fechar aviso",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            is UpdateUiState.UpToDate -> {
                Surface(
                    color = RoyalAmethyst,
                    contentColor = Color.White,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "PintaNum já está atualizado (v${state.currentVersionName})",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissMessage) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Fechar aviso",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            else -> Unit
        }
    }
}

@Composable
fun UpdateAvailableDialog(
    release: AppReleaseInfo,
    onAcceptDownload: () -> Unit,
    onDecline: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDecline,
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = CoralRose,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = "Nova versão disponível!",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = RoyalAmethyst.copy(alpha = 0.12f)
                ) {
                    val sizeText = if (release.apkSizeBytes > 0L) {
                        " • ${formatMb(release.apkSizeBytes)}"
                    } else {
                        ""
                    }
                    Text(
                        text = "PintaNum v${release.versionName}$sizeText",
                        style = MaterialTheme.typography.labelLarge,
                        color = RoyalAmethyst,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Text(
                    text = release.releaseNotes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "O download acontece em segundo plano sem travar sua pintura, e a atualização mantém seu login e progresso salvos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onAcceptDownload,
                colors = ButtonDefaults.buttonColors(containerColor = CoralRose),
                modifier = Modifier.testTag("update_accept_download_button")
            ) {
                Text("Baixar agora")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDecline,
                modifier = Modifier.testTag("update_decline_button")
            ) {
                Text("Agora não")
            }
        }
    )
}

@Composable
fun UpdateSettingsDialog(
    currentVersionLabel: String,
    configuredRepo: String,
    isChecking: Boolean,
    onSaveAndCheck: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var repoInput by remember(configuredRepo) { mutableStateOf(configuredRepo) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = RoyalAmethyst
            )
        },
        title = { Text("Atualizações do PintaNum") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Versão instalada: $currentVersionLabel",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "O app verifica novas versões publicadas nas Releases do seu repositório GitHub.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = repoInput,
                    onValueChange = { repoInput = it },
                    label = { Text("Repositório GitHub") },
                    placeholder = { Text("usuario/PintaNum") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("update_repo_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveAndCheck(repoInput) },
                enabled = !isChecking,
                colors = ButtonDefaults.buttonColors(containerColor = CoralRose),
                modifier = Modifier.testTag("update_check_now_button")
            ) {
                Text(if (isChecking) "Verificando..." else "Verificar agora")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Fechar")
            }
        }
    )
}

private fun formatMb(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}

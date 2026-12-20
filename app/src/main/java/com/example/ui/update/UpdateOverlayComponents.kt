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
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.ui.theme.LocalAtelierColors
import com.example.ui.theme.RoyalAmethyst
import com.example.update.AppReleaseInfo
import com.example.update.UpdateUiState
import java.util.Locale

private val ConflictAmber = Color(0xFF9A5B13)

/**
 * Slim, unobtrusive top bar shown during background APK download or once ready to install.
 * Leaves the entire app below 100% interactive while downloading!
 */
@Composable
fun UpdateTopBanner(
    state: UpdateUiState,
    onCancelDownload: () -> Unit,
    onInstallNow: () -> Unit,
    onResolveSigningConflict: () -> Unit,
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
                val isConflict = state.hasSigningConflict
                Surface(
                    color = if (isConflict) ConflictAmber else EmeraldMint,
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
                            .padding(start = 14.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isConflict) Icons.Rounded.WarningAmber else Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isConflict) {
                                    "Conflito de pacote em v${state.release.versionName}"
                                } else {
                                    "Versão v${state.release.versionName} pronta!"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    isConflict -> "Assinatura diferente da instalada. Toque para resolver"
                                    state.needsUnknownSourcesPermission -> "Permita instalar atualizações e toque para atualizar"
                                    else -> "Atualiza mantendo seu login e progresso salvos"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.92f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = if (isConflict) onResolveSigningConflict else onInstallNow,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = if (isConflict) ConflictAmber else Color(0xFF135C46)
                            ),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.testTag("update_install_now_button")
                        ) {
                            Text(
                                text = if (isConflict) "Resolver" else "Atualizar",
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
                                Text(
                                    text = "Tentar",
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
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
                            text = "Color by Number já está atualizado (v${state.currentVersionName})",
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
    hasSigningConflict: Boolean = false,
    onAcceptDownload: () -> Unit,
    onDecline: () -> Unit
) {
    val extraColors = LocalAtelierColors.current
    AlertDialog(
        onDismissRequest = onDecline,
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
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
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    val sizeText = if (release.apkSizeBytes > 0L) {
                        " • ${formatMb(release.apkSizeBytes)}"
                    } else {
                        ""
                    }
                    Text(
                        text = "Color by Number v${release.versionName}$sizeText",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Text(
                    text = release.releaseNotes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (hasSigningConflict) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = extraColors.warningContainer
                    ) {
                        Text(
                            text = "Aviso: a versão instalada no aparelho usa outra chave de assinatura. Ao concluir o download, vamos guiar a reinstalação única para evitar conflito.",
                            style = MaterialTheme.typography.bodySmall,
                            color = extraColors.onWarningContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                } else {
                    Text(
                        text = "O download acontece em segundo plano sem travar sua pintura, e a atualização mantém seu login e progresso salvos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onAcceptDownload,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("update_accept_download_button")
            ) {
                Text("Atualizar")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDecline,
                modifier = Modifier.testTag("update_decline_button")
            ) {
                Text("Dispensar")
            }
        }
    )
}

@Composable
fun SigningConflictDialog(
    state: UpdateUiState.ReadyToInstall,
    onOpenInBrowser: () -> Unit,
    onUninstallOldApp: () -> Unit,
    onTryInstallAnyway: () -> Unit,
    onDismiss: () -> Unit
) {
    val extraColors = LocalAtelierColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = extraColors.warningAccent,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = "Conflito com pacote instalado",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "O Android bloqueia sobrescrever o app porque a versão instalada agora usa uma assinatura digital diferente desta atualização v${state.release.versionName}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (state.installedCertShort.isNotBlank() && state.updateCertShort.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "Instalado: ${state.installedCertShort}\nAtualização: ${state.updateCertShort}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                Text(
                    text = "Para resolver de vez (apenas nesta troca): baixe o APK pelo navegador (para não perder o arquivo ao desinstalar), confirme seu login Google na nuvem, desinstale esta versão antiga e instale o novo APK. Todas as próximas atualizações vão sobrescrever normalmente.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onOpenInBrowser,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("conflict_open_browser_button")
                ) {
                    Text("1. Baixar APK no navegador")
                }
                OutlinedButton(
                    onClick = onUninstallOldApp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("conflict_uninstall_button")
                ) {
                    Text("2. Desinstalar versão antiga")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onTryInstallAnyway,
                modifier = Modifier.testTag("conflict_try_install_button")
            ) {
                Text("Tentar instalar")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("conflict_dismiss_button")
            ) {
                Text("Fechar")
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
                tint = MaterialTheme.colorScheme.secondary
            )
        },
        title = { Text("Atualizações do Color by Number") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Versão instalada: $currentVersionLabel",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "O sensor silencioso verifica a cada 5 segundos se há uma nova atualização disponível no repositório GitHub (sempre puxando a mais recente).",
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
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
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

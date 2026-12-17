package com.example.ui.rewards

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.artworks.ArtworkCatalog
import com.example.data.firebase.UserProfileDoc
import com.example.model.Artwork
import com.example.ui.components.ArtworkPreviewCanvas
import com.example.ui.components.PreviewRenderMode
import com.example.ui.theme.CoralRose
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.RoyalAmethyst
import com.example.viewmodel.AtelierViewModel

@Composable
fun RewardsScreen(
    profile: UserProfileDoc,
    canClaimDaily: Boolean,
    onClaimDailyReward: () -> Unit,
    onBuyHintPack: () -> Unit,
    onUnlockArtwork: (Artwork) -> Unit,
    onOpenArtwork: (Artwork) -> Unit,
    modifier: Modifier = Modifier
) {
    val lockedArtworks = ArtworkCatalog.allArtworks
        .filter { it.unlockCost > 0 && it.id !in profile.unlockedArtworkIds }
        .sortedBy { it.unlockCost }

    val nextDailyBonus = 50 + (profile.streakDays.toInt().coerceIn(0, 6) * 10)

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Daily Treasure Chest Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFFE85672), Color(0xFF7B4FE2))
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CardGiftcard,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Baú Diário do Ateliê",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Volte todos os dias para aumentar o bônus",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatPillOnGradient(
                                icon = Icons.Rounded.LocalFireDepartment,
                                label = "${profile.streakDays} dias seguidos",
                                modifier = Modifier.weight(1f)
                            )
                            StatPillOnGradient(
                                icon = Icons.Rounded.MonetizationOn,
                                label = "+$nextDailyBonus moedas",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        Button(
                            onClick = onClaimDailyReward,
                            enabled = canClaimDaily,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MarigoldGold,
                                contentColor = Color(0xFF251D2C),
                                disabledContainerColor = Color.White.copy(alpha = 0.25f),
                                disabledContentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("claim_daily_reward_button")
                        ) {
                            Icon(
                                imageVector = if (canClaimDaily) Icons.Rounded.AutoAwesome else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (canClaimDaily) {
                                    "Resgatar Baú (+$nextDailyBonus moedas e +2 dicas)"
                                } else {
                                    "Baú de hoje já resgatado!"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // Hint Refill Shop Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MarigoldGold.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TipsAndUpdates,
                            contentDescription = null,
                            tint = MarigoldGold,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pacote de 3 Dicas",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Você tem ${profile.hints} dicas para localizar áreas pequenas",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = onBuyHintPack,
                        enabled = profile.coins >= AtelierViewModel.HINT_PACK_COST,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("buy_hints_button")
                    ) {
                        Text("${AtelierViewModel.HINT_PACK_COST} moedas")
                    }
                }
            }
        }

        // Progress Milestones Card
        item {
            val totalArtworks = ArtworkCatalog.allArtworks.size
            val unlockedTotal = ArtworkCatalog.allArtworks.count {
                it.unlockCost <= 0 || it.id in profile.unlockedArtworkIds
            }
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Progresso do Ateliê",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(12.dp))
                    MilestoneRow(
                        label = "Obras concluídas",
                        current = profile.completedCount.toInt(),
                        target = totalArtworks,
                        accent = EmeraldMint
                    )
                    Spacer(Modifier.height(10.dp))
                    MilestoneRow(
                        label = "Coleção desbloqueada",
                        current = unlockedTotal,
                        target = totalArtworks,
                        accent = RoyalAmethyst
                    )
                }
            }
        }

        // Unlockable Artworks Section
        item {
            Text(
                text = if (lockedArtworks.isEmpty()) {
                    "Todas as coleções desbloqueadas!"
                } else {
                    "Desbloquear novas obras (${lockedArtworks.size})"
                },
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (lockedArtworks.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, EmeraldMint.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldMint,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Parabéns! Você desbloqueou todas as telas especiais do PintaNum!",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        } else {
            items(lockedArtworks, key = { it.id }) { artwork ->
                val canAfford = profile.coins >= artwork.unlockCost
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.size(72.dp)
                        ) {
                            ArtworkPreviewCanvas(
                                artwork = artwork,
                                filledRegions = emptySet(),
                                mode = PreviewRenderMode.PROGRESS_TINTED
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = artwork.title,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${artwork.category.displayName} • ${artwork.difficulty.displayName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Recompensa ao pintar: +${artwork.rewardCoins} moedas",
                                style = MaterialTheme.typography.labelSmall,
                                color = MarigoldGold
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (canAfford) {
                                    onUnlockArtwork(artwork)
                                } else {
                                    onOpenArtwork(artwork)
                                }
                            },
                            enabled = canAfford,
                            colors = ButtonDefaults.buttonColors(containerColor = CoralRose),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("rewards_unlock_${artwork.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text("${artwork.unlockCost}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPillOnGradient(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.18f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White
            )
        }
    }
}

@Composable
private fun MilestoneRow(
    label: String,
    current: Int,
    target: Int,
    accent: Color
) {
    val progress = (current.toFloat() / target.coerceAtLeast(1)).coerceIn(0f, 1f)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "$current/$target",
                style = MaterialTheme.typography.labelLarge,
                color = accent
            )
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = accent,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

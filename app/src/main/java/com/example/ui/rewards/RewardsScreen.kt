package com.example.ui.rewards

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.artworks.ArtworkCatalog
import com.example.data.firebase.UserProfileDoc
import com.example.model.Artwork
import com.example.ui.components.ArtworkPreviewCanvas
import com.example.ui.components.PreviewRenderMode
import com.example.ui.theme.LocalAtelierColors
import com.example.ui.theme.MarigoldGold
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
    val totalArtworks = ArtworkCatalog.allArtworks.size
    val unlockedTotal = ArtworkCatalog.allArtworks.count {
        it.unlockCost <= 0 || it.id in profile.unlockedArtworkIds
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isMediumTablet = maxWidth >= 600.dp && maxWidth < 840.dp
        val isExpandedTablet = maxWidth >= 840.dp

        when {
            isExpandedTablet -> {
                Row(
                    modifier = Modifier
                        .widthIn(max = 1240.dp)
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight()
                    ) {
                        item {
                            DailyChestHeroCard(
                                streakDays = profile.streakDays,
                                nextDailyBonus = nextDailyBonus,
                                canClaimDaily = canClaimDaily,
                                onClaimDailyReward = onClaimDailyReward
                            )
                        }
                        item {
                            HintRefillCard(
                                profile = profile,
                                onBuyHintPack = onBuyHintPack
                            )
                        }
                        item {
                            ProgressMilestonesCard(
                                completedCount = profile.completedCount.toInt(),
                                unlockedTotal = unlockedTotal,
                                totalArtworks = totalArtworks
                            )
                        }
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight()
                    ) {
                        item {
                            UnlockSectionHeader(lockedCount = lockedArtworks.size)
                        }
                        if (lockedArtworks.isEmpty()) {
                            item { AllUnlockedCard() }
                        } else {
                            items(lockedArtworks, key = { it.id }) { artwork ->
                                UnlockableArtworkRowCard(
                                    artwork = artwork,
                                    userCoins = profile.coins,
                                    onUnlockArtwork = onUnlockArtwork,
                                    onOpenArtwork = onOpenArtwork
                                )
                            }
                        }
                    }
                }
            }

            isMediumTablet -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 270.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .widthIn(max = 900.dp)
                        .fillMaxSize()
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        DailyChestHeroCard(
                            streakDays = profile.streakDays,
                            nextDailyBonus = nextDailyBonus,
                            canClaimDaily = canClaimDaily,
                            onClaimDailyReward = onClaimDailyReward
                        )
                    }
                    item {
                        HintRefillCard(
                            profile = profile,
                            onBuyHintPack = onBuyHintPack
                        )
                    }
                    item {
                        ProgressMilestonesCard(
                            completedCount = profile.completedCount.toInt(),
                            unlockedTotal = unlockedTotal,
                            totalArtworks = totalArtworks
                        )
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        UnlockSectionHeader(lockedCount = lockedArtworks.size)
                    }
                    if (lockedArtworks.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            AllUnlockedCard()
                        }
                    } else {
                        items(lockedArtworks, key = { it.id }) { artwork ->
                            UnlockableArtworkRowCard(
                                artwork = artwork,
                                userCoins = profile.coins,
                                onUnlockArtwork = onUnlockArtwork,
                                onOpenArtwork = onOpenArtwork
                            )
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        DailyChestHeroCard(
                            streakDays = profile.streakDays,
                            nextDailyBonus = nextDailyBonus,
                            canClaimDaily = canClaimDaily,
                            onClaimDailyReward = onClaimDailyReward
                        )
                    }
                    item {
                        HintRefillCard(
                            profile = profile,
                            onBuyHintPack = onBuyHintPack
                        )
                    }
                    item {
                        ProgressMilestonesCard(
                            completedCount = profile.completedCount.toInt(),
                            unlockedTotal = unlockedTotal,
                            totalArtworks = totalArtworks
                        )
                    }
                    item {
                        UnlockSectionHeader(lockedCount = lockedArtworks.size)
                    }
                    if (lockedArtworks.isEmpty()) {
                        item { AllUnlockedCard() }
                    } else {
                        items(lockedArtworks, key = { it.id }) { artwork ->
                            UnlockableArtworkRowCard(
                                artwork = artwork,
                                userCoins = profile.coins,
                                onUnlockArtwork = onUnlockArtwork,
                                onOpenArtwork = onOpenArtwork
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyChestHeroCard(
    streakDays: Long,
    nextDailyBonus: Int,
    canClaimDaily: Boolean,
    onClaimDailyReward: () -> Unit
) {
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
                        colors = listOf(Color(0xFFD83E62), Color(0xFF5D34BD))
                    )
                )
                .padding(20.dp)
        ) {
            Column {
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
                            color = Color.White.copy(alpha = 0.90f)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatPillOnGradient(
                        icon = Icons.Rounded.LocalFireDepartment,
                        label = "$streakDays dias seguidos",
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

@Composable
private fun HintRefillCard(
    profile: UserProfileDoc,
    onBuyHintPack: () -> Unit
) {
    val extraColors = LocalAtelierColors.current
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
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
                    .background(extraColors.coinChipBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.TipsAndUpdates,
                    contentDescription = null,
                    tint = extraColors.coinAccent,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Pacote de 3 Dicas",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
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

@Composable
private fun ProgressMilestonesCard(
    completedCount: Int,
    unlockedTotal: Int,
    totalArtworks: Int
) {
    val extraColors = LocalAtelierColors.current
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Progresso do Ateliê",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(12.dp))
            MilestoneRow(
                label = "Obras concluídas",
                current = completedCount,
                target = totalArtworks,
                accent = extraColors.successAccent
            )
            Spacer(Modifier.height(10.dp))
            MilestoneRow(
                label = "Coleção desbloqueada",
                current = unlockedTotal,
                target = totalArtworks,
                accent = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun UnlockSectionHeader(lockedCount: Int) {
    Text(
        text = if (lockedCount == 0) {
            "Todas as coleções desbloqueadas!"
        } else {
            "Desbloquear novas obras ($lockedCount)"
        },
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun AllUnlockedCard() {
    val extraColors = LocalAtelierColors.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extraColors.successAccent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = extraColors.successAccent,
                modifier = Modifier.size(32.dp)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = "Parabéns! Você desbloqueou todas as telas especiais do Color by Number!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun UnlockableArtworkRowCard(
    artwork: Artwork,
    userCoins: Long,
    onUnlockArtwork: (Artwork) -> Unit,
    onOpenArtwork: (Artwork) -> Unit
) {
    val extraColors = LocalAtelierColors.current
    val canAfford = userCoins >= artwork.unlockCost

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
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
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
                    color = extraColors.coinAccent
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
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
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

@Composable
private fun StatPillOnGradient(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.20f),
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
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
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

package com.example.ui.gallery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.artworks.ArtworkCatalog
import com.example.data.artworks.PbnAssetLoader
import com.example.data.firebase.ArtworkProgressDoc
import com.example.data.firebase.UserProfileDoc
import com.example.model.Artwork
import com.example.model.ArtworkCategory
import com.example.model.Difficulty
import com.example.ui.components.ArtworkPreviewCanvas
import com.example.ui.components.PreviewRenderMode
import com.example.ui.theme.CoralRose
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.RoyalAmethyst
import com.example.ui.theme.SkyCerulean
import com.example.viewmodel.FilterState

@Composable
fun ExploreScreen(
    profile: UserProfileDoc,
    artworks: List<Artwork>,
    filterState: FilterState,
    progressMap: Map<String, ArtworkProgressDoc>,
    optimisticFills: Map<String, Set<Int>>,
    canClaimDaily: Boolean,
    onSelectCategory: (ArtworkCategory?) -> Unit,
    onSelectDifficulty: (Difficulty?) -> Unit,
    onSelectSubTheme: (String?) -> Unit,
    onOpenArtwork: (Artwork) -> Unit,
    onUnlockArtwork: (Artwork) -> Unit,
    onOpenRewards: () -> Unit,
    modifier: Modifier = Modifier,
    gridState: LazyGridState = rememberLazyGridState()
) {
    val context = LocalContext.current
    var pendingUnlockArtwork by remember { mutableStateOf<Artwork?>(null) }
    val unlockedSet = remember(profile.unlockedArtworkIds) {
        profile.unlockedArtworkIds.toHashSet()
    }

    // Warm up the first visible batch of thumbnails in background so scrolling feels immediate
    LaunchedEffect(artworks) {
        val batch = artworks.take(8)
        for (art in batch) {
            if (PbnAssetLoader.getCachedThumbnail(art.drawableResId) == null) {
                runCatching { PbnAssetLoader.loadThumbnailBitmap(context, art.drawableResId) }
            }
        }
    }

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(minSize = 162.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Featured Cinema & Fairytale Collection Banner
        item(span = { GridItemSpan(maxLineSpan) }, contentType = { "featured_banner" }) {
            FeaturedCinemaBanner(
                onExploreCinema = { onSelectCategory(ArtworkCategory.CINEMA) }
            )
        }

        // Daily Chest Prompt Pill (shown prominently when available!)
        if (canClaimDaily) {
            item(span = { GridItemSpan(maxLineSpan) }, contentType = { "daily_callout" }) {
                DailyBonusCallout(onClick = onOpenRewards)
            }
        }

        // Category Filter Row (Animais, Mandalas, Paisagens, Cinema & Séries)
        item(span = { GridItemSpan(maxLineSpan) }, contentType = { "category_strip" }) {
            CategoryFilterStrip(
                selectedCategory = filterState.selectedCategory,
                onSelectCategory = onSelectCategory
            )
        }

        // Sub-themes for Cinema & Séries (Mundo Bruxo, Lobo & Mistério, Contos Clássicos, Animações)
        if (filterState.selectedCategory == ArtworkCategory.CINEMA) {
            item(span = { GridItemSpan(maxLineSpan) }, contentType = { "subtheme_strip" }) {
                CinemaSubThemeStrip(
                    selectedSubTheme = filterState.selectedSubTheme,
                    onSelectSubTheme = onSelectSubTheme
                )
            }
        }

        // Difficulty Filter Row (Todas, Fácil, Médio, Difícil)
        item(span = { GridItemSpan(maxLineSpan) }, contentType = { "difficulty_strip" }) {
            DifficultyFilterRow(
                selectedDifficulty = filterState.selectedDifficulty,
                onSelectDifficulty = onSelectDifficulty
            )
        }

        if (artworks.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }, contentType = { "empty_state" }) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = CoralRose,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Nenhuma tela com este filtro",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(6.dp))
                        TextButton(
                            onClick = {
                                onSelectCategory(null)
                                onSelectDifficulty(null)
                            }
                        ) {
                            Text("Ver todas as pinturas")
                        }
                    }
                }
            }
        } else {
            items(
                items = artworks,
                key = { it.id },
                contentType = { "artwork_card" }
            ) { artwork ->
                val isUnlocked = artwork.unlockCost <= 0 || artwork.id in unlockedSet
                val filled = optimisticFills[artwork.id] ?: progressMap[artwork.id]?.filledSet ?: emptySet()
                val isCompleted = progressMap[artwork.id]?.completed == true || filled.size >= artwork.totalRegions

                ArtworkGalleryCard(
                    artwork = artwork,
                    filledRegions = filled,
                    isUnlocked = isUnlocked,
                    isCompleted = isCompleted,
                    onClick = {
                        if (isUnlocked) {
                            onOpenArtwork(artwork)
                        } else {
                            pendingUnlockArtwork = artwork
                        }
                    }
                )
            }
        }
    }

    pendingUnlockArtwork?.let { lockedArt ->
        UnlockArtworkDialog(
            artwork = lockedArt,
            userCoins = profile.coins.toInt(),
            onConfirmUnlock = {
                onUnlockArtwork(lockedArt)
                pendingUnlockArtwork = null
            },
            onDismiss = { pendingUnlockArtwork = null }
        )
    }
}

@Composable
private fun FeaturedCinemaBanner(onExploreCinema: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onExploreCinema)
            .testTag("featured_cinema_banner")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_banner_cinema_1797501690989),
                contentDescription = "Coleção especial Cinema e Contos de Fadas",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xCC1E1636),
                                Color(0x882E1E4A),
                                Color(0x22000000)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(18.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MarigoldGold
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFF251D2C),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "COLEÇÃO ESPECIAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF251D2C)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Cinema, Heróis & Magia",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Super-Heróis, Mundo Bruxo, Lobos, Contos Clássicos e Pixar",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }
        }
    }
}

@Composable
private fun DailyBonusCallout(onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        border = BorderStroke(1.dp, MarigoldGold.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("daily_bonus_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MarigoldGold),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Baú Diário disponível!",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Text(
                    text = "Toque para resgatar +50 moedas e +2 dicas grátis",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun CategoryFilterStrip(
    selectedCategory: ArtworkCategory?,
    onSelectCategory: (ArtworkCategory?) -> Unit
) {
    val entries: List<Pair<ArtworkCategory?, Pair<String, ImageVector>>> = listOf(
        null to ("Todos" to Icons.Rounded.Palette),
        ArtworkCategory.ANIMALS to ("Animais" to Icons.Rounded.Pets),
        ArtworkCategory.MANDALAS to ("Mandalas" to Icons.Rounded.FilterVintage),
        ArtworkCategory.LANDSCAPES to ("Paisagens" to Icons.Rounded.Landscape),
        ArtworkCategory.CINEMA to ("Cinema & Séries" to Icons.Rounded.Movie)
    )

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(entries) { (cat, info) ->
            val selected = selectedCategory == cat
            FilterChip(
                selected = selected,
                onClick = { onSelectCategory(cat) },
                label = { Text(info.first) },
                leadingIcon = {
                    Icon(
                        imageVector = info.second,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = CoralRose,
                    selectedLabelColor = Color.White,
                    selectedLeadingIconColor = Color.White
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("category_chip_${cat?.name ?: "ALL"}")
            )
        }
    }
}

@Composable
private fun CinemaSubThemeStrip(
    selectedSubTheme: String?,
    onSelectSubTheme: (String?) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(ArtworkCatalog.cinemaSubThemes) { subTheme ->
            val selected = selectedSubTheme == subTheme
            FilterChip(
                selected = selected,
                onClick = { onSelectSubTheme(subTheme) },
                label = { Text(subTheme) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = RoyalAmethyst,
                    selectedLabelColor = Color.White
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("subtheme_chip_$subTheme")
            )
        }
    }
}

@Composable
private fun DifficultyFilterRow(
    selectedDifficulty: Difficulty?,
    onSelectDifficulty: (Difficulty?) -> Unit
) {
    val options: List<Pair<Difficulty?, String>> = listOf(
        null to "Todas",
        Difficulty.EASY to "Fácil",
        Difficulty.MEDIUM to "Médio",
        Difficulty.HARD to "Difícil"
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { (diff, label) ->
            val selected = selectedDifficulty == diff
            val accent = when (diff) {
                Difficulty.EASY -> EmeraldMint
                Difficulty.MEDIUM -> SkyCerulean
                Difficulty.HARD -> RoyalAmethyst
                null -> MaterialTheme.colorScheme.secondary
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) accent else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (selected) accent else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectDifficulty(diff) }
                    .testTag("difficulty_chip_${diff?.name ?: "ALL"}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun ArtworkGalleryCard(
    artwork: Artwork,
    filledRegions: Set<Int>,
    isUnlocked: Boolean,
    isCompleted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = (filledRegions.size.toFloat() / artwork.totalRegions.coerceAtLeast(1)).coerceIn(0f, 1f)
    val diffColor = when (artwork.difficulty) {
        Difficulty.EASY -> EmeraldMint
        Difficulty.MEDIUM -> SkyCerulean
        Difficulty.HARD -> RoyalAmethyst
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("artwork_card_${artwork.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                ArtworkPreviewCanvas(
                    artwork = artwork,
                    filledRegions = filledRegions,
                    mode = if (isCompleted) PreviewRenderMode.FULL_COLOR else PreviewRenderMode.PROGRESS_TINTED,
                    modifier = Modifier.fillMaxSize()
                )

                // Difficulty Pill (Top Left)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = diffColor.copy(alpha = 0.94f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = artwork.difficulty.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }

                // Completed Badge (Top Right)
                if (isCompleted) {
                    Surface(
                        shape = CircleShape,
                        color = EmeraldMint,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Obra concluída",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                } else if (!isUnlocked) {
                    // Locked Overlay
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x551F162E)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Bloqueada",
                                    tint = MarigoldGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "${artwork.unlockCost} moedas",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Inspiration tag for Cinema & Séries
                if (artwork.inspirationTag != null && isUnlocked && !isCompleted) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xCC251D2C),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = artwork.inspirationTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = artwork.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${artwork.colorCount} cores • ${artwork.totalRegions} áreas",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (progress > 0f && !isCompleted) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = CoralRose,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoralRose
                        )
                    }
                } else if (isUnlocked && !isCompleted) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "+${artwork.rewardCoins} moedas ao finalizar",
                        style = MaterialTheme.typography.labelSmall,
                        color = MarigoldGold
                    )
                }
            }
        }
    }
}

@Composable
private fun UnlockArtworkDialog(
    artwork: Artwork,
    userCoins: Int,
    onConfirmUnlock: () -> Unit,
    onDismiss: () -> Unit
) {
    val canAfford = userCoins >= artwork.unlockCost

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Desbloquear ${artwork.title}",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.size(156.dp)
                ) {
                    ArtworkPreviewCanvas(
                        artwork = artwork,
                        filledRegions = emptySet(),
                        mode = PreviewRenderMode.PROGRESS_TINTED
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = artwork.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "${artwork.difficulty.displayName} • ${artwork.colorCount} cores • ${artwork.totalRegions} áreas",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (canAfford) {
                        "Seu saldo: $userCoins moedas (restarão ${userCoins - artwork.unlockCost})"
                    } else {
                        "Saldo atual: $userCoins moedas. Faltam ${artwork.unlockCost - userCoins} moedas — pinte outras obras ou resgate o Baú Diário!"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (canAfford) EmeraldMint else CoralRose
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmUnlock,
                enabled = canAfford,
                colors = ButtonDefaults.buttonColors(containerColor = CoralRose),
                modifier = Modifier.testTag("confirm_unlock_button")
            ) {
                Text("Desbloquear (${artwork.unlockCost} moedas)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Agora não")
            }
        }
    )
}

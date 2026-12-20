package com.example.ui.gallery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.OfflinePin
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CachedInterfaceConfig
import com.example.data.OfflinePackState
import com.example.data.artworks.ArtworkCatalog
import com.example.data.artworks.PbnAssetLoader
import com.example.data.firebase.ArtworkProgressDoc
import com.example.data.firebase.UserProfileDoc
import com.example.model.Artwork
import com.example.model.ArtworkCategory
import com.example.model.Difficulty
import com.example.ui.components.ArtworkPreviewCanvas
import com.example.ui.components.PreviewRenderMode
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.LocalAtelierColors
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
    packStates: Map<String, OfflinePackState> = emptyMap(),
    interfaceConfig: CachedInterfaceConfig = CachedInterfaceConfig(),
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

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isMediumOrWider = maxWidth >= 600.dp
        val isExpandedTablet = maxWidth >= 840.dp
        val cardMinWidth = when {
            isExpandedTablet -> 204.dp
            isMediumOrWider -> 184.dp
            else -> 158.dp
        }
        val horizontalPadding = when {
            isExpandedTablet -> 24.dp
            isMediumOrWider -> 20.dp
            else -> 16.dp
        }
        val gridSpacing = if (isMediumOrWider) 16.dp else 12.dp
        val bannerHeight = if (isExpandedTablet) 168.dp else 152.dp

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Adaptive(minSize = cardMinWidth),
            contentPadding = PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 10.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (isMediumOrWider) 16.dp else 14.dp),
            horizontalArrangement = Arrangement.spacedBy(gridSpacing),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1280.dp)
        ) {
            // Featured Cinema & Fairytale Collection Banner (+ side-by-side Daily Chest on tablets)
            if (isExpandedTablet && canClaimDaily) {
                item(span = { GridItemSpan(maxLineSpan) }, contentType = { "featured_tablet_row" }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FeaturedCinemaBanner(
                            interfaceConfig = interfaceConfig,
                            onExploreCinema = { onSelectCategory(ArtworkCategory.CINEMA) },
                            bannerHeight = bannerHeight,
                            modifier = Modifier.weight(1.45f)
                        )
                        DailyBonusCallout(
                            onClick = onOpenRewards,
                            compactTabletCard = true,
                            cardHeight = bannerHeight,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                item(span = { GridItemSpan(maxLineSpan) }, contentType = { "featured_banner" }) {
                    FeaturedCinemaBanner(
                        interfaceConfig = interfaceConfig,
                        onExploreCinema = { onSelectCategory(ArtworkCategory.CINEMA) },
                        bannerHeight = bannerHeight
                    )
                }

                if (canClaimDaily) {
                    item(span = { GridItemSpan(maxLineSpan) }, contentType = { "daily_callout" }) {
                        DailyBonusCallout(
                            onClick = onOpenRewards,
                            compactTabletCard = false,
                            cardHeight = Dp.Unspecified
                        )
                    }
                }
            }

            // Category Filter Row (Animais, Mandalas, Paisagens, Cinema & Séries)
            item(span = { GridItemSpan(maxLineSpan) }, contentType = { "category_strip" }) {
                CategoryFilterStrip(
                    selectedCategory = filterState.selectedCategory,
                    onSelectCategory = onSelectCategory
                )
            }

            // Sub-themes for Cinema & Séries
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
                Box(modifier = Modifier.fillMaxWidth()) {
                    DifficultyFilterRow(
                        selectedDifficulty = filterState.selectedDifficulty,
                        onSelectDifficulty = onSelectDifficulty,
                        modifier = Modifier.widthIn(max = 560.dp)
                    )
                }
            }

            if (artworks.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, contentType = { "empty_state" }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.widthIn(max = 500.dp).fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "Nenhuma tela com este filtro",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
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
                    val packState = packStates[artwork.id] ?: OfflinePackState.NotDownloaded

                    ArtworkGalleryCard(
                        artwork = artwork,
                        filledRegions = filled,
                        isUnlocked = isUnlocked,
                        isCompleted = isCompleted,
                        packState = packState,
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
private fun FeaturedCinemaBanner(
    interfaceConfig: CachedInterfaceConfig,
    onExploreCinema: () -> Unit,
    bannerHeight: Dp = 152.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onExploreCinema)
            .testTag("featured_cinema_banner")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(bannerHeight)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_banner_cinema_1797501690989),
                contentDescription = "Coleção especial Cinema, Carros e Contos de Fadas",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xD91A122E),
                                Color(0xA6291A42),
                                Color(0x400E0A17)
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
                            text = interfaceConfig.featuredBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF251D2C)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = interfaceConfig.featuredTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = interfaceConfig.featuredSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.90f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DailyBonusCallout(
    onClick: () -> Unit,
    compactTabletCard: Boolean,
    cardHeight: Dp,
    modifier: Modifier = Modifier
) {
    val extraColors = LocalAtelierColors.current
    val baseModifier = if (cardHeight != Dp.Unspecified) {
        modifier
            .fillMaxWidth()
            .height(cardHeight)
    } else {
        modifier.fillMaxWidth()
    }

    Surface(
        shape = RoundedCornerShape(if (compactTabletCard) 24.dp else 18.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        border = BorderStroke(1.dp, extraColors.coinAccent.copy(alpha = 0.45f)),
        modifier = baseModifier
            .clip(RoundedCornerShape(if (compactTabletCard) 24.dp else 18.dp))
            .clickable(onClick = onClick)
            .testTag("daily_bonus_banner")
    ) {
        if (compactTabletCard) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(extraColors.coinAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Baú Diário disponível!",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Toque para resgatar +50 moedas e +2 dicas grátis hoje.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.88f)
                )
            }
        } else {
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
                        .background(extraColors.coinAccent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiary,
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
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.88f)
                    )
                }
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
        ArtworkCategory.CARS to ("Carros" to Icons.Rounded.DirectionsCar),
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
                    containerColor = MaterialTheme.colorScheme.surface,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = MaterialTheme.colorScheme.outline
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
                    containerColor = MaterialTheme.colorScheme.surface,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    selectedContainerColor = MaterialTheme.colorScheme.secondary,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = MaterialTheme.colorScheme.outline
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
    onSelectDifficulty: (Difficulty?) -> Unit,
    modifier: Modifier = Modifier
) {
    val options: List<Pair<Difficulty?, String>> = listOf(
        null to "Todas",
        Difficulty.EASY to "Fácil",
        Difficulty.MEDIUM to "Médio",
        Difficulty.HARD to "Difícil"
    )
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { (diff, label) ->
            val selected = selectedDifficulty == diff
            val selectedBg = when (diff) {
                Difficulty.EASY -> EmeraldMint
                Difficulty.MEDIUM -> SkyCerulean
                Difficulty.HARD -> RoyalAmethyst
                null -> MaterialTheme.colorScheme.secondary
            }
            val selectedFg = when (diff) {
                null -> MaterialTheme.colorScheme.onSecondary
                else -> Color.White
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) selectedBg else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (selected) selectedBg else MaterialTheme.colorScheme.outline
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
                        color = if (selected) selectedFg else MaterialTheme.colorScheme.onSurface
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
    packState: OfflinePackState = OfflinePackState.NotDownloaded,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extraColors = LocalAtelierColors.current
    val progress = (filledRegions.size.toFloat() / artwork.totalRegions.coerceAtLeast(1)).coerceIn(0f, 1f)
    val diffColor = when (artwork.difficulty) {
        Difficulty.EASY -> EmeraldMint
        Difficulty.MEDIUM -> SkyCerulean
        Difficulty.HARD -> RoyalAmethyst
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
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

                // Completed Badge or Offline Download Badge (Top Right)
                if (isCompleted) {
                    Surface(
                        shape = CircleShape,
                        color = extraColors.successBadgeBg,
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
                } else if (packState is OfflinePackState.Downloading) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.96f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "Baixando ${(packState.progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                } else if (isUnlocked) {
                    val isSavedOffline = packState is OfflinePackState.Downloaded
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSavedOffline) {
                            extraColors.successBadgeBg.copy(alpha = 0.92f)
                        } else {
                            Color(0xB820172B)
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isSavedOffline) Icons.Rounded.OfflinePin else Icons.Rounded.CloudDownload,
                                contentDescription = if (isSavedOffline) "Salvo para jogar offline" else "Toque para baixar offline",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = if (isSavedOffline) "Offline" else "Baixar",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }

                if (!isCompleted && !isUnlocked) {
                    // Locked Overlay
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x66140F20)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Bloqueada",
                                    tint = extraColors.coinAccent,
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

                if (packState is OfflinePackState.Downloading) {
                    LinearProgressIndicator(
                        progress = { packState.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .align(Alignment.BottomCenter),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.Black.copy(alpha = 0.25f)
                    )
                }

                // Inspiration tag for Cinema & Séries
                if (artwork.inspirationTag != null && isUnlocked && !isCompleted && packState !is OfflinePackState.Downloading) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xD920172B),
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
                    color = MaterialTheme.colorScheme.onSurface,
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
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else if (isUnlocked && !isCompleted) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "+${artwork.rewardCoins} moedas ao finalizar",
                        style = MaterialTheme.typography.labelSmall,
                        color = extraColors.coinAccent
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
    val extraColors = LocalAtelierColors.current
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
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                    color = MaterialTheme.colorScheme.onSurface,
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
                    color = if (canAfford) extraColors.successAccent else MaterialTheme.colorScheme.error
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmUnlock,
                enabled = canAfford,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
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

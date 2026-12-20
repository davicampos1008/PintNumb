package com.example.ui.gallery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.OfflinePackState
import com.example.data.artworks.ArtworkCatalog
import com.example.data.firebase.ArtworkProgressDoc
import com.example.model.Artwork
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.LocalAtelierColors

@Composable
fun MyWorksScreen(
    progressMap: Map<String, ArtworkProgressDoc>,
    optimisticFills: Map<String, Set<Int>>,
    packStates: Map<String, OfflinePackState> = emptyMap(),
    onOpenArtwork: (Artwork) -> Unit,
    onGoExplore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extraColors = LocalAtelierColors.current
    var selectedSegment by remember { mutableIntStateOf(0) } // 0 = Em andamento, 1 = Concluídas

    val startedArtworks = remember(progressMap, optimisticFills) {
        ArtworkCatalog.allArtworks.mapNotNull { art ->
            val filled = optimisticFills[art.id] ?: progressMap[art.id]?.filledSet ?: emptySet()
            val completed = progressMap[art.id]?.completed == true || filled.size >= art.totalRegions
            if (filled.isNotEmpty() || progressMap.containsKey(art.id)) {
                Triple(art, filled, completed)
            } else {
                null
            }
        }
    }

    val inProgressList = startedArtworks.filter { !it.third }
    val completedList = startedArtworks.filter { it.third }
    val displayed = if (selectedSegment == 0) inProgressList else completedList

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isMediumOrWider = maxWidth >= 600.dp
        val isExpandedTablet = maxWidth >= 840.dp
        val horizontalPadding = when {
            isExpandedTablet -> 24.dp
            isMediumOrWider -> 20.dp
            else -> 16.dp
        }
        val cardMinWidth = when {
            isExpandedTablet -> 204.dp
            isMediumOrWider -> 184.dp
            else -> 158.dp
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1280.dp)
                .padding(horizontal = horizontalPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(10.dp))

            // Segmented pill selector (capped width on tablets so pills stay crisp)
            Row(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SegmentTab(
                    label = "Em andamento (${inProgressList.size})",
                    selected = selectedSegment == 0,
                    accentColor = MaterialTheme.colorScheme.primary,
                    selectedContentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = { selectedSegment = 0 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("my_works_in_progress_tab")
                )
                SegmentTab(
                    label = "Concluídas (${completedList.size})",
                    selected = selectedSegment == 1,
                    accentColor = EmeraldMint,
                    selectedContentColor = Color.White,
                    onClick = { selectedSegment = 1 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("my_works_completed_tab")
                )
            }

            Spacer(Modifier.height(14.dp))

            if (displayed.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .widthIn(max = 500.dp)
                            .fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = if (selectedSegment == 0) Icons.Rounded.Brush else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (selectedSegment == 0) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    extraColors.successAccent
                                },
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = if (selectedSegment == 0) {
                                    "Nenhuma pintura em andamento"
                                } else {
                                    "Sua galeria de obras concluídas está esperando!"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (selectedSegment == 0) {
                                    "Escolha um desenho em Explorar para começar a colorir no seu ritmo."
                                } else {
                                    "Finalize qualquer pintura para exibi-la aqui em cores vibrantes e assistir ao timelapse."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(20.dp))
                            Button(
                                onClick = onGoExplore,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("my_works_explore_cta")
                            ) {
                                Text("Explorar desenhos")
                            }
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = cardMinWidth),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isMediumOrWider) 16.dp else 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (isMediumOrWider) 16.dp else 12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = displayed,
                        key = { it.first.id },
                        contentType = { "artwork_card" }
                    ) { (artwork, filled, isCompleted) ->
                        ArtworkGalleryCard(
                            artwork = artwork,
                            filledRegions = filled,
                            isUnlocked = true,
                            isCompleted = isCompleted,
                            packState = packStates[artwork.id] ?: OfflinePackState.NotDownloaded,
                            onClick = { onOpenArtwork(artwork) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SegmentTab(
    label: String,
    selected: Boolean,
    accentColor: Color,
    selectedContentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accentColor else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (selected) accentColor else MaterialTheme.colorScheme.outline),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) selectedContentColor else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

package com.google.jetstream.presentation

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.google.jetstream.R
import com.google.jetstream.data.RadioStation
import com.google.jetstream.presentation.components.BufferingDots
import com.google.jetstream.presentation.components.EqualizerBars
import com.google.jetstream.presentation.components.StationArtwork
import kotlinx.coroutines.delay
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed as lazyItemsIndexed
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun RadioApp(viewModel: RadioViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

    val visibleStations = remember(uiState.stations, uiState.selectedGroup) {
        val selectedGroup = uiState.selectedGroup
        if (selectedGroup == null) {
            uiState.stations
        } else {
            uiState.stations.filter { it.group == selectedGroup }
        }
    }
    val currentStation = remember(uiState.stations, playbackState.currentStationId) {
        uiState.stations.firstOrNull { it.id == playbackState.currentStationId }
    }

    val actions = remember(viewModel) {
        RadioActions(
            onStationSelected = viewModel::onStationSelected,
            onSelectGroup = viewModel::selectGroup,
            onTogglePlayPause = viewModel::togglePlayPause,
            onNext = viewModel::nextStation,
            onPrevious = viewModel::previousStation,
            onRetryPlayback = viewModel::retryPlayback,
            onEditPlaylistUrl = viewModel::editPlaylistUrl,
            onPlaylistUrlChanged = viewModel::onPlaylistUrlChanged,
            onSavePlaylistUrl = viewModel::savePlaylistUrl,
            onDismissPlaylistUrlEditor = viewModel::dismissPlaylistUrlEditor,
        )
    }

    val coverflowFocusRequester = remember { FocusRequester() }
    var initialFocusRequested by rememberSaveable { mutableStateOf(false) }
    val isTelevision = (LocalConfiguration.current.uiMode and Configuration.UI_MODE_TYPE_MASK) ==
        Configuration.UI_MODE_TYPE_TELEVISION

    LaunchedEffect(uiState.isLoading, visibleStations.size) {
        if (isTelevision &&
            !initialFocusRequested &&
            !uiState.isLoading &&
            !uiState.hasPlaylistError &&
            visibleStations.isNotEmpty()
        ) {
            delay(250)
            runCatching { coverflowFocusRequester.requestFocus() }
            initialFocusRequested = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        RadioBackground()

        when {
            uiState.needsPlaylistUrl || uiState.isEditingPlaylistUrl -> PlaylistUrlScreen(
                uiState = uiState,
                actions = actions,
            )

            uiState.isLoading && uiState.stations.isEmpty() -> LoadingScreen()

            uiState.hasPlaylistError && uiState.stations.isEmpty() -> PlaylistUrlScreen(
                uiState = uiState,
                actions = actions,
            )

            else -> CoverflowScreen(
                uiState = uiState,
                playback = playbackState,
                currentStation = currentStation,
                stations = visibleStations,
                actions = actions,
                coverflowFocusRequester = coverflowFocusRequester,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CoverflowScreen(
    uiState: RadioUiState,
    playback: PlaybackUiState,
    currentStation: RadioStation?,
    stations: List<RadioStation>,
    actions: RadioActions,
    coverflowFocusRequester: FocusRequester,
) {
    val selectedStation = remember(stations, playback.currentStationId, currentStation) {
        currentStation ?: stations.firstOrNull()
    }
    val initialIndex = remember(stations, playback.currentStationId) {
        val idx = stations.indexOfFirst { it.id == playback.currentStationId }
        if (idx >= 0) idx else 0
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val scope = rememberCoroutineScope()

    // Track the visually centered item
    val centeredIndex by remember {
        derivedStateOf {
            if (stations.isEmpty()) 0
            else {
                val layoutInfo = listState.layoutInfo
                val visible = layoutInfo.visibleItemsInfo
                if (visible.isEmpty()) {
                    listState.firstVisibleItemIndex.coerceIn(0, (stations.size - 1).coerceAtLeast(0))
                } else {
                    val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                    visible.minByOrNull { item ->
                        val itemCenter = item.offset + item.size / 2
                        abs(itemCenter - viewportCenter)
                    }?.index?.coerceIn(0, stations.lastIndex) ?: 0
                }
            }
        }
    }

    // When filter/group changes, keep selection sensible.
    LaunchedEffect(uiState.selectedGroup) {
        if (stations.isEmpty()) return@LaunchedEffect
        val currentIdx = stations.indexOfFirst { it.id == playback.currentStationId }
        val target = if (currentIdx >= 0) currentIdx else 0
        listState.scrollToItem(target)
    }

    // When current station changes externally (next/prev from service), scroll to it
    LaunchedEffect(playback.currentStationId, stations) {
        val idx = stations.indexOfFirst { it.id == playback.currentStationId }
        if (idx >= 0 && idx != listState.firstVisibleItemIndex) {
            listState.animateScrollToItem(idx)
        }
    }

    fun scrollTo(index: Int) {
        if (stations.isEmpty()) return
        val target = index.coerceIn(0, stations.lastIndex)
        scope.launch { listState.animateScrollToItem(target) }
    }

    fun handleSelectOrPlay() {
        val station = stations.getOrNull(centeredIndex) ?: return
        if (station.id == playback.currentStationId) {
            actions.onTogglePlayPause()
        } else {
            actions.onStationSelected(station)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(coverflowFocusRequester)
            .focusable()
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionRight -> {
                        val next = (centeredIndex + 1).coerceAtMost(stations.lastIndex.coerceAtLeast(0))
                        scrollTo(next)
                        stations.getOrNull(next)?.let { actions.onStationSelected(it) }
                        true
                    }
                    Key.DirectionLeft -> {
                        val prev = (centeredIndex - 1).coerceAtLeast(0)
                        scrollTo(prev)
                        stations.getOrNull(prev)?.let { actions.onStationSelected(it) }
                        true
                    }
                    Key.DirectionCenter, Key.Enter, Key.Spacebar, Key.NumPadEnter -> {
                        handleSelectOrPlay()
                        true
                    }
                    else -> false
                }
            }
    ) {
        val isWide = maxWidth >= 900.dp
        val horizontalPadding = if (isWide) 48.dp else 20.dp
        val cardWidth = when {
            maxWidth >= 1200.dp -> 260.dp
            maxWidth >= 900.dp -> 220.dp
            maxWidth >= 600.dp -> 190.dp
            else -> 160.dp
        }
        val cardHeight = cardWidth * 1.18f
        val sidePadding = ((maxWidth - cardWidth) / 2).coerceAtLeast(24.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = if (isWide) 22.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            RadioHeader(
                stationCount = uiState.stations.size,
                groupCount = uiState.groups.size,
                compact = !isWide,
                onEditPlaylistUrl = actions.onEditPlaylistUrl,
                modifier = Modifier.padding(horizontal = horizontalPadding),
            )
            Spacer(modifier = Modifier.height(if (isWide) 14.dp else 8.dp))
            CategoryFilterRow(
                groups = uiState.groups,
                selectedGroup = uiState.selectedGroup,
                onSelectGroup = { group ->
                    actions.onSelectGroup(group)
                },
                modifier = Modifier.padding(horizontal = horizontalPadding),
            )

            Spacer(modifier = Modifier.height(if (isWide) 10.dp else 4.dp))

            if (stations.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.no_stations),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                // Coverflow carousel
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    LazyRow(
                        state = listState,
                        flingBehavior = flingBehavior,
                        contentPadding = PaddingValues(horizontal = sidePadding),
                        horizontalArrangement = Arrangement.spacedBy(0.dp),
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        lazyItemsIndexed(stations, key = { _, s -> s.id }) { index, station ->
                            val distance = (index - centeredIndex).toFloat()
                            val absDistance = abs(distance).coerceAtMost(3f)
                            val scale by animateFloatAsState(
                                targetValue = when {
                                    absDistance < 0.5f -> 1f
                                    absDistance < 1.5f -> 0.82f
                                    absDistance < 2.5f -> 0.68f
                                    else -> 0.58f
                                },
                                animationSpec = spring(stiffness = 300f, dampingRatio = 0.82f),
                                label = "scale-$index",
                            )
                            val alpha by animateFloatAsState(
                                targetValue = when {
                                    absDistance < 0.5f -> 1f
                                    absDistance < 1.5f -> 0.72f
                                    absDistance < 2.5f -> 0.45f
                                    else -> 0.30f
                                },
                                animationSpec = spring(stiffness = 300f, dampingRatio = 0.82f),
                                label = "alpha-$index",
                            )
                            val rotation by animateFloatAsState(
                                targetValue = (distance.coerceIn(-2f, 2f) * -28f),
                                animationSpec = spring(stiffness = 260f, dampingRatio = 0.85f),
                                label = "rot-$index",
                            )
                            val translationX by animateFloatAsState(
                                targetValue = distance.coerceIn(-3f, 3f) * -18f,
                                animationSpec = spring(stiffness = 260f, dampingRatio = 0.85f),
                                label = "tx-$index",
                            )

                            val isCenter = index == centeredIndex
                            val isCurrent = station.id == playback.currentStationId

                            Box(
                                modifier = Modifier
                                    .zIndex((10f - absDistance))
                                    .width(cardWidth)
                                    .height(cardHeight)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        this.alpha = alpha
                                        rotationY = rotation
                                        this.translationX = translationX
                                        cameraDistance = 12f * density
                                    }
                                    .clickable {
                                        if (isCenter) {
                                            handleSelectOrPlay()
                                        } else {
                                            scope.launch { listState.animateScrollToItem(index) }
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                CoverflowCard(
                                    station = station,
                                    isCenter = isCenter,
                                    isCurrent = isCurrent,
                                    isPlaying = isCurrent && playback.isPlaying,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }

                // Station info + controls under coverflow
                val focusedStation = stations.getOrNull(centeredIndex)
                if (focusedStation != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPadding)
                            .padding(bottom = if (isWide) 20.dp else 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = focusedStation.name,
                            style = if (isWide) {
                                MaterialTheme.typography.headlineMedium
                            } else {
                                MaterialTheme.typography.headlineSmall
                            },
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = focusedStation.group.uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        val statusStation = currentStation
                        val showStatusForFocused = statusStation?.id == focusedStation.id
                        if (showStatusForFocused && statusStation != null) {
                            PlaybackStatusLine(playback = playback)
                            if (playback.hasPlaybackError) {
                                Spacer(modifier = Modifier.height(8.dp))
                                PlaybackErrorInline(onRetry = actions.onRetryPlayback)
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.press_center_to_play),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        CoverflowControls(
                            isPlaying = playback.isPlaying && playback.currentStationId == focusedStation.id,
                            onPrevious = {
                                val prev = (centeredIndex - 1).coerceAtLeast(0)
                                scrollTo(prev)
                                stations.getOrNull(prev)?.let { actions.onStationSelected(it) }
                            },
                            onPlayPause = { handleSelectOrPlay() },
                            onNext = {
                                val next = (centeredIndex + 1).coerceAtMost(stations.lastIndex)
                                scrollTo(next)
                                stations.getOrNull(next)?.let { actions.onStationSelected(it) }
                            },
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${centeredIndex + 1} / ${stations.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CoverflowCard(
    station: RadioStation,
    isCenter: Boolean,
    isCurrent: Boolean,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(22.dp)
    val borderColor = when {
        isCurrent -> MaterialTheme.colorScheme.primary
        isCenter -> Color.White.copy(alpha = 0.85f)
        else -> Color.White.copy(alpha = 0.12f)
    }
    val borderWidth = when {
        isCurrent -> 2.5.dp
        isCenter -> 2.dp
        else -> 1.dp
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
            .border(borderWidth, borderColor, shape),
    ) {
        StationArtwork(
            station = station,
            modifier = Modifier.fillMaxSize(),
        )
        // bottom gradient for legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.45f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.72f),
                    ),
                ),
        )

        // Group pill
        Text(
            text = station.group.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(horizontal = 10.dp, vertical = 5.dp),
        )

        // Center indicator / playing state
        if (isCurrent) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (isPlaying) MaterialTheme.colorScheme.primary
                        else Color.Black.copy(alpha = 0.55f)
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = stringResource(if (isPlaying) R.string.live else R.string.paused),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isPlaying) MaterialTheme.colorScheme.onPrimary else Color.White,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // Play overlay on center card
        if (isCenter) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (isCurrent && isPlaying) {
                    EqualizerBars(
                        color = MaterialTheme.colorScheme.primary,
                        active = true,
                        barWidth = 5.dp,
                        maxHeight = 30.dp,
                    )
                } else {
                    Icon(
                        imageVector = if (isCurrent && !isPlaying) Icons.Rounded.PlayArrow else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }
        }

        // Station name at bottom
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp),
        ) {
            Text(
                text = station.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PlaybackStatusLine(playback: PlaybackUiState) {
    val label = stringResource(
        when {
            playback.hasPlaybackError -> R.string.playback_error
            playback.isBuffering -> R.string.buffering
            playback.isPlaying -> R.string.playing
            else -> R.string.paused
        },
    )
    val color = when {
        playback.hasPlaybackError -> MaterialTheme.colorScheme.error
        playback.isBuffering || playback.isPlaying -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (playback.isBuffering) {
            BufferingDots(color = color)
        } else {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = color,
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun PlaybackErrorInline(onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.playback_error_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Button(onClick = onRetry) {
            Text(
                text = stringResource(R.string.retry),
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CoverflowControls(
    isPlaying: Boolean,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrevious, modifier = Modifier.size(52.dp)) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = stringResource(R.string.previous_station),
                modifier = Modifier.size(30.dp),
            )
        }

        Button(
            onClick = onPlayPause,
            modifier = Modifier.size(72.dp),
            shape = ButtonDefaults.shape(shape = CircleShape),
            colors = ButtonDefaults.colors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                focusedContainerColor = MaterialTheme.colorScheme.primary,
                focusedContentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            contentPadding = PaddingValues(0.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(
                        if (isPlaying) R.string.pause else R.string.play,
                    ),
                    modifier = Modifier.size(34.dp),
                )
            }
        }

        IconButton(onClick = onNext, modifier = Modifier.size(52.dp)) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = stringResource(R.string.next_station),
                modifier = Modifier.size(30.dp),
            )
        }
    }
}


@Composable
private fun RadioHeader(
    stationCount: Int,
    groupCount: Int,
    compact: Boolean,
    onEditPlaylistUrl: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 44.dp else 54.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(primary, tertiary))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(if (compact) 22.dp else 28.dp),
            )
        }

        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.radio_brand),
                style = if (compact) {
                    MaterialTheme.typography.titleLarge
                } else {
                    MaterialTheme.typography.headlineMedium
                },
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (compact) {
                    "${stringResource(R.string.radio_tagline)} · " +
                        pluralStringResource(
                            R.plurals.stations_count,
                            stationCount,
                            stationCount,
                        )
                } else {
                    stringResource(R.string.radio_tagline)
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (!compact) {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = pluralStringResource(
                        R.plurals.stations_count,
                        stationCount,
                        stationCount,
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = pluralStringResource(
                        R.plurals.genres_count,
                        groupCount,
                        groupCount,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
        }

        Button(onClick = onEditPlaylistUrl) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(R.string.playlist_url_edit_short))
        }
    }
}

@Composable
private fun CategoryFilterRow(
    groups: List<String>,
    selectedGroup: String?,
    onSelectGroup: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 6.dp),
    ) {
        item(key = "all") {
            CategoryChip(
                label = stringResource(R.string.all_stations),
                selected = selectedGroup == null,
                onClick = { onSelectGroup(null) },
            )
        }
        items(groups, key = { it }) { group ->
            CategoryChip(
                label = group,
                selected = selectedGroup == group,
                onClick = { onSelectGroup(group) },
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = CircleShape
    val colors = MaterialTheme.colorScheme

    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) colors.primary else Color.White.copy(alpha = 0.06f),
            contentColor = if (selected) colors.onPrimary else colors.onSurfaceVariant,
            focusedContainerColor = if (selected) colors.primary else Color.White.copy(alpha = 0.14f),
            focusedContentColor = if (selected) colors.onPrimary else colors.onSurface,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) Color.Transparent else Color.White.copy(alpha = 0.08f),
                ),
                shape = shape,
            ),
            focusedBorder = Border(
                border = BorderStroke(width = 2.dp, color = Color.White),
                shape = shape,
            ),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
        )
    }
}

@Composable
private fun RadioBackground() {
    val background = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF08101D), background),
                ),
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val topRadius = size.minDimension * 0.95f
            val topCenter = Offset(size.width * 0.84f, -size.height * 0.08f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = 0.22f), Color.Transparent),
                    center = topCenter,
                    radius = topRadius,
                ),
                radius = topRadius,
                center = topCenter,
            )

            val bottomRadius = size.minDimension * 0.7f
            val bottomCenter = Offset(size.width * 0.02f, size.height * 0.98f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tertiary.copy(alpha = 0.1f), Color.Transparent),
                    center = bottomCenter,
                    radius = bottomRadius,
                ),
                radius = bottomRadius,
                center = bottomCenter,
            )
        }
    }
}

@Composable
private fun LoadingScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Radio,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(38.dp),
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.loading_stations),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(10.dp))
        BufferingDots(color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.loading_stations_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun PlaylistUrlScreen(
    uiState: RadioUiState,
    actions: RadioActions,
) {
    val focusRequester = remember { FocusRequester() }
    val hasStations = uiState.stations.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(38.dp),
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.playlist_url_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.playlist_url_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 560.dp),
        )
        Spacer(modifier = Modifier.height(20.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                .border(
                    1.dp,
                    if (uiState.hasPlaylistError) {
                        MaterialTheme.colorScheme.error
                    } else {
                        Color.White.copy(alpha = 0.12f)
                    },
                    RoundedCornerShape(16.dp),
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            BasicTextField(
                value = uiState.playlistUrl,
                onValueChange = actions.onPlaylistUrlChanged,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done,
                ),
                decorationBox = { innerTextField ->
                    if (uiState.playlistUrl.isEmpty()) {
                        Text(
                            text = stringResource(R.string.playlist_url_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    }
                    innerTextField()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
        }
        if (uiState.hasPlaylistError) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.playlist_url_error),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 640.dp),
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = { actions.onSavePlaylistUrl(uiState.playlistUrl) },
                enabled = uiState.playlistUrl.isNotBlank() && !uiState.isLoading,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        if (uiState.isLoading) R.string.loading_stations else R.string.playlist_url_load,
                    ),
                )
            }
            if (hasStations) {
                Button(onClick = actions.onDismissPlaylistUrlEditor) {
                    Text(text = stringResource(R.string.cancel))
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }
}
private data class RadioActions(
    val onStationSelected: (RadioStation) -> Unit,
    val onSelectGroup: (String?) -> Unit,
    val onTogglePlayPause: () -> Unit,
    val onNext: () -> Unit,
    val onPrevious: () -> Unit,
    val onRetryPlayback: () -> Unit,
    val onEditPlaylistUrl: () -> Unit,
    val onPlaylistUrlChanged: (String) -> Unit,
    val onSavePlaylistUrl: (String) -> Unit,
    val onDismissPlaylistUrlEditor: () -> Unit,
)

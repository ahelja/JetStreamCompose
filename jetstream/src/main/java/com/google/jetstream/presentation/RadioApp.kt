package com.google.jetstream.presentation

import android.content.res.Configuration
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.google.jetstream.R
import com.google.jetstream.data.RadioStation
import com.google.jetstream.presentation.components.BufferingDots
import com.google.jetstream.presentation.components.EqualizerBars
import com.google.jetstream.presentation.components.StationArtwork
import kotlinx.coroutines.delay
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.rememberLazyListState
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
import kotlin.math.sign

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
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = alignedVirtualIndex(initialIndex, stations.size),
    )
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
                    listState.firstVisibleItemIndex
                } else {
                    val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                    visible.minByOrNull { item ->
                        val itemCenter = item.offset + item.size / 2
                        abs(itemCenter - viewportCenter)
                    }?.index ?: listState.firstVisibleItemIndex
                }
            }
        }
    }

    // Ultimo indice (virtuale) verso cui abbiamo gia' avviato uno scroll: evita di riavviare l'animazione.
    val requestedIndex = remember {
        intArrayOf(alignedVirtualIndex(initialIndex, stations.size))
    }

    // When the playlist/filter changes, keep the selection sensible.
    LaunchedEffect(uiState.selectedGroup, stations.size) {
        if (stations.isEmpty()) return@LaunchedEffect
        val currentIdx = stations.indexOfFirst { it.id == playback.currentStationId }
        val target = alignedVirtualIndex(if (currentIdx >= 0) currentIdx else 0, stations.size)
        requestedIndex[0] = target
        listState.scrollToItem(target)
    }

    // When current station changes externally (next/prev from service), scroll to it
    LaunchedEffect(playback.currentStationId, stations) {
        if (stations.isEmpty()) return@LaunchedEffect
        val idx = stations.indexOfFirst { it.id == playback.currentStationId }
        if (idx >= 0 && idx != Math.floorMod(requestedIndex[0], stations.size)) {
            // Shortest way around the loop
            val size = stations.size
            var delta = Math.floorMod(idx - requestedIndex[0], size)
            if (delta > size / 2) delta -= size
            val target = requestedIndex[0] + delta
            requestedIndex[0] = target
            listState.animateScrollToItem(target)
        }
    }

    fun stationAt(virtualIndex: Int): RadioStation? =
        if (stations.isEmpty()) null else stations[Math.floorMod(virtualIndex, stations.size)]

    fun moveTo(index: Int) {
        if (stations.isEmpty()) return
        requestedIndex[0] = index
        scope.launch { listState.animateScrollToItem(index) }
    }

    fun moveBy(delta: Int) {
        if (stations.isEmpty()) return
        val base = if (listState.isScrollInProgress) requestedIndex[0] else centeredIndex
        val target = base + delta
        moveTo(target)
        stationAt(target)?.let { actions.onStationSelected(it) }
    }

    fun handleSelectOrPlay() {
        val station = stationAt(centeredIndex) ?: return
        if (station.id == playback.currentStationId) {
            actions.onTogglePlayPause()
        } else {
            actions.onStationSelected(station)
        }
    }

    val urlButtonFocusRequester = remember { FocusRequester() }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(coverflowFocusRequester)
                .focusable()
                .onKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                    when (event.key) {
                        Key.DirectionRight -> {
                            moveBy(1)
                            true
                        }
                        Key.DirectionLeft -> {
                            moveBy(-1)
                            true
                        }
                        Key.DirectionUp -> {
                            runCatching { urlButtonFocusRequester.requestFocus() }.isSuccess
                        }
                        Key.DirectionCenter, Key.Enter, Key.Spacebar, Key.NumPadEnter -> {
                            handleSelectOrPlay()
                            true
                        }
                        else -> false
                    }
                }
        ) {
            val cardSize = when {
                maxWidth >= 1200.dp -> 320.dp
                maxWidth >= 900.dp -> 260.dp
                maxWidth >= 600.dp -> 220.dp
                else -> 180.dp
            }
            // Passo tra le miniature: le laterali si sovrappongono come nel Cover Flow di Apple.
            val cardPitch = cardSize * 0.2f
            // Distanza extra tra la miniatura centrale e le prime laterali.
            val centerGap = cardSize * 0.8f
            val sidePadding = ((maxWidth - cardSize) / 2).coerceAtLeast(24.dp)

            if (stations.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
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
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    LazyRow(
                        state = listState,
                        flingBehavior = flingBehavior,
                        contentPadding = PaddingValues(horizontal = sidePadding),
                        horizontalArrangement = Arrangement.spacedBy(cardPitch - cardSize),
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items(count = COVERFLOW_ITEM_COUNT, key = { it }) { index ->
                            val station = stationAt(index) ?: return@items
                            val pitchPx = with(LocalDensity.current) { cardPitch.toPx() }
                            // Distanza continua dal centro (in miniature), aggiornata ad ogni frame di scroll.
                            // La differenza tra indici va fatta in Int: gli indici virtuali sono ~1e9
                            // e in Float perderebbero la precisione, azzerando l'effetto.
                            val distanceProvider: () -> Float = {
                                (index - listState.firstVisibleItemIndex) -
                                    listState.firstVisibleItemScrollOffset / pitchPx
                            }

                            val isCenter = index == centeredIndex
                            val isCurrent = station.id == playback.currentStationId
                            val isNear = abs(index - centeredIndex) <= COVERFLOW_COMPOSED_RANGE

                            Box(
                                modifier = Modifier
                                    .zIndex(-abs(index - centeredIndex).toFloat())
                                    .size(cardSize)
                                    .graphicsLayer {
                                        val d = distanceProvider()
                                        val t = smoothStep(abs(d).coerceAtMost(1f))
                                        rotationY = -sign(d) * 68f * t
                                        translationX = sign(d) * (centerGap - cardPitch).toPx() * t
                                        val scale = 1f + (COVERFLOW_CENTER_SCALE - 1f) * (1f - t)
                                        scaleX = scale
                                        scaleY = scale
                                        alpha = (COVERFLOW_VISIBLE_SIDE + 1f - abs(d)).coerceIn(0f, 1f)
                                        cameraDistance = 16f * density
                                    }
                                    .then(
                                        if (isNear) {
                                            Modifier.clickable {
                                                if (isCenter) {
                                                    handleSelectOrPlay()
                                                } else {
                                                    moveTo(index)
                                                }
                                            }
                                        } else {
                                            Modifier
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isNear) {
                                    CoverflowCard(
                                        station = station,
                                        isCenter = isCenter,
                                        isPlaying = isCurrent && playback.isPlaying,
                                        dimAlpha = {
                                            COVERFLOW_SIDE_DIM * smoothStep(abs(distanceProvider()).coerceAtMost(1f))
                                        },
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        PlaylistUrlButton(
            onClick = actions.onEditPlaylistUrl,
            onMoveDown = { runCatching { coverflowFocusRequester.requestFocus() }.isSuccess },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 20.dp, end = 24.dp)
                .focusRequester(urlButtonFocusRequester),
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CoverflowCard(
    station: RadioStation,
    isCenter: Boolean,
    isPlaying: Boolean,
    dimAlpha: () -> Float,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(4.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)),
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

        // Play indicator on center card
        if (isCenter) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (isPlaying) {
                    EqualizerBars(
                        color = MaterialTheme.colorScheme.primary,
                        active = true,
                        barWidth = 2.dp,
                        maxHeight = 12.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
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

        // Scurisce le miniature che non sono al centro
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = dimAlpha() }
                .background(Color.Black),
        )
    }
}

// Lista "infinita": gli indici virtuali partono da meta' e si mappano sulle stazioni con il modulo.
private const val COVERFLOW_ITEM_COUNT = Int.MAX_VALUE
private const val COVERFLOW_VIRTUAL_START = 1_000_000_000

private fun alignedVirtualIndex(realIndex: Int, size: Int): Int =
    if (size <= 0) 0 else (COVERFLOW_VIRTUAL_START / size) * size + realIndex

private const val COVERFLOW_VISIBLE_SIDE = 4f
private const val COVERFLOW_COMPOSED_RANGE = 6
private const val COVERFLOW_CENTER_SCALE = 1.2f
private const val COVERFLOW_SIDE_DIM = 0.5f

private fun smoothStep(x: Float): Float = x * x * (3f - 2f * x)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun PlaylistUrlButton(
    onClick: () -> Unit,
    onMoveDown: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }

    Button(
        onClick = onClick,
        modifier = modifier
            .onFocusChanged { focused = it.hasFocus }
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                    onMoveDown()
                } else {
                    false
                }
            },
    ) {
        Icon(
            imageVector = Icons.Rounded.Settings,
            contentDescription = stringResource(R.string.playlist_url_edit),
            modifier = Modifier.size(18.dp),
        )
        AnimatedVisibility(
            visible = focused,
            enter = expandHorizontally() + fadeIn(),
            exit = shrinkHorizontally() + fadeOut(),
        ) {
            Row {
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.playlist_url_edit_short))
            }
        }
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
            color = MaterialTheme.colorScheme.onSurface,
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
            color = MaterialTheme.colorScheme.onSurface,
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

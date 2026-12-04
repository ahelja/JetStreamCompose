package com.google.jetstream.presentation

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.google.jetstream.R
import com.google.jetstream.data.RadioStation
import com.google.jetstream.presentation.components.BufferingDots
import com.google.jetstream.presentation.components.EqualizerBars
import com.google.jetstream.presentation.components.NowPlayingBar
import com.google.jetstream.presentation.components.NowPlayingPanel
import com.google.jetstream.presentation.components.StationCard
import kotlinx.coroutines.delay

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
            onRetryPlaylist = viewModel::loadStations,
            onRetryPlayback = viewModel::retryPlayback,
        )
    }

    val firstStationFocusRequester = remember { FocusRequester() }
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
            runCatching { firstStationFocusRequester.requestFocus() }
            initialFocusRequested = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        RadioBackground()

        when {
            uiState.isLoading && uiState.stations.isEmpty() -> LoadingScreen()

            uiState.hasPlaylistError && uiState.stations.isEmpty() -> PlaylistErrorScreen(
                onRetry = actions.onRetryPlaylist,
            )

            else -> BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                if (maxWidth >= 900.dp) {
                    WideContent(
                        uiState = uiState,
                        playback = playbackState,
                        currentStation = currentStation,
                        stations = visibleStations,
                        actions = actions,
                        firstStationFocusRequester = firstStationFocusRequester,
                    )
                } else {
                    CompactContent(
                        uiState = uiState,
                        playback = playbackState,
                        currentStation = currentStation,
                        stations = visibleStations,
                        actions = actions,
                        firstStationFocusRequester = firstStationFocusRequester,
                    )
                }
            }
        }
    }
}

@Composable
private fun WideContent(
    uiState: RadioUiState,
    playback: PlaybackUiState,
    currentStation: RadioStation?,
    stations: List<RadioStation>,
    actions: RadioActions,
    firstStationFocusRequester: FocusRequester,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 22.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize(),
        ) {
            RadioHeader(
                stationCount = uiState.stations.size,
                groupCount = uiState.groups.size,
                compact = false,
            )
            Spacer(modifier = Modifier.height(18.dp))
            CategoryFilterRow(
                groups = uiState.groups,
                selectedGroup = uiState.selectedGroup,
                onSelectGroup = actions.onSelectGroup,
            )
            Spacer(modifier = Modifier.height(4.dp))
            StationGrid(
                stations = stations,
                currentStationId = playback.currentStationId,
                isPlaying = playback.isPlaying,
                onStationClick = actions.onStationSelected,
                firstStationFocusRequester = firstStationFocusRequester,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.width(24.dp))
        NowPlayingPanel(
            station = currentStation,
            playback = playback,
            onTogglePlayPause = actions.onTogglePlayPause,
            onNext = actions.onNext,
            onPrevious = actions.onPrevious,
            onRetry = actions.onRetryPlayback,
            modifier = Modifier
                .width(340.dp)
                .fillMaxSize(),
        )
    }
}

@Composable
private fun CompactContent(
    uiState: RadioUiState,
    playback: PlaybackUiState,
    currentStation: RadioStation?,
    stations: List<RadioStation>,
    actions: RadioActions,
    firstStationFocusRequester: FocusRequester,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 16.dp),
        ) {
            RadioHeader(
                stationCount = uiState.stations.size,
                groupCount = uiState.groups.size,
                compact = true,
            )
            Spacer(modifier = Modifier.height(12.dp))
            CategoryFilterRow(
                groups = uiState.groups,
                selectedGroup = uiState.selectedGroup,
                onSelectGroup = actions.onSelectGroup,
            )
            Spacer(modifier = Modifier.height(4.dp))
            StationGrid(
                stations = stations,
                currentStationId = playback.currentStationId,
                isPlaying = playback.isPlaying,
                onStationClick = actions.onStationSelected,
                firstStationFocusRequester = firstStationFocusRequester,
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = if (currentStation != null) 96.dp else 0.dp),
            )
        }

        if (currentStation != null) {
            NowPlayingBar(
                station = currentStation,
                playback = playback,
                onTogglePlayPause = actions.onTogglePlayPause,
                onNext = actions.onNext,
                onPrevious = actions.onPrevious,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
            )
        }
    }
}

@Composable
private fun RadioHeader(
    stationCount: Int,
    groupCount: Int,
    compact: Boolean,
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Row(
        modifier = Modifier.fillMaxWidth(),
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
        }
    }
}

@Composable
private fun CategoryFilterRow(
    groups: List<String>,
    selectedGroup: String?,
    onSelectGroup: (String?) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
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
private fun StationGrid(
    stations: List<RadioStation>,
    currentStationId: String?,
    isPlaying: Boolean,
    onStationClick: (RadioStation) -> Unit,
    firstStationFocusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    if (stations.isEmpty()) {
        Box(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.no_stations),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 176.dp),
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 8.dp, end = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        itemsIndexed(
            items = stations,
            key = { _, station -> station.id },
        ) { index, station ->
            StationCard(
                station = station,
                isCurrent = station.id == currentStationId,
                isPlaying = isPlaying && station.id == currentStationId,
                onClick = { onStationClick(station) },
                modifier = if (index == 0) {
                    Modifier.focusRequester(firstStationFocusRequester)
                } else {
                    Modifier
                },
            )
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

@Composable
private fun PlaylistErrorScreen(onRetry: () -> Unit) {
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
                .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Radio,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(38.dp),
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.playlist_error_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.playlist_error_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 420.dp),
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(onClick = onRetry) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(R.string.retry))
        }
    }
}

private data class RadioActions(
    val onStationSelected: (RadioStation) -> Unit,
    val onSelectGroup: (String?) -> Unit,
    val onTogglePlayPause: () -> Unit,
    val onNext: () -> Unit,
    val onPrevious: () -> Unit,
    val onRetryPlaylist: () -> Unit,
    val onRetryPlayback: () -> Unit,
)

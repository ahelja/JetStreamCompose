package com.google.jetstream.presentation

import android.app.Application
import android.content.ComponentName
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.jetstream.data.PlaylistPreferences
import com.google.jetstream.data.RadioRepository
import com.google.jetstream.data.RadioStation
import com.google.jetstream.playback.RadioPlaybackService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RadioUiState(
    val isLoading: Boolean = false,
    val stations: List<RadioStation> = emptyList(),
    val groups: List<String> = emptyList(),
    val selectedGroup: String? = null,
    val hasPlaylistError: Boolean = false,
    val playlistUrl: String = "",
    val needsPlaylistUrl: Boolean = false,
    val isEditingPlaylistUrl: Boolean = false,
)

data class PlaybackUiState(
    val currentStationId: String? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val hasPlaybackError: Boolean = false,
    val isControllerReady: Boolean = false,
)

class RadioViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = RadioRepository()
    private val playlistPreferences = PlaylistPreferences(application.applicationContext)
    private val savedPlaylistUrl = playlistPreferences.getPlaylistUrl()

    private val _uiState = MutableStateFlow(
        RadioUiState(
            playlistUrl = savedPlaylistUrl ?: "",
            needsPlaylistUrl = savedPlaylistUrl.isNullOrBlank(),
            isEditingPlaylistUrl = savedPlaylistUrl.isNullOrBlank(),
        ),
    )
    val uiState: StateFlow<RadioUiState> = _uiState.asStateFlow()

    private val _playbackState = MutableStateFlow(PlaybackUiState())
    val playbackState: StateFlow<PlaybackUiState> = _playbackState.asStateFlow()

    private var mediaController: MediaController? = null
    private var pendingStation: RadioStation? = null

    private val controllerFuture = MediaController.Builder(
        application.applicationContext,
        SessionToken(
            application.applicationContext,
            ComponentName(application.applicationContext, RadioPlaybackService::class.java),
        ),
    ).buildAsync()

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            updatePlaybackState(player)
        }

        override fun onPlayerError(error: PlaybackException) {
            _playbackState.update { it.copy(hasPlaybackError = true) }
        }
    }

    init {
        if (!_uiState.value.needsPlaylistUrl) {
            loadStations()
        }
        controllerFuture.addListener(
            {
                val controller = runCatching { controllerFuture.get() }.getOrNull()
                if (controller != null) {
                    mediaController = controller
                    controller.addListener(playerListener)
                    _playbackState.update { it.copy(isControllerReady = true) }
                    updatePlaybackState(controller)

                    pendingStation?.let { station ->
                        pendingStation = null
                        playStation(station)
                    }
                }
            },
            ContextCompat.getMainExecutor(application.applicationContext),
        )
    }

    fun loadStations() {
        val url = _uiState.value.playlistUrl.trim()
        if (url.isBlank()) {
            _uiState.update {
                it.copy(
                    needsPlaylistUrl = true,
                    isEditingPlaylistUrl = true,
                    isLoading = false,
                    hasPlaylistError = false,
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    hasPlaylistError = false,
                    isEditingPlaylistUrl = false,
                    needsPlaylistUrl = false,
                )
            }
            try {
                val stations = repository.loadStations(playlistUrl = url, forceRefresh = true)
                val groups = stations.map { it.group }.distinct()
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        stations = stations,
                        groups = groups,
                        selectedGroup = state.selectedGroup?.takeIf { it in groups },
                        hasPlaylistError = false,
                        needsPlaylistUrl = false,
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        hasPlaylistError = true,
                        isEditingPlaylistUrl = true,
                    )
                }
            }
        }
    }

    fun onPlaylistUrlChanged(url: String) {
        _uiState.update { it.copy(playlistUrl = url, hasPlaylistError = false) }
    }

    fun savePlaylistUrl(url: String) {
        val trimmed = url.trim()
        if (trimmed.isBlank()) return
        playlistPreferences.setPlaylistUrl(trimmed)
        _uiState.update { it.copy(playlistUrl = trimmed) }
        loadStations()
    }

    fun editPlaylistUrl() {
        _uiState.update { it.copy(isEditingPlaylistUrl = true, needsPlaylistUrl = true) }
    }

    fun dismissPlaylistUrlEditor() {
        if (_uiState.value.stations.isEmpty()) return
        _uiState.update {
            it.copy(
                needsPlaylistUrl = false,
                isEditingPlaylistUrl = false,
                hasPlaylistError = false,
                playlistUrl = playlistPreferences.getPlaylistUrl() ?: "",
            )
        }
    }

    fun selectGroup(group: String?) {
        _uiState.update { state ->
            state.copy(selectedGroup = group?.takeIf { it in state.groups })
        }
    }

    fun onStationSelected(station: RadioStation) {
        val playback = _playbackState.value
        if (station.id == playback.currentStationId && !playback.hasPlaybackError) {
            togglePlayPause()
        } else {
            playStation(station)
        }
    }

    fun selectAndPlayStation(station: RadioStation) {
        playStation(station)
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.mediaItemCount == 0) return

        if (controller.isPlaying) {
            controller.pause()
        } else {
            _playbackState.update { it.copy(hasPlaybackError = false) }
            if (controller.playbackState == Player.STATE_IDLE) {
                controller.prepare()
            }
            controller.play()
        }
    }

    fun nextStation() {
        val controller = mediaController ?: return
        if (controller.mediaItemCount == 0) return

        _playbackState.update { it.copy(hasPlaybackError = false) }
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        } else {
            controller.seekTo(0, 0L)
        }
        controller.play()
    }

    fun previousStation() {
        val controller = mediaController ?: return
        if (controller.mediaItemCount == 0) return

        _playbackState.update { it.copy(hasPlaybackError = false) }
        if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
        } else {
            controller.seekTo(controller.mediaItemCount - 1, 0L)
        }
        controller.play()
    }

    fun retryPlayback() {
        val currentId = _playbackState.value.currentStationId
        val station = _uiState.value.stations.firstOrNull { it.id == currentId }
        if (station != null) {
            playStation(station)
            return
        }

        val controller = mediaController ?: return
        if (controller.mediaItemCount > 0) {
            _playbackState.update { it.copy(hasPlaybackError = false) }
            controller.prepare()
            controller.play()
        }
    }

    private fun playStation(station: RadioStation) {
        val controller = mediaController
        if (controller == null) {
            pendingStation = station
            return
        }

        val allStations = _uiState.value.stations
        val queue = if (allStations.any { it.id == station.id }) allStations else listOf(station)
        val index = queue.indexOfFirst { it.id == station.id }.coerceAtLeast(0)

        _playbackState.update { it.copy(hasPlaybackError = false) }
        controller.setMediaItems(queue.map { it.toMediaItem() }, index, 0L)
        controller.repeatMode = Player.REPEAT_MODE_ALL
        controller.prepare()
        controller.play()
    }

    private fun updatePlaybackState(player: Player) {
        _playbackState.update { state ->
            state.copy(
                currentStationId = player.currentMediaItem?.mediaId?.takeIf { it.isNotBlank() },
                isPlaying = player.isPlaying,
                isBuffering = player.playbackState == Player.STATE_BUFFERING,
            )
        }
    }

    override fun onCleared() {
        mediaController?.removeListener(playerListener)
        MediaController.releaseFuture(controllerFuture)
        mediaController = null
        super.onCleared()
    }
}

private fun RadioStation.toMediaItem(): MediaItem = MediaItem.Builder()
    .setMediaId(id)
    .setUri(streamUrl)
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(name)
            .setArtist(group)
            .setArtworkUri(logoUrl?.toUri())
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .build(),
    )
    .build()

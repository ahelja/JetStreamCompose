package com.google.jetstream.data

import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Loads the station catalog from a remote M3U playlist URL.
 */
class RadioRepository {

    @Volatile
    private var cachedStations: List<RadioStation>? = null

    @Volatile
    private var cachedUrl: String? = null

    suspend fun loadStations(
        playlistUrl: String,
        forceRefresh: Boolean = false,
    ): List<RadioStation> =
        withContext(Dispatchers.IO) {
            val cached = cachedStations
            if (!forceRefresh && cached != null && cachedUrl == playlistUrl) return@withContext cached

            val connection = URL(playlistUrl.trim()).openConnection().apply {
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
            }
            val playlist = connection.getInputStream().bufferedReader().use { it.readText() }

            RadioPlaylistParser.parse(playlist)
                .also { stations ->
                    check(stations.isNotEmpty()) { "The playlist does not contain any station" }
                    cachedStations = stations
                    cachedUrl = playlistUrl.trim()
                }
        }

    private companion object {
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 15_000
    }
}

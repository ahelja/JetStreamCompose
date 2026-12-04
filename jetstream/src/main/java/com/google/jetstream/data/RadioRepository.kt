package com.google.jetstream.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Loads the station catalog from `radio.m3u`, which the build copies into the
 * APK assets directly from the repository root.
 */
class RadioRepository(private val context: Context) {

    @Volatile
    private var cachedStations: List<RadioStation>? = null

    suspend fun loadStations(forceRefresh: Boolean = false): List<RadioStation> =
        withContext(Dispatchers.IO) {
            val cached = cachedStations
            if (cached != null && !forceRefresh) return@withContext cached

            val playlist = context.assets
                .open(PLAYLIST_ASSET)
                .bufferedReader()
                .use { reader -> reader.readText() }

            RadioPlaylistParser.parse(playlist)
                .also { stations ->
                    check(stations.isNotEmpty()) { "The playlist does not contain any station" }
                    cachedStations = stations
                }
        }

    private companion object {
        const val PLAYLIST_ASSET = "radio.m3u"
    }
}

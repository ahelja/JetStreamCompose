package com.google.jetstream.data

import android.content.Context

class PlaylistPreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getPlaylistUrl(): String? = prefs.getString(KEY_PLAYLIST_URL, null)?.takeIf { it.isNotBlank() }

    fun setPlaylistUrl(url: String) {
        prefs.edit().putString(KEY_PLAYLIST_URL, url.trim()).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY_PLAYLIST_URL).apply()
    }

    private companion object {
        const val PREFS_NAME = "jetstream_radio_prefs"
        const val KEY_PLAYLIST_URL = "playlist_url"
    }
}

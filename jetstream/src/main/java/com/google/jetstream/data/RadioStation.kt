package com.google.jetstream.data

/**
 * A single radio station parsed from the M3U playlist.
 *
 * [streamUrl] is the audio stream consumed by the player, while [logoUrl] is
 * only used as artwork in the UI.
 */
data class RadioStation(
    val id: String,
    val name: String,
    val streamUrl: String,
    val group: String,
    val logoUrl: String?,
) {
    val host: String
        get() = streamUrl
            .substringAfter("://", streamUrl)
            .substringBefore('/')
            .substringBefore(':')

    val initials: String
        get() = name
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { word -> word.firstOrNull()?.uppercaseChar() }
            .joinToString(separator = "")
            .ifEmpty { "R" }
}

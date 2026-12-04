package com.google.jetstream.data

/**
 * Parses an extended M3U playlist into radio stations.
 *
 * The file used by the app is an IPTV-style playlist: every entry is made of an
 * `#EXTINF` line with `tvg-logo`/`group-title` attributes followed by the audio
 * stream URL. Playlists that only rely on `## Section:` comments for grouping
 * are supported as well.
 */
object RadioPlaylistParser {

    private const val EXTINF_PREFIX = "#EXTINF:"
    private const val SECTION_PREFIX = "##"
    private val ATTRIBUTE_REGEX = Regex("""([A-Za-z0-9_-]+)="([^"]*)"""")

    fun parse(playlist: String): List<RadioStation> {
        val stations = mutableListOf<RadioStation>()
        var section: String? = null
        var pendingEntry: PendingEntry? = null

        for (rawLine in playlist.lineSequence()) {
            val line = rawLine.trim().removePrefix("\uFEFF")
            when {
                line.isEmpty() || line.startsWith("#EXTM3U") -> Unit

                line.startsWith(SECTION_PREFIX) -> {
                    section = line
                        .removePrefix(SECTION_PREFIX)
                        .trim()
                        .removeSuffix(":")
                        .trim()
                        .takeIf { it.isNotEmpty() }
                }

                line.startsWith(EXTINF_PREFIX) -> {
                    pendingEntry = parseEntry(line, section)
                }

                line.startsWith("#") -> Unit

                else -> {
                    val entry = pendingEntry
                    if (entry != null && line.isStreamUrl()) {
                        stations += RadioStation(
                            id = "${entry.name}|$line",
                            name = entry.name,
                            streamUrl = line,
                            group = entry.group ?: section ?: DEFAULT_GROUP,
                            logoUrl = entry.logoUrl,
                        )
                    }
                    pendingEntry = null
                }
            }
        }

        return stations.distinctBy { it.id }
    }

    private fun parseEntry(line: String, section: String?): PendingEntry {
        val metadata = line.substringAfter(':', "")
        val attributes = ATTRIBUTE_REGEX
            .findAll(metadata)
            .associate { match -> match.groupValues[1].lowercase() to match.groupValues[2] }
        val name = metadata.substringAfterLast(',', "").trim().ifEmpty { "Radio" }

        return PendingEntry(
            name = name,
            group = attributes["group-title"]
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: section,
            logoUrl = attributes["tvg-logo"]
                ?.trim()
                ?.takeIf { it.isNotEmpty() },
        )
    }

    private fun String.isStreamUrl(): Boolean =
        startsWith("http://", ignoreCase = true) || startsWith("https://", ignoreCase = true)

    private data class PendingEntry(
        val name: String,
        val group: String?,
        val logoUrl: String?,
    )

    private const val DEFAULT_GROUP = "Radio"
}

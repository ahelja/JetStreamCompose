package com.google.jetstream.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RadioPlaylistParserTest {

    @Test
    fun parsesTheRealRadioM3uPlaylist() {
        val path = checkNotNull(System.getProperty("radio.playlist.path")) {
            "radio.playlist.path system property is missing"
        }
        val stations = RadioPlaylistParser.parse(File(path).readText())

        assertTrue(stations.size >= 10)
        assertEquals(stations.size, stations.map { it.id }.distinct().size)
        assertTrue(
            stations.all { station ->
                station.name.isNotBlank() &&
                    station.group.isNotBlank() &&
                    station.streamUrl.startsWith("http")
            },
        )
    }

    @Test
    fun parsesExtendedM3uEntries() {
        val playlist = """
            #EXTM3U

            ## FIP:
            #EXTINF:-1 tvg-logo="https://example.com/fip.jpg" group-title="Electro",Fip Electro
            https://icecast.example.com/fip-electro

            #EXTINF:-1 group-title="Jazz",Linn Jazz
            http://radio.example.com:8000/autodj
        """.trimIndent()

        val stations = RadioPlaylistParser.parse(playlist)

        assertEquals(2, stations.size)
        assertEquals("Fip Electro", stations[0].name)
        assertEquals("Electro", stations[0].group)
        assertEquals("https://example.com/fip.jpg", stations[0].logoUrl)
        assertEquals("icecast.example.com", stations[0].host)
        assertEquals("Linn Jazz", stations[1].name)
        assertEquals("Jazz", stations[1].group)
    }

    @Test
    fun fallsBackToSectionForGrouping() {
        val playlist = """
            #EXTM3U
            ## Hi-Fi:
            #EXTINF:-1,Naim
            http://radio.example.com/naim
        """.trimIndent()

        val station = RadioPlaylistParser.parse(playlist).single()

        assertEquals("Naim", station.name)
        assertEquals("Hi-Fi", station.group)
    }

    @Test
    fun keepsStationsThatShareTheSameStreamUrl() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1 group-title="Classic",Naim Classic
            http://radio.example.com/stream
            #EXTINF:-1 group-title="Jazz",Naim Jazz
            http://radio.example.com/stream
        """.trimIndent()

        val stations = RadioPlaylistParser.parse(playlist)

        assertEquals(2, stations.size)
        assertEquals(listOf("Naim Classic", "Naim Jazz"), stations.map { it.name })
    }

    @Test
    fun ignoresEntriesWithoutAStreamUrl() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1,No stream
            #EXTINF:-1,Valid station
            https://radio.example.com/live
        """.trimIndent()

        val stations = RadioPlaylistParser.parse(playlist)

        assertEquals(1, stations.size)
        assertEquals("Valid station", stations.single().name)
    }
}

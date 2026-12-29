package com.aerouslabs.opentone.season

import com.aerouslabs.opentone.core.data.Played
import com.aerouslabs.opentone.core.model.ArtistRef
import com.aerouslabs.opentone.core.model.Artwork
import com.aerouslabs.opentone.core.model.MediaId
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.share.CommunityRepository
import com.aerouslabs.opentone.share.IncomingLink
import com.aerouslabs.opentone.share.ShareCardTemplate
import com.aerouslabs.opentone.share.ShareLink
import com.aerouslabs.opentone.share.ShareLinkConfig
import com.aerouslabs.opentone.share.StoryCardForm
import com.aerouslabs.opentone.share.StoryCropAspect
import com.aerouslabs.opentone.share.StoryLayoutMode
import com.aerouslabs.opentone.share.StoryStudioState
import com.aerouslabs.opentone.share.StoryTab
import com.aerouslabs.opentone.share.WorkerHealthProbe
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class SeasonAndShare711Test {

    private fun song(id: String, artist: String = "Artist $id", durationMs: Long = 180_000L) =
        Track(MediaId(id), "Song $id", listOf(ArtistRef(artist)), artwork = Artwork.None, durationMs = durationMs)

    @Test
    fun `wrapped window matches all 6 boundary dates strictly`() {
        assertNull(SeasonRules.activeWrappedYear(LocalDate.of(2026, 12, 4)))
        assertEquals(2026, SeasonRules.activeWrappedYear(LocalDate.of(2026, 12, 5)))
        assertEquals(2026, SeasonRules.activeWrappedYear(LocalDate.of(2026, 12, 31)))
        assertEquals(2026, SeasonRules.activeWrappedYear(LocalDate.of(2027, 1, 1)))
        assertEquals(2026, SeasonRules.activeWrappedYear(LocalDate.of(2027, 1, 10)))
        assertNull(SeasonRules.activeWrappedYear(LocalDate.of(2027, 1, 11)))
    }

    @Test
    fun `new year popup matches all 6 boundary dates strictly`() {
        assertNull(SeasonRules.activeNewYear(LocalDate.of(2026, 12, 4)))
        assertNull(SeasonRules.activeNewYear(LocalDate.of(2026, 12, 5)))
        assertNull(SeasonRules.activeNewYear(LocalDate.of(2026, 12, 31)))
        assertEquals(2027, SeasonRules.activeNewYear(LocalDate.of(2027, 1, 1)))
        assertEquals(2027, SeasonRules.activeNewYear(LocalDate.of(2027, 1, 10)))
        assertNull(SeasonRules.activeNewYear(LocalDate.of(2027, 1, 11)))
    }

    @Test
    fun `wrapped eligibility for new user at 0, 9, and 10 distinct 30s+ songs`() {
        val zone = ZoneId.of("UTC")
        val baseMs = ZonedDateTime.of(2026, 12, 10, 22, 0, 0, 0, zone).toInstant().toEpochMilli()

        // 0 songs: NOT eligible
        val zero = WrappedCalculator.compute(2026, emptyList(), zone)
        assertFalse(zero.isEligible)
        assertFalse(zero.hasEnoughData)
        assertEquals(0, zero.eligibleSongCount)
        assertNull(zero.totalMinutes)
        assertNull(zero.topMoodLabel)

        // 9 distinct eligible songs (even with extra repeats + short plays <30s): NOT eligible
        val nineSongs = (1..9).map { i ->
            Played(baseMs + i * 300_000L, song("ytm:s$i"), playedMs = 30_000L)
        } + listOf(
            // Duplicate of song 1 (does not increase distinct count)
            Played(baseMs + 50_000_000L, song("ytm:s1"), playedMs = 120_000L),
            // 10th distinct song played for only 29s (does NOT qualify)
            Played(baseMs + 60_000_000L, song("ytm:short"), playedMs = 29_999L),
            // Song from previous year (does NOT qualify for 2026)
            Played(ZonedDateTime.of(2025, 12, 10, 22, 0, 0, 0, zone).toInstant().toEpochMilli(), song("ytm:old"), playedMs = 90_000L),
        )
        val nine = WrappedCalculator.compute(2026, nineSongs, zone)
        assertEquals(9, nine.eligibleSongCount)
        assertFalse(nine.isEligible)
        assertFalse(nine.hasEnoughData)

        // 10 distinct eligible songs (30s+ each in 2026): ELIGIBLE!
        val tenSongs = nineSongs + Played(baseMs + 70_000_000L, song("ytm:s10"), playedMs = 30_000L)
        val ten = WrappedCalculator.compute(2026, tenSongs, zone)
        assertEquals(10, ten.eligibleSongCount)
        assertTrue(ten.isEligible)
        assertTrue(ten.hasEnoughData)
        assertEquals(11, ten.totalPlays) // 9 + 1 repeat + 1 tenth song (short + wrong-year excluded)
        assertNotNull(ten.totalMinutes)
        assertEquals("Dreamer", ten.topMoodLabel)
        assertTrue((ten.topMoodPercent ?: 0) >= 80)
    }

    @Test
    fun `wrapped excludes short legacy rows under 60s without explicit playedMs`() {
        val zone = ZoneId.of("UTC")
        val baseMs = ZonedDateTime.of(2026, 12, 10, 14, 0, 0, 0, zone).toInstant().toEpochMilli()
        val history = (1..9).map { i ->
            Played(baseMs + i * 300_000L, song("ytm:full$i", durationMs = 180_000L))
        } + Played(baseMs + 4_000_000L, song("ytm:interlude", durationMs = 40_000L))
        val report = WrappedCalculator.compute(2026, history, zone)
        assertEquals(9, report.eligibleSongCount)
        assertFalse(report.isEligible)
    }

    @Test
    fun `worker fallback switches to github pages on failure and caches result`() = runTest {
        val prev = ShareLinkConfig.primaryWorkerBaseUrl
        try {
            ShareLinkConfig.primaryWorkerBaseUrl = "https://worker.example.com"
            ShareLink.resetHealthCache()
            var calls = 0
            val failingProbe = WorkerHealthProbe {
                calls++
                false // Simulates timeout / 500 / Cloudflare 1027
            }
            val first = ShareLink.resolveActiveBaseUrl(probe = failingProbe, nowMs = 1_000L)
            val second = ShareLink.resolveActiveBaseUrl(probe = failingProbe, nowMs = 60_000L)
            assertEquals(ShareLinkConfig.GITHUB_PAGES_BASE_URL, first)
            assertEquals(ShareLinkConfig.GITHUB_PAGES_BASE_URL, second)
            assertEquals(1, calls) // Cached for 5 minutes

            val healthy = ShareLink.resolveActiveBaseUrl(
                probe = WorkerHealthProbe { true },
                nowMs = 1_000L + ShareLinkConfig.HEALTH_CACHE_TTL_MS + 10L,
            )
            assertEquals("https://worker.example.com", healthy)
        } finally {
            ShareLinkConfig.primaryWorkerBaseUrl = prev
            ShareLink.resetHealthCache()
        }
    }

    @Test
    fun `shared song and album links decode ytm ids and cap album songs`() {
        val songUrl = ShareLink.buildUrlFromId("ytm:dQw4w9WgXcQ", startSeconds = 42L, baseUrl = ShareLinkConfig.GITHUB_PAGES_BASE_URL)
        assertNotNull(songUrl)
        assertTrue(songUrl!!.contains("v=ytm%3AdQw4w9WgXcQ"))
        val parsedSong = ShareLink.parseRaw("https", ShareLinkConfig.GITHUB_PAGES_HOST, "/s", "ytm:dQw4w9WgXcQ", "42")
        assertNotNull(parsedSong)
        assertEquals("ytm:dQw4w9WgXcQ", parsedSong!!.songId)
        assertEquals(42L, parsedSong.startSeconds)

        val ids = (1..40).map { "ytm:id$it" }
        val url = ShareLink.buildAlbumUrlFromIds("Road Trip", ids)
        assertNotNull(url)
        val albumParam = url!!.substringAfter("?album=")
        val parsed = ShareLink.parseIncomingRaw(
            scheme = "https",
            host = ShareLinkConfig.GITHUB_PAGES_HOST,
            path = "/s/",
            songId = null,
            startParam = null,
            albumParam = albumParam,
        )
        assertTrue(parsed is IncomingLink.Album)
        val album = (parsed as IncomingLink.Album).album
        assertEquals("Road Trip", album.title)
        assertEquals(ShareLinkConfig.MAX_SHARED_ALBUM_SONGS, album.songIds.size)
    }

    @Test
    fun `community json parses valid albums and 7 templates exist`() {
        assertEquals(7, ShareCardTemplate.entries.size)
        val parsed = CommunityRepository.parseJson(
            """[{"id":"1","title":"Late Night","creator":"Rafi","songIds":["ytm:abc","ytm:def"]}]""",
        )
        assertEquals(1, parsed.size)
        assertEquals("Late Night", parsed.first().title)
        assertEquals(2, parsed.first().songIds.size)
    }

    @Test
    fun `story studio tools, defaults, and crop ratios match spec`() {
        assertEquals(
            listOf("Layout", "Card", "Photo", "Background", "Text"),
            StoryTab.entries.map { it.label },
        )
        assertEquals(
            listOf("Single", "Fan 2", "Fan 3"),
            StoryLayoutMode.entries.map { it.label },
        )
        assertEquals(
            listOf("Tall", "Compact"),
            StoryCardForm.entries.map { it.label },
        )
        assertEquals(StoryCardForm.TALL, StoryStudioState().cardForm)
        assertEquals(StoryLayoutMode.SINGLE, StoryStudioState().layoutMode)
        assertEquals(
            listOf("Free", "Original", "1:1", "3:4", "9:16"),
            StoryCropAspect.entries.map { it.label },
        )
    }
}

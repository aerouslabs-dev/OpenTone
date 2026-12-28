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
    fun `wrapped calculator computes strictly from real history and hides empty stats`() {
        val zone = ZoneId.of("UTC")
        val empty = WrappedCalculator.compute(2026, emptyList(), zone)
        assertFalse(empty.hasEnoughData)
        assertNull(empty.totalMinutes)
        assertNull(empty.topMoodLabel)

        val t1 = Track(MediaId("ytm:a"), "Song A", listOf(ArtistRef("Artist One")), artwork = Artwork.None, durationMs = 180_000L)
        val t2 = Track(MediaId("ytm:b"), "Song B", listOf(ArtistRef("Artist Two")), artwork = Artwork.None, durationMs = 120_000L)
        val baseMs = ZonedDateTime.of(2026, 12, 10, 22, 0, 0, 0, zone).toInstant().toEpochMilli()
        val history = listOf(
            Played(baseMs, t1),
            Played(baseMs + 300_000L, t1),
            Played(baseMs + 86_400_000L, t1),
            Played(baseMs + 86_700_000L, t2),
            Played(baseMs + 172_800_000L, t2),
        )
        val report = WrappedCalculator.compute(2026, history, zone)
        assertTrue(report.hasEnoughData)
        assertEquals(5, report.totalPlays)
        assertEquals(13L, report.totalMinutes) // (3*3 + 2*2) = 13 min
        assertEquals(3, report.activeDays)
        assertEquals("Artist One", report.topArtists.first().name)
        assertEquals("Song A", report.topSongs.first().track.title)
        assertEquals("Dreamer", report.topMoodLabel)
        assertEquals(100, report.topMoodPercent)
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
    fun `shared album link caps online songs and round-trips cleanly`() {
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
}

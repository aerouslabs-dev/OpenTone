package com.aerouslabs.opentone.share

import com.aerouslabs.opentone.core.model.ArtistRef
import com.aerouslabs.opentone.core.model.Artwork
import com.aerouslabs.opentone.core.model.MediaId
import com.aerouslabs.opentone.core.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareLinkAndCardTest {

    @Test
    fun `online song builds stable github pages url with optional timestamp`() {
        val online = Track(
            id = MediaId("ytm:dQw4w9WgXcQ"),
            title = "Midnight Feelings",
            artists = listOf(ArtistRef("Alan Walker")),
            artwork = Artwork.None,
        )
        val url = ShareLink.buildUrl(online)
        assertEquals("https://aerouslabs-dev.github.io/s/?v=ytm%3AdQw4w9WgXcQ", url)

        val timed = ShareLink.buildUrl(online, startSeconds = 42L)
        assertEquals("https://aerouslabs-dev.github.io/s/?v=ytm%3AdQw4w9WgXcQ&t=42", timed)
    }

    @Test
    fun `local device file never generates a share link`() {
        val local = Track(
            id = MediaId("local:12345"),
            title = "Voice Memo",
            artists = listOf(ArtistRef("Me")),
            artwork = Artwork.None,
        )
        assertNull(ShareLink.buildUrl(local))
        assertNull(ShareLink.buildUrl(local, startSeconds = 12L))
    }

    @Test
    fun `parseRaw handles verified https app link and custom scheme`() {
        val https = ShareLink.parseRaw(
            scheme = "https",
            host = "aerouslabs-dev.github.io",
            path = "/s/",
            songId = "yt:abc123",
            startParam = "65",
        )
        assertNotNull(https)
        assertEquals("yt:abc123", https?.songId)
        assertEquals(65L, https?.startSeconds)

        val custom = ShareLink.parseRaw(
            scheme = "opentone",
            host = "s",
            path = "",
            songId = "yt:xyz",
            startParam = null,
        )
        assertNotNull(custom)
        assertEquals("yt:xyz", custom?.songId)
        assertNull(custom?.startSeconds)

        assertNull(ShareLink.parseRaw("https", "opentone.app", "/s/", "yt:xyz", null))
        assertNull(ShareLink.parseRaw("https", "aerouslabs-dev.github.io", "/s/", "", null))
    }

    @Test
    fun `share messages contain zero duplicates and all 7 templates exist`() {
        assertEquals(7, ShareCardTemplate.entries.size)
        val normalized = ShareCardMessages.presets.map { it.trim().lowercase() }
        assertEquals(normalized.size, normalized.toSet().size)
        assertTrue(ShareCardMessages.presets.contains("Listen with me 🎧"))
    }

    @Test
    fun `palette falls back safely to coral when bitmap is null`() {
        val palette = ShareCardPalette.fromBitmap(null)
        assertEquals(0xFFFF6F61.toInt(), palette.accent)
    }
}

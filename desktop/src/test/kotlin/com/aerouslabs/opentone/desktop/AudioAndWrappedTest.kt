package com.aerouslabs.opentone.desktop

import com.aerouslabs.opentone.core.model.ArtistRef
import com.aerouslabs.opentone.core.model.Artwork
import com.aerouslabs.opentone.core.model.FeedSection
import com.aerouslabs.opentone.core.model.MediaId
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.desktop.audio.DesktopAudioEngine
import com.aerouslabs.opentone.desktop.audio.EnginePlaybackState
import com.aerouslabs.opentone.desktop.audio.computeSafeEqPreampDb
import com.aerouslabs.opentone.desktop.audio.computeVlcEqPreampDb
import com.aerouslabs.opentone.desktop.audio.createDesktopAudioEngine
import com.aerouslabs.opentone.desktop.theme.sanitizeDisplayText
import com.aerouslabs.opentone.desktop.state.DesktopListeningStats
import com.aerouslabs.opentone.desktop.state.DesktopPlayerController
import com.aerouslabs.opentone.desktop.state.DesktopStatsStore
import com.aerouslabs.opentone.desktop.state.DesktopUpdateChecker
import com.aerouslabs.opentone.desktop.state.DesktopUpdateState
import com.aerouslabs.opentone.desktop.state.TrackPlayRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.io.File
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AudioAndWrappedTest {
    @Test
    fun vlcFallbackInitializesWhenInstalled() {
        val vlcDll = File("C:\\Program Files\\VideoLAN\\VLC\\libvlc.dll")
        if (!vlcDll.isFile) return
        val engine = createDesktopAudioEngine()
        try {
            assertTrue(engine.state.value.engineAvailable, "Expected libmpv or libvlc to be available")
        } finally {
            engine.close()
        }
    }

    @Test
    fun wrappedEligibilityRequiresWindowAndTenSongsOver30s() {
        val decDate = LocalDate.of(2026, 12, 20)
        val offSeason = LocalDate.of(2026, 11, 20)

        fun records(count: Int, qualified: Boolean) = DesktopListeningStats(
            records = (1..count).map { idx ->
                TrackPlayRecord(
                    trackId = "t$idx",
                    title = "Song $idx",
                    artist = "Artist $idx",
                    playCount = 1,
                    totalPlayedMs = if (qualified) 35_000L else 15_000L,
                    qualified30s = qualified,
                    year = 2026,
                )
            },
        )

        assertFalse(DesktopStatsStore.computeSummary(records(9, qualified = true), decDate).isEligible)
        assertFalse(DesktopStatsStore.computeSummary(records(10, qualified = false), decDate).isEligible)
        assertFalse(DesktopStatsStore.computeSummary(records(10, qualified = true), offSeason).isEligible)

        val eligible = DesktopStatsStore.computeSummary(records(10, qualified = true), decDate)
        assertTrue(eligible.isEligible)
        assertEquals(2026, eligible.year)
        assertEquals(10, eligible.distinctSongs30s)
    }

    @Test
    fun equalizerPreampPreservesFlatLoudnessAndPreventsClipping() {
        // UI display offset
        assertEquals(0f, computeSafeEqPreampDb(listOf(0f, 0f, 0f, 0f, 0f)))
        assertEquals(0f, computeSafeEqPreampDb(listOf(-2f, -4f, 0f, -1f, -3f)))
        assertEquals(-6f, computeSafeEqPreampDb(listOf(6f, 3.5f, 0f, 0.5f, 1f)))
        assertEquals(-12f, computeSafeEqPreampDb(listOf(12f, 2f, 0f, 0f, 0f)))

        // libVLC preamp (12 dB = unity loudness, minus max boost to prevent clipping)
        assertEquals(12f, computeVlcEqPreampDb(listOf(0f, 0f, 0f, 0f, 0f)))
        assertEquals(12f, computeVlcEqPreampDb(listOf(-2f, -4f, 0f, -1f, -3f)))
        assertEquals(6f, computeVlcEqPreampDb(listOf(6f, 3.5f, 0f, 0.5f, 1f)))
        assertEquals(0f, computeVlcEqPreampDb(listOf(12f, 2f, 0f, 0f, 0f)))
    }

    @Test
    fun sanitizeDisplayTextRemovesZeroWidthAndReplacementBoxes() {
        assertEquals("ARIJIT SINGH, SAMIRA KOPPIKAR", sanitizeDisplayText("ARIJIT SINGH,\u200B\uFFFC SAMIRA\u00A0KOPPIKAR\uFEFF"))
        assertEquals("Clean Title", sanitizeDisplayText("Clean\u200D Title\uFFFD"))
    }

    @Test
    fun updateCheckerOnlySelectsPublishedDesktopTags() {
        val sampleJson = """
            [
              {"tag_name":"v7.9.0","draft":false,"prerelease":false,"html_url":"https://example.com/android"},
              {"tag_name":"desktop-v2.0.0","draft":true,"prerelease":false,"html_url":"https://example.com/draft"},
              {"tag_name":"desktop-v1.5.0-rc1","draft":false,"prerelease":true,"html_url":"https://example.com/pre"},
              {"tag_name":"desktop-v1.1.0","draft":false,"prerelease":false,"html_url":"https://example.com/d110"}
            ]
        """.trimIndent()
        val res = DesktopUpdateChecker.selectLatestDesktopUpdate(sampleJson, "1.0.0")
        assertTrue(res is DesktopUpdateState.Available)
        assertEquals("1.1.0", res.info.version)
        assertEquals("desktop-v1.1.0", res.info.tagName)
        assertEquals(DesktopUpdateState.UpToDate, DesktopUpdateChecker.selectLatestDesktopUpdate(sampleJson, "1.1.0"))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun autoAdvanceRespectsQueueBoundsAndRepeatModes() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            val fakeState = MutableStateFlow(EnginePlaybackState(engineAvailable = true))
            val fakeEngine = object : DesktopAudioEngine {
                override val state: StateFlow<EnginePlaybackState> = fakeState.asStateFlow()
                override fun loadAndPlay(url: String, headers: Map<String, String>) {}
                override fun setPaused(paused: Boolean) {}
                override fun seekToMs(positionMs: Long) {}
                override fun setVolume(volumePercent: Int) {}
                override fun stop() {}
                override fun pollProgress() {}
                override fun close() {}
            }
            val tracks = listOf(
                Track(MediaId("local:1.mp3"), "One", listOf(ArtistRef("A")), artwork = Artwork.None),
                Track(MediaId("local:2.mp3"), "Two", listOf(ArtistRef("B")), artwork = Artwork.None),
            )
            val controller = DesktopPlayerController(
                engine = fakeEngine,
                autoLoadHome = false,
                prefsStore = null,
            )
            controller.setPreviewData(listOf(FeedSection("Q", tracks)), tracks[0])

            // Repeat Off: advances 0 -> 1, then stops at 1
            fakeState.update { it.copy(trackCompletedCount = 1L) }
            advanceTimeBy(500)
            assertEquals(1, controller.uiState.value.currentIndex)

            fakeState.update { it.copy(trackCompletedCount = 2L) }
            advanceTimeBy(500)
            assertEquals(1, controller.uiState.value.currentIndex)

            // Repeat All (1): wraps 1 -> 0
            controller.cycleRepeatMode()
            assertEquals(1, controller.uiState.value.repeatMode)
            fakeState.update { it.copy(trackCompletedCount = 3L) }
            advanceTimeBy(500)
            assertEquals(0, controller.uiState.value.currentIndex)

            // Repeat One (2): stays on 0
            controller.cycleRepeatMode()
            assertEquals(2, controller.uiState.value.repeatMode)
            fakeState.update { it.copy(trackCompletedCount = 4L) }
            advanceTimeBy(500)
            assertEquals(0, controller.uiState.value.currentIndex)

            controller.close()
        } finally {
            Dispatchers.resetMain()
        }
    }
}

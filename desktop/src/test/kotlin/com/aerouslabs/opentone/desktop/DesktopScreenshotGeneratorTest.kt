package com.aerouslabs.opentone.desktop

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.aerouslabs.opentone.core.lyrics.Lyrics
import com.aerouslabs.opentone.core.lyrics.LyricsLine
import com.aerouslabs.opentone.core.model.ArtistRef
import com.aerouslabs.opentone.core.model.Artwork
import com.aerouslabs.opentone.core.model.FeedSection
import com.aerouslabs.opentone.core.model.MediaId
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.desktop.audio.DesktopAudioEngine
import com.aerouslabs.opentone.desktop.audio.EnginePlaybackState
import com.aerouslabs.opentone.desktop.state.DesktopLyricsState
import com.aerouslabs.opentone.desktop.state.DesktopPlayerController
import com.aerouslabs.opentone.desktop.state.DesktopScreen
import com.aerouslabs.opentone.desktop.state.WrappedArtistStat
import com.aerouslabs.opentone.desktop.state.WrappedSongStat
import com.aerouslabs.opentone.desktop.state.WrappedSummary
import com.aerouslabs.opentone.desktop.ui.DesktopAppRoot
import com.aerouslabs.opentone.desktop.ui.OnboardingStage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

private class PreviewFakeEngine : DesktopAudioEngine {
    private val _state = MutableStateFlow(
        EnginePlaybackState(
            engineAvailable = false,
            isPlaying = false,
            positionMs = 42_000L,
            durationMs = 256_000L,
            volumePercent = 80,
            errorMessage = "Audio unavailable — add mpv-2.dll to play",
        ),
    )
    override val state: StateFlow<EnginePlaybackState> = _state.asStateFlow()
    override fun loadAndPlay(url: String, headers: Map<String, String>) {}
    override fun setPaused(paused: Boolean) {}
    override fun seekToMs(positionMs: Long) {}
    override fun setVolume(volumePercent: Int) {}
    override fun stop() {}
    override fun pollProgress() {}
    override fun close() {}
}

class DesktopScreenshotGeneratorTest {
    @Test
    fun renderHomeAndNowPlayingPreviews() {
        val outDir = System.getenv("OPENTONE_PREVIEW_DIR")?.let(::File) ?: return
        outDir.mkdirs()

        val sampleTracks = listOf(
            Track(MediaId("ytm:1"), "Back In Black", listOf(ArtistRef("AC/DC")), durationMs = 256_000L, artwork = Artwork.None),
            Track(MediaId("ytm:2"), "Midnight Feelings", listOf(ArtistRef("Alan Walker")), durationMs = 207_000L, artwork = Artwork.None),
            Track(MediaId("ytm:3"), "Dreamer", listOf(ArtistRef("Alan Walker")), durationMs = 198_000L, artwork = Artwork.None),
            Track(MediaId("ytm:4"), "Lost in Silence", listOf(ArtistRef("Coldplay")), durationMs = 234_000L, artwork = Artwork.None),
            Track(MediaId("ytm:5"), "Better Days", listOf(ArtistRef("Sigrid")), durationMs = 212_000L, artwork = Artwork.None),
            Track(MediaId("ytm:6"), "Electric Dreams", listOf(ArtistRef("The Weeknd")), durationMs = 245_000L, artwork = Artwork.None),
        )
        val controller = DesktopPlayerController(engine = PreviewFakeEngine(), autoLoadHome = false, prefsStore = null)
        controller.setPreviewOnboarding(show = false)
        controller.setPreviewData(
            sections = listOf(
                FeedSection("Featured Albums", sampleTracks.take(5)),
                FeedSection("Popular", sampleTracks),
            ),
            currentTrack = sampleTracks.first(),
        )

        try {
            val sceneHome = ImageComposeScene(width = 1220, height = 780, density = Density(1f)) {
                DesktopAppRoot(controller)
            }
            try {
                repeat(4) { sceneHome.render(it * 16_000_000L) }
                val bytes = sceneHome.render(64_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
                File(outDir, "desktop-home.png").writeBytes(bytes)
            } finally {
                sceneHome.close()
            }

            controller.setPreviewLyrics(
                DesktopLyricsState.Found(
                    lyrics = Lyrics.Synced(
                        lines = listOf(
                            LyricsLine(0L, "Back in black, I hit the sack"),
                            LyricsLine(35_000L, "I've been too long, I'm glad to be back"),
                            LyricsLine(45_000L, "Yes, I'm let loose from the noose"),
                            LyricsLine(55_000L, "That's kept me hanging about"),
                        ),
                    ),
                    creditName = "LRCLIB",
                ),
            )
            controller.navigate(DesktopScreen.NOW_PLAYING)
            val sceneNow = ImageComposeScene(width = 1220, height = 780, density = Density(1f)) {
                DesktopAppRoot(controller)
            }
            try {
                repeat(4) { sceneNow.render(it * 16_000_000L) }
                val bytes = sceneNow.render(64_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
                File(outDir, "desktop-now-playing.png").writeBytes(bytes)
            } finally {
                sceneNow.close()
            }

            controller.navigate(DesktopScreen.HOME)
            controller.setThemeMode(com.aerouslabs.opentone.desktop.theme.DesktopThemeMode.BLACK_GLASS)
            val sceneBlackGlass = ImageComposeScene(width = 1220, height = 780, density = Density(1f)) {
                DesktopAppRoot(controller)
            }
            try {
                repeat(4) { sceneBlackGlass.render(it * 16_000_000L) }
                val bytes = sceneBlackGlass.render(64_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
                File(outDir, "desktop-step1-blackglass.png").writeBytes(bytes)
            } finally {
                sceneBlackGlass.close()
            }

            // Step 2 previews: Splash -> Welcome -> Profile Setup
            controller.setThemeMode(com.aerouslabs.opentone.desktop.theme.DesktopThemeMode.LIGHT)
            controller.setPreviewOnboarding(show = true, stage = OnboardingStage.SPLASH)
            val sceneSplash = ImageComposeScene(width = 1220, height = 780, density = Density(1f)) {
                DesktopAppRoot(controller)
            }
            try {
                repeat(12) { sceneSplash.render(it * 100_000_000L) }
                val bytes = sceneSplash.render(1_400_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
                File(outDir, "desktop-step2-splash.png").writeBytes(bytes)
            } finally {
                sceneSplash.close()
            }

            controller.setPreviewOnboarding(show = true, stage = OnboardingStage.WELCOME)
            val sceneWelcome = ImageComposeScene(width = 1220, height = 780, density = Density(1f)) {
                DesktopAppRoot(controller)
            }
            try {
                repeat(10) { sceneWelcome.render(it * 80_000_000L) }
                val bytes = sceneWelcome.render(900_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
                File(outDir, "desktop-step2-welcome.png").writeBytes(bytes)
            } finally {
                sceneWelcome.close()
            }

            controller.setPreviewOnboarding(show = true, stage = OnboardingStage.PROFILE_SETUP)
            val sceneProfile = ImageComposeScene(width = 1220, height = 780, density = Density(1f)) {
                DesktopAppRoot(controller)
            }
            try {
                repeat(8) { sceneProfile.render(it * 80_000_000L) }
                val bytes = sceneProfile.render(700_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
                File(outDir, "desktop-step2-profile.png").writeBytes(bytes)
            } finally {
                sceneProfile.close()
            }

            // Step 3 previews: Search, Settings, Wrapped
            controller.setPreviewOnboarding(show = false)
            controller.setThemeMode(com.aerouslabs.opentone.desktop.theme.DesktopThemeMode.LIGHT)

            controller.navigate(DesktopScreen.SEARCH)
            val sceneSearch = ImageComposeScene(width = 1220, height = 780, density = Density(1f)) {
                DesktopAppRoot(controller)
            }
            try {
                repeat(4) { sceneSearch.render(it * 16_000_000L) }
                val bytes = sceneSearch.render(64_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
                File(outDir, "desktop-step3-search.png").writeBytes(bytes)
            } finally {
                sceneSearch.close()
            }

            controller.navigate(DesktopScreen.SETTINGS)
            val sceneSettings = ImageComposeScene(width = 1220, height = 780, density = Density(1f)) {
                DesktopAppRoot(controller)
            }
            try {
                repeat(4) { sceneSettings.render(it * 16_000_000L) }
                val bytes = sceneSettings.render(64_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
                File(outDir, "desktop-step3-settings.png").writeBytes(bytes)
            } finally {
                sceneSettings.close()
            }

            controller.setPreviewWrapped(
                WrappedSummary(
                    year = 2026,
                    isEligible = true,
                    totalMinutes = 1420L,
                    listeningStreakDays = 14,
                    totalSongsPlayed = 186,
                    distinctSongs30s = 42,
                    topArtists = listOf(
                        WrappedArtistStat("Alan Walker", 32.4, 24_000_000L),
                        WrappedArtistStat("The Weeknd", 24.1, 18_000_000L),
                        WrappedArtistStat("Coldplay", 18.0, 14_000_000L),
                    ),
                    topSongs = listOf(
                        WrappedSongStat("ytm:2", "Midnight Feelings", "Alan Walker", null, 8_000_000L),
                        WrappedSongStat("ytm:4", "Lost in Silence", "Coldplay", null, 6_000_000L),
                        WrappedSongStat("ytm:1", "Back In Black", "AC/DC", null, 5_000_000L),
                    ),
                ),
            )
            controller.navigate(DesktopScreen.WRAPPED)
            val sceneWrapped = ImageComposeScene(width = 1220, height = 780, density = Density(1f)) {
                DesktopAppRoot(controller)
            }
            try {
                repeat(4) { sceneWrapped.render(it * 16_000_000L) }
                val bytes = sceneWrapped.render(64_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
                File(outDir, "desktop-step3-wrapped.png").writeBytes(bytes)
            } finally {
                sceneWrapped.close()
            }

            controller.navigate(DesktopScreen.LIBRARY)
            controller.createPlaylist("Late Night Vibes")
            controller.toggleLike(sampleTracks[0])
            val sceneLibrary = ImageComposeScene(width = 1220, height = 780, density = Density(1f)) {
                DesktopAppRoot(controller)
            }
            try {
                repeat(4) { sceneLibrary.render(it * 16_000_000L) }
                val bytes = sceneLibrary.render(64_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
                File(outDir, "desktop-v2-s1-library.png").writeBytes(bytes)
            } finally {
                sceneLibrary.close()
            }

            controller.navigate(DesktopScreen.EQUALIZER)
            controller.setEqEnabled(true)
            controller.selectEqPreset("Bass Boost")
            controller.setThemeMode(com.aerouslabs.opentone.desktop.theme.DesktopThemeMode.DARK)
            val sceneEq = ImageComposeScene(width = 1220, height = 780, density = Density(1f)) {
                DesktopAppRoot(controller)
            }
            try {
                repeat(4) { sceneEq.render(it * 16_000_000L) }
                val bytes = sceneEq.render(64_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
                File(outDir, "desktop-v2-s1-equalizer.png").writeBytes(bytes)
            } finally {
                sceneEq.close()
            }

            controller.navigate(DesktopScreen.ABOUT)
            val sceneAbout = ImageComposeScene(width = 1220, height = 780, density = Density(1f)) {
                DesktopAppRoot(controller)
            }
            try {
                repeat(4) { sceneAbout.render(it * 16_000_000L) }
                val bytes = sceneAbout.render(64_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
                File(outDir, "desktop-step5-about.png").writeBytes(bytes)
            } finally {
                sceneAbout.close()
            }

            assertTrue(File(outDir, "desktop-home.png").length() > 1000L)
            assertTrue(File(outDir, "desktop-now-playing.png").length() > 1000L)
            assertTrue(File(outDir, "desktop-step1-blackglass.png").length() > 1000L)
            assertTrue(File(outDir, "desktop-step2-splash.png").length() > 1000L)
            assertTrue(File(outDir, "desktop-step2-welcome.png").length() > 1000L)
            assertTrue(File(outDir, "desktop-step2-profile.png").length() > 1000L)
            assertTrue(File(outDir, "desktop-step3-search.png").length() > 1000L)
            assertTrue(File(outDir, "desktop-step3-settings.png").length() > 1000L)
            assertTrue(File(outDir, "desktop-step3-wrapped.png").length() > 1000L)
            assertTrue(File(outDir, "desktop-step5-about.png").length() > 1000L)
        } finally {
            controller.close()
        }
    }
}

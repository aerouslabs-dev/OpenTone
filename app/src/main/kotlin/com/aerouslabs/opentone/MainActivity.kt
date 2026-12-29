package com.aerouslabs.opentone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import android.graphics.Color
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.aerouslabs.opentone.ui.OpenToneAppShell
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private var previewJobs: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val container = (application as OpenToneApp).container
        if (intent?.getBooleanExtra(EXTRA_NOW_PLAYING, false) == true) NowPlayingAsked.value = true
        when (val incoming = com.aerouslabs.opentone.share.ShareLink.parseIncoming(intent?.data)) {
            is com.aerouslabs.opentone.share.IncomingLink.Song -> com.aerouslabs.opentone.share.ShareLinkBus.offer(incoming.link)
            is com.aerouslabs.opentone.share.IncomingLink.Album -> com.aerouslabs.opentone.share.ShareLinkBus.offerAlbum(incoming.album)
            null -> Unit
        }
        setContent {
            OpenToneAppShell(
                onDarkThemeChanged = { dark ->
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    controller.isAppearanceLightStatusBars = !dark
                    controller.isAppearanceLightNavigationBars = !dark
                },
            )
        }
        window.decorView.post {
            window.setBackgroundDrawable(null)
            if (packageName.endsWith(".debug")) listeningCheck(intent)
        }
        lifecycleScope.launch {
            if (!NowPlayingAsked.value && com.aerouslabs.opentone.share.ShareLinkBus.pending.value == null) {
                kotlinx.coroutines.delay(1_500L)
            }
            container.playback.connect()
        }
        lifecycleScope.launch { container.settings.fullScreen.collect(::applyFullScreen) }
    }

    // Some phones bring the bars back when the window has its focus again (a dialog, the shade): hidden again.
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyFullScreen((application as OpenToneApp).container.settings.fullScreen.value)
    }

    private fun applyFullScreen(on: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        val bars = WindowInsetsCompat.Type.systemBars()
        if (on) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(bars)
        } else {
            controller.show(bars)
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_NOW_PLAYING, false)) NowPlayingAsked.value = true
        when (val incoming = com.aerouslabs.opentone.share.ShareLink.parseIncoming(intent.data)) {
            is com.aerouslabs.opentone.share.IncomingLink.Song -> com.aerouslabs.opentone.share.ShareLinkBus.offer(incoming.link)
            is com.aerouslabs.opentone.share.IncomingLink.Album -> com.aerouslabs.opentone.share.ShareLinkBus.offerAlbum(incoming.album)
            null -> Unit
        }
        if (packageName.endsWith(".debug") && intent.getStringExtra("opentone.preview") == "morph") {
            setIntent(intent)
            previewMorph()
        }
        // Debug builds: playlist sync checked live against the signed-in account (src/debug/SyncCheck.kt).
        if (packageName.endsWith(".debug")) SyncCheck.handle(intent, (application as OpenToneApp).container, this)
        // Debug builds: Now Playing's light changed to other colours, as a new song would change it, and back to the cover's own the next time, with no song changed.
        if (packageName.endsWith(".debug") && intent.getStringExtra("opentone.preview") == "light") {
            com.aerouslabs.opentone.ui.player.AmbientPreview.turn.intValue++
        }
        // Debug builds: the wave the screen makes as the music goes out to a TV, with no TV.
        if (packageName.endsWith(".debug") && intent.getStringExtra("opentone.preview") == "handoff") {
            com.aerouslabs.opentone.player.cast.CastController.previewHandoff()
        }
        if (packageName.endsWith(".debug")) listeningCheck(intent)
    }

    /**
     * Debug builds: playback set up for a listening check from adb, on the running app. `--es opentone.repeat
     * off|all|one`, `--el opentone.seek <ms>` (counted from the song's end when negative), `--es opentone.play
     * on|off`, applied in that order.
     */
    private fun listeningCheck(intent: android.content.Intent?) {
        if (intent == null) return
        val playback = (application as OpenToneApp).container.playback
        intent.getStringExtra("opentone.repeat")?.let { want ->
            playback.setRepeat(
                when (want) {
                    "one" -> com.aerouslabs.opentone.core.model.RepeatMode.ONE
                    "all" -> com.aerouslabs.opentone.core.model.RepeatMode.ALL
                    else -> com.aerouslabs.opentone.core.model.RepeatMode.OFF
                },
            )
        }
        if (intent.hasExtra("opentone.seek")) {
            val at = intent.getLongExtra("opentone.seek", 0L)
            val duration = playback.state.value.durationMs
            playback.seekTo(if (at < 0 && duration > 0) (duration + at).coerceAtLeast(0) else at.coerceAtLeast(0))
        }
        when (intent.getStringExtra("opentone.play")) {
            "on" -> if (!playback.state.value.isPlaying) playback.toggle()
            "off" -> if (playback.state.value.isPlaying) playback.toggle()
        }
    }

    /** Debug builds: Automix's change of cover from the playing song to the next, over ten seconds. */
    private fun previewMorph() {
        val state = (application as OpenToneApp).container.playback.state.value
        val from = state.current ?: return
        val to = state.queue.getOrNull(state.index + 1) ?: return
        com.aerouslabs.opentone.player.AutomixState.preview(lifecycleScope, from.id.value, to.id.value, 10f)
    }

    override fun onStop() {
        previewJobs?.cancel()
        super.onStop()
    }

    companion object {
        /** An intent's ask to open on Now Playing (the home-screen widget's). */
        const val EXTRA_NOW_PLAYING = "opentone.nowplaying"

        /** Asked to open on Now Playing, and not yet: the navigation host opens it once there's a song to show. */
        val NowPlayingAsked = kotlinx.coroutines.flow.MutableStateFlow(false)
    }
}

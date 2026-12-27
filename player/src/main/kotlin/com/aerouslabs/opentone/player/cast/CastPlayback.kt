package com.aerouslabs.opentone.player.cast

import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.aerouslabs.opentone.shared.cast.CastMedia
import com.aerouslabs.opentone.shared.cast.CastSession
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

interface CastSink {
    fun onRemotePlaybackChanged()
    fun onRemoteRouteChanged()
    fun onRemoteVolumeChanged()
}

/**
 * Coordinates local ExoPlayer queue state with Meld's pure-Kotlin [CastSession] (CastV2 / FCast)
 * and serves active tracks over [CastStreamServer].
 */
class CastPlayback(
    private val context: Context,
    private val scope: CoroutineScope,
    private val http: OkHttpClient,
    private val localPlayer: () -> ExoPlayer?,
    private val resolve: suspend (MediaItem) -> CastSource?,
    private val onReceiverAdvanced: () -> Unit = {},
) {
    var sink: CastSink? = null

    init {
        scope.launch { CastController.volume.drop(1).collect { if (active) sink?.onRemoteVolumeChanged() } }
    }

    var active = false
        private set

    var resumeHereOnEnd = false

    private var session: CastSession? = null
    private var server: CastStreamServer? = null
    private var sessionWatchJob: Job? = null
    private var loadJob: Job? = null

    private var wantsPlay = false
    private var loading = false
    private var finished = false

    private var requestedPositionMs = 0L
    private var requestedAt = 0L
    private var handledEndGen = -1L
    private val mediaGen = AtomicLong(0L)

    private var endPositionMs = 0L
    private var endMediaId: String? = null
    private var endWasPlaying = false
    private val expected = Expected()

    val isPlaying: Boolean
        get() = active && !loading && session?.state?.value?.isPlaying == true

    val playWhenReady: Boolean get() = wantsPlay

    val playbackState: Int
        get() {
            val st = session?.state?.value
            return when {
                loading -> if (wantsPlay) Player.STATE_BUFFERING else Player.STATE_READY
                finished || st?.hasEnded == true -> Player.STATE_ENDED
                st?.isBuffering == true -> if (wantsPlay) Player.STATE_BUFFERING else Player.STATE_READY
                else -> Player.STATE_READY
            }
        }

    val positionMs: Long
        get() {
            val st = session?.state?.value
            return if (st == null || loading || Requested.held(requestedAt, SystemClock.elapsedRealtime())) {
                requestedPositionMs
            } else {
                st.positionMs.coerceAtLeast(0L)
            }
        }

    val durationMs: Long
        get() = session?.state?.value?.durationMs?.takeIf { it > 0L } ?: C.TIME_UNSET

    val deviceVolume: Int
        get() = (CastController.volume.value * 100f).toInt()

    val mediaIdOnTv: String?
        get() = session?.state?.value?.currentMediaId

    fun setVolume(fraction: Float) = CastController.setVolume(fraction)

    fun play() {
        val current = session ?: return
        if (!active) return
        wantsPlay = true
        finished = false
        scope.launch { runCatching { current.play() } }
        sink?.onRemotePlaybackChanged()
    }

    fun pause() {
        val current = session ?: return
        if (!active) return
        wantsPlay = false
        scope.launch { runCatching { current.pause() } }
        sink?.onRemotePlaybackChanged()
    }

    fun seekTo(positionMs: Long) {
        val current = session ?: return
        if (!active) return
        requestedPositionMs = positionMs.coerceAtLeast(0L)
        requestedAt = SystemClock.elapsedRealtime()
        scope.launch { runCatching { current.seekTo(requestedPositionMs) } }
        sink?.onRemotePlaybackChanged()
    }

    fun onSessionBegan(newSession: CastSession, resumed: Boolean) {
        try {
            beginSession(newSession, resumed)
        } catch (t: Throwable) {
            Log.e(TAG, "onSessionBegan threw", t)
            release()
            CastController.note("Couldn't start playing on the TV")
        }
    }

    private fun beginSession(newSession: CastSession, resumed: Boolean) {
        if (active && newSession === session) return
        release()
        val streamServer = CastStreamServer.start(context, http) ?: run {
            CastController.note("Put this phone on the same Wi-Fi as the TV")
            CastController.disconnect(resumeHere = true)
            return
        }
        server = streamServer
        session = newSession
        active = true
        finished = false

        sessionWatchJob = scope.launch {
            newSession.state.collectLatest { st ->
                if (!st.connected) return@collectLatest
                if (Requested.answered(st.positionMs, requestedPositionMs, requestedAt, SystemClock.elapsedRealtime())) {
                    requestedAt = 0L
                }
                loading = st.isBuffering && st.positionMs == 0L && expected.mediaId != null
                if (st.hasEnded && st.mediaGeneration != handledEndGen) {
                    handledEndGen = st.mediaGeneration
                    onReceiverFinished()
                }
                sink?.onRemotePlaybackChanged()
            }
        }

        val player = localPlayer()
        if (player != null) {
            val pos = player.currentPosition.coerceAtLeast(0L)
            val shouldPlay = player.playWhenReady && player.playbackState != Player.STATE_ENDED
            player.pause()
            load(player.currentMediaItem, pos, shouldPlay)
            if (!resumed && player.currentMediaItem != null) CastController.handedOver()
        }
        sink?.onRemoteRouteChanged()
        sink?.onRemotePlaybackChanged()
    }

    fun onSessionEnding() {
        val st = session?.state?.value
        endPositionMs = st?.positionMs?.coerceAtLeast(0L) ?: 0L
        endMediaId = st?.currentMediaId
        endWasPlaying = wantsPlay && (st?.isPlaying == true)
    }

    fun onSessionEnded(error: Int) {
        if (!active) return
        val resume = resumeHereOnEnd && endWasPlaying
        resumeHereOnEnd = false
        release()
        val player = localPlayer()
        if (player != null) {
            val idx = indexOfMediaId(player, endMediaId)
            if (idx != null) player.seekTo(idx, endPositionMs) else player.seekTo(endPositionMs)
            if (player.playbackState == Player.STATE_IDLE && player.mediaItemCount > 0) player.prepare()
            if (resume) player.play()
        }
        Log.i(TAG, "session ended: error=$error resumeHere=$resume")
        sink?.onRemoteRouteChanged()
        sink?.onRemotePlaybackChanged()
    }

    fun onConnectFailed() = CastController.note("Couldn't reach the TV")

    fun release() {
        sessionWatchJob?.cancel()
        sessionWatchJob = null
        loadJob?.cancel()
        loadJob = null
        session = null
        active = false
        loading = false
        wantsPlay = false
        finished = false
        expected.expect(null, 0L, 0L)
        server?.stop()
        server = null
    }

    fun onLocalTransition(item: MediaItem?, @Suppress("UNUSED_PARAMETER") reason: Int) {
        if (!active || item == null) return
        if (item.mediaId == mediaIdOnTv) return
        load(item, 0L, play = true)
    }

    fun onLocalQueueChanged() = Unit

    fun onLocalRepeatChanged(@Suppress("UNUSED_PARAMETER") repeatMode: Int) = Unit

    fun onLocalStartedPlaying(player: Player) {
        if (!active) return
        player.pause()
        play()
    }

    private fun onReceiverFinished() {
        val player = localPlayer() ?: return
        when {
            player.hasNextMediaItem() -> {
                player.seekToNextMediaItem()
                onReceiverAdvanced()
            }
            player.repeatMode == Player.REPEAT_MODE_ALL && player.mediaItemCount > 0 -> player.seekTo(0, 0L)
            else -> {
                wantsPlay = false
                finished = true
            }
        }
    }

    private fun load(item: MediaItem?, positionMs: Long, play: Boolean) {
        val currentSession = session ?: return
        val streamServer = server ?: return
        loadJob?.cancel()
        val gen = mediaGen.incrementAndGet()
        wantsPlay = play
        loading = true
        finished = false
        requestedPositionMs = positionMs
        requestedAt = SystemClock.elapsedRealtime()
        expected.expect(item?.mediaId, requestedAt, LOAD_WAIT_MS)
        sink?.onRemotePlaybackChanged()

        loadJob = scope.launch {
            try {
                if (item == null) {
                    loading = false
                    wantsPlay = false
                    expected.expect(null, 0L, 0L)
                    sink?.onRemotePlaybackChanged()
                    return@launch
                }
                val source = resolve(item) ?: run {
                    loading = false
                    wantsPlay = false
                    expected.expect(null, 0L, 0L)
                    CastController.note("This one can't play on the TV")
                    sink?.onRemotePlaybackChanged()
                    return@launch
                }
                val url = streamServer.publish(source)
                val meta = item.mediaMetadata
                val media = CastMedia(
                    mediaId = item.mediaId,
                    title = meta.title?.toString().orEmpty().ifBlank { "OpenTone" },
                    artist = meta.artist?.toString(),
                    album = meta.albumTitle?.toString(),
                    artworkUrl = meta.artworkUri?.takeIf { it.scheme == "https" }?.toString(),
                    mimeType = source.mimeType,
                    durationMs = meta.durationMs ?: 0L,
                )
                currentSession.load(
                    mediaUrl = url,
                    media = media,
                    positionMs = positionMs,
                    autoplay = play,
                    volume = CastController.volume.value,
                    mediaGeneration = gen,
                )
                delay(180)
                loading = false
                expected.expect(null, 0L, 0L)
                sink?.onRemotePlaybackChanged()
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.e(TAG, "load threw", t)
                loading = false
                wantsPlay = false
                expected.expect(null, 0L, 0L)
                CastController.note("Couldn't start playing on the TV")
                sink?.onRemotePlaybackChanged()
            }
        }
    }

    private fun indexOfMediaId(player: Player, mediaId: String?): Int? {
        if (mediaId == null) return null
        val at = player.currentMediaItemIndex.coerceAtLeast(0)
        return (0 until player.mediaItemCount)
            .filter { player.getMediaItemAt(it).mediaId == mediaId }
            .minByOrNull { kotlin.math.abs(it - at) }
    }

    companion object {
        private const val TAG = "OpenTone cast"
        private const val LOAD_WAIT_MS = 30_000L
        const val REPEAT_OFF = 0
        const val REPEAT_SINGLE = 2

        internal fun receiverRepeat(repeatMode: Int): Int =
            if (repeatMode == Player.REPEAT_MODE_ONE) REPEAT_SINGLE else REPEAT_OFF
    }
}

internal class Expected {
    var mediaId: String? = null
        private set
    private var until = 0L

    fun expect(mediaId: String?, now: Long, forMs: Long) {
        this.mediaId = mediaId
        until = if (mediaId == null) 0L else now + forMs
    }

    fun onTheWay(onTv: String?, idle: Boolean, now: Long): Boolean {
        val wanted = mediaId ?: return false
        if ((onTv == wanted && !idle) || now >= until) {
            mediaId = null
            return false
        }
        return true
    }
}

internal object Requested {
    const val NEAR_MS = 2_000L
    const val LONGEST_MS = 8_000L

    fun held(requestedAt: Long, now: Long): Boolean = requestedAt != 0L && now - requestedAt < LONGEST_MS

    fun answered(reportedMs: Long, requestedMs: Long, requestedAt: Long, now: Long): Boolean =
        requestedAt == 0L || kotlin.math.abs(reportedMs - requestedMs) <= NEAR_MS || now - requestedAt >= LONGEST_MS
}

internal object QueueWindow {
    fun kept(onTv: List<String?>, wanted: List<String>): Int {
        var kept = 0
        while (kept < onTv.size && kept < wanted.size && onTv[kept] == wanted[kept]) kept++
        return kept
    }
}

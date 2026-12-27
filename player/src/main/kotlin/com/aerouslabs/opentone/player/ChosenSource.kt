package com.aerouslabs.opentone.player

import android.content.Context
import android.os.Handler
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.drm.DrmSessionManagerProvider
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.CompositeMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaPeriod
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.upstream.Allocator
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import com.aerouslabs.opentone.core.model.MediaId
import com.aerouslabs.opentone.core.model.Outcome
import com.aerouslabs.opentone.core.model.SourceError
import com.aerouslabs.opentone.core.model.Stream
import com.aerouslabs.opentone.core.model.StreamPurpose
import com.aerouslabs.opentone.shared.youtube.PlaybackFailureClassifier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.IOException

/**
 * How each song in the queue is played, decided when the player gets to it (it prepares a song only
 * as it nears it, so nothing is resolved ahead of need and no address waits to expire):
 *
 * - kept on the phone: its file in the listener's Music folder, or the kept audio in the app's store;
 * - otherwise its stream is asked for, as the song is: an exact copy from one of the listener's own
 *   sources when one has it (lossless, say), or the song's own. A plain file plays as before, through
 *   the cache that finds a kept song by its id; a DASH or HLS manifest (as some sources serve their
 *   Hi-Res copies) plays as one.
 *
 * Every song's audio still goes through the same renderers, so float output, the equaliser's bypass and
 * the measured labels are the same whichever way it came.
 */
@OptIn(UnstableApi::class)
internal class ChosenSources(
    private val context: Context,
    private val env: PlaybackEnvironment,
    private val plain: DefaultMediaSourceFactory,
) : MediaSource.Factory {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var drm: DrmSessionManagerProvider? = null
    private var errors: LoadErrorHandlingPolicy? = MeldLoadErrorHandlingPolicy

    override fun setDrmSessionManagerProvider(drmSessionManagerProvider: DrmSessionManagerProvider): MediaSource.Factory = apply {
        drm = drmSessionManagerProvider
        plain.setDrmSessionManagerProvider(drmSessionManagerProvider)
    }

    override fun setLoadErrorHandlingPolicy(loadErrorHandlingPolicy: LoadErrorHandlingPolicy): MediaSource.Factory = apply {
        errors = loadErrorHandlingPolicy
        plain.setLoadErrorHandlingPolicy(loadErrorHandlingPolicy)
    }

    override fun getSupportedTypes(): IntArray = plain.supportedTypes

    override fun createMediaSource(mediaItem: MediaItem): MediaSource {
        val id = mediaItem.localConfiguration?.uri?.trackId() ?: return plain.createMediaSource(mediaItem)
        return ChosenMediaSource(mediaItem, scope) { choose(id, mediaItem) }
    }

    /** Off the main thread: what this song plays from. */
    private suspend fun choose(id: MediaId, item: MediaItem): MediaSource {
        env.keptFile(id)?.let { file ->
            return ProgressiveMediaSource.Factory(DefaultDataSource.Factory(context))
                .createMediaSource(item.buildUpon().setUri(file).setMimeType(null).build())
        }
        if (AudioStore.keptAsync(context, id)) {
            val offlineCache = CacheDataSource.Factory()
                .setCache(AudioStore.awaitCache(context))
                .setCacheKeyFactory(AudioStore::keyOf)
                .setUpstreamDataSourceFactory(DataSource.Factory { throw IOException("You're offline") })
                .setCacheWriteDataSinkFactory(null)
            return ProgressiveMediaSource.Factory(offlineCache).apply { errors?.let(::setLoadErrorHandlingPolicy) }
                .createMediaSource(item)
        }
        val outcome = when (val first = env.stream(id, StreamPurpose.LISTEN, item.toTrack())) {
            is Outcome.Ok -> first
            is Outcome.Err -> {
                if (first.error is SourceError.Offline || first.error is SourceError.NotFound) {
                    first
                } else {
                    env.invalidate(id)
                    env.stream(id, StreamPurpose.LISTEN, item.toTrack())
                }
            }
        }
        val stream = when (outcome) {
            is Outcome.Ok -> outcome.value
            // Fail fast rather than repeating the full resolution cycle a second time in Resolver.
            is Outcome.Err -> throw IOException(describeError(outcome.error))
        }
        return if (stream.manifest == Stream.Manifest.NONE) plain.createMediaSource(item) else copySource(stream, item)
    }

    private fun describeError(error: SourceError): String = when (error) {
        SourceError.Offline -> "You're offline"
        SourceError.Network -> "The connection dropped"
        is SourceError.RateLimited -> "The music service is busy"
        is SourceError.NotFound -> "This song is no longer available"
        is SourceError.NotPlayable -> "This song can't play right now"
        else -> "This song couldn't be loaded"
    }

    /**
     * A copy's own audio, straight from its address and with its headers: a plain file, or its DASH or
     * HLS manifest. For a song carried over to a copy found mid-song, and for every manifest.
     */
    fun copySource(stream: Stream, item: MediaItem): MediaSource = when (stream.manifest) {
        Stream.Manifest.NONE -> ProgressiveMediaSource.Factory(pieces(stream)).apply { errors?.let(::setLoadErrorHandlingPolicy) }
            .createMediaSource(item.buildUpon().setUri(stream.url).setMimeType(null).build())
        Stream.Manifest.DASH -> DashMediaSource.Factory(pieces(stream)).apply { errors?.let(::setLoadErrorHandlingPolicy) }
            .createMediaSource(item.buildUpon().setUri(stream.url).setMimeType(MimeTypes.APPLICATION_MPD).build())
        Stream.Manifest.HLS -> HlsMediaSource.Factory(pieces(stream)).apply { errors?.let(::setLoadErrorHandlingPolicy) }
            .createMediaSource(item.buildUpon().setUri(stream.url).setMimeType(MimeTypes.APPLICATION_M3U8).build())
    }

    /** A manifest's pieces, fetched with the headers its source asked for. */
    private fun pieces(stream: Stream) = DefaultDataSource.Factory(context, AudioStore.http(env).setDefaultRequestProperties(stream.headers))

    init {
        plain.setLoadErrorHandlingPolicy(MeldLoadErrorHandlingPolicy)
    }
}

/**
 * Migrated from Meld (`PlaybackLoadErrorHandlingPolicy`): retries transient HTTP/network failures
 * and recoverable mid-track errors up to 6 times with exponential backoff while preserving buffered
 * samples cleanly.
 */
@OptIn(UnstableApi::class)
internal object MeldLoadErrorHandlingPolicy : DefaultLoadErrorHandlingPolicy() {
    override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
        val category = PlaybackFailureClassifier.classifyThrowable(loadErrorInfo.exception)
        if (!PlaybackFailureClassifier.isRecoverable(category)) {
            return C.TIME_UNSET
        }
        val attempt = (loadErrorInfo.errorCount - 1).coerceAtLeast(0)
        return (500L shl attempt.coerceAtMost(3)).coerceAtMost(4_000L)
    }

    override fun getMinimumLoadableRetryCount(dataType: Int): Int = 6
}

/**
 * A song whose way of playing is decided only once the player prepares it: [choose] runs then, off
 * the playback thread, and its answer becomes this source's one child. Until then the player holds the
 * song's place in the queue (its own placeholder covers it); a failure is reported where the player
 * looks for one.
 */
@OptIn(UnstableApi::class)
private class ChosenMediaSource(
    private var item: MediaItem,
    private val scope: CoroutineScope,
    private val choose: suspend () -> MediaSource,
) : CompositeMediaSource<Unit>() {
    private var child: MediaSource? = null
    private var failure: IOException? = null
    private var job: Job? = null
    private var handler: Handler? = null
    private var told: Timeline? = null

    override fun getMediaItem(): MediaItem = item

    // The same song told better (its artist found after it started): new words, the same sound.
    override fun canUpdateMediaItem(mediaItem: MediaItem): Boolean =
        mediaItem.mediaId == item.mediaId && mediaItem.localConfiguration?.uri == item.localConfiguration?.uri

    override fun updateMediaItem(mediaItem: MediaItem) {
        item = mediaItem
        told?.let { refreshSourceInfo(Retold(it, item)) }
    }

    override fun prepareSourceInternal(mediaTransferListener: TransferListener?) {
        super.prepareSourceInternal(mediaTransferListener)
        val here = Util.createHandlerForCurrentLooper()
        handler = here
        job = scope.launch {
            val chosen = runCatching { choose() }.onFailure { if (it is CancellationException) throw it }
            here.post {
                if (handler !== here) return@post
                chosen.onSuccess { source ->
                    child = source
                    prepareChildSource(Unit, source)
                }.onFailure { failure = it as? IOException ?: IOException(it.message ?: "This song couldn't be loaded") }
            }
        }
    }

    override fun onChildSourceInfoRefreshed(childSourceId: Unit?, mediaSource: MediaSource, newTimeline: Timeline) {
        told = newTimeline
        refreshSourceInfo(Retold(newTimeline, item))
    }

    override fun createPeriod(id: MediaSource.MediaPeriodId, allocator: Allocator, startPositionUs: Long): MediaPeriod =
        checkNotNull(child) { "asked for a period before the song was chosen" }.createPeriod(id, allocator, startPositionUs)

    override fun releasePeriod(mediaPeriod: MediaPeriod) {
        child?.releasePeriod(mediaPeriod)
    }

    override fun maybeThrowSourceInfoRefreshError() {
        failure?.let { throw it }
        super.maybeThrowSourceInfoRefreshError()
    }

    override fun releaseSourceInternal() {
        job?.cancel()
        job = null
        handler = null
        child = null
        failure = null
        told = null
        super.releaseSourceInternal()
    }
}

/** A song's timeline wearing its item's latest words, over whatever address the copy plays from. */
@OptIn(UnstableApi::class)
private class Retold(timeline: Timeline, private val item: MediaItem) : androidx.media3.exoplayer.source.ForwardingTimeline(timeline) {
    override fun getWindow(windowIndex: Int, window: Window, defaultPositionProjectionUs: Long): Window {
        super.getWindow(windowIndex, window, defaultPositionProjectionUs)
        window.mediaItem = window.mediaItem.buildUpon().setMediaMetadata(item.mediaMetadata).setRequestMetadata(item.requestMetadata).build()
        return window
    }
}

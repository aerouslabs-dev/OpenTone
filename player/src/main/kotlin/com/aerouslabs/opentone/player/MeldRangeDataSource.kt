package com.aerouslabs.opentone.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import com.aerouslabs.opentone.core.model.MediaId
import com.aerouslabs.opentone.core.model.Outcome
import com.aerouslabs.opentone.core.model.SourceError
import com.aerouslabs.opentone.core.model.Stream
import com.aerouslabs.opentone.core.model.StreamPurpose
import com.aerouslabs.opentone.shared.youtube.PlaybackFailureCategory
import com.aerouslabs.opentone.shared.youtube.PlaybackFailureClassifier
import java.io.IOException
import java.io.InterruptedIOException
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.min
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

private val contentRangeRegex = Regex("bytes ([0-9]+)-([0-9]+)/([0-9]+|\\*)")
private const val PROBE_CHUNK_BYTES = 65_536L
private const val STREAM_CHUNK_BYTES = 1_048_576L
private const val MAX_CONCURRENT_CHUNKS = 3
private const val MAX_MEMORY_CHUNKS = 4
private const val PREFETCH_CHUNKS_AHEAD = 3
private const val MAX_URL_RENEWALS = 2
private const val MAX_TRANSIENT_RETRIES = 3

/**
 * Strips sensitive/custom stream headers across CDN redirects (migrated from Meld's
 * `DirectMediaRedirectInterceptor`).
 */
internal object DirectMediaRedirectInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        var request = chain.request()
        var response = chain.proceed(request)
        var hops = 0
        while (response.code in setOf(301, 302, 303, 307, 308) && hops < 5) {
            val location = response.header("Location") ?: break
            val target = request.url.resolve(location) ?: break
            response.close()
            val stripped = Request.Builder()
                .url(target)
                .apply {
                    request.header("Range")?.let { header("Range", it) }
                    request.header("User-Agent")?.let { header("User-Agent", it) }
                }
                .build()
            request = stripped
            response = chain.proceed(request)
            hops++
        }
        return response
    }
}

/**
 * Meld-backed Media3 range DataSource:
 * - Resolves `opentone://track/<id>` via [PlaybackEnvironment.stream] on IO.
 * - Reads instantaneous hits from [DirectPlaybackCache] without `SimpleCache` main-thread locks.
 * - Fetches bounded HTTP range chunks with a 64 KB fast startup probe scaling to 1 MB chunks,
 *   3-chunk async lookahead prefetch, and in-flight chunk deduplication.
 * - Transparently renews HTTP 403 / 401 / 410 expired GoogleVideo URLs mid-track (`renewUrl`) so
 *   long tracks and mid-song transitions never stall with `IllegalStateException`.
 */
@OptIn(UnstableApi::class)
internal class MeldRangeDataSource(
    private val context: Context,
    private val env: PlaybackEnvironment,
    private val purpose: StreamPurpose,
    private val captureToCache: Boolean = true,
) : BaseDataSource(/* isNetwork = */ true) {

    class Factory(
        private val context: Context,
        private val env: PlaybackEnvironment,
        private val purpose: StreamPurpose,
        private val captureToCache: Boolean = true,
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource =
            MeldRangeDataSource(context, env, purpose, captureToCache)
    }

    private val client: OkHttpClient by lazy {
        env.http.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .addInterceptor(DirectMediaRedirectInterceptor)
            .readTimeout(18, TimeUnit.SECONDS)
            .callTimeout(22, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val semaphore = Semaphore(MAX_CONCURRENT_CHUNKS)
    private val inFlightChunks = ConcurrentHashMap<Long, Deferred<ByteArray>>()
    private val chunkLru = object : LinkedHashMap<Long, ByteArray>(MAX_MEMORY_CHUNKS, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, ByteArray>?): Boolean =
            size > MAX_MEMORY_CHUNKS
    }

    @Volatile private var activeUrl: String? = null
    @Volatile private var activeHeaders: Map<String, String> = emptyMap()
    @Volatile private var trackId: MediaId? = null
    @Volatile private var cacheKey: String? = null
    private var openedUri: Uri? = null
    private var cachedFile: RandomAccessFile? = null
    private var capture: DirectPlaybackCache.Capture? = null

    private var position = 0L
    private var bytesRemaining = C.LENGTH_UNSET.toLong()
    private var knownTotalLength = -1L
    private var renewalsLeft = MAX_URL_RENEWALS
    private var opened = false

    override fun open(dataSpec: DataSpec): Long {
        cleanupOpenState()
        openedUri = dataSpec.uri
        position = dataSpec.position.coerceAtLeast(0L)
        renewalsLeft = MAX_URL_RENEWALS

        val id = dataSpec.uri.trackId()
        trackId = id
        var resolvedLength: Long? = null

        if (id != null) {
            val stream = resolveTrackStream(id, forceFresh = false)
            activeUrl = stream.url
            activeHeaders = stream.headers + dataSpec.httpRequestHeaders
            cacheKey = stream.cacheKey
            resolvedLength = stream.contentLength ?: queryClen(stream.url)
        } else {
            activeUrl = dataSpec.uri.toString()
            activeHeaders = dataSpec.httpRequestHeaders
            cacheKey = dataSpec.key ?: "url:${activeUrl.hashCode()}"
            resolvedLength = queryClen(activeUrl!!)
        }

        // Fast local file cache hit (written asynchronously by Meld sequential capture).
        val cached = DirectPlaybackCache.openCachedRandomAccess(context, cacheKey)
        if (cached != null) {
            val fileLen = runCatching { cached.length() }.getOrDefault(0L)
            if (fileLen > 0L && position <= fileLen) {
                cachedFile = cached
                knownTotalLength = fileLen
                val rem = if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
                    min(dataSpec.length, fileLen - position)
                } else {
                    fileLen - position
                }.coerceAtLeast(0L)
                bytesRemaining = rem
                opened = true
                transferInitializing(dataSpec)
                transferStarted(dataSpec)
                return bytesRemaining
            }
            runCatching { cached.close() }
        }

        knownTotalLength = resolvedLength ?: -1L
        if (knownTotalLength <= 0L) {
            // Probe initial chunk so total size & first bytes are warmed immediately.
            val firstChunk = runBlocking(Dispatchers.IO) { fetchChunkWithRecovery(0L, PROBE_CHUNK_BYTES) }
            synchronized(chunkLru) { chunkLru[0L] = firstChunk }
        }

        if (captureToCache && position == 0L && dataSpec.length == C.LENGTH_UNSET.toLong()) {
            capture = DirectPlaybackCache.beginCapture(context, cacheKey, knownTotalLength)
        }

        val total = knownTotalLength
        bytesRemaining = when {
            dataSpec.length != C.LENGTH_UNSET.toLong() && total > 0L ->
                min(dataSpec.length, total - position).coerceAtLeast(0L)
            dataSpec.length != C.LENGTH_UNSET.toLong() -> dataSpec.length
            total > 0L -> (total - position).coerceAtLeast(0L)
            else -> C.LENGTH_UNSET.toLong()
        }

        opened = true
        transferInitializing(dataSpec)
        transferStarted(dataSpec)
        schedulePrefetch(position)
        return bytesRemaining
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT
        val maxRead = if (bytesRemaining == C.LENGTH_UNSET.toLong()) length else min(length.toLong(), bytesRemaining).toInt()
        if (maxRead <= 0) return C.RESULT_END_OF_INPUT

        val local = cachedFile
        if (local != null) {
            val read = runCatching {
                local.seek(position)
                local.read(buffer, offset, maxRead)
            }.getOrElse {
                runCatching { local.close() }
                cachedFile = null
                -1
            }
            if (read > 0) {
                position += read
                if (bytesRemaining != C.LENGTH_UNSET.toLong()) bytesRemaining -= read
                bytesTransferred(read)
                return read
            }
            if (cachedFile != null) return C.RESULT_END_OF_INPUT
        }

        val step = if (position == 0L) PROBE_CHUNK_BYTES else STREAM_CHUNK_BYTES
        val chunkStart = chunkStartFor(position)
        val chunk = try {
            runBlocking(Dispatchers.IO) { getOrFetchChunk(chunkStart, step) }
        } catch (e: InterruptedIOException) {
            throw e
        } catch (t: Throwable) {
            capture?.abort()
            throw (t as? IOException ?: IOException(t.message ?: "Stream read failed", t))
        }

        val inChunkOffset = (position - chunkStart).toInt()
        if (inChunkOffset < 0 || inChunkOffset >= chunk.size) {
            if (knownTotalLength in 1..position) {
                capture?.finishIfComplete()
                return C.RESULT_END_OF_INPUT
            }
            return C.RESULT_END_OF_INPUT
        }

        val toCopy = min(maxRead, chunk.size - inChunkOffset)
        chunk.copyInto(buffer, offset, inChunkOffset, inChunkOffset + toCopy)
        position += toCopy
        if (bytesRemaining != C.LENGTH_UNSET.toLong()) bytesRemaining -= toCopy
        bytesTransferred(toCopy)
        if (knownTotalLength > 0L && position >= knownTotalLength) {
            capture?.finishIfComplete()
        } else {
            schedulePrefetch(position)
        }
        return toCopy
    }

    override fun getUri(): Uri? = openedUri

    override fun close() {
        val wasOpened = opened
        cleanupOpenState()
        if (wasOpened) transferEnded()
    }

    private fun cleanupOpenState() {
        opened = false
        capture?.finishIfComplete()
        capture = null
        runCatching { cachedFile?.close() }
        cachedFile = null
        inFlightChunks.values.forEach { it.cancel() }
        inFlightChunks.clear()
        synchronized(chunkLru) { chunkLru.clear() }
        openedUri = null
    }

    private fun chunkStartFor(pos: Long): Long =
        if (pos < PROBE_CHUNK_BYTES) 0L else PROBE_CHUNK_BYTES + ((pos - PROBE_CHUNK_BYTES) / STREAM_CHUNK_BYTES) * STREAM_CHUNK_BYTES

    private fun chunkSpanFor(start: Long): Long =
        if (start == 0L) PROBE_CHUNK_BYTES else STREAM_CHUNK_BYTES

    private fun schedulePrefetch(currentPos: Long) {
        if (knownTotalLength > 0L && currentPos >= knownTotalLength) return
        var cursor = chunkStartFor(currentPos)
        repeat(PREFETCH_CHUNKS_AHEAD) {
            cursor += chunkSpanFor(cursor)
            if (knownTotalLength > 0L && cursor >= knownTotalLength) return
            val cached = synchronized(chunkLru) { chunkLru.containsKey(cursor) }
            if (!cached && !inFlightChunks.containsKey(cursor)) {
                val targetStart = cursor
                val span = chunkSpanFor(targetStart)
                ioScope.launch {
                    runCatching { getOrFetchChunk(targetStart, span) }
                }
            }
        }
    }

    private suspend fun getOrFetchChunk(start: Long, span: Long): ByteArray {
        synchronized(chunkLru) { chunkLru[start] }?.let { return it }
        val deferred = inFlightChunks.computeIfAbsent(start) {
            ioScope.async {
                try {
                    val bytes = fetchChunkWithRecovery(start, span)
                    synchronized(chunkLru) { chunkLru[start] = bytes }
                    capture?.append(start, bytes, bytes.size)
                    bytes
                } finally {
                    inFlightChunks.remove(start)
                }
            }
        }
        return deferred.await()
    }

    private suspend fun fetchChunkWithRecovery(start: Long, span: Long): ByteArray {
        var attempt = 0
        var lastError: Throwable? = null
        while (attempt < MAX_TRANSIENT_RETRIES) {
            val url = activeUrl ?: throw IOException("Stream URL missing")
            val headers = activeHeaders
            val end = if (knownTotalLength > 0L) min(start + span - 1L, knownTotalLength - 1L) else start + span - 1L
            if (knownTotalLength > 0L && start >= knownTotalLength) return ByteArray(0)

            try {
                return semaphore.withPermit {
                    val reqBuilder = Request.Builder()
                        .url(url)
                        .header("Range", "bytes=$start-$end")
                    headers.forEach { (k, v) ->
                        if (!k.equals("Range", ignoreCase = true)) reqBuilder.header(k, v)
                    }
                    client.newCall(reqBuilder.build()).execute().use { response ->
                        val code = response.code
                        if (code == 403 || code == 401 || code == 410) {
                            throw HttpExpiredException(code)
                        }
                        if (code == 416) {
                            return@withPermit ByteArray(0)
                        }
                        if (!response.isSuccessful) {
                            throw HttpStatusException(code)
                        }
                        response.header("Content-Range")?.let { cr ->
                            contentRangeRegex.matchEntire(cr.trim())?.groupValues?.getOrNull(3)?.toLongOrNull()?.let { total ->
                                if (total > 0L) knownTotalLength = total
                            }
                        }
                        if (knownTotalLength <= 0L && start == 0L) {
                            queryClen(url)?.let { if (it > 0L) knownTotalLength = it }
                        }
                        response.body?.bytes() ?: ByteArray(0)
                    }
                }
            } catch (expired: HttpExpiredException) {
                lastError = expired
                val id = trackId
                if (id != null && renewalsLeft > 0) {
                    renewalsLeft--
                    val renewed = runCatching { resolveTrackStream(id, forceFresh = true) }.getOrNull()
                    if (renewed != null) {
                        activeUrl = renewed.url
                        activeHeaders = renewed.headers
                        cacheKey = renewed.cacheKey
                        attempt++
                        continue
                    }
                }
                throw IOException("Stream expired (${expired.code})", expired)
            } catch (status: HttpStatusException) {
                lastError = status
                val category = PlaybackFailureClassifier.classifyHttpStatus(status.code)
                if (!PlaybackFailureClassifier.isRecoverable(category)) {
                    throw IOException("HTTP ${status.code}", status)
                }
                delay(200L * (1 shl attempt))
                attempt++
            } catch (io: InterruptedIOException) {
                throw io
            } catch (io: IOException) {
                lastError = io
                delay(200L * (1 shl attempt))
                attempt++
            }
        }
        throw (lastError as? IOException ?: IOException(lastError?.message ?: "Stream chunk failed", lastError))
    }

    private fun resolveTrackStream(id: MediaId, forceFresh: Boolean): Stream = runBlocking(Dispatchers.IO) {
        if (forceFresh) {
            env.invalidate(id)
            DirectPlaybackCache.evict(context, cacheKey ?: id.value)
        }
        val first = env.stream(id, purpose, null)
        when (first) {
            is Outcome.Ok -> first.value
            is Outcome.Err -> {
                if (!forceFresh && first.error !is SourceError.Offline && first.error !is SourceError.NotFound) {
                    env.invalidate(id)
                    when (val second = env.stream(id, purpose, null)) {
                        is Outcome.Ok -> second.value
                        is Outcome.Err -> throw IOException(describeError(second.error))
                    }
                } else {
                    throw IOException(describeError(first.error))
                }
            }
        }
    }

    private fun describeError(error: SourceError): String = when (error) {
        SourceError.Offline -> "You're offline"
        SourceError.Network -> "The connection dropped"
        is SourceError.RateLimited -> "The music service is busy"
        is SourceError.NotFound -> "This song is no longer available"
        is SourceError.NotPlayable -> "This song can't play right now"
        else -> "This song couldn't be loaded"
    }

    private fun queryClen(url: String): Long? =
        Uri.parse(url).getQueryParameter("clen")?.toLongOrNull()

    private class HttpExpiredException(val code: Int) : IOException("HTTP $code")
    private class HttpStatusException(val code: Int) : IOException("HTTP $code")
}

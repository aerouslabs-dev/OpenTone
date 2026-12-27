package com.aerouslabs.opentone.shared.cast

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Pure-Kotlin FCast TCP sender migrated from Meld (`FcastSession`).
 */
class FcastSession(
    private val scope: CoroutineScope,
    private val socketOpener: CastSocketOpener,
    private val host: String,
    private val port: Int,
) : CastSession {
    private val json = Json { ignoreUnknownKeys = true }
    private val closed = AtomicBoolean(false)
    private val writeLock = Any()
    private val generation = AtomicLong(0L)

    @Volatile private var socket: CastSocket? = null
    @Volatile private var readerJob: Job? = null
    @Volatile private var heartbeatJob: Job? = null

    private val _state = MutableStateFlow(CastSessionState())
    override val state: StateFlow<CastSessionState> = _state.asStateFlow()

    override suspend fun connect(): Boolean = withContext(Dispatchers.IO) {
        if (closed.get()) return@withContext false
        runCatching {
            val opened = socketOpener.open(host, port, tls = false, connectTimeoutMs = 5_000, readTimeoutMs = 35_000)
            socket = opened
            startReader(opened)
            startHeartbeat()
            _state.value = _state.value.copy(connected = true)
            true
        }.getOrElse {
            close()
            false
        }
    }

    override suspend fun load(
        mediaUrl: String,
        media: CastMedia,
        positionMs: Long,
        autoplay: Boolean,
        volume: Float,
        mediaGeneration: Long,
    ) {
        generation.set(mediaGeneration)
        withContext(Dispatchers.IO) {
            val payload = buildJsonObject {
                put("container", media.mimeType.substringBefore(';').trim().ifBlank { "audio/mp4" })
                put("url", mediaUrl)
                put("time", positionMs.coerceAtLeast(0L) / 1000.0)
                put("speed", if (autoplay) 1.0 else 0.0)
                put("metadata", buildJsonObject {
                    put("type", 0)
                    put("title", media.title)
                    media.artworkUrl?.let { put("thumbnailUrl", it) }
                })
            }
            _state.value = _state.value.copy(
                connected = true,
                isPlaying = autoplay,
                isBuffering = autoplay,
                positionMs = positionMs,
                durationMs = media.durationMs,
                hasEnded = false,
                mediaGeneration = mediaGeneration,
                currentMediaId = media.mediaId,
            )
            sendPacket(OP_PLAY, payload.toString())
            if (!autoplay) sendPacket(OP_PAUSE, null)
        }
    }

    override suspend fun play() = withContext(Dispatchers.IO) { sendPacket(OP_RESUME, null) }

    override suspend fun pause() = withContext(Dispatchers.IO) { sendPacket(OP_PAUSE, null) }

    override suspend fun seekTo(positionMs: Long) {
        withContext(Dispatchers.IO) {
            val payload = buildJsonObject { put("time", positionMs.coerceAtLeast(0L) / 1000.0) }
            _state.value = _state.value.copy(positionMs = positionMs.coerceAtLeast(0L))
            sendPacket(OP_SEEK, payload.toString())
        }
    }

    override suspend fun setVolume(volume: Float) {
        withContext(Dispatchers.IO) {
            val clamped = volume.coerceIn(0f, 1f)
            val payload = buildJsonObject { put("volume", clamped.toDouble()) }
            _state.value = _state.value.copy(volume = clamped)
            sendPacket(OP_SET_VOLUME, payload.toString())
        }
    }

    override suspend fun stop() = withContext(Dispatchers.IO) { sendPacket(OP_STOP, null) }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        readerJob?.cancel()
        heartbeatJob?.cancel()
        runCatching { socket?.close() }
        socket = null
        _state.value = _state.value.copy(connected = false, isPlaying = false)
    }

    private fun startHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch(Dispatchers.IO) {
            while (isActive && !closed.get()) {
                delay(5_000)
                runCatching { sendPacket(OP_PING, null) }.onFailure { close() }
            }
        }
    }

    private fun startReader(opened: CastSocket) {
        readerJob?.cancel()
        readerJob = scope.launch(Dispatchers.IO) {
            runCatching {
                while (isActive && !closed.get()) {
                    val size = readCastFrameSize(opened, littleEndian = true) ?: break
                    if (size <= 0 || size > MAX_CAST_MESSAGE_SIZE) break
                    val frame = opened.readUpTo(size)
                    if (frame.size != size) break
                    val opcode = frame[0].toInt() and 0xFF
                    val body = if (frame.size > 1) frame.decodeToString(1, frame.size) else null
                    handlePacket(opcode, body)
                }
            }
            close()
        }
    }

    private fun handlePacket(opcode: Int, body: String?) {
        when (opcode) {
            OP_PING -> runCatching { sendPacket(OP_PONG, null) }
            OP_PLAYBACK_UPDATE -> {
                val obj = body?.let { runCatching { json.parseToJsonElement(it) as? JsonObject }.getOrNull() } ?: return
                val playState = obj["state"]?.jsonPrimitive?.intOrNull ?: 0
                val timeMs = ((obj["time"]?.jsonPrimitive?.doubleOrNull ?: 0.0) * 1000.0).toLong().coerceAtLeast(0L)
                val durMs = ((obj["duration"]?.jsonPrimitive?.doubleOrNull ?: 0.0) * 1000.0).toLong()
                    .takeIf { it > 0L } ?: _state.value.durationMs
                _state.value = _state.value.copy(
                    connected = true,
                    isPlaying = playState == 1,
                    isBuffering = false,
                    positionMs = timeMs,
                    durationMs = durMs,
                    hasEnded = playState == 0 && _state.value.isPlaying,
                )
            }
            OP_VOLUME_UPDATE -> {
                val obj = body?.let { runCatching { json.parseToJsonElement(it) as? JsonObject }.getOrNull() } ?: return
                val vol = obj["volume"]?.jsonPrimitive?.doubleOrNull?.toFloat() ?: return
                _state.value = _state.value.copy(volume = vol.coerceIn(0f, 1f))
            }
        }
    }

    private fun sendPacket(opcode: Int, jsonBody: String?) {
        val current = socket ?: return
        val bodyBytes = jsonBody?.encodeToByteArray() ?: ByteArray(0)
        val header = castFrameHeader(1 + bodyBytes.size, littleEndian = true)
        val packet = ByteArray(header.size + 1 + bodyBytes.size)
        header.copyInto(packet, 0)
        packet[header.size] = opcode.toByte()
        if (bodyBytes.isNotEmpty()) bodyBytes.copyInto(packet, header.size + 1)
        synchronized(writeLock) {
            current.write(packet)
        }
    }

    private companion object {
        const val OP_PLAY = 1
        const val OP_PAUSE = 2
        const val OP_RESUME = 3
        const val OP_STOP = 4
        const val OP_SEEK = 5
        const val OP_PLAYBACK_UPDATE = 6
        const val OP_VOLUME_UPDATE = 7
        const val OP_SET_VOLUME = 8
        const val OP_PING = 11
        const val OP_PONG = 12
    }
}

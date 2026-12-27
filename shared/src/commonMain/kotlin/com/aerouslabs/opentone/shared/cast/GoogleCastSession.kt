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
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.random.Random

/**
 * Pure-Kotlin CastV2 TLS+Protobuf sender migrated from Meld (`GoogleCastSession`).
 * Connects directly to Chromecast / Google TV devices discovered over mDNS without Google Play Services.
 */
class GoogleCastSession(
    private val scope: CoroutineScope,
    private val socketOpener: CastSocketOpener,
    private val host: String,
    private val port: Int,
) : CastSession {
    private val json = Json { ignoreUnknownKeys = true }
    private val sourceId = "sender-${Random.nextInt().toUInt()}"
    private val requestIds = AtomicInteger(1)
    private val closed = AtomicBoolean(false)
    private val writeLock = Any()

    @Volatile private var socket: CastSocket? = null
    @Volatile private var transportId: String? = null
    @Volatile private var mediaSessionId: Int? = null
    @Volatile private var readerJob: Job? = null
    @Volatile private var heartbeatJob: Job? = null
    private val pendingGeneration = AtomicLong(0L)

    private val _state = MutableStateFlow(CastSessionState())
    override val state: StateFlow<CastSessionState> = _state.asStateFlow()

    override suspend fun connect(): Boolean = withContext(Dispatchers.IO) {
        if (closed.get()) return@withContext false
        runCatching {
            val opened = socketOpener.open(host, port, tls = true, connectTimeoutMs = 5_000, readTimeoutMs = 35_000)
            socket = opened
            sendMessage("receiver-0", NS_CONNECTION, """{"type":"CONNECT","origin":{}}""")
            sendMessage("receiver-0", NS_RECEIVER, """{"type":"GET_STATUS","requestId":${requestIds.getAndIncrement()}}""")
            sendMessage(
                "receiver-0",
                NS_RECEIVER,
                """{"type":"LAUNCH","appId":"CC1AD845","requestId":${requestIds.getAndIncrement()}}""",
            )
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
        pendingGeneration.set(mediaGeneration)
        withContext(Dispatchers.IO) {
            val dest = awaitTransportId() ?: "receiver-0"
            if (dest != "receiver-0") {
                sendMessage(dest, NS_CONNECTION, """{"type":"CONNECT","origin":{}}""")
            }
            val metadataJson = buildJsonObject {
                put("metadataType", 3)
                put("title", media.title)
                media.artist?.takeIf { it.isNotBlank() }?.let { put("artist", it) }
                media.album?.takeIf { it.isNotBlank() }?.let { put("albumName", it) }
                media.artworkUrl?.takeIf { it.isNotBlank() }?.let { url ->
                    put("images", buildJsonArray { add(buildJsonObject { put("url", url) }) })
                }
            }
            val loadPayload = buildJsonObject {
                put("type", "LOAD")
                put("requestId", requestIds.getAndIncrement())
                put("autoplay", autoplay)
                put("currentTime", positionMs.coerceAtLeast(0L) / 1000.0)
                put(
                    "media",
                    buildJsonObject {
                        put("contentId", mediaUrl)
                        put("streamType", "BUFFERED")
                        put("contentType", media.mimeType.substringBefore(';').trim().ifBlank { "audio/mp4" })
                        if (media.durationMs > 0L) put("duration", media.durationMs / 1000.0)
                        put("metadata", metadataJson)
                    },
                )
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
            sendMessage(dest, NS_MEDIA, loadPayload.toString())
        }
    }

    override suspend fun play() = sendMediaCommand("PLAY")

    override suspend fun pause() = sendMediaCommand("PAUSE")

    override suspend fun seekTo(positionMs: Long) {
        withContext(Dispatchers.IO) {
            val dest = transportId ?: return@withContext
            val sid = mediaSessionId ?: return@withContext
            val payload = buildJsonObject {
                put("type", "SEEK")
                put("requestId", requestIds.getAndIncrement())
                put("mediaSessionId", sid)
                put("currentTime", positionMs.coerceAtLeast(0L) / 1000.0)
            }
            _state.value = _state.value.copy(positionMs = positionMs.coerceAtLeast(0L))
            sendMessage(dest, NS_MEDIA, payload.toString())
        }
    }

    override suspend fun setVolume(volume: Float) {
        withContext(Dispatchers.IO) {
            val clamped = volume.coerceIn(0f, 1f)
            val payload = buildJsonObject {
                put("type", "SET_VOLUME")
                put("requestId", requestIds.getAndIncrement())
                put("volume", buildJsonObject { put("level", clamped.toDouble()); put("muted", false) })
            }
            _state.value = _state.value.copy(volume = clamped)
            sendMessage("receiver-0", NS_RECEIVER, payload.toString())
        }
    }

    override suspend fun stop() = sendMediaCommand("STOP")

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        readerJob?.cancel()
        heartbeatJob?.cancel()
        runCatching { socket?.close() }
        socket = null
        _state.value = _state.value.copy(connected = false, isPlaying = false)
    }

    private suspend fun sendMediaCommand(type: String) {
        withContext(Dispatchers.IO) {
            val dest = transportId ?: return@withContext
            val sid = mediaSessionId ?: return@withContext
            val payload = buildJsonObject {
                put("type", type)
                put("requestId", requestIds.getAndIncrement())
                put("mediaSessionId", sid)
            }
            sendMessage(dest, NS_MEDIA, payload.toString())
        }
    }

    private suspend fun awaitTransportId(): String? {
        repeat(30) {
            transportId?.let { return it }
            if (closed.get()) return null
            delay(100)
        }
        return transportId
    }

    private fun startHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch(Dispatchers.IO) {
            while (isActive && !closed.get()) {
                delay(5_000)
                runCatching {
                    sendMessage("receiver-0", NS_HEARTBEAT, """{"type":"PING"}""")
                }.onFailure { close() }
            }
        }
    }

    private fun startReader(opened: CastSocket) {
        readerJob?.cancel()
        readerJob = scope.launch(Dispatchers.IO) {
            runCatching {
                while (isActive && !closed.get()) {
                    val frameSize = readCastFrameSize(opened, littleEndian = false) ?: break
                    if (frameSize <= 0 || frameSize > MAX_CAST_MESSAGE_SIZE) break
                    val frame = opened.readUpTo(frameSize)
                    if (frame.size != frameSize) break
                    handleIncoming(decodeCastWireMessage(frame))
                }
            }
            close()
        }
    }

    private fun handleIncoming(msg: CastWireMessage) {
        if (msg.payload.isBlank()) return
        val root = runCatching { json.parseToJsonElement(msg.payload) as? JsonObject }.getOrNull() ?: return
        val type = root["type"]?.jsonPrimitive?.contentOrNull ?: return
        when (type) {
            "PING" -> runCatching { sendMessage("receiver-0", NS_HEARTBEAT, """{"type":"PONG"}""") }
            "RECEIVER_STATUS" -> {
                val status = root["status"]?.jsonObject ?: return
                val level = status["volume"]?.jsonObject?.get("level")?.jsonPrimitive?.doubleOrNull?.toFloat()
                val app = status["applications"]?.jsonArray?.firstOrNull()?.jsonObject
                app?.get("transportId")?.jsonPrimitive?.contentOrNull?.let { transportId = it }
                if (level != null) {
                    _state.value = _state.value.copy(volume = level.coerceIn(0f, 1f))
                }
            }
            "MEDIA_STATUS" -> {
                val first = root["status"]?.jsonArray?.firstOrNull()?.jsonObject ?: return
                first["mediaSessionId"]?.jsonPrimitive?.intOrNull?.let { mediaSessionId = it }
                val playerState = first["playerState"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val idleReason = first["idleReason"]?.jsonPrimitive?.contentOrNull
                val posMs = ((first["currentTime"]?.jsonPrimitive?.doubleOrNull ?: 0.0) * 1000.0).toLong().coerceAtLeast(0L)
                val durMs = ((first["media"]?.jsonObject?.get("duration")?.jsonPrimitive?.doubleOrNull ?: 0.0) * 1000.0)
                    .toLong()
                    .takeIf { it > 0L } ?: _state.value.durationMs
                _state.value = _state.value.copy(
                    connected = true,
                    isPlaying = playerState == "PLAYING" || playerState == "BUFFERING",
                    isBuffering = playerState == "BUFFERING" || playerState == "LOADING",
                    positionMs = posMs,
                    durationMs = durMs,
                    hasEnded = playerState == "IDLE" && idleReason == "FINISHED",
                    mediaGeneration = pendingGeneration.get(),
                )
            }
            "CLOSE" -> close()
        }
    }

    private fun sendMessage(destinationId: String, namespace: String, payload: String) {
        val current = socket ?: return
        val wire = encodeCastWireMessage(CastWireMessage(sourceId, destinationId, namespace, payload))
        val packet = castFrameHeader(wire.size, littleEndian = false) + wire
        synchronized(writeLock) {
            current.write(packet)
        }
    }

    private companion object {
        const val NS_CONNECTION = "urn:x-cast:com.google.cast.tp.connection"
        const val NS_HEARTBEAT = "urn:x-cast:com.google.cast.tp.heartbeat"
        const val NS_RECEIVER = "urn:x-cast:com.google.cast.receiver"
        const val NS_MEDIA = "urn:x-cast:com.google.cast.media"
    }
}

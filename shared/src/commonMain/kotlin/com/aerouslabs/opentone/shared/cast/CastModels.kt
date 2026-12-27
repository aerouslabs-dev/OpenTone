package com.aerouslabs.opentone.shared.cast

import kotlinx.coroutines.flow.StateFlow

enum class CastProtocol {
    GOOGLE_CAST,
    FCAST,
}

data class CastDeviceInfo(
    val id: String,
    val name: String,
    val protocol: CastProtocol,
    val host: String,
    val port: Int,
    val modelName: String? = null,
)

enum class CastError {
    DISCOVERY_FAILED,
    NO_MEDIA,
    UNSUPPORTED_STREAM,
    CONNECTION_FAILED,
    PLAYBACK_FAILED,
    STREAM_PORT_UNAVAILABLE,
    STREAM_UNREACHABLE,
}

data class CastMedia(
    val mediaId: String,
    val title: String,
    val artist: String? = null,
    val album: String? = null,
    val artworkUrl: String? = null,
    val mimeType: String = "audio/mp4",
    val durationMs: Long = 0L,
)

data class CastSessionState(
    val connected: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val volume: Float = 1f,
    val hasEnded: Boolean = false,
    val mediaGeneration: Long = 0L,
    val currentMediaId: String? = null,
)

interface MdnsCastDiscovery {
    fun start(
        onDeviceFound: (CastDeviceInfo) -> Unit,
        onDeviceLost: (String) -> Unit,
        onError: (CastError) -> Unit,
    )

    fun stop()
}

fun mdnsCastDeviceId(protocol: CastProtocol, serviceName: String): String =
    "${protocol.name.lowercase()}:$serviceName"

interface CastSession {
    val state: StateFlow<CastSessionState>

    suspend fun connect(): Boolean

    suspend fun load(
        mediaUrl: String,
        media: CastMedia,
        positionMs: Long,
        autoplay: Boolean,
        volume: Float,
        mediaGeneration: Long,
    )

    suspend fun play()

    suspend fun pause()

    suspend fun seekTo(positionMs: Long)

    suspend fun setVolume(volume: Float)

    suspend fun stop()

    fun close()
}

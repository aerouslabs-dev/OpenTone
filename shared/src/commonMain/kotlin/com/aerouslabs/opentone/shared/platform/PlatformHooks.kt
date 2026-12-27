package com.aerouslabs.opentone.shared.platform

/**
 * Multiplatform configuration & native platform bridge contracts shared by Android and iOS targets.
 * Adapted for OpenTone 5.x's Android + iOS multiplatform core.
 */
data class SharedAppConfig(
    val packageId: String = "com.aerouslabs.opentone",
    val versionName: String = "6.0.0",
    val organization: String = "Aerous Labs",
    val author: String = "Ahnaf Islam Rafi",
    val brandPrimaryHex: Long = 0xFF0B9A8E,
    val brandNavyHex: Long = 0xFF0B1A2E,
    val brandAquaHex: Long = 0xFFD2F1EE,
)

enum class TargetPlatform {
    ANDROID,
    IOS,
}

interface PlatformAudioHooks {
    val platform: TargetPlatform
    fun configureAudioSession(sampleRateHz: Int, losslessPreferred: Boolean)
    fun setPreferredRouteName(routeName: String?)
    fun onTrackMetadataChanged(
        mediaId: String,
        title: String,
        artist: String,
        artworkUrl: String?,
        durationMs: Long,
    )
    fun onPlaybackPositionChanged(positionMs: Long, isPlaying: Boolean)
}

interface PlatformCastBridge {
    fun startDiscovery(onDiscovered: (id: String, name: String, protocol: String) -> Unit)
    fun stopDiscovery()
}

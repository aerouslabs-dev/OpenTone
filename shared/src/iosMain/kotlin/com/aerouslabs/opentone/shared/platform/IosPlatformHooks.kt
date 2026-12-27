package com.aerouslabs.opentone.shared.platform

/**
 * iOS target hooks for OpenTone's KMP shared core (`AVAudioSession` / `AVPlayer` + `NWBrowser` discovery).
 */
class IosPlatformAudioHooks(
    private val delegate: IosAudioBridgeDelegate? = null,
) : PlatformAudioHooks {
    override val platform: TargetPlatform = TargetPlatform.IOS

    override fun configureAudioSession(sampleRateHz: Int, losslessPreferred: Boolean) {
        delegate?.configureAudioSession(sampleRateHz, losslessPreferred)
    }

    override fun setPreferredRouteName(routeName: String?) {
        delegate?.selectRoute(routeName)
    }

    override fun onTrackMetadataChanged(
        mediaId: String,
        title: String,
        artist: String,
        artworkUrl: String?,
        durationMs: Long,
    ) {
        delegate?.updateNowPlayingInfo(mediaId, title, artist, artworkUrl, durationMs)
    }

    override fun onPlaybackPositionChanged(positionMs: Long, isPlaying: Boolean) {
        delegate?.updatePlaybackRate(positionMs, isPlaying)
    }
}

interface IosAudioBridgeDelegate {
    fun configureAudioSession(sampleRateHz: Int, losslessPreferred: Boolean)
    fun selectRoute(routeName: String?)
    fun updateNowPlayingInfo(mediaId: String, title: String, artist: String, artworkUrl: String?, durationMs: Long)
    fun updatePlaybackRate(positionMs: Long, isPlaying: Boolean)
}

interface IosMdnsBrowserDelegate : PlatformCastBridge

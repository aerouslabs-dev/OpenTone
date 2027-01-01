package com.aerouslabs.opentone.desktop.audio

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.StringArray
import com.sun.jna.Structure
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

private interface LibVlc : Library {
    fun libvlc_new(argc: Int, argv: StringArray?): Pointer?
    fun libvlc_release(instance: Pointer)
    fun libvlc_media_new_location(instance: Pointer, mrl: String): Pointer?
    fun libvlc_media_add_option(media: Pointer, options: String)
    fun libvlc_media_release(media: Pointer)
    fun libvlc_media_player_new_from_media(media: Pointer): Pointer?
    fun libvlc_media_player_set_media(player: Pointer, media: Pointer)
    fun libvlc_media_player_play(player: Pointer): Int
    fun libvlc_media_player_set_pause(player: Pointer, doPause: Int)
    fun libvlc_media_player_stop(player: Pointer)
    fun libvlc_media_player_release(player: Pointer)
    fun libvlc_media_player_is_playing(player: Pointer): Int
    fun libvlc_media_player_get_state(player: Pointer): Int
    fun libvlc_media_player_get_time(player: Pointer): Long
    fun libvlc_media_player_get_length(player: Pointer): Long
    fun libvlc_media_player_set_time(player: Pointer, timeMs: Long)
    fun libvlc_audio_set_volume(player: Pointer, volume: Int): Int
    fun libvlc_audio_equalizer_new(): Pointer?
    fun libvlc_audio_equalizer_release(eq: Pointer)
    fun libvlc_audio_equalizer_set_preamp(eq: Pointer, preamp: Float): Int
    fun libvlc_audio_equalizer_get_preamp(eq: Pointer): Float
    fun libvlc_audio_equalizer_set_amp_at_index(eq: Pointer, amp: Float, bandIndex: Int): Int
    fun libvlc_media_player_set_equalizer(player: Pointer, eq: Pointer?): Int
    fun libvlc_audio_output_device_enum(player: Pointer): LibVlcAudioDevice?
    fun libvlc_audio_output_device_list_release(list: LibVlcAudioDevice?)
    fun libvlc_audio_output_device_set(player: Pointer, module: String?, deviceId: String)
}

@Structure.FieldOrder("next", "device", "description")
open class LibVlcAudioDevice : Structure() {
    @JvmField var next: LibVlcAudioDevice.ByReference? = null
    @JvmField var device: String? = null
    @JvmField var description: String? = null
    class ByReference : LibVlcAudioDevice(), Structure.ByReference
}

/** Computes libVLC preamp gain (12 dB for Flat to match bypassed loudness, minus largest boost to prevent clipping). */
fun computeVlcEqPreampDb(bandsDb: List<Float>): Float {
    val maxPositive = bandsDb.maxOrNull()?.let { if (it > 0f) it else 0f } ?: 0f
    return (12f - maxPositive).coerceIn(-20f, 12f)
}

/** Computes UI-displayed preamp offset (0.0 dB for Flat, negative dB when bands are boosted). */
fun computeSafeEqPreampDb(bandsDb: List<Float>): Float {
    val maxPositive = bandsDb.maxOrNull() ?: 0f
    return if (maxPositive <= 0f) 0f else (-maxPositive).coerceIn(-12f, 0f)
}

/**
 * Fallback audio engine backed by system-installed VLC (libvlc.dll / libvlc.so)
 * when libmpv (mpv-2.dll) is not bundled or installed on PATH.
 */
class VlcAudioEngine : DesktopAudioEngine {
    private val _state = MutableStateFlow(EnginePlaybackState(engineName = "libvlc"))
    override val state: StateFlow<EnginePlaybackState> = _state.asStateFlow()

    private val vlc: LibVlc?
    private val instance: Pointer?
    private var player: Pointer? = null
    private var equalizer: Pointer? = null
    private var eqEnabled: Boolean = false
    private var eqBandsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f)
    private var selectedOutputDeviceId: String = ""
    private var wasPlayingOrActive: Boolean = false
    private var completionReported: Boolean = false

    init {
        val lib = loadLibVlc()
        if (lib == null) {
            vlc = null
            instance = null
            _state.update {
                it.copy(
                    engineAvailable = false,
                    errorMessage = "Audio unavailable — add mpv-2.dll or install VLC to play",
                )
            }
        } else {
            val inst = runCatching {
                val args = arrayOf("--no-video", "--quiet", "--no-xlib")
                lib.libvlc_new(args.size, StringArray(args))
            }.getOrNull()
            if (inst == null) {
                vlc = null
                instance = null
                _state.update { it.copy(engineAvailable = false, errorMessage = "Could not start VLC audio engine") }
            } else {
                vlc = lib
                instance = inst
                _state.update { it.copy(engineAvailable = true, engineName = "libvlc", errorMessage = null) }
            }
        }
    }

    override fun loadAndPlay(url: String, headers: Map<String, String>) {
        val lib = vlc ?: return
        val inst = instance ?: return
        val media = lib.libvlc_media_new_location(inst, url)
        if (media == null) {
            _state.update { it.copy(errorMessage = "Could not open stream URL", isPlaying = false) }
            return
        }
        try {
            val ua = headers.entries.firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }?.value
            if (!ua.isNullOrBlank()) {
                lib.libvlc_media_add_option(media, ":http-user-agent=$ua")
            }
            val currentPlayer = player
            if (currentPlayer == null) {
                player = lib.libvlc_media_player_new_from_media(media)
            } else {
                lib.libvlc_media_player_stop(currentPlayer)
                lib.libvlc_media_player_set_media(currentPlayer, media)
            }
        } finally {
            lib.libvlc_media_release(media)
        }
        val activePlayer = player ?: run {
            _state.update { it.copy(errorMessage = "Could not create VLC player", isPlaying = false) }
            return
        }
        lib.libvlc_audio_set_volume(activePlayer, _state.value.volumePercent.coerceIn(0, 100))
        if (selectedOutputDeviceId.isNotBlank()) {
            runCatching { lib.libvlc_audio_output_device_set(activePlayer, null, selectedOutputDeviceId) }
        }
        applyEqualizer(lib, activePlayer)
        wasPlayingOrActive = false
        completionReported = false
        val rc = lib.libvlc_media_player_play(activePlayer)
        if (rc < 0) {
            _state.update { it.copy(errorMessage = "VLC playback failed ($rc)", isPlaying = false) }
        } else {
            _state.update { it.copy(isPlaying = true, isBuffering = true, positionMs = 0L, errorMessage = null) }
        }
    }

    override fun setPaused(paused: Boolean) {
        val lib = vlc ?: return
        val p = player ?: return
        lib.libvlc_media_player_set_pause(p, if (paused) 1 else 0)
        _state.update { it.copy(isPlaying = !paused) }
    }

    override fun seekToMs(positionMs: Long) {
        val lib = vlc ?: return
        val p = player ?: return
        completionReported = false
        val clamped = positionMs.coerceAtLeast(0L)
        lib.libvlc_media_player_set_time(p, clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    override fun setVolume(volumePercent: Int) {
        val clamped = volumePercent.coerceIn(0, 100)
        _state.update { it.copy(volumePercent = clamped) }
        val lib = vlc ?: return
        val p = player ?: return
        lib.libvlc_audio_set_volume(p, clamped)
    }

    override fun setEqualizer(enabled: Boolean, bandsDb: List<Float>) {
        eqEnabled = enabled
        eqBandsDb = bandsDb
        val lib = vlc ?: return
        val p = player ?: return
        applyEqualizer(lib, p)
    }

    override fun listOutputDevices(): List<AudioOutputDevice> {
        val lib = vlc ?: return listOf(AudioOutputDevice("", "System Default"))
        val p = player ?: return listOf(AudioOutputDevice("", "System Default"))
        val devices = mutableListOf(AudioOutputDevice("", "System Default"))
        runCatching {
            val head = lib.libvlc_audio_output_device_enum(p) ?: return@runCatching
            try {
                var cur: LibVlcAudioDevice? = head
                while (cur != null) {
                    val id = cur.device.orEmpty()
                    val desc = cur.description.orEmpty().ifBlank { id }
                    if (id.isNotBlank()) {
                        devices.add(AudioOutputDevice(id, desc))
                    }
                    cur = cur.next
                }
            } finally {
                lib.libvlc_audio_output_device_list_release(head)
            }
        }
        return devices.distinctBy { it.id }
    }

    override fun setOutputDevice(deviceId: String) {
        selectedOutputDeviceId = deviceId
        val lib = vlc ?: return
        val p = player ?: return
        if (deviceId.isNotBlank()) {
            runCatching { lib.libvlc_audio_output_device_set(p, null, deviceId) }
        }
    }

    private fun applyEqualizer(lib: LibVlc, p: Pointer) {
        if (!eqEnabled || eqBandsDb.size < 5) {
            runCatching { lib.libvlc_media_player_set_equalizer(p, null) }
            return
        }
        val eq = equalizer ?: lib.libvlc_audio_equalizer_new()?.also { equalizer = it } ?: return
        // libVLC preamp 0 dB actually attenuates by -12 dB relative to bypassed audio.
        // Send 12 dB for Flat so volume stays identical, minus the largest positive boost to prevent clipping.
        val preampDb = computeVlcEqPreampDb(eqBandsDb)
        runCatching { lib.libvlc_audio_equalizer_set_preamp(eq, preampDb) }
        // Map our 5 bands (60, 230, 910, 3.6k, 14k) across VLC's 10-band ISO equalizer
        val mapping = listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9)
        val gains = listOf(
            eqBandsDb[0], eqBandsDb[0],
            eqBandsDb[1], eqBandsDb[1],
            eqBandsDb[2], eqBandsDb[2],
            eqBandsDb[3], eqBandsDb[3],
            eqBandsDb[4], eqBandsDb[4],
        )
        mapping.zip(gains).forEach { (idx, g) ->
            runCatching { lib.libvlc_audio_equalizer_set_amp_at_index(eq, g.coerceIn(-12f, 12f), idx) }
        }
        runCatching { lib.libvlc_media_player_set_equalizer(p, eq) }
    }

    override fun stop() {
        val lib = vlc ?: return
        val p = player ?: return
        wasPlayingOrActive = false
        completionReported = false
        lib.libvlc_media_player_stop(p)
        _state.update { it.copy(isPlaying = false, isBuffering = false, positionMs = 0L) }
    }

    override fun pollProgress() {
        val lib = vlc ?: return
        val p = player ?: return
        val vlcState = lib.libvlc_media_player_get_state(p)
        val playing = vlcState == VLC_STATE_PLAYING || lib.libvlc_media_player_is_playing(p) != 0
        val buffering = vlcState == VLC_STATE_OPENING || vlcState == VLC_STATE_BUFFERING
        if (playing) {
            wasPlayingOrActive = true
        }
        val pos = lib.libvlc_media_player_get_time(p).coerceAtLeast(0L)
        val len = lib.libvlc_media_player_get_length(p).coerceAtLeast(0L)
        val ended = vlcState == VLC_STATE_ENDED && wasPlayingOrActive && !completionReported
        if (ended) {
            completionReported = true
            wasPlayingOrActive = false
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    positionMs = if (it.durationMs > 0L) it.durationMs else pos,
                    trackCompletedCount = it.trackCompletedCount + 1L,
                )
            }
            return
        }
        _state.update {
            it.copy(
                isPlaying = playing,
                isBuffering = buffering || (playing && len <= 0L),
                positionMs = if (pos > 0L || playing) pos else it.positionMs,
                durationMs = if (len > 0L) len else it.durationMs,
            )
        }
    }

    private companion object {
        const val VLC_STATE_OPENING = 1
        const val VLC_STATE_BUFFERING = 2
        const val VLC_STATE_PLAYING = 3
        const val VLC_STATE_ENDED = 6
    }

    override fun close() {
        val lib = vlc ?: return
        equalizer?.let { runCatching { lib.libvlc_audio_equalizer_release(it) } }
        equalizer = null
        player?.let { runCatching { lib.libvlc_media_player_release(it) } }
        player = null
        instance?.let { runCatching { lib.libvlc_release(it) } }
    }

    private fun loadLibVlc(): LibVlc? {
        val isWin = System.getProperty("os.name").orEmpty().contains("Windows", ignoreCase = true)
        if (isWin) {
            val dirs = listOf(
                "C:\\Program Files\\VideoLAN\\VLC",
                "C:\\Program Files (x86)\\VideoLAN\\VLC",
            )
            for (dir in dirs) {
                val core = File(dir, "libvlccore.dll")
                val vlcDll = File(dir, "libvlc.dll")
                if (core.isFile && vlcDll.isFile) {
                    val existing = System.getProperty("jna.library.path").orEmpty()
                    if (!existing.contains(dir, ignoreCase = true)) {
                        System.setProperty(
                            "jna.library.path",
                            if (existing.isBlank()) dir else "$dir${File.pathSeparator}$existing",
                        )
                    }
                    runCatching {
                        System.load(core.absolutePath)
                        Native.load(vlcDll.absolutePath, LibVlc::class.java)
                    }.getOrNull()?.let { return it }
                }
            }
        }
        return runCatching { Native.load("vlc", LibVlc::class.java) }.getOrNull()
    }
}

fun createDesktopAudioEngine(): DesktopAudioEngine {
    val mpv = MpvAudioEngine()
    if (mpv.state.value.engineAvailable) return mpv
    mpv.close()

    val vlc = VlcAudioEngine()
    if (vlc.state.value.engineAvailable) return vlc
    vlc.close()

    return MpvAudioEngine()
}

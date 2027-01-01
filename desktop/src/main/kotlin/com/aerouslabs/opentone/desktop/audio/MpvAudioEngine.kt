package com.aerouslabs.opentone.desktop.audio

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.StringArray
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.Closeable
import java.io.File

data class EnginePlaybackState(
    val engineAvailable: Boolean = false,
    val engineName: String = "libmpv",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val volumePercent: Int = 85,
    val errorMessage: String? = null,
    val trackCompletedCount: Long = 0L,
)

data class AudioOutputDevice(
    val id: String,
    val description: String,
)

interface DesktopAudioEngine : Closeable {
    val state: StateFlow<EnginePlaybackState>
    fun loadAndPlay(url: String, headers: Map<String, String> = emptyMap())
    fun setPaused(paused: Boolean)
    fun seekToMs(positionMs: Long)
    fun setVolume(volumePercent: Int)
    fun setEqualizer(enabled: Boolean, bandsDb: List<Float>) {}
    fun listOutputDevices(): List<AudioOutputDevice> = listOf(AudioOutputDevice("", "System Default"))
    fun setOutputDevice(deviceId: String) {}
    fun stop()
    fun pollProgress()
}

private interface LibMpv : Library {
    fun mpv_create(): Pointer?
    fun mpv_initialize(ctx: Pointer): Int
    fun mpv_set_option_string(ctx: Pointer, name: String, data: String): Int
    fun mpv_command(ctx: Pointer, args: StringArray): Int
    fun mpv_set_property_string(ctx: Pointer, name: String, data: String): Int
    fun mpv_get_property_string(ctx: Pointer, name: String): Pointer?
    fun mpv_free(data: Pointer)
    fun mpv_terminate_destroy(ctx: Pointer)
}

/**
 * GPL-3.0 compatible libmpv audio engine over JNA.
 * Searches bundled app resources, Compose resources dir, and system PATH before failing softly.
 */
class MpvAudioEngine : DesktopAudioEngine {
    private val _state = MutableStateFlow(EnginePlaybackState())
    override val state: StateFlow<EnginePlaybackState> = _state.asStateFlow()

    private val mpv: LibMpv?
    private val ctx: Pointer?
    private var wasActive: Boolean = false
    private var completionReported: Boolean = false

    init {
        val loaded = loadLibMpv()
        if (loaded == null) {
            mpv = null
            ctx = null
            _state.update {
                it.copy(
                    engineAvailable = false,
                    errorMessage = "Audio unavailable — add mpv-2.dll to play",
                )
            }
        } else {
            val handle = loaded.mpv_create()
            if (handle == null) {
                mpv = null
                ctx = null
                _state.update { it.copy(engineAvailable = false, errorMessage = "Could not start audio engine") }
            } else {
                loaded.mpv_set_option_string(handle, "vo", "null")
                loaded.mpv_set_option_string(handle, "vid", "no")
                loaded.mpv_set_option_string(handle, "ytdl", "no")
                loaded.mpv_set_option_string(handle, "audio-display", "no")
                loaded.mpv_set_option_string(handle, "gapless-audio", "yes")
                val rc = loaded.mpv_initialize(handle)
                if (rc < 0) {
                    loaded.mpv_terminate_destroy(handle)
                    mpv = null
                    ctx = null
                    _state.update { it.copy(engineAvailable = false, errorMessage = "Audio engine init failed ($rc)") }
                } else {
                    mpv = loaded
                    ctx = handle
                    loaded.mpv_set_property_string(handle, "volume", _state.value.volumePercent.toString())
                    _state.update { it.copy(engineAvailable = true, errorMessage = null) }
                }
            }
        }
    }

    override fun loadAndPlay(url: String, headers: Map<String, String>) {
        val lib = mpv ?: return
        val handle = ctx ?: return

        val ua = headers.entries.firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }?.value
        if (!ua.isNullOrBlank()) {
            lib.mpv_set_property_string(handle, "user-agent", ua)
        }
        val extraHeaders = headers
            .filterKeys { !it.equals("User-Agent", ignoreCase = true) }
            .entries
            .joinToString(",") { "${it.key}: ${it.value}" }
        if (extraHeaders.isNotBlank()) {
            lib.mpv_set_property_string(handle, "http-header-fields", extraHeaders)
        }

        lib.mpv_set_property_string(handle, "pause", "no")
        wasActive = false
        completionReported = false
        val rc = lib.mpv_command(handle, StringArray(arrayOf("loadfile", url, "replace")))
        if (rc < 0) {
            _state.update { it.copy(errorMessage = "Could not load track ($rc)", isPlaying = false) }
        } else {
            _state.update { it.copy(isPlaying = true, isBuffering = true, positionMs = 0L, errorMessage = null) }
        }
    }

    override fun setPaused(paused: Boolean) {
        val lib = mpv ?: return
        val handle = ctx ?: return
        lib.mpv_set_property_string(handle, "pause", if (paused) "yes" else "no")
        _state.update { it.copy(isPlaying = !paused) }
    }

    override fun seekToMs(positionMs: Long) {
        val lib = mpv ?: return
        val handle = ctx ?: return
        completionReported = false
        val sec = (positionMs.coerceAtLeast(0L) / 1000.0)
        lib.mpv_command(handle, StringArray(arrayOf("seek", "%.2f".format(sec), "absolute")))
        _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    override fun setVolume(volumePercent: Int) {
        val clamped = volumePercent.coerceIn(0, 100)
        _state.update { it.copy(volumePercent = clamped) }
        val lib = mpv ?: return
        val handle = ctx ?: return
        lib.mpv_set_property_string(handle, "volume", clamped.toString())
    }

    override fun setEqualizer(enabled: Boolean, bandsDb: List<Float>) {
        val lib = mpv ?: return
        val handle = ctx ?: return
        if (!enabled || bandsDb.size < 5) {
            lib.mpv_set_property_string(handle, "af", "")
            return
        }
        val freqs = listOf(60, 230, 910, 3600, 14000)
        val maxPos = bandsDb.maxOrNull()?.coerceAtLeast(0f) ?: 0f
        val preampDb = (-maxPos).coerceIn(-12f, 0f)
        val eqFilters = freqs.zip(bandsDb).joinToString(",") { (hz, db) ->
            val clamped = db.coerceIn(-12f, 12f)
            "equalizer=f=$hz:width_type=o:w=1.2:g=${"%.1f".format(clamped)}"
        }
        val fullFilter = if (preampDb < -0.05f) {
            "volume=${"%.1f".format(preampDb)}dB,$eqFilters"
        } else {
            eqFilters
        }
        lib.mpv_set_property_string(handle, "af", fullFilter)
    }

    override fun stop() {
        val lib = mpv ?: return
        val handle = ctx ?: return
        wasActive = false
        completionReported = false
        lib.mpv_command(handle, StringArray(arrayOf("stop")))
        _state.update { it.copy(isPlaying = false, isBuffering = false, positionMs = 0L) }
    }

    override fun pollProgress() {
        val lib = mpv ?: return
        val handle = ctx ?: return
        val posSec = readDoubleProp(lib, handle, "time-pos")
        val durSec = readDoubleProp(lib, handle, "duration")
        val paused = readStringProp(lib, handle, "pause") == "yes"
        val idle = readStringProp(lib, handle, "idle-active") == "yes"
        val coreIdle = readStringProp(lib, handle, "core-idle") == "yes"
        val eofReached = readStringProp(lib, handle, "eof-reached") == "yes"
        val playing = !paused && !idle && !eofReached
        if (playing) {
            wasActive = true
        }
        val ended = !paused && !completionReported && (eofReached || (idle && wasActive))
        if (ended) {
            completionReported = true
            wasActive = false
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    positionMs = it.durationMs,
                    trackCompletedCount = it.trackCompletedCount + 1L,
                )
            }
            return
        }
        _state.update {
            it.copy(
                isPlaying = playing,
                isBuffering = playing && coreIdle,
                positionMs = posSec?.let { s -> (s * 1000.0).toLong().coerceAtLeast(0L) } ?: it.positionMs,
                durationMs = durSec?.let { s -> (s * 1000.0).toLong().coerceAtLeast(0L) } ?: it.durationMs,
            )
        }
    }

    override fun close() {
        val lib = mpv ?: return
        val handle = ctx ?: return
        runCatching { lib.mpv_terminate_destroy(handle) }
    }

    private fun readStringProp(lib: LibMpv, handle: Pointer, name: String): String? {
        val ptr = lib.mpv_get_property_string(handle, name) ?: return null
        return try {
            ptr.getString(0)
        } finally {
            lib.mpv_free(ptr)
        }
    }

    private fun readDoubleProp(lib: LibMpv, handle: Pointer, name: String): Double? =
        readStringProp(lib, handle, name)?.toDoubleOrNull()

    private fun loadLibMpv(): LibMpv? {
        val isWin = System.getProperty("os.name").orEmpty().contains("Windows", ignoreCase = true)
        val resourcePaths = if (isWin) {
            listOf("/native/windows/mpv-2.dll", "/native/windows/libmpv-2.dll", "/mpv-2.dll", "/libmpv-2.dll")
        } else {
            listOf("/native/linux/libmpv.so.2", "/native/linux/libmpv.so", "/libmpv.so.2")
        }

        // 1. Check bundled app resources (extract to temp dir for JNA)
        for (resPath in resourcePaths) {
            val stream = MpvAudioEngine::class.java.getResourceAsStream(resPath) ?: continue
            val outDir = File(System.getProperty("java.io.tmpdir"), "opentone-native").apply { mkdirs() }
            val outFile = File(outDir, File(resPath).name)
            runCatching {
                stream.use { input -> outFile.outputStream().use { input.copyTo(it) } }
                Native.load(outFile.absolutePath, LibMpv::class.java)
            }.getOrNull()?.let { return it }
        }

        // 2. Check packaged Compose resources directory & common install folders
        val fileNames = if (isWin) listOf("mpv-2.dll", "libmpv-2.dll") else listOf("libmpv.so.2", "libmpv.so")
        val searchDirs = listOfNotNull(
            System.getProperty("compose.application.resources.dir"),
            "C:\\Program Files\\mpv",
            "C:\\mpv",
        )
        for (dir in searchDirs) {
            for (name in fileNames) {
                val f = File(dir, name)
                if (f.isFile) {
                    runCatching { Native.load(f.absolutePath, LibMpv::class.java) }.getOrNull()?.let { return it }
                }
            }
        }

        // 3. Fallback to system PATH
        for (name in listOf("mpv-2", "libmpv-2", "mpv", "libmpv")) {
            runCatching { Native.load(name, LibMpv::class.java) }.getOrNull()?.let { return it }
        }
        return null
    }
}

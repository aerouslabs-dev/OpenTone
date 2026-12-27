package com.aerouslabs.opentone.player.cast

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.aerouslabs.opentone.shared.cast.CastDeviceInfo
import com.aerouslabs.opentone.shared.cast.CastProtocol
import com.aerouslabs.opentone.shared.cast.CastSession
import com.aerouslabs.opentone.shared.cast.FcastSession
import com.aerouslabs.opentone.shared.cast.GoogleCastSession
import com.aerouslabs.opentone.shared.cast.JvmCastSocketOpener
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Meld-migrated Cast discovery & session controller:
 * Uses native Android mDNS (`NsdManager` via [AndroidMdnsCastDiscovery]) and pure-Kotlin TLS/TCP
 * CastV2 ([GoogleCastSession]) + FCast ([FcastSession]) sockets without Google Play Services Cast.
 */
object CastController {
    private const val TAG = "OpenTone cast"

    data class Device(
        val id: String,
        val name: String,
        val description: String?,
        val connecting: Boolean,
        val connected: Boolean,
    )

    data class State(
        val supported: Boolean = true,
        val devices: List<Device> = emptyList(),
        val connectedName: String? = null,
        val connecting: Boolean = false,
        val onLocalNetwork: Boolean = false,
    ) {
        val casting: Boolean get() = connectedName != null
    }

    private val castScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val socketOpener by lazy { JvmCastSocketOpener() }
    private val main = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private val _volume = MutableStateFlow(1f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private val _notes = MutableSharedFlow<String>(extraBufferCapacity = 4, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val notes: SharedFlow<String> = _notes.asSharedFlow()

    private val _handoffs = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val handoffs: SharedFlow<Unit> = _handoffs.asSharedFlow()

    private val discovered = ConcurrentHashMap<String, CastDeviceInfo>()
    private val activeDiscoverers = AtomicInteger(0)

    @Volatile private var discovery: AndroidMdnsCastDiscovery? = null
    @Volatile private var activeSession: CastSession? = null
    @Volatile private var activeDeviceId: String? = null
    @Volatile private var playback: CastPlayback? = null
    @Volatile private var stateWatchJob: Job? = null
    @Volatile private var started = false

    internal fun note(words: String) {
        _notes.tryEmit(words)
    }

    internal fun handedOver() {
        _handoffs.tryEmit(Unit)
    }

    fun previewHandoff() = handedOver()

    fun ensureStarted(context: Context) {
        if (started) return
        started = true
        val app = context.applicationContext
        discovery = AndroidMdnsCastDiscovery(app)
        watchNetwork(app)
        update { it.copy(supported = true) }
    }

    fun activeSession(): CastSession? = activeSession

    fun attach(target: CastPlayback) {
        playback = target
        activeSession?.takeIf { it.state.value.connected }?.let { target.onSessionBegan(it, resumed = true) }
    }

    fun detach(target: CastPlayback) {
        if (playback === target) playback = null
    }

    fun discover(active: Boolean): () -> Unit {
        val mgr = discovery ?: return {}
        if (activeDiscoverers.incrementAndGet() == 1 || active) {
            mgr.start(
                onDeviceFound = { info ->
                    discovered[info.id] = info
                    publishDevices()
                },
                onDeviceLost = { id ->
                    discovered.remove(id)
                    publishDevices()
                },
                onError = {
                    note("Couldn't scan local network for receivers")
                },
            )
        }
        publishDevices()
        return {
            if (activeDiscoverers.decrementAndGet() <= 0) {
                activeDiscoverers.set(0)
                mgr.stop()
            }
        }
    }

    fun connect(deviceId: String) {
        val info = discovered[deviceId] ?: run {
            note("Receiver no longer available")
            return
        }
        if (activeDeviceId == deviceId && activeSession?.state?.value?.connected == true) return
        disconnectInternal(resumeHere = false, notifyPlayback = false)
        activeDeviceId = deviceId
        update { it.copy(connecting = true) }
        publishDevices()

        val session: CastSession = when (info.protocol) {
            CastProtocol.GOOGLE_CAST -> GoogleCastSession(castScope, socketOpener, info.host, info.port)
            CastProtocol.FCAST -> FcastSession(castScope, socketOpener, info.host, info.port)
        }
        activeSession = session
        castScope.launch {
            val ok = runCatching { session.connect() }.getOrDefault(false)
            if (!ok) {
                if (activeSession === session) {
                    activeSession = null
                    activeDeviceId = null
                }
                main.post {
                    update { it.copy(connecting = false, connectedName = null) }
                    publishDevices()
                    playback?.onConnectFailed()
                }
                return@launch
            }
            watchSession(session)
            main.post {
                update { it.copy(connecting = false, connectedName = info.name) }
                publishDevices()
                playback?.onSessionBegan(session, resumed = false)
            }
        }
    }

    fun disconnect(resumeHere: Boolean) {
        disconnectInternal(resumeHere = resumeHere, notifyPlayback = true)
    }

    fun setVolume(level: Float) {
        val value = level.coerceIn(0f, 1f)
        _volume.value = value
        castScope.launch {
            runCatching { activeSession?.setVolume(value) }
                .onFailure { Log.w(TAG, "Failed to update receiver volume", it) }
        }
    }

    private fun disconnectInternal(resumeHere: Boolean, notifyPlayback: Boolean) {
        stateWatchJob?.cancel()
        stateWatchJob = null
        val previous = activeSession
        if (notifyPlayback) {
            playback?.resumeHereOnEnd = resumeHere
            playback?.onSessionEnding()
        }
        activeSession = null
        activeDeviceId = null
        runCatching { previous?.close() }
        update { it.copy(connecting = false, connectedName = null) }
        publishDevices()
        if (notifyPlayback) {
            playback?.onSessionEnded(0)
        }
    }

    private fun watchSession(session: CastSession) {
        stateWatchJob?.cancel()
        stateWatchJob = castScope.launch {
            session.state.collect { st ->
                _volume.value = st.volume.coerceIn(0f, 1f)
                if (!st.connected && activeSession === session) {
                    main.post {
                        if (activeSession === session) {
                            disconnectInternal(resumeHere = false, notifyPlayback = true)
                        }
                    }
                }
            }
        }
    }

    private fun publishDevices() {
        val currentId = activeDeviceId
        val st = _state.value
        val devices = discovered.values
            .map { d ->
                val isSelected = d.id == currentId
                val label = when (d.protocol) {
                    CastProtocol.GOOGLE_CAST -> d.modelName ?: "Google Cast"
                    CastProtocol.FCAST -> d.modelName ?: "FCast"
                }
                Device(
                    id = d.id,
                    name = d.name,
                    description = label,
                    connecting = isSelected && st.connecting,
                    connected = isSelected && st.connectedName != null,
                )
            }
            .sortedBy { it.name.lowercase() }
        update { it.copy(devices = devices) }
    }

    private fun watchNetwork(app: Context) {
        val connectivity = app.getSystemService(ConnectivityManager::class.java) ?: return
        fun local(): Boolean = connectivity.allNetworks.any { n ->
            connectivity.getNetworkCapabilities(n)?.let {
                it.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    it.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            } == true
        }
        update { it.copy(onLocalNetwork = local()) }
        runCatching {
            connectivity.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) = post { update { it.copy(onLocalNetwork = local()) } }
                override fun onLost(network: Network) = post { update { it.copy(onLocalNetwork = local()) } }
                override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) =
                    post { update { it.copy(onLocalNetwork = local()) } }
            })
        }
    }

    private fun post(block: () -> Unit) {
        main.post(block)
    }

    private inline fun update(change: (State) -> State) {
        _state.value = change(_state.value)
    }
}

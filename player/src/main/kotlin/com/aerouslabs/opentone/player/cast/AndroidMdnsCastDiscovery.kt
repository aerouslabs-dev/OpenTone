package com.aerouslabs.opentone.player.cast

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ext.SdkExtensions
import com.aerouslabs.opentone.shared.cast.CastDeviceInfo
import com.aerouslabs.opentone.shared.cast.CastError
import com.aerouslabs.opentone.shared.cast.CastProtocol
import com.aerouslabs.opentone.shared.cast.MdnsCastDiscovery
import com.aerouslabs.opentone.shared.cast.mdnsCastDeviceId
import java.util.ArrayDeque

/**
 * Native Android mDNS discovery (`NsdManager`) migrated from Meld (`AndroidMdnsCastDiscovery`),
 * implementing `:shared`'s multiplatform [MdnsCastDiscovery] contract without GMS Cast.
 */
class AndroidMdnsCastDiscovery(
    context: Context,
) : MdnsCastDiscovery {
    private val appContext = context.applicationContext
    private val nsdManager: NsdManager? = appContext.getSystemService(NsdManager::class.java)
    private val multicastLock: WifiManager.MulticastLock? =
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            SdkExtensions.getExtensionVersion(Build.VERSION_CODES.TIRAMISU) < 7
        ) {
            appContext.getSystemService(WifiManager::class.java)
                ?.createMulticastLock("opentone-cast-discovery")
                ?.apply { setReferenceCounted(false) }
        } else {
            null
        }

    private val handler = Handler(Looper.getMainLooper())
    private val listeners = mutableListOf<NsdManager.DiscoveryListener>()
    private val pendingResolutions = ArrayDeque<PendingResolution>()
    private val presentServices = mutableMapOf<String, Long>()

    private data class PendingResolution(
        val service: NsdServiceInfo,
        val protocol: CastProtocol,
        val presence: Long,
    )

    private var onDeviceFound: ((CastDeviceInfo) -> Unit)? = null
    private var onDeviceLost: ((String) -> Unit)? = null
    private var onError: ((CastError) -> Unit)? = null
    private var activeResolution: NsdManager.ResolveListener? = null
    private var presence = 0L
    private var running = false
    private var generation = 0L

    override fun start(
        onDeviceFound: (CastDeviceInfo) -> Unit,
        onDeviceLost: (String) -> Unit,
        onError: (CastError) -> Unit,
    ) {
        handler.post {
            if (running) return@post
            val mgr = nsdManager
            if (mgr == null) {
                onError(CastError.DISCOVERY_FAILED)
                return@post
            }
            running = true
            generation++
            this.onDeviceFound = onDeviceFound
            this.onDeviceLost = onDeviceLost
            this.onError = onError
            runCatching { multicastLock?.acquire() }
            discover(mgr, GOOGLE_CAST_TYPE, CastProtocol.GOOGLE_CAST)
            discover(mgr, FCAST_TYPE, CastProtocol.FCAST)
        }
    }

    override fun stop() {
        handler.post {
            if (!running) return@post
            running = false
            generation++
            pendingResolutions.clear()
            activeResolution = null
            presentServices.clear()
            val mgr = nsdManager
            listeners.forEach { listener ->
                runCatching { mgr?.stopServiceDiscovery(listener) }
            }
            listeners.clear()
            runCatching {
                if (multicastLock?.isHeld == true) multicastLock.release()
            }
            onDeviceFound = null
            onDeviceLost = null
            onError = null
        }
    }

    private fun discover(
        mgr: NsdManager,
        serviceType: String,
        protocol: CastProtocol,
    ) {
        val gen = generation
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) = Unit

            override fun onServiceFound(service: NsdServiceInfo) {
                handler.post {
                    if (!running || generation != gen || this !in listeners) return@post
                    val id = mdnsCastDeviceId(protocol, service.serviceName)
                    val token = presentServices.getOrPut(id) { ++presence }
                    pendingResolutions.addLast(PendingResolution(service, protocol, token))
                    resolveNext(mgr)
                }
            }

            override fun onServiceLost(service: NsdServiceInfo) {
                handler.post {
                    if (!running || generation != gen || this !in listeners) return@post
                    val id = mdnsCastDeviceId(protocol, service.serviceName)
                    presentServices.remove(id)
                    onDeviceLost?.invoke(id)
                }
            }

            override fun onDiscoveryStopped(serviceType: String) = Unit

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                handler.post {
                    if (!running || generation != gen) return@post
                    listeners.remove(this)
                    if (listeners.isEmpty()) onError?.invoke(CastError.DISCOVERY_FAILED)
                }
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
        }
        listeners += listener
        runCatching {
            mgr.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
        }.onFailure {
            listeners.remove(listener)
            onError?.invoke(CastError.DISCOVERY_FAILED)
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveNext(mgr: NsdManager) {
        if (!running || activeResolution != null) return
        val next = pendingResolutions.pollFirst() ?: return
        val gen = generation
        val resolver = object : NsdManager.ResolveListener {
            override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                handler.post {
                    if (activeResolution !== this) return@post
                    activeResolution = null
                    resolveNext(mgr)
                }
            }

            override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                handler.post {
                    if (activeResolution !== this) return@post
                    activeResolution = null
                    if (running && generation == gen) {
                        val id = mdnsCastDeviceId(next.protocol, serviceInfo.serviceName)
                        if (presentServices[id] == next.presence) {
                            val host = serviceInfo.host?.hostAddress
                            val port = serviceInfo.port
                            if (!host.isNullOrBlank() && port > 0) {
                                val friendly = runCatching {
                                    serviceInfo.attributes["fn"]?.decodeToString()?.takeIf { it.isNotBlank() }
                                }.getOrNull() ?: serviceInfo.serviceName
                                val model = runCatching {
                                    serviceInfo.attributes["md"]?.decodeToString()?.takeIf { it.isNotBlank() }
                                }.getOrNull()
                                onDeviceFound?.invoke(
                                    CastDeviceInfo(
                                        id = id,
                                        name = friendly,
                                        protocol = next.protocol,
                                        host = host,
                                        port = port,
                                        modelName = model,
                                    ),
                                )
                            }
                        }
                    }
                    resolveNext(mgr)
                }
            }
        }
        activeResolution = resolver
        runCatching {
            mgr.resolveService(next.service, resolver)
        }.onFailure {
            activeResolution = null
            resolveNext(mgr)
        }
    }

    private companion object {
        const val GOOGLE_CAST_TYPE = "_googlecast._tcp."
        const val FCAST_TYPE = "_fcast._tcp."
    }
}

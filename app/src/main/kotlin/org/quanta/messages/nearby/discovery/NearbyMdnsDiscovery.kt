package org.quanta.messages.nearby.discovery

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import org.quanta.messages.extensions.config
import org.quanta.messages.helpers.NEARBY_DEFAULT_PORT
import org.quanta.messages.nearby.NearbyPeer
import org.quanta.messages.nearby.NearbyPeerRegistry
import org.quanta.messages.nearby.protocol.DeviceInfoDto
import java.util.concurrent.atomic.AtomicBoolean

class NearbyMdnsDiscovery(
    private val context: Context,
    private val fingerprint: String,
    private val onSelfInfo: () -> DeviceInfoDto,
) {
    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val running = AtomicBoolean(false)
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null

    fun start() {
        if (!context.config.companionMdns) return
        if (nsdManager == null) return
        if (!running.compareAndSet(false, true)) return
        runCatching { registerService() }
            .onFailure { android.util.Log.w("NearbyMdns", "register failed", it) }
        runCatching { discoverServices() }
            .onFailure { android.util.Log.w("NearbyMdns", "discover failed", it) }
    }

    fun stop() {
        if (!running.compareAndSet(true, false)) return
        val manager = nsdManager ?: return
        runCatching {
            registrationListener?.let { manager.unregisterService(it) }
        }
        runCatching {
            discoveryListener?.let { manager.stopServiceDiscovery(it) }
        }
        registrationListener = null
        discoveryListener = null
    }

    private fun registerService() {
        val manager = nsdManager ?: return
        val info = NsdServiceInfo().apply {
            serviceName = serviceNameFor(fingerprint)
            serviceType = SERVICE_TYPE
            port = context.config.nearbyPort.takeIf { it > 0 } ?: NEARBY_DEFAULT_PORT
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(registered: NsdServiceInfo) {}
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, code: Int) {}
            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {}
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, code: Int) {}
        }
        registrationListener = listener
        manager.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
    }

    private fun discoverServices() {
        val manager = nsdManager ?: return
        val listener = object : NsdManager.DiscoveryListener {
            override fun onStartDiscoveryFailed(type: String, code: Int) {}
            override fun onStopDiscoveryFailed(type: String, code: Int) {}
            override fun onDiscoveryStarted(type: String) {}
            override fun onDiscoveryStopped(type: String) {}
            override fun onServiceFound(info: NsdServiceInfo) {
                if (info.serviceName.contains(fingerprint.take(8))) return
                resolveService(manager, info)
            }
            override fun onServiceLost(info: NsdServiceInfo) {}
        }
        discoveryListener = listener
        manager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
    }

    private fun resolveService(manager: NsdManager, info: NsdServiceInfo) {
        val resolveListener = object : NsdManager.ResolveListener {
            override fun onResolveFailed(serviceInfo: NsdServiceInfo, code: Int) {}
            override fun onServiceResolved(resolved: NsdServiceInfo) {
                val host = resolved.host?.hostAddress ?: return
                val self = onSelfInfo()
                if (resolved.serviceName.contains(self.fingerprint.take(8))) return
                NearbyPeerRegistry.upsert(
                    NearbyPeer(
                        fingerprint = resolved.serviceName.removePrefix("quanta-"),
                        alias = resolved.serviceName,
                        ipAddress = host,
                        port = resolved.port,
                        protocol = self.protocol,
                        deviceType = "mdns",
                    ),
                )
            }
        }
        runCatching {
            @Suppress("DEPRECATION")
            manager.resolveService(info, resolveListener)
        }.onFailure {
            android.util.Log.w("NearbyMdns", "resolve failed", it)
        }
    }

    companion object {
        const val SERVICE_TYPE = "_quanta._tcp."

        fun serviceNameFor(fingerprint: String): String =
            "quanta-${fingerprint.take(8)}"
    }
}

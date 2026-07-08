package org.quanta.messages.nearby

import android.content.Context
import org.fossify.commons.helpers.ensureBackgroundThread
import org.quanta.messages.extensions.config
import org.quanta.messages.crypto.QuantaIdentity
import org.quanta.messages.nearby.crypto.NearbyCertificate
import org.quanta.messages.nearby.crypto.NearbyPeerKeyStore
import org.quanta.messages.nearby.discovery.NearbyDiscovery
import org.quanta.messages.nearby.discovery.NearbyMdnsDiscovery
import org.quanta.messages.nearby.plugins.NearbyPluginHub
import org.quanta.messages.nearby.protocol.DeviceInfoDto
import org.quanta.messages.nearby.server.NearbyServer
import org.quanta.messages.services.ClipboardRelayService
import org.quanta.messages.services.NearbyService

object NearbyManager {

    private val stateLock = Any()

    private var certBundle: NearbyCertificate.CertBundle? = null
    private var server: NearbyServer? = null
    private var discovery: NearbyDiscovery? = null
    private var mdnsDiscovery: NearbyMdnsDiscovery? = null

    fun applyState(context: Context) {
        val appContext = context.applicationContext
        if (!appContext.config.nearbyEnabled) {
            stop(appContext)
            return
        }
        ensureBackgroundThread {
            synchronized(stateLock) {
            // Crash-loop breaker: if the previous start never cleared this flag, it crashed the
            // process (often a native crash the JVM handler can't catch). Disable Nearby so the app
            // launches cleanly instead of crashing again.
            if (appContext.config.nearbyStartPending) {
                android.util.Log.e("NearbyManager", "Previous Nearby start crashed; disabling Nearby")
                appContext.config.nearbyEnabled = false
                appContext.config.nearbyStartPending = false
                stop(appContext)
                return@synchronized
            }
            appContext.config.nearbyStartPending = true
            try {
                stop(appContext)
                certBundle = NearbyCertificate.loadOrCreate(appContext)
                server = NearbyServer(
                    context = appContext,
                    certBundle = certBundle!!,
                    onRegister = { remote, ip ->
                        remote.publicKey?.let {
                            NearbyPeerKeyStore.savePublicKey(appContext, remote.fingerprint, it)
                        }
                        NearbyPeerRegistry.upsert(
                            NearbyPeer(
                                fingerprint = remote.fingerprint,
                                alias = remote.alias,
                                ipAddress = ip,
                                port = remote.port,
                                protocol = remote.protocol,
                                deviceModel = remote.deviceModel,
                                deviceType = remote.deviceType,
                            ),
                        )
                    },
                ).also { it.start() }

                discovery = NearbyDiscovery(
                    context = appContext,
                    fingerprint = certBundle!!.fingerprint,
                    onSelfInfo = { server?.deviceInfo() ?: defaultInfo(appContext) },
                ).also { it.start() }

                if (appContext.config.companionMdns) {
                    mdnsDiscovery = NearbyMdnsDiscovery(
                        context = appContext,
                        fingerprint = certBundle!!.fingerprint,
                        onSelfInfo = { server?.deviceInfo() ?: defaultInfo(appContext) },
                    ).also { it.start() }
                }

                ClipboardRelayService.start(appContext)
                NearbyService.start(appContext)
                appContext.config.nearbyStartPending = false
            } catch (t: Throwable) {
                android.util.Log.e("NearbyManager", "Failed to start Nearby", t)
                appContext.config.nearbyStartPending = false
                stop(appContext)
            }
            }
        }
    }

    fun stop(context: Context) {
        synchronized(stateLock) {
        discovery?.stop()
        discovery = null
        mdnsDiscovery?.stop()
        mdnsDiscovery = null
        server?.stop()
        server = null
        ClipboardRelayService.stop(context)
        NearbyService.stop(context)
        }
    }

    fun selfInfo(context: Context): DeviceInfoDto {
        return server?.deviceInfo() ?: defaultInfo(context)
    }

    fun fingerprint(context: Context): String {
        return certBundle?.fingerprint
            ?: NearbyCertificate.loadOrCreate(context).fingerprint
    }

    private fun defaultInfo(context: Context): DeviceInfoDto {
        val bundle = NearbyCertificate.loadOrCreate(context)
        val config = context.config
        return DeviceInfoDto(
            alias = config.nearbyAlias,
            version = org.quanta.messages.helpers.NEARBY_PROTOCOL_VERSION,
            deviceModel = android.os.Build.MODEL,
            deviceType = "mobile",
            fingerprint = bundle.fingerprint,
            port = config.nearbyPort,
            protocol = "https",
            download = true,
            publicKey = QuantaIdentity.getPublicKeyBase64(context),
            capabilities = NearbyPluginHub.enabledCapabilities(context),
        )
    }

    fun companionBaseUrl(context: Context): String? {
        if (!context.config.nearbyEnabled || !context.config.companionWebEnabled) return null
        val port = context.config.nearbyPort
        val ip = org.quanta.messages.nearby.companion.CompanionNetwork.localIp(context) ?: return null
        return "https://$ip:$port"
    }
}

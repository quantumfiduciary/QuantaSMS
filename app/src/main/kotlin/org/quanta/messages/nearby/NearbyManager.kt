package org.quanta.messages.nearby

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.fossify.commons.helpers.ensureBackgroundThread
import org.quanta.messages.extensions.config
import org.quanta.messages.crypto.QuantaCryptoProvider
import org.quanta.messages.crypto.QuantaIdentity
import org.quanta.messages.models.Events
import org.quanta.messages.nearby.crypto.NearbyCertificate
import org.quanta.messages.nearby.crypto.NearbyPeerKeyStore
import org.quanta.messages.nearby.discovery.NearbyDiscovery
import org.quanta.messages.nearby.discovery.NearbyMdnsDiscovery
import org.quanta.messages.nearby.plugins.NearbyPluginHub
import org.quanta.messages.nearby.protocol.DeviceInfoDto
import org.quanta.messages.nearby.server.NearbyServer
import org.quanta.messages.services.ClipboardRelayService
import org.quanta.messages.services.NearbyService
import org.greenrobot.eventbus.EventBus
import org.quanta.messages.BuildConfig
import java.util.concurrent.atomic.AtomicBoolean

object NearbyManager {

    private val stateLock = Any()
    private val startupInProgress = AtomicBoolean(false)

    enum class Health {
        DISABLED,
        STARTING,
        RUNNING,
        ENABLED_NOT_RUNNING,
    }

    private val phaseServer get() = !BuildConfig.DEBUG || DEBUG_PHASE_SERVER
    private val phaseDiscovery get() = !BuildConfig.DEBUG || DEBUG_PHASE_DISCOVERY
    private val phaseMdns get() = !BuildConfig.DEBUG || DEBUG_PHASE_MDNS
    private val phaseClipboard get() = !BuildConfig.DEBUG || DEBUG_PHASE_CLIPBOARD
    private val phaseForegroundService get() = !BuildConfig.DEBUG || DEBUG_PHASE_FOREGROUND_SERVICE

    private const val DEBUG_PHASE_SERVER = true
    private const val DEBUG_PHASE_DISCOVERY = true
    private const val DEBUG_PHASE_MDNS = true
    private const val DEBUG_PHASE_CLIPBOARD = true
    private const val DEBUG_PHASE_FOREGROUND_SERVICE = true

    private var certBundle: NearbyCertificate.CertBundle? = null
    private var server: NearbyServer? = null
    private var discovery: NearbyDiscovery? = null
    private var mdnsDiscovery: NearbyMdnsDiscovery? = null

    fun applyState(context: Context, userInitiated: Boolean = false) {
        val appContext = context.applicationContext
        if (!appContext.config.nearbyEnabled) {
            stop(appContext)
            return
        }
        if (userInitiated) {
            appContext.config.nearbyStartPending = false
        } else if (appContext.config.nearbyStartPending) {
            // Another startup is in flight — do not treat this as a crash loop.
            NearbyStartupLogger.log(appContext, "apply_state_skipped_startup_in_progress")
            return
        } else if (isRunning()) {
            return
        }
        if (!startupInProgress.compareAndSet(false, true)) {
            NearbyStartupLogger.log(appContext, "apply_state_skipped_concurrent")
            return
        }
        ensureBackgroundThread {
            try {
                startLocked(appContext, userInitiated)
            } finally {
                startupInProgress.set(false)
            }
        }
    }

    /**
     * Called from [org.quanta.messages.helpers.QuantaCrashGuard] when Ktor binds on a background
     * coroutine and throws [java.net.BindException] outside our try/catch.
     */
    fun gracefulDisable(context: Context, reason: String) {
        val appContext = context.applicationContext
        synchronized(stateLock) {
            NearbyStartupLogger.log(appContext, "graceful_disable: $reason")
            appContext.config.setNearbyEnabledCommit(false)
            appContext.config.nearbyStartPending = false
            appContext.config.nearbyLastDisableReason = reason
            stopLocked(appContext)
        }
        Handler(Looper.getMainLooper()).post {
            EventBus.getDefault().post(Events.NearbyAutoDisabled(reason))
        }
    }

    private fun startLocked(appContext: Context, userInitiated: Boolean) {
        NearbyStartupLogger.log(appContext, "apply_state_begin userInitiated=$userInitiated")
        appContext.config.nearbyStartPending = true

        try {
            synchronized(stateLock) {
                stopLocked(appContext)
            }

            NearbyStartupLogger.log(appContext, "cert_load")
            certBundle = NearbyCertificate.loadOrCreate(appContext)

            NearbyStartupLogger.log(appContext, "identity_load")
            QuantaIdentity.getPublicKeyBase64(appContext)

            if (phaseServer) {
                NearbyStartupLogger.log(appContext, "server_start")
                val newServer = NearbyServer(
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
                )
                newServer.start()
                synchronized(stateLock) {
                    server = newServer
                }
            }

            val hasWifiPermission = NearbyPermissions.hasWifiNearbyPermission(appContext)
            if (phaseDiscovery && hasWifiPermission && !appContext.config.nearbyStealthMode) {
                startOptional(appContext, "discovery") {
                    val newDiscovery = NearbyDiscovery(
                        context = appContext,
                        fingerprint = certBundle!!.fingerprint,
                        onSelfInfo = { synchronized(stateLock) { server?.deviceInfo() } ?: defaultInfo(appContext) },
                    ).also { it.start() }
                    synchronized(stateLock) {
                        discovery = newDiscovery
                    }
                }
            }

            if (phaseMdns && appContext.config.companionMdns && hasWifiPermission) {
                startOptional(appContext, "mdns") {
                    val newMdns = NearbyMdnsDiscovery(
                        context = appContext,
                        fingerprint = certBundle!!.fingerprint,
                        onSelfInfo = { synchronized(stateLock) { server?.deviceInfo() } ?: defaultInfo(appContext) },
                    ).also { it.start() }
                    synchronized(stateLock) {
                        mdnsDiscovery = newMdns
                    }
                }
            }

            if (phaseClipboard) {
                startOptional(appContext, "clipboard") {
                    ClipboardRelayService.start(appContext)
                }
            }

            if (phaseForegroundService) {
                startOptional(appContext, "foreground_service") {
                    val latch = java.util.concurrent.CountDownLatch(1)
                    Handler(Looper.getMainLooper()).post {
                        try {
                            NearbyService.start(appContext)
                        } finally {
                            latch.countDown()
                        }
                    }
                    latch.await(8, java.util.concurrent.TimeUnit.SECONDS)
                }
            }

            appContext.config.nearbyStartPending = false
            NearbyStartupLogger.log(appContext, "startup_complete port=${server?.boundPort()}")
        } catch (t: Throwable) {
            android.util.Log.e("NearbyManager", "Failed to start Nearby server", t)
            disableNearby(
                appContext,
                "Nearby failed to start: ${t.javaClass.simpleName}${t.message?.let { ": $it" } ?: ""}",
                t,
            )
        }
    }

    private fun startOptional(appContext: Context, phase: String, block: () -> Unit) {
        try {
            NearbyStartupLogger.log(appContext, "${phase}_start")
            block()
        } catch (t: Throwable) {
            NearbyStartupLogger.log(appContext, "${phase}_failed", t)
            android.util.Log.w("NearbyManager", "Optional Nearby phase '$phase' failed", t)
        }
    }

    private fun disableNearby(appContext: Context, reason: String, error: Throwable? = null) {
        NearbyStartupLogger.log(appContext, "startup_failed: $reason", error)
        appContext.config.setNearbyEnabledCommit(false)
        appContext.config.nearbyStartPending = false
        appContext.config.nearbyCrashCount = appContext.config.nearbyCrashCount + 1
        appContext.config.nearbyLastDisableReason = reason
        stopLocked(appContext)
        Handler(Looper.getMainLooper()).post {
            EventBus.getDefault().post(Events.NearbyAutoDisabled(reason))
        }
    }

    fun isRunning(): Boolean = synchronized(stateLock) { server != null }

    fun health(context: Context): Health {
        val config = context.config
        return synchronized(stateLock) {
            when {
                !config.nearbyEnabled -> Health.DISABLED
                config.nearbyStartPending || startupInProgress.get() -> Health.STARTING
                server != null -> Health.RUNNING
                else -> Health.ENABLED_NOT_RUNNING
            }
        }
    }

    fun stop(context: Context) {
        synchronized(stateLock) {
            stopLocked(context)
        }
    }

    private fun stopLocked(context: Context) {
        discovery?.stop()
        discovery = null
        mdnsDiscovery?.stop()
        mdnsDiscovery = null
        server?.stop()
        server = null
        ClipboardRelayService.stop(context)
        NearbyService.stop(context)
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
            port = server?.boundPort() ?: config.nearbyPort,
            protocol = server?.protocol() ?: "http",
            download = true,
            publicKey = QuantaIdentity.getPublicKeyBase64(context),
            capabilities = NearbyPluginHub.enabledCapabilities(context),
        )
    }

    fun companionBaseUrl(context: Context): String? {
        if (!context.config.nearbyEnabled || !context.config.companionWebEnabled) return null
        val port = server?.boundPort() ?: context.config.nearbyPort
        val ip = org.quanta.messages.nearby.companion.CompanionNetwork.localIp(context) ?: return null
        val scheme = server?.protocol() ?: "http"
        return "$scheme://$ip:$port"
    }
}

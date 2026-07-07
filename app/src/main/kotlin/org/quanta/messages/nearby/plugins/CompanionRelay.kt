package org.quanta.messages.nearby.plugins

import android.content.Context
import org.fossify.commons.helpers.ensureBackgroundThread
import org.quanta.messages.extensions.config
import org.quanta.messages.nearby.NearbyPeerRegistry

object CompanionRelay {

    fun toTrustedPeers(context: Context, packet: QuantaPacket) {
        if (!context.config.nearbyEnabled) return
        ensureBackgroundThread {
            val appContext = context.applicationContext
            val trusted = appContext.config.nearbyTrustedDevices
            NearbyPeerRegistry.getPeers()
                .filter { trusted.contains(it.fingerprint) }
                .forEach { peer ->
                    NearbyPluginTransport.sendEncrypted(appContext, peer, packet)
                }
        }
    }
}

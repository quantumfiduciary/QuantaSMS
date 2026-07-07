package org.quanta.messages.nearby.plugins

import android.content.Context
import org.quanta.messages.extensions.config
import org.quanta.messages.nearby.plugins.impl.ClipboardSyncPlugin
import org.quanta.messages.nearby.plugins.impl.FindMyPhonePlugin
import org.quanta.messages.nearby.plugins.impl.NotificationRelayPlugin
import org.quanta.messages.nearby.plugins.impl.PingPlugin
import org.quanta.messages.nearby.plugins.impl.SmsSyncPlugin
import org.quanta.messages.nearby.plugins.impl.TelephonyPlugin

object NearbyPluginHub {

    private val plugins: List<NearbyPlugin> = listOf(
        PingPlugin(),
        SmsSyncPlugin(),
        TelephonyPlugin(),
        NotificationRelayPlugin(),
        ClipboardSyncPlugin(),
        FindMyPhonePlugin(),
    )

    fun enabledCapabilities(context: Context): List<String> {
        return QuantaPacketTypes.ALL_CAPABILITIES.filter { type ->
            pluginFor(type)?.isEnabled(context) != false
        }
    }

    suspend fun dispatch(
        context: Context,
        peerFingerprint: String,
        packet: QuantaPacket,
    ): QuantaPacket? {
        if (context.config.isNearbyBlocked(peerFingerprint)) return null
        val plugin = pluginFor(packet.type) ?: return null
        if (!plugin.isEnabled(context)) return null
        if (packet.type != QuantaPacketTypes.PING && !context.config.isNearbyTrusted(peerFingerprint)) {
            return null
        }
        return plugin.onPacket(context, peerFingerprint, packet)
    }

    private fun pluginFor(type: String): NearbyPlugin? =
        plugins.firstOrNull { type in it.packetTypes }
}

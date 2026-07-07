package org.quanta.messages.nearby.plugins.impl

import android.content.Context
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.quanta.messages.extensions.config
import org.quanta.messages.messaging.sendMessageCompat
import org.quanta.messages.nearby.plugins.CompanionRelay
import org.quanta.messages.nearby.plugins.NearbyPlugin
import org.quanta.messages.nearby.plugins.QuantaPacket
import org.quanta.messages.nearby.plugins.QuantaPacketTypes
import org.quanta.messages.nearby.plugins.string

class NotificationRelayPlugin : NearbyPlugin {
    override val packetTypes = setOf(QuantaPacketTypes.NOTIFICATION_REPLY)

    override fun isEnabled(context: Context) = context.config.companionNotificationRelay

    override suspend fun onPacket(
        context: Context,
        peerFingerprint: String,
        packet: QuantaPacket,
    ): QuantaPacket? {
        if (packet.type != QuantaPacketTypes.NOTIFICATION_REPLY) return null
        val address = packet.body.string("address") ?: return null
        val message = packet.body.string("message").orEmpty()
        if (message.isBlank() || context.config.localOnlyMode) return null
        context.sendMessageCompat(
            text = message,
            addresses = listOf(address),
            subId = null,
            attachments = emptyList(),
        )
        return null
    }

    companion object {
        fun relaySms(
            context: Context,
            threadId: Long,
            address: String,
            title: String,
            body: String,
        ) {
            if (!context.config.companionNotificationRelay) return
            if (context.config.isIncognitoThread(threadId)) return
            val packet = QuantaPacket(
                type = QuantaPacketTypes.NOTIFICATION,
                body = buildJsonObject {
                    put("source", JsonPrimitive("sms"))
                    put("threadId", JsonPrimitive(threadId))
                    put("address", JsonPrimitive(address))
                    put("title", JsonPrimitive(title))
                    put("body", JsonPrimitive(body))
                    put("timestamp", JsonPrimitive(System.currentTimeMillis()))
                },
            )
            CompanionRelay.toTrustedPeers(context, packet)
        }

        fun relayNearby(
            context: Context,
            fingerprint: String,
            alias: String,
            body: String,
        ) {
            if (!context.config.companionNotificationRelay) return
            val packet = QuantaPacket(
                type = QuantaPacketTypes.NOTIFICATION,
                body = buildJsonObject {
                    put("source", JsonPrimitive("nearby"))
                    put("fingerprint", JsonPrimitive(fingerprint))
                    put("title", JsonPrimitive(alias))
                    put("body", JsonPrimitive(body))
                    put("timestamp", JsonPrimitive(System.currentTimeMillis()))
                },
            )
            CompanionRelay.toTrustedPeers(context, packet)
        }
    }
}

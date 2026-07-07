package org.quanta.messages.nearby.plugins.impl

import android.content.Context
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.quanta.messages.extensions.config
import org.quanta.messages.nearby.plugins.NearbyPlugin
import org.quanta.messages.nearby.plugins.QuantaPacket
import org.quanta.messages.nearby.plugins.QuantaPacketTypes
import org.quanta.messages.nearby.plugins.long
import org.quanta.messages.nearby.plugins.sms.SmsSyncService
import org.quanta.messages.nearby.plugins.string

class PingPlugin : NearbyPlugin {
    override val packetTypes = setOf(QuantaPacketTypes.PING)

    override fun isEnabled(context: Context) = context.config.nearbyEnabled

    override suspend fun onPacket(
        context: Context,
        peerFingerprint: String,
        packet: QuantaPacket,
    ): QuantaPacket = QuantaPacket(
        type = QuantaPacketTypes.PONG,
        body = buildJsonObject { put("echo", JsonPrimitive(packet.id)) },
    )
}

class SmsSyncPlugin : NearbyPlugin {
    override val packetTypes = setOf(
        QuantaPacketTypes.SMS_REQUEST_CONVERSATIONS,
        QuantaPacketTypes.SMS_REQUEST_MESSAGES,
        QuantaPacketTypes.SMS_SEND,
    )

    override fun isEnabled(context: Context) = context.config.companionSmsSync

    override suspend fun onPacket(
        context: Context,
        peerFingerprint: String,
        packet: QuantaPacket,
    ): QuantaPacket? = when (packet.type) {
        QuantaPacketTypes.SMS_REQUEST_CONVERSATIONS -> QuantaPacket(
            type = QuantaPacketTypes.SMS_CONVERSATIONS,
            body = SmsSyncService.conversationsJson(context),
        )
        QuantaPacketTypes.SMS_REQUEST_MESSAGES -> {
            val threadId = packet.body.long("threadId") ?: return null
            val limit = packet.body.long("limit")?.toInt() ?: 50
            val offset = packet.body.long("offset")?.toInt() ?: 0
            QuantaPacket(
                type = QuantaPacketTypes.SMS_MESSAGES,
                body = SmsSyncService.messagesJson(context, threadId, limit, offset),
            )
        }
        QuantaPacketTypes.SMS_SEND -> {
            val addresses = when (val el = packet.body["addresses"]) {
                is JsonArray -> el.mapNotNull { (it as? JsonPrimitive)?.content }
                else -> emptyList()
            }
            val body = packet.body.string("messageBody").orEmpty()
            val subId = packet.body.long("sub_id")?.toInt()
            val ok = SmsSyncService.sendMessage(context, addresses, body, subId)
            QuantaPacket(
                type = QuantaPacketTypes.SMS_SEND_RESULT,
                body = buildJsonObject {
                    put("success", JsonPrimitive(ok))
                },
            )
        }
        else -> null
    }
}

package org.quanta.messages.nearby.plugins

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import org.quanta.messages.nearby.NearbyPeer
import org.quanta.messages.nearby.client.NearbyClient
import org.quanta.messages.nearby.crypto.NearbyE2EEncryption
import org.quanta.messages.nearby.protocol.NearbyJson

object NearbyPluginTransport {

    fun send(context: Context, peer: NearbyPeer, packet: QuantaPacket): Boolean {
        val client = NearbyClient(context, peer)
        return client.sendPacket(peer, packet)
    }

    fun sendEncrypted(context: Context, peer: NearbyPeer, packet: QuantaPacket): Boolean {
        val json = NearbyJson.instance.encodeToString(packet)
        val encrypted = NearbyE2EEncryption.encryptPayload(
            context,
            peer.fingerprint,
            json.toByteArray(Charsets.UTF_8),
        )
        val wrapper = QuantaPacket(
            type = "quanta.encrypted",
            body = JsonObject(
                mapOf("payload" to kotlinx.serialization.json.JsonPrimitive(
                    android.util.Base64.encodeToString(encrypted, android.util.Base64.NO_WRAP),
                )),
            ),
        )
        return send(context, peer, wrapper)
    }
}

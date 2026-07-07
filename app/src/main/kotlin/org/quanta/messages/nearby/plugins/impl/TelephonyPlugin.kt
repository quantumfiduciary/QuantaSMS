package org.quanta.messages.nearby.plugins.impl

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.telecom.TelecomManager
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.quanta.messages.extensions.config
import org.quanta.messages.nearby.plugins.CompanionRelay
import org.quanta.messages.nearby.plugins.NearbyPlugin
import org.quanta.messages.nearby.plugins.QuantaPacket
import org.quanta.messages.nearby.plugins.QuantaPacketTypes
import org.quanta.messages.nearby.plugins.string

class TelephonyPlugin : NearbyPlugin {
    override val packetTypes = setOf(QuantaPacketTypes.TELEPHONY_MUTE)

    override fun isEnabled(context: Context) = context.config.companionTelephony

    override suspend fun onPacket(
        context: Context,
        peerFingerprint: String,
        packet: QuantaPacket,
    ): QuantaPacket? {
        if (packet.type == QuantaPacketTypes.TELEPHONY_MUTE) {
            muteRinging(context)
        }
        return null
    }

    companion object {
        fun broadcastEvent(
            context: Context,
            event: String,
            number: String,
            contactName: String,
        ) {
            if (!context.config.companionTelephony) return
            val packet = QuantaPacket(
                type = QuantaPacketTypes.TELEPHONY,
                body = buildJsonObject {
                    put("event", JsonPrimitive(event))
                    put("number", JsonPrimitive(number))
                    put("contactName", JsonPrimitive(contactName))
                },
            )
            CompanionRelay.toTrustedPeers(context, packet)
        }

        private fun muteRinging(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val telecom = context.getSystemService(TelecomManager::class.java)
                telecom?.silenceRinger()
            } else {
                @Suppress("DEPRECATION")
                val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                audio.ringerMode = AudioManager.RINGER_MODE_SILENT
            }
        }
    }
}

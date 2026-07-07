package org.quanta.messages.nearby.plugins.impl

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.quanta.messages.extensions.config
import org.quanta.messages.nearby.plugins.CompanionRelay
import org.quanta.messages.nearby.plugins.NearbyPlugin
import org.quanta.messages.nearby.plugins.QuantaPacket
import org.quanta.messages.nearby.plugins.QuantaPacketTypes
import org.quanta.messages.nearby.plugins.long
import org.quanta.messages.nearby.plugins.string

class ClipboardSyncPlugin : NearbyPlugin {
    override val packetTypes = setOf(
        QuantaPacketTypes.CLIPBOARD,
        QuantaPacketTypes.CLIPBOARD_CONNECT,
    )

    override fun isEnabled(context: Context) = context.config.companionClipboard

    override suspend fun onPacket(
        context: Context,
        peerFingerprint: String,
        packet: QuantaPacket,
    ): QuantaPacket? {
        when (packet.type) {
            QuantaPacketTypes.CLIPBOARD_CONNECT -> {
                val content = lastLocalContent
                if (content.isNullOrBlank()) return null
                return QuantaPacket(
                    type = QuantaPacketTypes.CLIPBOARD,
                    body = buildJsonObject {
                        put("content", JsonPrimitive(content))
                        put("timestamp", JsonPrimitive(lastLocalTimestamp))
                    },
                )
            }
            QuantaPacketTypes.CLIPBOARD -> {
                val content = packet.body.string("content") ?: return null
                val timestamp = packet.body.long("timestamp") ?: 0L
                if (!shouldApply(content, timestamp)) return null
                applyClipboard(context, content)
            }
        }
        return null
    }

    companion object {
        @Volatile
        private var lastLocalContent: String? = null

        @Volatile
        private var lastLocalTimestamp: Long = 0L

        @Volatile
        private var lastRemoteTimestamp: Long = 0L

        @Volatile
        private var suppressNextRelay = false

        fun onLocalClipboardChanged(context: Context, text: String) {
            if (!context.config.companionClipboard) return
            if (suppressNextRelay) {
                suppressNextRelay = false
                return
            }
            if (!context.config.companionClipboardPasswords && looksLikePassword(text)) return
            lastLocalContent = text
            lastLocalTimestamp = System.currentTimeMillis()
            val packet = QuantaPacket(
                type = QuantaPacketTypes.CLIPBOARD,
                body = buildJsonObject {
                    put("content", JsonPrimitive(text))
                    put("timestamp", JsonPrimitive(lastLocalTimestamp))
                },
            )
            CompanionRelay.toTrustedPeers(context, packet)
        }

        fun sendConnectPacket(context: Context, peerFingerprint: String) {
            if (!context.config.companionClipboard) return
            val packet = QuantaPacket(type = QuantaPacketTypes.CLIPBOARD_CONNECT)
            CompanionRelay.toTrustedPeers(context, packet)
        }

        private fun shouldApply(content: String, timestamp: Long): Boolean {
            if (timestamp <= lastRemoteTimestamp) return false
            lastRemoteTimestamp = timestamp
            return content != lastLocalContent
        }

        private fun applyClipboard(context: Context, content: String) {
            suppressNextRelay = true
            lastLocalContent = content
            lastLocalTimestamp = System.currentTimeMillis()
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("quanta", content))
        }

        private fun looksLikePassword(text: String): Boolean {
            if (text.length < 8) return false
            val hasLetter = text.any { it.isLetter() }
            val hasDigit = text.any { it.isDigit() }
            return hasLetter && hasDigit && text.none { it.isWhitespace() }
        }
    }
}

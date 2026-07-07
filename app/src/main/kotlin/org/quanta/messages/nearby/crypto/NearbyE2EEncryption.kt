package org.quanta.messages.nearby.crypto

import android.content.Context
import org.quanta.messages.crypto.PayloadEnvelope
import org.quanta.messages.crypto.QuantaAesGcm
import org.quanta.messages.crypto.QuantaIdentity
import org.quanta.messages.crypto.QuantaKeyAgreement
import org.quanta.messages.crypto.SessionCounterStore
import org.quanta.messages.crypto.SessionKeyRatchet
import org.quanta.messages.extensions.config

object NearbyE2EEncryption {

    fun canEncrypt(context: Context, peerFingerprint: String): Boolean {
        return context.config.nearbyE2eEnabled &&
            NearbyPeerKeyStore.hasKey(context, peerFingerprint)
    }

    fun encryptPayload(context: Context, peerFingerprint: String, plaintext: ByteArray): ByteArray {
        if (!canEncrypt(context, peerFingerprint)) return plaintext
        val pubKeyB64 = NearbyPeerKeyStore.getPublicKey(context, peerFingerprint) ?: return plaintext
        val peerPublic = QuantaKeyAgreement.publicKeyFromBase64(pubKeyB64)
        val baseKey = QuantaKeyAgreement.deriveAesKey(QuantaIdentity.getPrivateKey(context), peerPublic)
        val counter = SessionCounterStore.nextNearbySendCounter(context, peerFingerprint)
        val messageKey = SessionKeyRatchet.deriveMessageKey(baseKey, counter)
        val encrypted = QuantaAesGcm.encrypt(messageKey, plaintext)
        return SessionKeyRatchet.packNearbyV2(counter, encrypted)
    }

    fun decryptPayload(context: Context, peerFingerprint: String, bytes: ByteArray): ByteArray {
        if (!PayloadEnvelope.isNearbyEncrypted(bytes)) return bytes
        val pubKeyB64 = NearbyPeerKeyStore.getPublicKey(context, peerFingerprint) ?: return bytes
        return runCatching {
            val peerPublic = QuantaKeyAgreement.publicKeyFromBase64(pubKeyB64)
            val baseKey = QuantaKeyAgreement.deriveAesKey(QuantaIdentity.getPrivateKey(context), peerPublic)
            val unpacked = SessionKeyRatchet.unpackNearby(bytes) ?: return bytes
            if (unpacked.version >= 2) {
                val messageKey = SessionKeyRatchet.deriveMessageKey(baseKey, unpacked.counter)
                QuantaAesGcm.decrypt(messageKey, unpacked.encrypted)
            } else {
                QuantaAesGcm.decrypt(baseKey, unpacked.encrypted)
            }
        }.getOrDefault(bytes)
    }
}

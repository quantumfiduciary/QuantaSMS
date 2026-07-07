package org.quanta.messages.crypto

import android.content.Context
import org.quanta.messages.extensions.config

object SmsE2EEncryption {

    fun canEncrypt(context: Context, peerPhone: String): Boolean {
        return context.config.smsE2eEnabled &&
            SmsContactKeyStore.hasKey(context, peerPhone)
    }

    fun encrypt(context: Context, plaintext: String, peerPhone: String): String? {
        if (!context.config.smsE2eEnabled) return null
        val pubKeyB64 = SmsContactKeyStore.getPublicKey(context, peerPhone) ?: return null
        val peerPublic = QuantaKeyAgreement.publicKeyFromBase64(pubKeyB64)
        val baseKey = QuantaKeyAgreement.deriveAesKey(QuantaIdentity.getPrivateKey(context), peerPublic)
        val counter = SessionCounterStore.nextSmsSendCounter(context, peerPhone)
        val messageKey = SessionKeyRatchet.deriveMessageKey(baseKey, counter)
        val encrypted = QuantaAesGcm.encrypt(messageKey, plaintext.toByteArray(Charsets.UTF_8))
        val packed = SessionKeyRatchet.packSmsV2(counter, encrypted)
        return PayloadEnvelope.wrapSmsV2(packed)
    }

    fun decrypt(context: Context, body: String, peerPhone: String): String {
        if (!PayloadEnvelope.isSmsEncrypted(body)) return body
        val raw = PayloadEnvelope.unwrapSms(body) ?: return body
        val pubKeyB64 = SmsContactKeyStore.getPublicKey(context, peerPhone) ?: return body
        return runCatching {
            val peerPublic = QuantaKeyAgreement.publicKeyFromBase64(pubKeyB64)
            val baseKey = QuantaKeyAgreement.deriveAesKey(QuantaIdentity.getPrivateKey(context), peerPublic)
            if (PayloadEnvelope.isSmsEncryptedV2(body)) {
                val unpacked = SessionKeyRatchet.unpackSms(raw) ?: return body
                val messageKey = SessionKeyRatchet.deriveMessageKey(baseKey, unpacked.counter)
                String(QuantaAesGcm.decrypt(messageKey, unpacked.encrypted), Charsets.UTF_8)
            } else {
                String(QuantaAesGcm.decrypt(baseKey, raw), Charsets.UTF_8)
            }
        }.getOrDefault(body)
    }

    fun decryptIfNeeded(context: Context, body: String, peerPhone: String): String {
        return if (PayloadEnvelope.isSmsEncrypted(body)) {
            decrypt(context, body, peerPhone)
        } else {
            body
        }
    }

    fun isThreadSecured(context: Context, threadId: Long, peerPhone: String): Boolean {
        return context.config.isSmsEncryptedThread(threadId) && canEncrypt(context, peerPhone)
    }
}

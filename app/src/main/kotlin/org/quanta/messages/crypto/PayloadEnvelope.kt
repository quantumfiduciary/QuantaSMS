package org.quanta.messages.crypto

import android.util.Base64

object PayloadEnvelope {

    const val SMS_PREFIX_V1 = "QSEC1:"
    const val SMS_PREFIX_V2 = "QSEC2:"
    const val BACKUP_PREFIX = "QBACKUP1:"
    val NEARBY_MAGIC_V1 = byteArrayOf(0x51, 0x45, 0x31) // QE1
    val NEARBY_MAGIC_V2 = byteArrayOf(0x51, 0x45, 0x32) // QE2

    fun wrapSmsV1(ciphertext: ByteArray): String {
        return SMS_PREFIX_V1 + Base64.encodeToString(ciphertext, Base64.NO_WRAP)
    }

    fun wrapSmsV2(payload: ByteArray): String {
        return SMS_PREFIX_V2 + Base64.encodeToString(payload, Base64.NO_WRAP)
    }

    fun unwrapSms(body: String): ByteArray? {
        val prefix = when {
            body.startsWith(SMS_PREFIX_V2) -> SMS_PREFIX_V2
            body.startsWith(SMS_PREFIX_V1) -> SMS_PREFIX_V1
            else -> return null
        }
        return runCatching {
            Base64.decode(body.removePrefix(prefix), Base64.NO_WRAP)
        }.getOrNull()
    }

    fun isSmsEncrypted(body: String): Boolean =
        body.startsWith(SMS_PREFIX_V1) || body.startsWith(SMS_PREFIX_V2)

    fun isSmsEncryptedV2(body: String): Boolean = body.startsWith(SMS_PREFIX_V2)

    fun wrapNearbyV1(ciphertext: ByteArray): ByteArray = NEARBY_MAGIC_V1 + ciphertext

    fun unwrapNearbyV1(bytes: ByteArray): ByteArray? {
        if (bytes.size <= NEARBY_MAGIC_V1.size) return null
        if (!bytes.copyOfRange(0, NEARBY_MAGIC_V1.size).contentEquals(NEARBY_MAGIC_V1)) return null
        return bytes.copyOfRange(NEARBY_MAGIC_V1.size, bytes.size)
    }

    fun isNearbyEncrypted(bytes: ByteArray): Boolean {
        if (bytes.size <= PayloadEnvelope.NEARBY_MAGIC_V1.size) return false
        return bytes.copyOfRange(0, PayloadEnvelope.NEARBY_MAGIC_V1.size)
            .contentEquals(PayloadEnvelope.NEARBY_MAGIC_V1) ||
            (bytes.size > PayloadEnvelope.NEARBY_MAGIC_V2.size &&
                bytes.copyOfRange(0, PayloadEnvelope.NEARBY_MAGIC_V2.size)
                    .contentEquals(PayloadEnvelope.NEARBY_MAGIC_V2))
    }
}

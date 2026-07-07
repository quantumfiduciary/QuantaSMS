package org.quanta.messages.crypto

import java.nio.ByteBuffer
import javax.crypto.Mac
import javax.crypto.SecretKey

object SessionKeyRatchet {

    const val SMS_VERSION_V1: Byte = 1
    const val SMS_VERSION_V2: Byte = 2
    const val NEARBY_VERSION_V1: Byte = 1
    const val NEARBY_VERSION_V2: Byte = 2

    fun deriveMessageKey(baseKey: SecretKey, counter: Long): SecretKey {
        val counterBytes = ByteBuffer.allocate(8).putLong(counter).array()
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(baseKey)
        mac.update(counterBytes)
        mac.update("quanta-ratchet-v1".toByteArray(Charsets.UTF_8))
        return QuantaAesGcm.keyFromBytes(mac.doFinal())
    }

    fun packSmsV2(counter: Long, encrypted: ByteArray): ByteArray {
        val counterBytes = ByteBuffer.allocate(8).putLong(counter).array()
        return byteArrayOf(SMS_VERSION_V2) + counterBytes + encrypted
    }

    fun unpackSms(payload: ByteArray): SmsPayload? {
        if (payload.isEmpty()) return null
        return when (payload[0]) {
            SMS_VERSION_V2 -> {
                if (payload.size < 9) return null
                val counter = ByteBuffer.wrap(payload, 1, 8).long
                val encrypted = payload.copyOfRange(9, payload.size)
                SmsPayload(version = 2, counter = counter, encrypted = encrypted)
            }
            else -> SmsPayload(version = 1, counter = 0, encrypted = payload)
        }
    }

    fun packNearbyV2(counter: Long, encrypted: ByteArray): ByteArray {
        val counterBytes = ByteBuffer.allocate(8).putLong(counter).array()
        return PayloadEnvelope.NEARBY_MAGIC_V2 + byteArrayOf(NEARBY_VERSION_V2) + counterBytes + encrypted
    }

    fun unpackNearby(bytes: ByteArray): NearbyPayload? {
        if (bytes.size > PayloadEnvelope.NEARBY_MAGIC_V2.size &&
            bytes.copyOfRange(0, PayloadEnvelope.NEARBY_MAGIC_V2.size)
                .contentEquals(PayloadEnvelope.NEARBY_MAGIC_V2)
        ) {
            val offset = PayloadEnvelope.NEARBY_MAGIC_V2.size + 1
            if (bytes.size < offset + 8) return null
            val counter = java.nio.ByteBuffer.wrap(bytes, offset, 8).long
            val encrypted = bytes.copyOfRange(offset + 8, bytes.size)
            return NearbyPayload(version = 2, counter = counter, encrypted = encrypted)
        }
        val v1 = PayloadEnvelope.unwrapNearbyV1(bytes) ?: return null
        return NearbyPayload(version = 1, counter = 0, encrypted = v1)
    }

    data class SmsPayload(val version: Int, val counter: Long, val encrypted: ByteArray)
    data class NearbyPayload(val version: Int, val counter: Long, val encrypted: ByteArray)
}

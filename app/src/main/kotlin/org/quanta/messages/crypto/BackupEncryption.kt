package org.quanta.messages.crypto

import android.util.Base64
import java.security.SecureRandom
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object BackupEncryption {

    private const val SALT_SIZE = 16
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256

    fun encrypt(password: CharArray, plaintext: ByteArray): String {
        val salt = ByteArray(SALT_SIZE).also { SecureRandom().nextBytes(it) }
        val key = deriveKey(password, salt)
        val ciphertext = QuantaAesGcm.encrypt(key, plaintext)
        val payload = salt + ciphertext
        return PayloadEnvelope.BACKUP_PREFIX + Base64.encodeToString(payload, Base64.NO_WRAP)
    }

    fun decrypt(password: CharArray, encoded: String): ByteArray {
        if (!encoded.startsWith(PayloadEnvelope.BACKUP_PREFIX)) {
            throw IllegalArgumentException("Not an encrypted backup")
        }
        val payload = Base64.decode(encoded.removePrefix(PayloadEnvelope.BACKUP_PREFIX), Base64.NO_WRAP)
        val salt = payload.copyOfRange(0, SALT_SIZE)
        val ciphertext = payload.copyOfRange(SALT_SIZE, payload.size)
        val key = deriveKey(password, salt)
        return QuantaAesGcm.decrypt(key, ciphertext)
    }

    fun isEncryptedBackup(text: String): Boolean = text.startsWith(PayloadEnvelope.BACKUP_PREFIX)

    private fun deriveKey(password: CharArray, salt: ByteArray): SecretKey {
        val spec = PBEKeySpec(password, salt, ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return QuantaAesGcm.keyFromBytes(factory.generateSecret(spec).encoded)
    }
}

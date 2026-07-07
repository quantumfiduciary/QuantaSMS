package org.quanta.messages.crypto

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyPair
import java.security.KeyStore
import java.security.PrivateKey
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object QuantaIdentity {

    private const val KEYSTORE = "AndroidKeyStore"
    private const val WRAPPER_ALIAS = "quanta_identity_wrapper"
    private const val IDENTITY_FILE = "quanta_identity.enc"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_SIZE = 12

    fun getPublicKeyBase64(context: Context): String {
        return QuantaKeyAgreement.publicKeyToBase64(loadOrCreateKeyPair(context).public)
    }

    fun getPrivateKey(context: Context): PrivateKey {
        return loadOrCreateKeyPair(context).private
    }

    private fun loadOrCreateKeyPair(context: Context): KeyPair {
        val file = File(context.filesDir, IDENTITY_FILE)
        if (file.exists()) {
            val decrypted = decryptWithWrapper(file.readBytes())
            val pubLen = ((decrypted[0].toInt() and 0xFF) shl 8) or (decrypted[1].toInt() and 0xFF)
            val pubBytes = decrypted.copyOfRange(2, 2 + pubLen)
            val privBytes = decrypted.copyOfRange(2 + pubLen, decrypted.size)
            val publicKey = QuantaKeyAgreement.publicKeyFromEncoded(pubBytes)
            val privateKey = QuantaKeyAgreement.privateKeyFromBytes(privBytes)
            return KeyPair(publicKey, privateKey)
        }
        val pair = QuantaKeyAgreement.generateKeyPair()
        val pub = pair.public.encoded
        val priv = pair.private.encoded
        val payload = ByteArray(2 + pub.size + priv.size)
        payload[0] = (pub.size shr 8).toByte()
        payload[1] = pub.size.toByte()
        System.arraycopy(pub, 0, payload, 2, pub.size)
        System.arraycopy(priv, 0, payload, 2 + pub.size, priv.size)
        file.writeBytes(encryptWithWrapper(payload))
        return pair
    }

    private fun encryptWithWrapper(bytes: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateWrapperKey())
        return cipher.iv + cipher.doFinal(bytes)
    }

    private fun decryptWithWrapper(bytes: ByteArray): ByteArray {
        val iv = bytes.copyOfRange(0, IV_SIZE)
        val payload = bytes.copyOfRange(IV_SIZE, bytes.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateWrapperKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(payload)
    }

    private fun getOrCreateWrapperKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(WRAPPER_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                WRAPPER_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build(),
        )
        return generator.generateKey()
    }
}

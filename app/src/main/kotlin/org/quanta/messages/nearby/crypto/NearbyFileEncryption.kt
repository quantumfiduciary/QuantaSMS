package org.quanta.messages.nearby.crypto

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import org.quanta.messages.extensions.config
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object NearbyFileEncryption {

  private const val KEYSTORE = "AndroidKeyStore"
  private const val KEY_ALIAS = "quanta_nearby_files"
  private const val TRANSFORMATION = "AES/GCM/NoPadding"
  private const val IV_SIZE = 12

  fun encryptIfEnabled(context: Context, bytes: ByteArray): ByteArray {
    if (!context.config.nearbyEncryptAtRest) return bytes
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
    val iv = cipher.iv
    val encrypted = cipher.doFinal(bytes)
    return iv + encrypted
  }

  fun decryptIfNeeded(context: Context, bytes: ByteArray): ByteArray {
    if (!context.config.nearbyEncryptAtRest) return bytes
    if (bytes.size <= IV_SIZE) return bytes
    val iv = bytes.copyOfRange(0, IV_SIZE)
    val payload = bytes.copyOfRange(IV_SIZE, bytes.size)
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
    return cipher.doFinal(payload)
  }

  fun writeFile(context: Context, file: File, bytes: ByteArray) {
    file.writeBytes(encryptIfEnabled(context, bytes))
  }

  fun readFile(context: Context, file: File): ByteArray {
    return decryptIfNeeded(context, file.readBytes())
  }

  private fun getOrCreateKey(): SecretKey {
    val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
    val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    if (existing != null) return existing

    val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
    generator.init(
      KeyGenParameterSpec.Builder(
        KEY_ALIAS,
        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
      )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .build(),
    )
    return generator.generateKey()
  }
}

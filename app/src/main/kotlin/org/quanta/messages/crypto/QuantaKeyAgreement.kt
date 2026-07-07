package org.quanta.messages.crypto

import android.util.Base64
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.KeyAgreement
import javax.crypto.SecretKey

object QuantaKeyAgreement {

    private const val ALGORITHM = "X25519"

    fun generateKeyPair(): KeyPair {
        ensureProvider()
        val generator = KeyPairGenerator.getInstance(ALGORITHM, BouncyCastleProviderName)
        return generator.generateKeyPair()
    }

    fun publicKeyToBase64(publicKey: PublicKey): String {
        return Base64.encodeToString(publicKey.encoded, Base64.NO_WRAP)
    }

    fun publicKeyFromBase64(encoded: String): PublicKey {
        ensureProvider()
        val bytes = Base64.decode(encoded, Base64.NO_WRAP)
        return publicKeyFromEncoded(bytes)
    }

    fun publicKeyFromEncoded(bytes: ByteArray): PublicKey {
        ensureProvider()
        return KeyFactory.getInstance(ALGORITHM, BouncyCastleProviderName)
            .generatePublic(X509EncodedKeySpec(bytes))
    }

    fun privateKeyFromBytes(bytes: ByteArray): PrivateKey {
        ensureProvider()
        return KeyFactory.getInstance(ALGORITHM, BouncyCastleProviderName)
            .generatePrivate(PKCS8EncodedKeySpec(bytes))
    }

    fun deriveAesKey(privateKey: PrivateKey, peerPublicKey: PublicKey): SecretKey {
        ensureProvider()
        val agreement = KeyAgreement.getInstance(ALGORITHM, BouncyCastleProviderName)
        agreement.init(privateKey)
        agreement.doPhase(peerPublicKey, true)
        val shared = agreement.generateSecret()
        val digest = MessageDigest.getInstance("SHA-256")
        return QuantaAesGcm.keyFromBytes(digest.digest(shared))
    }

    private const val BouncyCastleProviderName = "BC"

    private fun ensureProvider() {
        QuantaCryptoProvider.ensure()
    }
}

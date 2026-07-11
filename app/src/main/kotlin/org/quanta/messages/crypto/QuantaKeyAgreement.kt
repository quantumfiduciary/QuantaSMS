package org.quanta.messages.crypto

import android.util.Base64
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.security.PrivateKey
import java.security.PublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.KeyAgreement
import javax.crypto.SecretKey

object QuantaKeyAgreement {

    private const val ALGORITHM = "X25519"
    private const val BouncyCastleProviderName = "BC"

    fun generateKeyPair(): KeyPair {
        ensureProvider()
        return keyPairGenerator().generateKeyPair()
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
        return keyFactory().generatePublic(X509EncodedKeySpec(bytes))
    }

    fun privateKeyFromBytes(bytes: ByteArray): PrivateKey {
        ensureProvider()
        return keyFactory().generatePrivate(PKCS8EncodedKeySpec(bytes))
    }

    fun deriveAesKey(privateKey: PrivateKey, peerPublicKey: PublicKey): SecretKey {
        ensureProvider()
        val agreement = keyAgreement()
        agreement.init(privateKey)
        agreement.doPhase(peerPublicKey, true)
        val shared = agreement.generateSecret()
        val digest = MessageDigest.getInstance("SHA-256")
        return QuantaAesGcm.keyFromBytes(digest.digest(shared))
    }

    private fun ensureProvider() {
        QuantaCryptoProvider.ensure()
    }

    private fun keyPairGenerator(): KeyPairGenerator {
        return algorithmInstance("KeyPairGenerator") { provider ->
            if (provider != null) {
                KeyPairGenerator.getInstance(ALGORITHM, provider)
            } else {
                KeyPairGenerator.getInstance(ALGORITHM)
            }
        }
    }

    private fun keyFactory(): KeyFactory {
        return algorithmInstance("KeyFactory") { provider ->
            if (provider != null) {
                KeyFactory.getInstance(ALGORITHM, provider)
            } else {
                KeyFactory.getInstance(ALGORITHM)
            }
        }
    }

    private fun keyAgreement(): KeyAgreement {
        return algorithmInstance("KeyAgreement") { provider ->
            if (provider != null) {
                KeyAgreement.getInstance(ALGORITHM, provider)
            } else {
                KeyAgreement.getInstance(ALGORITHM)
            }
        }
    }

    private fun <T> algorithmInstance(kind: String, factory: (String?) -> T): T {
        var lastError: NoSuchAlgorithmException? = null
        for (provider in providerCandidates()) {
            try {
                return factory(provider)
            } catch (error: NoSuchAlgorithmException) {
                lastError = error
            }
        }
        throw lastError ?: NoSuchAlgorithmException("No provider supports $ALGORITHM ($kind)")
    }

    private fun providerCandidates(): List<String?> {
        return listOf(BouncyCastleProviderName, null)
    }
}

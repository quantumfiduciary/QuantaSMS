package org.quanta.messages.nearby.crypto

import android.content.Context
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.File
import java.math.BigInteger
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.cert.X509Certificate
import java.util.Date

object NearbyCertificate {

    private const val KEYSTORE_FILE = "nearby_keystore.p12"
    private const val ALIAS = "quanta-nearby"
    private const val PASSWORD = "quanta-nearby-keystore"

    data class CertBundle(
        val keyStore: KeyStore,
        val fingerprint: String,
        val password: CharArray,
        val alias: String = ALIAS,
    )

    fun loadOrCreate(context: Context): CertBundle {
        val file = File(context.filesDir, KEYSTORE_FILE)
        if (file.exists()) {
            val keyStore = KeyStore.getInstance("PKCS12")
            file.inputStream().use { keyStore.load(it, PASSWORD.toCharArray()) }
            val cert = keyStore.getCertificate(ALIAS) as X509Certificate
            return CertBundle(keyStore, sha256Hex(cert.encoded), PASSWORD.toCharArray())
        }
        return generateAndStore(context, file)
    }

    private fun generateAndStore(context: Context, file: File): CertBundle {
        val keyPairGenerator = KeyPairGenerator.getInstance("RSA")
        keyPairGenerator.initialize(2048)
        val keyPair = keyPairGenerator.generateKeyPair()

        val now = System.currentTimeMillis()
        val certBuilder = JcaX509v3CertificateBuilder(
            X500Name("CN=Quanta Nearby"),
            BigInteger.valueOf(now),
            Date(now),
            Date(now + 10L * 365 * 24 * 60 * 60 * 1000),
            X500Name("CN=Quanta Nearby"),
            keyPair.public,
        )
        val signer = JcaContentSignerBuilder("SHA256withRSA").build(keyPair.private)
        val cert = JcaX509CertificateConverter().getCertificate(certBuilder.build(signer))

        val keyStore = KeyStore.getInstance("PKCS12")
        keyStore.load(null, null)
        keyStore.setKeyEntry(ALIAS, keyPair.private, PASSWORD.toCharArray(), arrayOf(cert))
        file.outputStream().use { keyStore.store(it, PASSWORD.toCharArray()) }

        return CertBundle(keyStore, sha256Hex(cert.encoded), PASSWORD.toCharArray())
    }

    fun sha256Hex(bytes: ByteArray): String {
        return MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
    }
}

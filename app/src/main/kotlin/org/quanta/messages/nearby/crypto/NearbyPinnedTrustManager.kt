package org.quanta.messages.nearby.crypto

import android.util.Base64
import org.quanta.messages.nearby.crypto.NearbyCertificate.sha256Hex
import java.security.cert.X509Certificate
import javax.net.ssl.SSLException
import javax.net.ssl.X509TrustManager

class NearbyPinnedTrustManager(
    private val expectedFingerprint: String?,
    private val pinEnabled: Boolean,
    private val isTrustedPeer: Boolean,
    private val fallback: X509TrustManager,
) : X509TrustManager {

    override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {
        fallback.checkClientTrusted(chain, authType)
    }

    override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
        if (pinEnabled && isTrustedPeer && !expectedFingerprint.isNullOrBlank() &&
            chain != null && chain.isNotEmpty()
        ) {
            val fingerprint = sha256Hex(chain[0].encoded)
            if (!fingerprint.equals(expectedFingerprint, ignoreCase = true)) {
                throw SSLException("Certificate pin mismatch for trusted device")
            }
            return
        }
        fallback.checkServerTrusted(chain, authType)
    }

    override fun getAcceptedIssuers(): Array<X509Certificate> = fallback.acceptedIssuers
}

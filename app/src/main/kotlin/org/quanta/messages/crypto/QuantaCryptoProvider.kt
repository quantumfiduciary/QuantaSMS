package org.quanta.messages.crypto

import org.bouncycastle.jce.provider.BouncyCastleProvider
import java.security.Security

object QuantaCryptoProvider {

    fun ensure() {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(BouncyCastleProvider())
        }
    }

    init {
        ensure()
    }
}

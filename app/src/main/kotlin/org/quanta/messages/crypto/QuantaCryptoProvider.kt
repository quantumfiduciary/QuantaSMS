package org.quanta.messages.crypto

import org.bouncycastle.jce.provider.BouncyCastleProvider
import java.security.Security

object QuantaCryptoProvider {

    private const val PROVIDER_NAME = BouncyCastleProvider.PROVIDER_NAME
    private var installed = false

    /**
     * Android registers a built-in "BC" provider that does not implement X25519. If we only call
     * [Security.addProvider] when BC is missing, we never install the real Bouncy Castle JAR.
     */
    @Synchronized
    fun ensure() {
        if (installed) return
        val existing = Security.getProvider(PROVIDER_NAME)
        if (existing != null && existing.javaClass != BouncyCastleProvider::class.java) {
            Security.removeProvider(PROVIDER_NAME)
        }
        if (Security.getProvider(PROVIDER_NAME) == null) {
            Security.insertProviderAt(BouncyCastleProvider(), 1)
        }
        installed = true
    }

    init {
        ensure()
    }
}

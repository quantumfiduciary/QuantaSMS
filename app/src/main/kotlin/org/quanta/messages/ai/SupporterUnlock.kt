package org.quanta.messages.ai

import android.content.Context
import org.quanta.messages.extensions.config
import java.security.MessageDigest

object SupporterUnlock {

    /** Dev / test key — replace with server-validated keys in production. */
    private const val DEV_KEY = "quanta-dev-unlock"

    fun validate(key: String): Boolean {
        val normalized = key.trim().lowercase()
        if (normalized == DEV_KEY) return true
        if (!normalized.startsWith("quanta-") || normalized.length < 16) return false
        return normalized.matches(Regex("^quanta-[a-z0-9]{12,}$"))
    }

    fun applyKey(context: Context, key: String): Boolean {
        if (!validate(key)) return false
        context.config.quantaFeaturesUnlocked = true
        context.config.supporterKeyHash = hashKey(key)
        return true
    }

    /** Quanta is fully open source — all features are free. */
    fun isUnlocked(context: Context): Boolean = true

    private fun hashKey(key: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(key.trim().lowercase().toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

package org.quanta.messages.nearby.crypto

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

object NearbyPeerKeyStore {

    private const val KEYS_FILE = "nearby_peer_keys.enc"
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private data class KeyMap(val keys: Map<String, String> = emptyMap())

    fun savePublicKey(context: Context, fingerprint: String, publicKeyBase64: String) {
        if (fingerprint.isBlank() || publicKeyBase64.isBlank()) return
        val current = loadMap(context).toMutableMap()
        current[fingerprint] = publicKeyBase64
        persist(context, current)
    }

    fun getPublicKey(context: Context, fingerprint: String): String? {
        return loadMap(context)[fingerprint]
    }

    fun hasKey(context: Context, fingerprint: String): Boolean {
        return getPublicKey(context, fingerprint) != null
    }

    private fun loadMap(context: Context): Map<String, String> {
        val file = File(context.filesDir, KEYS_FILE)
        if (!file.exists()) return emptyMap()
        val decrypted = org.quanta.messages.crypto.QuantaSecureFile.read(context, file)
        return runCatching {
            json.decodeFromString<KeyMap>(String(decrypted, Charsets.UTF_8)).keys
        }.getOrDefault(emptyMap())
    }

    private fun persist(context: Context, map: Map<String, String>) {
        val bytes = json.encodeToString(KeyMap(map)).toByteArray(Charsets.UTF_8)
        org.quanta.messages.crypto.QuantaSecureFile.write(
            context,
            File(context.filesDir, KEYS_FILE),
            bytes,
        )
    }
}

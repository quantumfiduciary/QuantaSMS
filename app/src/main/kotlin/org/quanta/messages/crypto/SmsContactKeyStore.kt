package org.quanta.messages.crypto

import android.content.Context
import android.telephony.PhoneNumberUtils
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

object SmsContactKeyStore {

    private const val KEYS_FILE = "sms_contact_keys.enc"
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private data class KeyMap(val keys: Map<String, String> = emptyMap())

    fun savePublicKey(context: Context, phone: String, publicKeyBase64: String) {
        val normalized = normalize(phone)
        val current = loadMap(context).toMutableMap()
        current[normalized] = publicKeyBase64
        persist(context, current)
    }

    fun getPublicKey(context: Context, phone: String): String? {
        return loadMap(context)[normalize(phone)]
    }

    fun hasKey(context: Context, phone: String): Boolean {
        return getPublicKey(context, phone) != null
    }

    private fun loadMap(context: Context): Map<String, String> {
        val file = File(context.filesDir, KEYS_FILE)
        if (!file.exists()) return emptyMap()
        val decrypted = QuantaSecureFile.read(context, file)
        return runCatching {
            json.decodeFromString<KeyMap>(String(decrypted, Charsets.UTF_8)).keys
        }.getOrDefault(emptyMap())
    }

    private fun persist(context: Context, map: Map<String, String>) {
        val bytes = json.encodeToString(KeyMap(map)).toByteArray(Charsets.UTF_8)
        QuantaSecureFile.write(context, File(context.filesDir, KEYS_FILE), bytes)
    }

    fun normalize(phone: String): String {
        return PhoneNumberUtils.stripSeparators(phone).orEmpty().ifBlank { phone }
    }
}

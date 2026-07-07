package org.quanta.messages.crypto

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

object SessionCounterStore {

    private const val SMS_COUNTERS_FILE = "sms_session_counters.enc"
    private const val NEARBY_COUNTERS_FILE = "nearby_session_counters.enc"
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private data class CounterMap(val send: Map<String, Long> = emptyMap())

    fun nextSmsSendCounter(context: Context, phone: String): Long {
        val id = SmsContactKeyStore.normalize(phone)
        val map = loadSms(context).toMutableMap()
        val next = (map[id] ?: 0L) + 1L
        map[id] = next
        persistSms(context, map)
        return next
    }

    fun nextNearbySendCounter(context: Context, fingerprint: String): Long {
        val map = loadNearby(context).toMutableMap()
        val next = (map[fingerprint] ?: 0L) + 1L
        map[fingerprint] = next
        persistNearby(context, map)
        return next
    }

    private fun loadSms(context: Context): Map<String, Long> {
        return loadMap(context, SMS_COUNTERS_FILE)
    }

    private fun loadNearby(context: Context): Map<String, Long> {
        return loadMap(context, NEARBY_COUNTERS_FILE)
    }

    private fun loadMap(context: Context, fileName: String): Map<String, Long> {
        val file = File(context.filesDir, fileName)
        if (!file.exists()) return emptyMap()
        return runCatching {
            val decrypted = QuantaSecureFile.read(context, file)
            json.decodeFromString<CounterMap>(String(decrypted, Charsets.UTF_8)).send
        }.getOrDefault(emptyMap())
    }

    private fun persistSms(context: Context, map: Map<String, Long>) {
        persistMap(context, SMS_COUNTERS_FILE, map)
    }

    private fun persistNearby(context: Context, map: Map<String, Long>) {
        persistMap(context, NEARBY_COUNTERS_FILE, map)
    }

    private fun persistMap(context: Context, fileName: String, map: Map<String, Long>) {
        val bytes = json.encodeToString(CounterMap(map)).toByteArray(Charsets.UTF_8)
        QuantaSecureFile.write(context, File(context.filesDir, fileName), bytes)
    }
}

package org.quanta.messages.gateway

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.fossify.commons.helpers.ensureBackgroundThread
import org.quanta.messages.extensions.config
import java.util.concurrent.TimeUnit

@Serializable
private data class GatewayWebhookPayload(
    val event: String,
    val phoneNumbers: List<String>,
    val textPreview: String,
    val timestampMs: Long,
)

object GatewayWebhook {

    private val json = Json { encodeDefaults = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    fun notifyMessageSent(context: Context, phoneNumbers: List<String>, text: String) {
        val url = context.config.gatewayWebhookUrl.trim()
        if (url.isEmpty()) return
        ensureBackgroundThread {
            runCatching {
                val payload = GatewayWebhookPayload(
                    event = "message_sent",
                    phoneNumbers = phoneNumbers,
                    textPreview = text.take(160),
                    timestampMs = System.currentTimeMillis(),
                )
                val body = json.encodeToString(payload)
                    .toRequestBody("application/json".toMediaType())
                val request = Request.Builder()
                    .url(url)
                    .post(body)
                    .header("User-Agent", "QuantaSMS-Gateway")
                    .build()
                client.newCall(request).execute().close()
            }
        }
    }
}

package org.quanta.messages.ai

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

@Serializable
private data class ChatRequest(
    val model: String,
    val messages: List<ChatMessage>,
    val temperature: Double = 0.7,
    @SerialName("max_tokens") val maxTokens: Int = 512,
)

@Serializable
private data class ChatMessage(
    val role: String,
    val content: String,
)

@Serializable
private data class ChatResponse(
    val choices: List<ChatChoice> = emptyList(),
    val error: ChatError? = null,
)

@Serializable
private data class ChatChoice(val message: ChatMessage? = null)

@Serializable
private data class ChatError(val message: String? = null)

class QuantaAiClient(
    private val baseUrl: String,
    private val apiKey: String,
    private val model: String,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    fun complete(systemPrompt: String, userPrompt: String): Result<String> {
        val url = normalizeBaseUrl(baseUrl) + "chat/completions"
        val body = ChatRequest(
            model = model,
            messages = listOf(
                ChatMessage(role = "system", content = systemPrompt),
                ChatMessage(role = "user", content = userPrompt),
            ),
        )
        val requestBody = json.encodeToString(ChatRequest.serializer(), body)
            .toRequestBody("application/json".toMediaType())

        val builder = Request.Builder()
            .url(url)
            .post(requestBody)
        if (apiKey.isNotBlank()) {
            builder.header("Authorization", "Bearer $apiKey")
        }

        return runCatching {
            client.newCall(builder.build()).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}: $text")
                }
                val parsed = json.decodeFromString(ChatResponse.serializer(), text)
                parsed.error?.message?.let { error(it) }
                parsed.choices.firstOrNull()?.message?.content?.trim()
                    ?: error("Empty AI response")
            }
        }
    }

    private fun normalizeBaseUrl(url: String): String {
        var normalized = url.trim().trimEnd('/')
        if (!normalized.endsWith("/v1")) {
            normalized += "/v1"
        }
        return "$normalized/"
    }
}

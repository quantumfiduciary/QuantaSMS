package org.quanta.messages.ai

import android.content.Context
import org.fossify.commons.helpers.ensureBackgroundThread
import org.quanta.messages.extensions.config

object QuantaAiEngine {

    fun isAvailable(context: Context): Boolean {
        if (QuantaAiMode.fromId(context.config.aiMode) == QuantaAiMode.OFF) return false
        if (resolvedModelName(context).isBlank()) return false
        return when (QuantaAiMode.fromId(context.config.aiMode)) {
            QuantaAiMode.LOCAL_SERVER -> context.config.aiLocalEndpoint.isNotBlank()
            QuantaAiMode.OPENAI_COMPAT -> context.config.aiEndpoint.isNotBlank()
            QuantaAiMode.OFF -> false
        }
    }

    fun resolvedModelName(context: Context): String {
        val preset = QuantaAiModelCatalog.fromId(context.config.aiModelPreset)
        return if (preset.id == "custom") {
            context.config.aiCustomModelName.trim()
        } else {
            preset.apiModelName
        }
    }

    fun createClient(context: Context): QuantaAiClient {
        val cfg = context.config
        val endpoint = when (QuantaAiMode.fromId(cfg.aiMode)) {
            QuantaAiMode.LOCAL_SERVER -> cfg.aiLocalEndpoint.ifBlank { "http://127.0.0.1:8080/v1" }
            QuantaAiMode.OPENAI_COMPAT -> cfg.aiEndpoint
            QuantaAiMode.OFF -> cfg.aiEndpoint
        }
        return QuantaAiClient(
            baseUrl = endpoint,
            apiKey = cfg.aiApiKey,
            model = resolvedModelName(context),
        )
    }

    fun smartReply(
        context: Context,
        threadContext: String,
        onResult: (Result<String>) -> Unit,
    ) {
        runPrompt(
            context = context,
            system = "You draft short SMS replies. Output only the reply text, no quotes or labels. Keep it under 160 characters when possible.",
            user = "Conversation:\n$threadContext\n\nDraft a natural reply:",
            onResult = onResult,
        )
    }

    fun rewriteMessage(
        context: Context,
        draft: String,
        tone: String,
        onResult: (Result<String>) -> Unit,
    ) {
        runPrompt(
            context = context,
            system = "Rewrite SMS drafts. Output only the rewritten message.",
            user = "Rewrite this message to be $tone:\n$draft",
            onResult = onResult,
        )
    }

    fun summarizeThread(
        context: Context,
        messages: String,
        onResult: (Result<String>) -> Unit,
    ) {
        runPrompt(
            context = context,
            system = "Summarize SMS threads in 2-4 bullet points. Be concise.",
            user = "Summarize:\n$messages",
            onResult = onResult,
        )
    }

    private fun runPrompt(
        context: Context,
        system: String,
        user: String,
        onResult: (Result<String>) -> Unit,
    ) {
        if (!isAvailable(context)) {
            onResult(Result.failure(IllegalStateException("AI not configured or locked")))
            return
        }
        ensureBackgroundThread {
            val result = createClient(context).complete(system, user)
            onResult(result)
        }
    }
}

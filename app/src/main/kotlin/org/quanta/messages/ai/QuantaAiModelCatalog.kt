package org.quanta.messages.ai

data class QuantaAiModelPreset(
    val id: String,
    val displayName: String,
    val apiModelName: String,
    val descriptionRes: Int,
    val ggufUrl: String? = null,
    val ggufFileName: String? = null,
    val sizeLabel: String? = null,
)

object QuantaAiModelCatalog {

    const val DEFAULT_CLOUD_ID = "gpt-4o-mini"
    const val DEFAULT_LOCAL_ID = "vibethinker-3b-q4"

    val presets = listOf(
        QuantaAiModelPreset(
            id = "gpt-4o-mini",
            displayName = "GPT-4o mini (cloud)",
            apiModelName = "gpt-4o-mini",
            descriptionRes = org.quanta.messages.R.string.ai_model_gpt4o_mini_desc,
        ),
        QuantaAiModelPreset(
            id = "gpt-4o",
            displayName = "GPT-4o (cloud)",
            apiModelName = "gpt-4o",
            descriptionRes = org.quanta.messages.R.string.ai_model_gpt4o_desc,
        ),
        QuantaAiModelPreset(
            id = "vibethinker-3b-q4",
            displayName = "VibeThinker 3B (Q4_K_M)",
            apiModelName = "prithivMLmods/VibeThinker-3B-GGUF:Q4_K_M",
            descriptionRes = org.quanta.messages.R.string.ai_model_vibethinker_desc,
            ggufUrl = "https://huggingface.co/prithivMLmods/VibeThinker-3B-GGUF/resolve/main/VibeThinker-3B.Q4_K_M.gguf",
            ggufFileName = "VibeThinker-3B.Q4_K_M.gguf",
            sizeLabel = "~1.9 GB",
        ),
        QuantaAiModelPreset(
            id = "qwen25-05b-q4",
            displayName = "Qwen 2.5 0.5B (Q4)",
            apiModelName = "Qwen/Qwen2.5-0.5B-Instruct-GGUF:Q4_K_M",
            descriptionRes = org.quanta.messages.R.string.ai_model_qwen_small_desc,
            ggufUrl = "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf",
            ggufFileName = "qwen2.5-0.5b-instruct-q4_k_m.gguf",
            sizeLabel = "~400 MB",
        ),
        QuantaAiModelPreset(
            id = "gemma-2b-q4",
            displayName = "Gemma 2 2B (Q4)",
            apiModelName = "google/gemma-2-2b-it-GGUF:Q4_K_M",
            descriptionRes = org.quanta.messages.R.string.ai_model_gemma_desc,
            ggufUrl = "https://huggingface.co/bartowski/gemma-2-2b-it-GGUF/resolve/main/gemma-2-2b-it-Q4_K_M.gguf",
            ggufFileName = "gemma-2-2b-it-Q4_K_M.gguf",
            sizeLabel = "~1.6 GB",
        ),
        QuantaAiModelPreset(
            id = "custom",
            displayName = "Custom model name",
            apiModelName = "",
            descriptionRes = org.quanta.messages.R.string.ai_model_custom_desc,
        ),
    )

    fun fromId(id: String): QuantaAiModelPreset =
        presets.find { it.id == id } ?: presets.first()

    /** A preset is "local" if it ships a GGUF for use with a local server. */
    fun isLocalPreset(preset: QuantaAiModelPreset): Boolean = preset.ggufUrl != null

    fun modelsDir(context: android.content.Context): java.io.File =
        java.io.File(context.filesDir, "ai-models").apply { mkdirs() }

    fun localGgufFile(context: android.content.Context, preset: QuantaAiModelPreset): java.io.File? {
        val name = preset.ggufFileName ?: return null
        return java.io.File(modelsDir(context), name)
    }

    fun isDownloaded(context: android.content.Context, preset: QuantaAiModelPreset): Boolean {
        val file = localGgufFile(context, preset) ?: return false
        return file.exists() && file.length() > 1024
    }
}

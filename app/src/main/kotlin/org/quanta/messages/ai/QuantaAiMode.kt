package org.quanta.messages.ai

enum class QuantaAiMode(val id: String) {
    OFF("off"),
    OPENAI_COMPAT("openai_compat"),
    LOCAL_SERVER("local_server");

    companion object {
        fun fromId(id: String): QuantaAiMode = entries.find { it.id == id } ?: OFF
    }
}

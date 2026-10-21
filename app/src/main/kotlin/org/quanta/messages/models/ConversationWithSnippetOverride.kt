package org.quanta.messages.models

import androidx.room.ColumnInfo
import androidx.room.Embedded

data class ConversationWithSnippetOverride(
    @ColumnInfo(name = "new_snippet") val snippet: String?,
    @Embedded val conversation: Conversation
) {
    fun toConversation() =
        // Empty string must not wipe a good telephony/DB snippet (common for image-only MMS).
        if (snippet.isNullOrBlank()) {
            conversation
        } else {
            conversation.copy(snippet = snippet)
        }
}

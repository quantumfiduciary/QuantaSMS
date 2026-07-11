package org.quanta.messages.helpers

import android.content.Context
import org.quanta.messages.R
import org.quanta.messages.extensions.config
import org.quanta.messages.models.Message

object ReadAloudHelper {

    fun speakBodies(context: Context, messages: List<Message>): List<String> {
        val filtered = filterMessages(context, messages)
        return filtered.mapNotNull { speakSingleMessage(context, it) }
    }

    fun speakLastMessage(context: Context, messages: List<Message>): List<String> {
        val last = messages.lastOrNull { it.body.isNotBlank() } ?: return emptyList()
        return listOfNotNull(speakSingleMessage(context, last))
    }

    fun speakFullThread(context: Context, messages: List<Message>): List<String> {
        return messages
            .filter { it.body.isNotBlank() }
            .takeLast(50)
            .mapNotNull { speakSingleMessage(context, it) }
    }

    fun speakSingleMessage(context: Context, message: Message): String? {
        if (message.body.isBlank()) return null
        val sender = if (message.isReceivedMessage()) {
            message.senderName.ifBlank { message.senderPhoneNumber }
        } else {
            context.getString(R.string.me)
        }
        return "$sender says: ${message.body}"
    }

    fun filterMessages(context: Context, messages: List<Message>): List<Message> {
        val withText = messages.filter { it.body.isNotBlank() }
        return when (context.config.readAloudScope) {
            READ_ALOUD_INCOMING_ONLY -> withText.filter { it.isReceivedMessage() }
            READ_ALOUD_LAST_ONE -> withText.takeLast(1)
            READ_ALOUD_LAST_N -> withText.takeLast(context.config.readAloudMessageCount.coerceIn(1, 50))
            else -> withText.takeLast(50)
        }
    }

    fun scopeLabel(context: Context): String {
        return when (context.config.readAloudScope) {
            READ_ALOUD_LAST_ONE -> context.getString(R.string.read_aloud_scope_last_one)
            READ_ALOUD_LAST_N -> context.getString(
                R.string.read_aloud_scope_last_n,
                context.config.readAloudMessageCount,
            )
            READ_ALOUD_INCOMING_ONLY -> context.getString(R.string.read_aloud_scope_incoming)
            else -> context.getString(R.string.read_aloud_scope_thread)
        }
    }
}

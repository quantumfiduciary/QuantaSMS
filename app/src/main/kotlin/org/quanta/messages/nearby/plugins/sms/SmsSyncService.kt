package org.quanta.messages.nearby.plugins.sms

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import org.quanta.messages.extensions.config
import org.quanta.messages.extensions.getConversations
import org.quanta.messages.extensions.getMessages
import org.quanta.messages.messaging.sendMessageCompat
import org.quanta.messages.models.Conversation

@Serializable
data class SmsConversationDto(
    val threadId: Long,
    val title: String,
    val snippet: String,
    val date: Int,
    val unreadCount: Int,
    val phoneNumber: String,
)

@Serializable
data class SmsMessageDto(
    val id: Long,
    val threadId: Long,
    val body: String,
    val date: Int,
    val isIncoming: Boolean,
    val sender: String,
)

object SmsSyncService {

    fun listConversations(context: Context): List<SmsConversationDto> {
        if (!context.config.companionSmsSync) return emptyList()
        return context.getConversations().map { it.toDto() }
    }

    fun listMessages(
        context: Context,
        threadId: Long,
        limit: Int = 50,
        offset: Int = 0,
    ): List<SmsMessageDto> {
        if (!context.config.companionSmsSync) return emptyList()
        return context.getMessages(threadId)
            .drop(offset)
            .take(limit)
            .map { msg ->
                SmsMessageDto(
                    id = msg.id,
                    threadId = msg.threadId,
                    body = msg.body,
                    date = msg.date,
                    isIncoming = msg.isReceivedMessage(),
                    sender = msg.senderPhoneNumber.ifBlank { msg.senderName },
                )
            }
    }

    fun sendMessage(
        context: Context,
        addresses: List<String>,
        body: String,
        subId: Int? = null,
    ): Boolean {
        if (!context.config.companionSmsSync || body.isBlank() || addresses.isEmpty()) {
            return false
        }
        if (context.config.localOnlyMode) return false
        return runCatching {
            context.sendMessageCompat(
                text = body,
                addresses = addresses,
                subId = subId,
                attachments = emptyList(),
            )
            true
        }.getOrDefault(false)
    }

    fun conversationsJson(context: Context): JsonObject = buildJsonObject {
        put("conversations", buildJsonArray {
            listConversations(context).forEach { dto ->
                add(conversationToJson(dto))
            }
        })
    }

    fun messagesJson(context: Context, threadId: Long, limit: Int, offset: Int): JsonObject =
        buildJsonObject {
            put("threadId", JsonPrimitive(threadId))
            put("messages", buildJsonArray {
                listMessages(context, threadId, limit, offset).forEach { dto ->
                    add(messageToJson(dto))
                }
            })
        }

    private fun Conversation.toDto() = SmsConversationDto(
        threadId = threadId,
        title = title,
        snippet = snippet,
        date = date,
        unreadCount = unreadCount,
        phoneNumber = phoneNumber,
    )

    private fun conversationToJson(dto: SmsConversationDto): JsonObject = buildJsonObject {
        put("threadId", JsonPrimitive(dto.threadId))
        put("title", JsonPrimitive(dto.title))
        put("snippet", JsonPrimitive(dto.snippet))
        put("date", JsonPrimitive(dto.date))
        put("unreadCount", JsonPrimitive(dto.unreadCount))
        put("phoneNumber", JsonPrimitive(dto.phoneNumber))
    }

    private fun messageToJson(dto: SmsMessageDto): JsonObject = buildJsonObject {
        put("id", JsonPrimitive(dto.id))
        put("threadId", JsonPrimitive(dto.threadId))
        put("body", JsonPrimitive(dto.body))
        put("date", JsonPrimitive(dto.date))
        put("isIncoming", JsonPrimitive(dto.isIncoming))
        put("sender", JsonPrimitive(dto.sender))
    }
}

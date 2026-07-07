package org.quanta.messages.nearby.plugins

object QuantaPacketTypes {
    const val PING = "quanta.ping"
    const val PONG = "quanta.pong"

    const val SMS_REQUEST_CONVERSATIONS = "quanta.sms.request_conversations"
    const val SMS_CONVERSATIONS = "quanta.sms.conversations"
    const val SMS_REQUEST_MESSAGES = "quanta.sms.request_messages"
    const val SMS_MESSAGES = "quanta.sms.messages"
    const val SMS_SEND = "quanta.sms.send"
    const val SMS_SEND_RESULT = "quanta.sms.send_result"

    const val TELEPHONY = "quanta.telephony"
    const val TELEPHONY_MUTE = "quanta.telephony.request_mute"

    const val NOTIFICATION = "quanta.notification"
    const val NOTIFICATION_REPLY = "quanta.notification.reply"

    const val CLIPBOARD = "quanta.clipboard"
    const val CLIPBOARD_CONNECT = "quanta.clipboard.connect"

    const val FINDMYPHONE = "quanta.findmyphone.request"

    val ALL_CAPABILITIES = listOf(
        PING,
        SMS_REQUEST_CONVERSATIONS,
        SMS_REQUEST_MESSAGES,
        SMS_SEND,
        TELEPHONY,
        NOTIFICATION,
        NOTIFICATION_REPLY,
        CLIPBOARD,
        FINDMYPHONE,
    )
}

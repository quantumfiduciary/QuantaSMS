package org.quanta.messages.messaging

import android.content.Context
import android.telephony.SmsMessage
import android.util.Patterns
import android.widget.Toast.LENGTH_LONG
import com.klinker.android.send_message.Settings
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.quanta.messages.R
import org.quanta.messages.extensions.config
import org.quanta.messages.extensions.getThreadId
import org.quanta.messages.extensions.messagingUtils
import org.quanta.messages.extensions.shortcutHelper
import org.quanta.messages.extensions.updateLastConversationMessage
import org.quanta.messages.helpers.refreshConversations
import org.quanta.messages.messaging.SmsException.Companion.EMPTY_DESTINATION_ADDRESS
import org.quanta.messages.messaging.SmsException.Companion.ERROR_PERSISTING_MESSAGE
import org.quanta.messages.messaging.SmsException.Companion.ERROR_SENDING_MESSAGE
import org.quanta.messages.models.Attachment

@Deprecated("TODO: Move/rewrite messaging config code into the app.")
fun Context.getSendMessageSettings(): Settings {
    val settings = Settings()
    settings.useSystemSending = true
    settings.deliveryReports = config.enableDeliveryReports
    settings.sendLongAsMms = config.sendLongMessageMMS
    settings.sendLongAsMmsAfter = 1
    settings.group = config.sendGroupMessageMMS
    return settings
}

fun Context.isLongMmsMessage(text: String, settings: Settings = getSendMessageSettings()): Boolean {
    val data = SmsMessage.calculateLength(text, false)
    val numPages = data.first()
    return numPages > settings.sendLongAsMmsAfter && settings.sendLongAsMms
}

/** Sends the message using the in-app SmsManager API wrappers if it's an SMS or using android-smsmms for MMS. */
fun Context.sendMessageCompat(
    text: String,
    addresses: List<String>,
    subId: Int?,
    attachments: List<Attachment>,
    messageId: Long? = null
) {
    val settings = getSendMessageSettings()
    if (subId != null) {
        settings.subscriptionId = subId
    }

    var outboundText = text
    if (attachments.isEmpty() && addresses.size == 1) {
        val phone = addresses.first()
        val threadId = getThreadId(setOf(phone))
        if (config.smsE2eEnabled && config.isSmsEncryptedThread(threadId)) {
            outboundText = org.quanta.messages.crypto.SmsE2EEncryption.encrypt(this, text, phone) ?: text
        }
    }

    val messagingUtils = messagingUtils
    val isMms = attachments.isNotEmpty() || isLongMmsMessage(outboundText, settings)
            || addresses.size > 1 && settings.group
    if (isMms && config.localOnlyMode) {
        toast(R.string.local_only_mode_summary, LENGTH_LONG)
        return
    }
    if (isMms) {
        // Multiple attachments are separate MMS transactions. Sending them back-to-back
        // trips SmsManager.RESULT_ERROR_LIMIT_EXCEEDED (error code 5), so pace them.
        if (attachments.size > 1) {
            ensureBackgroundThread {
                try {
                    attachments.forEachIndexed { index, attachment ->
                        val partText = if (index == attachments.lastIndex) outboundText else ""
                        messagingUtils.sendMmsMessage(partText, addresses, attachment, settings, messageId)
                        if (index < attachments.lastIndex) {
                            try {
                                Thread.sleep(MMS_MULTI_SEND_PACING_MS)
                            } catch (_: InterruptedException) {
                            }
                        }
                    }
                } finally {
                    refreshConversationAfterSend(addresses)
                }
            }
        } else {
            messagingUtils.sendMmsMessage(
                outboundText,
                addresses,
                attachments.firstOrNull(),
                settings,
                messageId
            )
            ensureBackgroundThread {
                refreshConversationAfterSend(addresses)
            }
        }
    } else {
        try {
            messagingUtils.sendSmsMessage(
                text = outboundText,
                addresses = addresses.toSet(),
                subId = settings.subscriptionId,
                requireDeliveryReport = settings.deliveryReports,
                messageId = messageId
            )
        } catch (e: SmsException) {
            when (e.errorCode) {
                EMPTY_DESTINATION_ADDRESS -> toast(
                    id = R.string.empty_destination_address,
                    length = LENGTH_LONG
                )

                ERROR_PERSISTING_MESSAGE -> toast(
                    id = R.string.unable_to_save_message,
                    length = LENGTH_LONG
                )

                ERROR_SENDING_MESSAGE -> {
                    val detail = e.message?.takeIf { it.isNotBlank() }
                    toast(
                        msg = detail
                            ?: getString(R.string.unknown_error_occurred_sending_message, e.errorCode),
                        length = LENGTH_LONG
                    )
                }
            }
        } catch (e: Exception) {
            showErrorToast(e)
        }
        ensureBackgroundThread {
            refreshConversationAfterSend(addresses)
        }
    }
}

private fun Context.refreshConversationAfterSend(addresses: List<String>) {
    val threadId = getThreadId(addresses.toSet())
    shortcutHelper.reportSendMessageUsage(threadId)
    try {
        updateLastConversationMessage(threadId)
    } catch (_: Exception) {
    }
    refreshConversations()
}

private const val MMS_MULTI_SEND_PACING_MS = 1600L

/**
 * Check if a given "address" is a short code.
 * There's not much info available on these special numbers, even the wikipedia page (https://en.wikipedia.org/wiki/Short_code)
 * contains outdated information regarding max number of digits. The exact parameters for short codes can vary by country and by carrier.
 */
fun isShortCodeWithLetters(address: String): Boolean {
    if (Patterns.EMAIL_ADDRESS.matcher(address).matches()) {
        // emails are not short codes: https://github.com/FossifyOrg/Messages/issues/115
        return false
    }

    return address.any { it.isLetter() }
}

package org.quanta.messages.helpers

import android.os.Build
import android.telephony.SubscriptionInfo

object SimSubscriptionHelper {

    /** Human-readable label for dual-SIM / eSIM picker (carrier, slot, eSIM badge, number). */
    fun label(info: SubscriptionInfo): String {
        val name = info.displayName?.toString().orEmpty()
            .ifBlank { info.carrierName?.toString().orEmpty() }
            .ifBlank { "Line ${info.simSlotIndex + 1}" }

        val badges = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && info.isEmbedded) {
            badges += "eSIM"
        } else if (info.simSlotIndex >= 0) {
            badges += "SIM ${info.simSlotIndex + 1}"
        }

        val number = info.number?.takeIf { it.isNotBlank() }
        return buildString {
            append(name)
            if (badges.isNotEmpty()) {
                append(" (")
                append(badges.joinToString(", "))
                append(')')
            }
            if (number != null) {
                append(" — ")
                append(number)
            }
        }
    }

    fun shortLabel(info: SubscriptionInfo): String {
        val base = label(info)
        return if (base.length > 48) base.take(45) + "…" else base
    }
}

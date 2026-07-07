package org.quanta.messages.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import org.fossify.commons.helpers.SimpleContactsHelper
import org.fossify.commons.helpers.ensureBackgroundThread
import org.quanta.messages.extensions.config
import org.quanta.messages.nearby.plugins.impl.TelephonyPlugin

class TelephonyStateReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (!context.config.companionTelephony) return
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        val number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER).orEmpty()
        ensureBackgroundThread {
            when (state) {
                TelephonyManager.EXTRA_STATE_RINGING -> {
                    TelephonyPlugin.broadcastEvent(
                        context,
                        event = "ringing",
                        number = number,
                        contactName = resolveName(context, number),
                    )
                }
                TelephonyManager.EXTRA_STATE_IDLE -> {
                    // missed call detection would need prior state tracking; skip for MVP
                }
            }
        }
    }

    private fun resolveName(context: Context, number: String): String {
        if (number.isBlank()) return ""
        return runCatching {
            SimpleContactsHelper(context).getNameFromPhoneNumber(number)
        }.getOrDefault(number)
    }
}

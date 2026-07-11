package org.quanta.messages

import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import org.fossify.commons.FossifyApp
import org.fossify.commons.extensions.hasPermission
import org.fossify.commons.helpers.PERMISSION_READ_CONTACTS
import org.fossify.commons.helpers.ensureBackgroundThread
import org.quanta.messages.extensions.rescheduleAllScheduledMessages
import org.quanta.messages.extensions.config
import org.quanta.messages.gateway.GatewayController
import org.quanta.messages.helpers.ClipboardAutoClear
import org.quanta.messages.helpers.MessagingCache
import org.quanta.messages.crypto.QuantaCryptoProvider
import org.quanta.messages.helpers.QuantaCrashGuard
import org.quanta.messages.helpers.QuantaFossifyBypass
import org.quanta.messages.nearby.NearbyManager

class App : FossifyApp() {
    override val isAppLockFeatureAvailable = true

    override fun onCreate() {
        super.onCreate()
        QuantaCryptoProvider.ensure()
        QuantaCrashGuard.install(this)
        QuantaFossifyBypass.init(this)
        GatewayController.applyState(this)
        ClipboardAutoClear.applyState(this)
        if (hasPermission(PERMISSION_READ_CONTACTS)) {
            listOf(
                ContactsContract.Contacts.CONTENT_URI,
                ContactsContract.Data.CONTENT_URI,
                ContactsContract.DisplayPhoto.CONTENT_URI
            ).forEach {
                try {
                    contentResolver.registerContentObserver(it, true, contactsObserver)
                } catch (_: Exception) {
                }
            }
        }

        ensureBackgroundThread {
            rescheduleAllScheduledMessages()
            if (config.nearbyEnabled && !config.nearbyStartPending) {
                NearbyManager.applyState(this)
            }
        }
    }

    private val contactsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            MessagingCache.namePhoto.evictAll()
            MessagingCache.participantsCache.evictAll()
        }
    }
}

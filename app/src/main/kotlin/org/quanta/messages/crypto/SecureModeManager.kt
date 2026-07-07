package org.quanta.messages.crypto

import android.content.Context
import org.quanta.messages.extensions.config
import org.quanta.messages.nearby.NearbyManager
import org.quanta.messages.nearby.db.NearbyDatabase

object SecureModeManager {

    fun apply(context: Context, enabled: Boolean) {
        val config = context.config
        config.secureModeEnabled = enabled
        if (enabled) {
            config.smsE2eEnabled = true
            config.smsEncryptDrafts = true
            config.nearbyE2eEnabled = true
            config.nearbyStealthMode = true
            config.nearbyCertPinning = true
            config.nearbyEncryptAtRest = true
            if (!config.nearbyEncryptDb) {
                config.nearbyEncryptDb = true
                NearbyDatabase.migrateToEncrypted(context)
            }
            config.companionWebEnabled = true
            config.companionSmsSync = true
            config.companionTelephony = true
            config.companionNotificationRelay = true
            config.companionFindPhone = true
            config.companionMdns = true
            NearbyManager.applyState(context)
        }
    }

    fun isActive(context: Context): Boolean = context.config.secureModeEnabled
}

package org.quanta.messages.helpers

import android.content.Context
import org.fossify.commons.extensions.baseConfig
import org.fossify.commons.helpers.SIDELOADING_FALSE

/**
 * Quanta is an open-source fork — disable Fossify "fake app" / sideload / Thank You locks.
 */
object QuantaFossifyBypass {

    fun init(context: Context) {
        val base = context.baseConfig
        base.hadThankYouInstalled = true
        base.appSideloadingStatus = SIDELOADING_FALSE
    }
}

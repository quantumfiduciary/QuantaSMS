package org.quanta.messages.helpers

import android.app.Activity
import android.view.WindowManager
import org.quanta.messages.extensions.config

object PrivacyHelper {

    fun applyWindowFlags(activity: Activity) {
        if (activity.config.screenshotBlock || activity.config.hideRecentsPreview) {
            activity.window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}

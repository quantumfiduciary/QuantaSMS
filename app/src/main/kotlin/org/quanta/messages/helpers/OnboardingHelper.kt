package org.quanta.messages.helpers

import android.app.Activity
import android.content.Context
import android.content.Intent
import org.quanta.messages.activities.HelpGuideActivity
import org.quanta.messages.extensions.config

object OnboardingHelper {

    fun isComplete(context: Context): Boolean = context.config.onboardingComplete

    fun markComplete(context: Context) {
        context.config.onboardingComplete = true
    }

    fun launchIfNeeded(context: Context): Boolean {
        if (isComplete(context)) return false
        val launch = Runnable {
            if (isComplete(context)) return@Runnable
            if (context is Activity && (context.isFinishing || context.isDestroyed)) return@Runnable
            try {
                context.startActivity(
                    Intent(context, HelpGuideActivity::class.java).apply {
                        putExtra(HelpGuideActivity.EXTRA_FIRST_RUN, true)
                    },
                )
            } catch (_: Exception) {
            }
        }
        if (context is Activity) {
            context.window?.decorView?.post(launch) ?: launch.run()
        } else {
            launch.run()
        }
        return true
    }
}

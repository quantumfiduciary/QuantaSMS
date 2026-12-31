package org.quanta.messages.activities

import android.content.Intent
import org.fossify.commons.activities.BaseSplashActivity

class SplashActivity : BaseSplashActivity() {
    private var openedInbox = false
    private var openingInbox = false

    override fun initActivity() {
        openInbox()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openInbox()
    }

    override fun onResume() {
        super.onResume()
        if (openedInbox && !openingInbox) {
            finish()
            return
        }
        openingInbox = false
    }

    private fun openInbox() {
        openedInbox = true
        openingInbox = true
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
        )
    }
}

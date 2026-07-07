package org.quanta.messages.helpers

import android.app.Activity
import android.content.Intent
import android.net.Uri

object SupportHelper {
    const val DONATE_URL = "https://buymeacoffee.com/quantumelements"
    const val GITHUB_URL = "https://github.com/quantumfiduciary"
    const val GITHUB_SPONSORS_URL = "https://github.com/sponsors/quantumfiduciary"
    const val GITHUB_REPO_URL = "https://github.com/quantumfiduciary/QuantaSMS"

    fun openDonationPage(activity: Activity) {
        openUrl(activity, DONATE_URL)
    }

    fun openGitHubSponsors(activity: Activity) {
        openUrl(activity, GITHUB_SPONSORS_URL)
    }

    fun openGitHubProfile(activity: Activity) {
        openUrl(activity, GITHUB_URL)
    }

    fun openProjectRepo(activity: Activity) {
        openUrl(activity, GITHUB_REPO_URL)
    }

    private fun openUrl(activity: Activity, url: String) {
        activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

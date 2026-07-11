package org.quanta.messages.activities

import android.content.Intent
import android.os.Bundle
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.formatDateOrTime
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.models.RadioItem
import org.quanta.messages.BuildConfig
import org.quanta.messages.R
import org.quanta.messages.databinding.ActivityQuantaAboutBinding
import org.quanta.messages.extensions.config
import org.quanta.messages.helpers.APP_UPDATE_MODE_AUTO
import org.quanta.messages.helpers.APP_UPDATE_MODE_NOTIFY
import org.quanta.messages.helpers.APP_UPDATE_MODE_OFF
import org.quanta.messages.helpers.AppUpdateChecker
import org.quanta.messages.helpers.SupportHelper

class QuantaAboutActivity : SimpleActivity() {

    private val binding by viewBinding(ActivityQuantaAboutBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)

        setupEdgeToEdge(padBottomSystem = listOf(binding.aboutScroll))
        setupMaterialScrollListener(binding.aboutScroll, binding.aboutAppbar)

        binding.aboutVersion.text = getString(R.string.version_x, BuildConfig.VERSION_NAME)
        binding.aboutHelpLink.setOnClickListener {
            startActivity(Intent(this, HelpGuideActivity::class.java))
        }
        binding.aboutSponsorGithub.setOnClickListener {
            SupportHelper.openGitHubSponsors(this)
        }
        binding.aboutSponsorBmc.setOnClickListener {
            SupportHelper.openDonationPage(this)
        }
        binding.aboutSourceCode.setOnClickListener {
            SupportHelper.openProjectRepo(this)
        }
        binding.aboutLicenses.setOnClickListener {
            ConfirmationDialog(
                activity = this,
                message = "",
                messageId = R.string.about_licenses_body,
                positive = org.fossify.commons.R.string.ok,
            ) { }
        }
        binding.aboutDonate.setOnClickListener {
            SupportHelper.openDonationPage(this)
        }
        binding.aboutCheckUpdates.setOnClickListener {
            AppUpdateChecker.checkForUpdate(this, manual = true, onComplete = null)
        }
        binding.aboutUpdateMode.setOnClickListener { pickUpdateMode() }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.aboutAppbar, NavigationIcon.Arrow)
        binding.aboutHolder.setBackgroundColor(getProperBackgroundColor())
        updateTextColors(binding.aboutHolder)
        binding.aboutUpdateMode.text = getString(
            R.string.app_update_mode_label,
            AppUpdateChecker.updateModeLabel(this),
        )
        val lastCheck = config.appUpdateLastCheckMs
        binding.aboutUpdateLastCheck.text = if (lastCheck > 0L) {
            getString(
                R.string.app_update_last_checked,
                lastCheck.formatDateOrTime(
                    context = this,
                    hideTimeOnOtherDays = false,
                    showCurrentYear = true,
                ),
            )
        } else {
            getString(R.string.app_update_never_checked)
        }
    }

    private fun pickUpdateMode() {
        val items = arrayListOf(
            RadioItem(0, getString(R.string.app_update_mode_notify), APP_UPDATE_MODE_NOTIFY),
            RadioItem(1, getString(R.string.app_update_mode_auto), APP_UPDATE_MODE_AUTO),
            RadioItem(2, getString(R.string.app_update_mode_off), APP_UPDATE_MODE_OFF),
        )
        val checked = when (config.appUpdateMode) {
            APP_UPDATE_MODE_AUTO -> 1
            APP_UPDATE_MODE_OFF -> 2
            else -> 0
        }
        RadioGroupDialog(this, items, checked) { selected ->
            config.appUpdateMode = selected as String
            binding.aboutUpdateMode.text = getString(
                R.string.app_update_mode_label,
                AppUpdateChecker.updateModeLabel(this),
            )
            if (config.appUpdateMode != APP_UPDATE_MODE_OFF) {
                toast(R.string.app_update_mode_saved)
            }
        }
    }
}

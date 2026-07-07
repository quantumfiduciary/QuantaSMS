package org.quanta.messages.activities

import android.content.Intent
import android.os.Bundle
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.quanta.messages.BuildConfig
import org.quanta.messages.R
import org.quanta.messages.databinding.ActivityQuantaAboutBinding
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
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.aboutAppbar, NavigationIcon.Arrow)
        binding.aboutHolder.setBackgroundColor(getProperBackgroundColor())
        updateTextColors(binding.aboutHolder)
    }
}

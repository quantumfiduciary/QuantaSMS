package org.quanta.messages.activities

import android.content.Intent
import android.os.Bundle
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.quanta.messages.databinding.ActivityHelpGuideBinding
import org.quanta.messages.helpers.OnboardingHelper
import org.quanta.messages.helpers.UiSoundHelper

class HelpGuideActivity : SimpleActivity() {

    companion object {
        const val EXTRA_FIRST_RUN = "first_run"
    }

    private val binding by viewBinding(ActivityHelpGuideBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)

        setupEdgeToEdge(padBottomSystem = listOf(binding.helpScroll))
        setupMaterialScrollListener(
            scrollingView = binding.helpScroll,
            topAppBar = binding.helpAppbar,
        )

        val firstRun = intent.getBooleanExtra(EXTRA_FIRST_RUN, false)
        binding.helpGetStarted.beVisibleIf(firstRun)
        binding.helpGetStarted.setOnClickListener {
            OnboardingHelper.markComplete(this)
            finish()
        }

        linkCard(binding.helpCardSearch) {
            startActivity(Intent(this, SearchActivity::class.java))
        }
        linkCard(binding.helpCardAppearance) {
            startActivity(Intent(this, AppearanceActivity::class.java))
        }
        linkCard(binding.helpCardPrivacy) {
            startActivity(Intent(this, PrivacySettingsActivity::class.java))
        }
        linkCard(binding.helpCardCompose) {
            startActivity(Intent(this, ComposeSettingsActivity::class.java))
        }
        linkCard(binding.helpCardVoice) {
            startActivity(Intent(this, VoiceSettingsActivity::class.java))
        }
        linkCard(binding.helpCardNearby) {
            startActivity(Intent(this, NearbySettingsActivity::class.java))
        }
        linkCard(binding.helpCardCompanion) {
            startActivity(Intent(this, CompanionActivity::class.java))
        }
    }

    private fun linkCard(card: android.view.View, action: () -> Unit) {
        card.setOnClickListener {
            UiSoundHelper.playClick(this)
            action()
        }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.helpAppbar, NavigationIcon.Arrow)
        binding.helpHolder.setBackgroundColor(getProperBackgroundColor())
        updateTextColors(binding.helpHolder)
        binding.helpGetStarted.setBackgroundColor(getProperPrimaryColor())
    }
}

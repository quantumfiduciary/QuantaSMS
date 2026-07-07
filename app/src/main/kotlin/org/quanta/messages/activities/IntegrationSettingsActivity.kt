package org.quanta.messages.activities

import android.os.Bundle
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.quanta.messages.databinding.ActivityIntegrationSettingsBinding
import org.quanta.messages.extensions.config
import org.quanta.messages.nearby.NearbyManager
import org.quanta.messages.services.ClipboardRelayService

class IntegrationSettingsActivity : SimpleActivity() {

    private val binding by viewBinding(ActivityIntegrationSettingsBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomSystem = listOf(binding.integrationScroll))
        setupMaterialScrollListener(binding.integrationScroll, binding.integrationAppbar)
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.integrationAppbar, NavigationIcon.Arrow)
        updateTextColors(binding.integrationHolder)
        bindSwitches()
    }

    private fun bindSwitches() {
        binding.integrationWeb.isChecked = config.companionWebEnabled
        binding.integrationSms.isChecked = config.companionSmsSync
        binding.integrationTelephony.isChecked = config.companionTelephony
        binding.integrationNotifications.isChecked = config.companionNotificationRelay
        binding.integrationClipboard.isChecked = config.companionClipboard
        binding.integrationClipboardPasswords.isChecked = config.companionClipboardPasswords
        binding.integrationFindPhone.isChecked = config.companionFindPhone
        binding.integrationMdns.isChecked = config.companionMdns

        binding.integrationWeb.setOnCheckedChangeListener { _, v -> config.companionWebEnabled = v }
        binding.integrationSms.setOnCheckedChangeListener { _, v -> config.companionSmsSync = v }
        binding.integrationTelephony.setOnCheckedChangeListener { _, v -> config.companionTelephony = v }
        binding.integrationNotifications.setOnCheckedChangeListener { _, v ->
            config.companionNotificationRelay = v
        }
        binding.integrationClipboard.setOnCheckedChangeListener { _, enabled ->
            config.companionClipboard = enabled
            if (enabled) ClipboardRelayService.start(this) else ClipboardRelayService.stop(this)
        }
        binding.integrationClipboardPasswords.setOnCheckedChangeListener { _, v ->
            config.companionClipboardPasswords = v
        }
        binding.integrationFindPhone.setOnCheckedChangeListener { _, v -> config.companionFindPhone = v }
        binding.integrationMdns.setOnCheckedChangeListener { _, enabled ->
            config.companionMdns = enabled
            NearbyManager.applyState(this)
        }
    }
}

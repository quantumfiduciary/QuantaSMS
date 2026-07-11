package org.quanta.messages.activities

import android.os.Bundle
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.models.RadioItem
import org.quanta.messages.R
import org.quanta.messages.databinding.ActivityIntegrationSettingsBinding
import org.quanta.messages.extensions.config
import org.quanta.messages.helpers.ClipboardAutoClear
import org.quanta.messages.helpers.QuantaSettingsUi
import org.quanta.messages.nearby.NearbyManager
import org.quanta.messages.services.ClipboardRelayService

class IntegrationSettingsActivity : SimpleActivity() {

    private val binding by viewBinding(ActivityIntegrationSettingsBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomSystem = listOf(binding.integrationScroll))
        setupMaterialScrollListener(binding.integrationScroll, binding.integrationAppbar)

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
            if (config.nearbyEnabled) {
                NearbyManager.applyState(this, userInitiated = true)
            }
        }
        binding.integrationClipboardAutoClear.setOnClickListener { pickClipboardAutoClear() }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.integrationAppbar, NavigationIcon.Arrow)
        QuantaSettingsUi.applySettingsChrome(this, binding.integrationHolder, binding.integrationAppbar)
        bindSwitches()
        refreshClipboardAutoClearLabel()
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
    }

    private fun refreshClipboardAutoClearLabel() {
        binding.integrationClipboardAutoClear.text =
            getString(R.string.clipboard_auto_clear_label, clipboardClearLabel(config.clipboardClearSeconds))
    }

    private fun clipboardClearLabel(seconds: Int): String = when (seconds) {
        0 -> getString(R.string.clipboard_never)
        30 -> getString(R.string.clipboard_30_seconds)
        60 -> getString(R.string.clipboard_1_minute)
        300 -> getString(R.string.clipboard_5_minutes)
        else -> getString(R.string.clipboard_30_seconds)
    }

    private fun pickClipboardAutoClear() {
        val items = arrayListOf(
            RadioItem(0, getString(R.string.clipboard_never), 0),
            RadioItem(1, getString(R.string.clipboard_30_seconds), 30),
            RadioItem(2, getString(R.string.clipboard_1_minute), 60),
            RadioItem(3, getString(R.string.clipboard_5_minutes), 300),
        )
        val checked = items.find { it.value == config.clipboardClearSeconds }?.id ?: 0
        RadioGroupDialog(this, items, checked) { selected ->
            config.clipboardClearSeconds = selected as Int
            ClipboardAutoClear.applyState(this)
            refreshClipboardAutoClearLabel()
        }
    }
}

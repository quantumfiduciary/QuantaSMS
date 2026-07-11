package org.quanta.messages.activities

import android.content.Intent
import android.os.Bundle
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.models.RadioItem
import org.quanta.messages.R
import org.quanta.messages.databinding.ActivityPrivacySettingsBinding
import org.quanta.messages.extensions.config
import org.quanta.messages.helpers.QuantaSettingsUi
import org.quanta.messages.helpers.AUTO_LOCK_1M
import org.quanta.messages.helpers.AUTO_LOCK_30S
import org.quanta.messages.helpers.AUTO_LOCK_5M
import org.quanta.messages.helpers.AUTO_LOCK_IMMEDIATE

class PrivacySettingsActivity : SimpleActivity() {

    private val binding by viewBinding(ActivityPrivacySettingsBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomSystem = listOf(binding.privacyScroll))
        setupMaterialScrollListener(binding.privacyScroll, binding.privacyAppbar)
        binding.privacyNearbyLink.setOnClickListener {
            startActivity(Intent(this, NearbySettingsActivity::class.java))
        }
        binding.privacyEncryptionLink.setOnClickListener {
            startActivity(Intent(this, EncryptionSettingsActivity::class.java))
        }
        binding.privacyAuditLogView.setOnClickListener {
            startActivity(Intent(this, AuditLogActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.privacyAppbar, NavigationIcon.Arrow)
        QuantaSettingsUi.applySettingsChrome(this, binding.privacyHolder, binding.privacyAppbar)
        bindSwitches()
        setupAutoLock()
    }

    private fun bindSwitches() = binding.apply {
        privacyScreenshotBlock.isChecked = config.screenshotBlock
        privacyScreenshotBlock.setOnCheckedChangeListener { _, v -> config.screenshotBlock = v }

        privacyHideRecents.isChecked = config.hideRecentsPreview
        privacyHideRecents.setOnCheckedChangeListener { _, v -> config.hideRecentsPreview = v }

        privacyBlockUnknown.isChecked = config.blockUnknownSenders
        privacyBlockUnknown.setOnCheckedChangeListener { _, v -> config.blockUnknownSenders = v }

        privacyLocalOnly.isChecked = config.localOnlyMode
        privacyLocalOnly.setOnCheckedChangeListener { _, v -> config.localOnlyMode = v }

        privacyConfirmSend.isChecked = config.confirmBeforeSend
        privacyConfirmSend.setOnCheckedChangeListener { _, v -> config.confirmBeforeSend = v }

        privacyConfirmSendGroups.isChecked = config.confirmBeforeSendGroups
        privacyConfirmSendGroups.setOnCheckedChangeListener { _, v -> config.confirmBeforeSendGroups = v }

        privacyAuditLog.isChecked = config.auditLogEnabled
        privacyAuditLog.setOnCheckedChangeListener { _, v -> config.auditLogEnabled = v }

        privacyKeywordsRegex.isChecked = config.blockKeywordsRegex
        privacyKeywordsRegex.setOnCheckedChangeListener { _, v -> config.blockKeywordsRegex = v }
    }

    private fun setupAutoLock() {
        val label = when (config.autoLockTimeout) {
            AUTO_LOCK_IMMEDIATE -> getString(R.string.auto_lock_immediate)
            AUTO_LOCK_30S -> getString(R.string.auto_lock_30s)
            AUTO_LOCK_5M -> getString(R.string.auto_lock_5m)
            else -> getString(R.string.auto_lock_1m)
        }
        binding.privacyAutoLock.text = "${getString(R.string.auto_lock_timeout)}: $label"
        binding.privacyAutoLock.setOnClickListener {
            val items = arrayListOf(
                RadioItem(AUTO_LOCK_IMMEDIATE, getString(R.string.auto_lock_immediate)),
                RadioItem(AUTO_LOCK_30S, getString(R.string.auto_lock_30s)),
                RadioItem(AUTO_LOCK_1M, getString(R.string.auto_lock_1m)),
                RadioItem(AUTO_LOCK_5M, getString(R.string.auto_lock_5m)),
            )
            RadioGroupDialog(this, items, config.autoLockTimeout) { selected ->
                config.autoLockTimeout = selected as Int
                setupAutoLock()
            }
        }
    }
}

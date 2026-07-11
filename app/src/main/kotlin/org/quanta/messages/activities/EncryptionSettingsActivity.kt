package org.quanta.messages.activities

import android.os.Bundle
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.quanta.messages.R
import org.quanta.messages.crypto.SecureModeManager
import org.quanta.messages.databinding.ActivityEncryptionSettingsBinding
import org.quanta.messages.extensions.config
import org.quanta.messages.helpers.QuantaSettingsUi
import org.quanta.messages.nearby.db.NearbyDatabase

class EncryptionSettingsActivity : SimpleActivity() {

    private val binding by viewBinding(ActivityEncryptionSettingsBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomSystem = listOf(binding.encryptionScroll))
        setupMaterialScrollListener(binding.encryptionScroll, binding.encryptionAppbar)
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.encryptionAppbar, NavigationIcon.Arrow)
        QuantaSettingsUi.applySettingsChrome(this, binding.encryptionHolder, binding.encryptionAppbar)
        bindSwitches()
    }

    private fun bindSwitches() {
        binding.encryptionSecureMode.isChecked = config.secureModeEnabled
        binding.encryptionSmsE2e.isChecked = config.smsE2eEnabled
        binding.encryptionSmsDrafts.isChecked = config.smsEncryptDrafts
        binding.encryptionNearbyE2e.isChecked = config.nearbyE2eEnabled
        binding.encryptionNearbyPinning.isChecked = config.nearbyCertPinning
        binding.encryptionNearbyDb.isChecked = config.nearbyEncryptDb
        binding.encryptionBackup.isChecked = config.encryptedBackupEnabled
        binding.encryptionBackupPassword.setText(config.encryptedBackupPassword)
        binding.encryptionBackupPassword.beVisibleIf(config.encryptedBackupEnabled)

        binding.encryptionSecureMode.setOnCheckedChangeListener { _, enabled ->
            if (enabled && !config.secureModeEnabled) {
                ConfirmationDialog(this, getString(R.string.secure_mode_confirm)) {
                    SecureModeManager.apply(this, true)
                    refreshFromConfig()
                }
                binding.encryptionSecureMode.isChecked = false
            } else if (!enabled) {
                config.secureModeEnabled = false
            }
        }
        binding.encryptionSmsE2e.setOnCheckedChangeListener { _, v -> config.smsE2eEnabled = v }
        binding.encryptionSmsDrafts.setOnCheckedChangeListener { _, v -> config.smsEncryptDrafts = v }
        binding.encryptionNearbyE2e.setOnCheckedChangeListener { _, v -> config.nearbyE2eEnabled = v }
        binding.encryptionNearbyPinning.setOnCheckedChangeListener { _, v -> config.nearbyCertPinning = v }
        binding.encryptionNearbyDb.setOnCheckedChangeListener { _, enabled ->
            if (enabled && !config.nearbyEncryptDb) {
                config.nearbyEncryptDb = true
                NearbyDatabase.migrateToEncrypted(this)
            } else if (!enabled && config.nearbyDbEncryptedMigrated) {
                binding.encryptionNearbyDb.isChecked = true
                toast(R.string.nearby_encrypt_db_irreversible)
            } else {
                config.nearbyEncryptDb = enabled
            }
        }
        binding.encryptionBackup.setOnCheckedChangeListener { _, enabled ->
            config.encryptedBackupEnabled = enabled
            binding.encryptionBackupPassword.beVisibleIf(enabled)
        }
    }

    private fun refreshFromConfig() {
        binding.encryptionSecureMode.isChecked = config.secureModeEnabled
        binding.encryptionSmsE2e.isChecked = config.smsE2eEnabled
        binding.encryptionSmsDrafts.isChecked = config.smsEncryptDrafts
        binding.encryptionNearbyE2e.isChecked = config.nearbyE2eEnabled
        binding.encryptionNearbyPinning.isChecked = config.nearbyCertPinning
        binding.encryptionNearbyDb.isChecked = config.nearbyEncryptDb
    }

    override fun onPause() {
        config.encryptedBackupPassword = binding.encryptionBackupPassword.text?.toString().orEmpty()
        super.onPause()
    }
}

package org.quanta.messages.activities

import android.content.Intent
import android.os.Bundle
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.quanta.messages.databinding.ActivityNearbySettingsBinding
import org.quanta.messages.extensions.config
import org.quanta.messages.nearby.NearbyManager

class NearbySettingsActivity : SimpleActivity() {

    private val binding by viewBinding(ActivityNearbySettingsBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomSystem = listOf(binding.nearbySettingsScroll))
        setupMaterialScrollListener(binding.nearbySettingsScroll, binding.nearbySettingsAppbar)
        binding.nearbyQrLink.setOnClickListener {
            startActivity(Intent(this, NearbyQrActivity::class.java))
        }
        binding.nearbyCompanionLink.setOnClickListener {
            startActivity(Intent(this, CompanionActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.nearbySettingsAppbar, NavigationIcon.Arrow)
        updateTextColors(binding.nearbySettingsHolder)
        binding.nearbyEnabledSwitch.isChecked = config.nearbyEnabled
        binding.nearbyAliasInput.setText(config.nearbyAlias)
        binding.nearbyAutoAcceptSwitch.isChecked = config.nearbyAutoAccept
        binding.nearbyStealthSwitch.isChecked = config.nearbyStealthMode
        binding.nearbyEncryptSwitch.isChecked = config.nearbyEncryptAtRest
        binding.nearbyPinInput.setText(config.nearbyPin)

        binding.nearbyEnabledSwitch.setOnCheckedChangeListener { _, enabled ->
            config.nearbyEnabled = enabled
            NearbyManager.applyState(this)
        }
        binding.nearbyStealthSwitch.setOnCheckedChangeListener { _, enabled ->
            config.nearbyStealthMode = enabled
            NearbyManager.applyState(this)
        }
    }

    override fun onPause() {
        config.nearbyAlias = binding.nearbyAliasInput.text?.toString()?.trim()
            ?.takeIf { it.isNotEmpty() } ?: config.nearbyAlias
        config.nearbyAutoAccept = binding.nearbyAutoAcceptSwitch.isChecked
        config.nearbyStealthMode = binding.nearbyStealthSwitch.isChecked
        config.nearbyEncryptAtRest = binding.nearbyEncryptSwitch.isChecked
        config.nearbyPin = binding.nearbyPinInput.text?.toString()?.trim().orEmpty()
        NearbyManager.applyState(this)
        super.onPause()
    }
}

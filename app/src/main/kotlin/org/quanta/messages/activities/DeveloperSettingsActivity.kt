package org.quanta.messages.activities

import android.os.Bundle
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.quanta.messages.R
import org.quanta.messages.databinding.ActivityDeveloperSettingsBinding
import org.quanta.messages.extensions.config
import org.quanta.messages.gateway.GatewayController
import org.quanta.messages.helpers.GATEWAY_MIN_PASSWORD_LENGTH
import org.quanta.messages.helpers.QuantaSettingsUi

class DeveloperSettingsActivity : SimpleActivity() {

    private val binding by viewBinding(ActivityDeveloperSettingsBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomSystem = listOf(binding.developerScroll))
        setupMaterialScrollListener(binding.developerScroll, binding.developerAppbar)
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.developerAppbar, NavigationIcon.Arrow)
        QuantaSettingsUi.applySettingsChrome(this, binding.developerHolder, binding.developerAppbar)
        binding.developerGatewaySwitch.isChecked = config.gatewayEnabled
        binding.developerGatewayLanSwitch.isChecked = config.gatewayAllowLan
        binding.developerNotificationDebug.isChecked = config.notificationDebug
        binding.developerGatewayPort.setText(config.gatewayPort.toString())
        binding.developerGatewayUsername.setText(config.gatewayUsername)
        binding.developerGatewayPassword.setText(config.gatewayPassword)
        binding.developerGatewayWebhook.setText(config.gatewayWebhookUrl)

        binding.developerGatewaySwitch.setOnCheckedChangeListener { _, enabled ->
            if (enabled) {
                persistGatewayFields()
                if (!GatewayController.hasSafeCredentials(this)) {
                    binding.developerGatewaySwitch.isChecked = false
                    config.gatewayEnabled = false
                    toast(
                        getString(
                            R.string.gateway_password_too_short,
                            GATEWAY_MIN_PASSWORD_LENGTH,
                        ),
                    )
                    return@setOnCheckedChangeListener
                }
            }
            config.gatewayEnabled = enabled
            GatewayController.applyState(this)
        }
        binding.developerGatewayLanSwitch.setOnCheckedChangeListener { _, allowLan ->
            config.gatewayAllowLan = allowLan
            if (config.gatewayEnabled) {
                GatewayController.applyState(this)
            }
        }
        binding.developerNotificationDebug.setOnCheckedChangeListener { _, v ->
            config.notificationDebug = v
        }
        binding.developerSaveGateway.setOnClickListener {
            persistGatewayFields()
            if (config.gatewayEnabled && !GatewayController.hasSafeCredentials(this)) {
                config.gatewayEnabled = false
                binding.developerGatewaySwitch.isChecked = false
                GatewayController.applyState(this)
                toast(
                    getString(
                        R.string.gateway_password_too_short,
                        GATEWAY_MIN_PASSWORD_LENGTH,
                    ),
                )
                return@setOnClickListener
            }
            GatewayController.applyState(this)
            toast(R.string.gateway_settings_saved)
        }
    }

    private fun persistGatewayFields() {
        config.gatewayPort = binding.developerGatewayPort.text.toString().toIntOrNull() ?: 8080
        config.gatewayUsername = binding.developerGatewayUsername.text.toString().trim()
        config.gatewayPassword = binding.developerGatewayPassword.text.toString()
        config.gatewayWebhookUrl = binding.developerGatewayWebhook.text.toString().trim()
        config.gatewayAllowLan = binding.developerGatewayLanSwitch.isChecked
    }
}

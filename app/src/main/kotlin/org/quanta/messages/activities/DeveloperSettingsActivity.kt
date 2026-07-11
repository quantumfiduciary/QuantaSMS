package org.quanta.messages.activities

import android.os.Bundle
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.quanta.messages.R
import org.quanta.messages.databinding.ActivityDeveloperSettingsBinding
import org.quanta.messages.extensions.config
import org.quanta.messages.gateway.GatewayController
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
        binding.developerNotificationDebug.isChecked = config.notificationDebug
        binding.developerGatewayPort.setText(config.gatewayPort.toString())
        binding.developerGatewayUsername.setText(config.gatewayUsername)
        binding.developerGatewayPassword.setText(config.gatewayPassword)
        binding.developerGatewayWebhook.setText(config.gatewayWebhookUrl)

        binding.developerGatewaySwitch.setOnCheckedChangeListener { _, enabled ->
            config.gatewayEnabled = enabled
            GatewayController.applyState(this)
        }
        binding.developerNotificationDebug.setOnCheckedChangeListener { _, v ->
            config.notificationDebug = v
        }
        binding.developerSaveGateway.setOnClickListener {
            config.gatewayPort = binding.developerGatewayPort.text.toString().toIntOrNull() ?: 8080
            config.gatewayUsername = binding.developerGatewayUsername.text.toString()
            config.gatewayPassword = binding.developerGatewayPassword.text.toString()
            config.gatewayWebhookUrl = binding.developerGatewayWebhook.text.toString()
            GatewayController.applyState(this)
            toast(org.fossify.commons.R.string.settings_exported_successfully)
        }
    }
}

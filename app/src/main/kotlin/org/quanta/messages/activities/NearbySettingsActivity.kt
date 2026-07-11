package org.quanta.messages.activities

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import org.quanta.messages.R
import org.quanta.messages.databinding.ActivityNearbySettingsBinding
import org.quanta.messages.extensions.config
import org.quanta.messages.helpers.QuantaCrashGuard
import org.quanta.messages.helpers.QuantaSettingsUi
import org.quanta.messages.models.Events
import org.quanta.messages.nearby.NearbyManager
import org.quanta.messages.nearby.NearbyPermissions
import org.quanta.messages.nearby.NearbyStartupLogger

class NearbySettingsActivity : SimpleActivity() {

    private val binding by viewBinding(ActivityNearbySettingsBinding::inflate)
    private var bus: EventBus? = null
    private var suppressNearbyToggle = false
    private val refreshHandler = Handler(Looper.getMainLooper())

    private val wifiPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            startNearby(userInitiated = true)
        } else {
            suppressNearbyToggle = true
            binding.nearbyEnabledSwitch.isChecked = false
            suppressNearbyToggle = false
            config.setNearbyEnabledCommit(false)
            toast(R.string.nearby_wifi_permission_required)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomSystem = listOf(binding.nearbySettingsScroll))
        setupMaterialScrollListener(binding.nearbySettingsScroll, binding.nearbySettingsAppbar)
        bus = EventBus.getDefault().also { eventBus ->
            if (!eventBus.isRegistered(this)) {
                eventBus.register(this)
            }
        }
        binding.nearbyQrLink.setOnClickListener {
            startActivity(Intent(this, NearbyQrActivity::class.java))
        }
        binding.nearbyCompanionLink.setOnClickListener {
            startActivity(Intent(this, CompanionActivity::class.java))
        }
        binding.nearbyStartupLogLink.setOnClickListener {
            showDiagnosticDialog(
                title = getString(R.string.nearby_startup_log_title),
                body = NearbyStartupLogger.readLog(this),
            )
        }
        binding.nearbyCrashLogLink.setOnClickListener {
            showDiagnosticDialog(
                title = getString(R.string.nearby_crash_log_title),
                body = QuantaCrashGuard.readCrashLog(this),
            )
        }
        binding.nearbyEnabledSwitch.setOnCheckedChangeListener { _, enabled ->
            if (suppressNearbyToggle) return@setOnCheckedChangeListener
            onNearbyToggleChanged(enabled)
        }
        binding.nearbyStealthSwitch.setOnCheckedChangeListener { _, enabled ->
            config.nearbyStealthMode = enabled
            if (config.nearbyEnabled) {
                NearbyManager.applyState(this, userInitiated = true)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.nearbySettingsAppbar, NavigationIcon.Arrow)
        QuantaSettingsUi.applySettingsChrome(this, binding.nearbySettingsHolder, binding.nearbySettingsAppbar)
        refreshNearbySwitch()
        binding.nearbyAliasInput.setText(config.nearbyAlias)
        binding.nearbyAutoAcceptSwitch.isChecked = config.nearbyAutoAccept
        binding.nearbyStealthSwitch.isChecked = config.nearbyStealthMode
        binding.nearbyEncryptSwitch.isChecked = config.nearbyEncryptAtRest
        binding.nearbyPinInput.setText(config.nearbyPin)
        refreshDisableReason()
    }

    override fun onPause() {
        config.nearbyAlias = binding.nearbyAliasInput.text?.toString()?.trim()
            ?.takeIf { it.isNotEmpty() } ?: config.nearbyAlias
        config.nearbyAutoAccept = binding.nearbyAutoAcceptSwitch.isChecked
        config.nearbyStealthMode = binding.nearbyStealthSwitch.isChecked
        config.nearbyEncryptAtRest = binding.nearbyEncryptSwitch.isChecked
        config.nearbyPin = binding.nearbyPinInput.text?.toString()?.trim().orEmpty()
        super.onPause()
    }

    override fun onDestroy() {
        refreshHandler.removeCallbacksAndMessages(null)
        bus?.takeIf { it.isRegistered(this) }?.unregister(this)
        bus = null
        super.onDestroy()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onNearbyAutoDisabled(event: Events.NearbyAutoDisabled) {
        refreshNearbySwitch()
        refreshDisableReason(event.reason)
        toast(event.reason)
    }

    private fun refreshNearbySwitch() {
        suppressNearbyToggle = true
        binding.nearbyEnabledSwitch.isChecked = config.nearbyEnabled
        suppressNearbyToggle = false
    }

    private fun refreshDisableReason(reason: String = config.nearbyLastDisableReason) {
        binding.nearbyDisableReason.beVisibleIf(reason.isNotEmpty())
        binding.nearbyDisableReason.text = reason
    }

    private fun onNearbyToggleChanged(enabled: Boolean) {
        if (enabled) {
            if (!config.commitNearbyManualEnable()) {
                toast(R.string.nearby_enable_failed)
                refreshNearbySwitch()
                return
            }
            if (NearbyPermissions.needsRuntimePermission() &&
                !NearbyPermissions.hasWifiNearbyPermission(this)
            ) {
                wifiPermissionLauncher.launch(Manifest.permission.NEARBY_WIFI_DEVICES)
                return
            }
            startNearby(userInitiated = true)
        } else {
            config.setNearbyEnabledCommit(false)
            config.nearbyLastDisableReason = ""
            NearbyManager.applyState(this)
            refreshDisableReason("")
        }
    }

    private fun startNearby(userInitiated: Boolean) {
        NearbyManager.applyState(this, userInitiated = userInitiated)
        pollStartupResult(attempt = 0)
    }

    private fun pollStartupResult(attempt: Int) {
        refreshHandler.postDelayed({
            if (isFinishing || isDestroyed) return@postDelayed
            val health = NearbyManager.health(this)
            refreshNearbySwitch()
            refreshDisableReason()
            when {
                health == NearbyManager.Health.RUNNING -> toast(R.string.nearby_started)
                health == NearbyManager.Health.STARTING && attempt < 8 -> pollStartupResult(attempt + 1)
                health == NearbyManager.Health.ENABLED_NOT_RUNNING && config.nearbyLastDisableReason.isBlank() && attempt < 8 ->
                    pollStartupResult(attempt + 1)
            }
        }, if (attempt == 0) 600L else 500L)
    }

    private fun showDiagnosticDialog(title: String, body: String) {
        val scroll = ScrollView(this).apply {
            addView(
                TextView(this@NearbySettingsActivity).apply {
                    text = body
                    setPadding(paddingLeft + 48, paddingTop + 24, paddingRight + 48, paddingBottom + 24)
                    textSize = 12f
                    setTextIsSelectable(true)
                },
            )
        }
        AlertDialog.Builder(this)
            .setTitle(title)
            .setView(scroll)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }
}

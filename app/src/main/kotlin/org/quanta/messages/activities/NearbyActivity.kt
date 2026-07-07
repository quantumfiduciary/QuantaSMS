package org.quanta.messages.activities

import android.content.Intent
import android.os.Bundle
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.quanta.messages.R
import org.quanta.messages.adapters.NearbyConversationsAdapter
import org.quanta.messages.adapters.NearbyDevicesAdapter
import org.quanta.messages.databinding.ActivityNearbyBinding
import org.quanta.messages.extensions.config
import org.quanta.messages.models.Events
import org.quanta.messages.nearby.NearbyPeerRegistry
import org.quanta.messages.nearby.NearbyRepository
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode

class NearbyActivity : SimpleActivity() {

    private val binding by viewBinding(ActivityNearbyBinding::inflate)
    private var bus: EventBus? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomSystem = listOf(binding.nearbyScroll))
        setupMaterialScrollListener(binding.nearbyScroll, binding.nearbyAppbar)
        bus = EventBus.getDefault().also { eventBus ->
            if (!eventBus.isRegistered(this)) {
                eventBus.register(this)
            }
        }
        runCatching {
            binding.nearbyToolbar.inflateMenu(R.menu.menu_nearby)
        }.onFailure {
            android.util.Log.e("NearbyActivity", "Failed to inflate toolbar menu", it)
        }
        binding.nearbyToolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.nearby_companion -> {
                    startActivity(Intent(this, CompanionActivity::class.java))
                    true
                }
                R.id.nearby_qr -> {
                    startActivity(Intent(this, NearbyQrActivity::class.java))
                    true
                }
                R.id.nearby_settings -> {
                    startActivity(Intent(this, NearbySettingsActivity::class.java))
                    true
                }
                else -> false
            }
        }

        binding.nearbyDevicesList.adapter = NearbyDevicesAdapter(this) { peer ->
            openThread(peer.fingerprint, peer.alias, peer.ipAddress, peer.port)
        }
        binding.nearbyConversationsList.adapter = NearbyConversationsAdapter(this) { peer ->
            val live = NearbyPeerRegistry.getPeer(peer.fingerprint)
            openThread(
                peer.fingerprint,
                peer.alias,
                live?.ipAddress.orEmpty(),
                live?.port ?: config.nearbyPort,
            )
        }
        binding.nearbyStatus.setOnClickListener {
            if (!config.nearbyEnabled) {
                startActivity(Intent(this, NearbySettingsActivity::class.java))
            }
        }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.nearbyAppbar, NavigationIcon.Arrow)
        binding.root.setBackgroundColor(getProperBackgroundColor())
        updateTextColors(binding.root)
        refreshUi()
    }

    override fun onDestroy() {
        bus?.takeIf { it.isRegistered(this) }?.unregister(this)
        bus = null
        super.onDestroy()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onPeersUpdated(@Suppress("unused") event: Events.NearbyPeersUpdated) {
        refreshDevices()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onMessagesUpdated(@Suppress("unused") event: Events.NearbyMessagesUpdated) {
        refreshConversations()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onInboxUpdated(@Suppress("unused") event: Events.NearbyInboxUpdated) {
        refreshConversations()
    }

    private fun refreshUi() {
        val enabled = config.nearbyEnabled
        binding.nearbyStatus.text = if (enabled) {
            getString(R.string.nearby_active_as, config.nearbyAlias)
        } else {
            getString(R.string.nearby_enable_hint)
        }
        refreshDevices()
        refreshConversations()
    }

    private fun refreshDevices() {
        val devices = if (config.nearbyEnabled) NearbyPeerRegistry.getPeers() else emptyList()
        (binding.nearbyDevicesList.adapter as? NearbyDevicesAdapter)?.updateItems(devices)
        binding.nearbyDevicesEmpty.beVisibleIf(config.nearbyEnabled && devices.isEmpty())
    }

    private fun refreshConversations() {
        ensureBackgroundThread {
            val peers = try {
                NearbyRepository.getPeers(this)
            } catch (t: Throwable) {
                android.util.Log.e("NearbyActivity", "Failed to load conversations", t)
                emptyList()
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                (binding.nearbyConversationsList.adapter as? NearbyConversationsAdapter)?.updateItems(peers)
                binding.nearbyConversationsEmpty.beVisibleIf(peers.isEmpty())
            }
        }
    }

    private fun openThread(fingerprint: String, alias: String, ip: String, port: Int) {
        startActivity(
            Intent(this, NearbyThreadActivity::class.java).apply {
                putExtra(NearbyThreadActivity.EXTRA_FINGERPRINT, fingerprint)
                putExtra(NearbyThreadActivity.EXTRA_ALIAS, alias)
                putExtra(NearbyThreadActivity.EXTRA_IP, ip)
                putExtra(NearbyThreadActivity.EXTRA_PORT, port)
            },
        )
    }
}

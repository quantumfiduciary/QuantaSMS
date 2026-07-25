package org.quanta.messages.activities

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import org.fossify.commons.extensions.getFilenameFromUri
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.helpers.ensureBackgroundThread
import org.quanta.messages.BuildConfig
import org.quanta.messages.R
import org.quanta.messages.adapters.NearbyMessagesAdapter
import org.quanta.messages.databinding.ActivityNearbyThreadBinding
import org.quanta.messages.extensions.config
import org.quanta.messages.models.Events
import org.quanta.messages.nearby.NearbyManager
import org.quanta.messages.nearby.NearbyPeer
import org.quanta.messages.nearby.NearbyRepository
import org.quanta.messages.nearby.client.NearbyClient
import org.quanta.messages.ui.theme.QuantaThemeBridge
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import java.io.File

class NearbyThreadActivity : SimpleActivity() {

    private val binding by viewBinding(ActivityNearbyThreadBinding::inflate)
    private var bus: EventBus? = null
    private var fingerprint = ""
    private var alias = ""
    private var ip = ""
    private var port = 0

    private val pickFile = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) sendFile(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        fingerprint = intent.getStringExtra(EXTRA_FINGERPRINT).orEmpty()
        alias = intent.getStringExtra(EXTRA_ALIAS).orEmpty()
        ip = intent.getStringExtra(EXTRA_IP).orEmpty()
        port = intent.getIntExtra(EXTRA_PORT, config.nearbyPort)
        bus = EventBus.getDefault().also { it.register(this) }

        binding.nearbyThreadToolbar.inflateMenu(R.menu.menu_nearby_thread)
        binding.nearbyThreadToolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.nearby_thread_incognito -> {
                    val enabled = !config.isNearbyIncognito(fingerprint)
                    config.setNearbyIncognito(fingerprint, enabled)
                    updateThreadMenu()
                    EventBus.getDefault().post(Events.NearbyInboxUpdated())
                    true
                }
                R.id.nearby_thread_trust -> {
                    val trusted = !config.isNearbyTrusted(fingerprint)
                    config.setNearbyTrusted(fingerprint, trusted)
                    if (trusted) config.setNearbyBlocked(fingerprint, false)
                    updateThreadMenu()
                    true
                }
                R.id.nearby_thread_block -> {
                    val blocked = !config.isNearbyBlocked(fingerprint)
                    config.setNearbyBlocked(fingerprint, blocked)
                    if (blocked) config.setNearbyTrusted(fingerprint, false)
                    updateThreadMenu()
                    true
                }
                else -> false
            }
        }

        binding.nearbyThreadList.adapter = NearbyMessagesAdapter(this) { message ->
            openMessageFile(message.filePath, message.fileName, message.mimeType)
        }
        binding.nearbyThreadSend.setOnClickListener { sendText() }
        binding.nearbyThreadAttach.setOnClickListener {
            pickFile.launch(arrayOf("*/*"))
        }
    }

    override fun onResume() {
        super.onResume()
        binding.nearbyThreadToolbar.title = alias
        binding.nearbyThreadToolbar.subtitle = if (
            org.quanta.messages.nearby.crypto.NearbyE2EEncryption.canEncrypt(this, fingerprint)
        ) {
            getString(R.string.thread_encrypted_subtitle)
        } else {
            null
        }
        setupTopAppBar(binding.nearbyThreadAppbar, NavigationIcon.Arrow)
        if (BuildConfig.DEBUG) {
            QuantaThemeBridge.applyTopToolbar(this, binding.nearbyThreadAppbar)
            QuantaThemeBridge.applyBackground(this, binding.root, chat = true)
            updateTextColors(binding.root)
            QuantaThemeBridge.applyComposeField(
                context = this,
                field = binding.nearbyThreadCompose,
                editText = binding.nearbyThreadInput,
                icons = listOf(binding.nearbyThreadAttach),
                labeledButtons = listOf(binding.nearbyThreadSend),
            )
        } else {
            binding.root.setBackgroundColor(getProperBackgroundColor())
            updateTextColors(binding.root)
        }
        updateThreadMenu()
        NearbyRepository.markPeerRead(this, fingerprint)
        refreshMessages()
    }

    override fun onDestroy() {
        bus?.unregister(this)
        super.onDestroy()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onMessagesUpdated(@Suppress("unused") event: Events.NearbyMessagesUpdated) {
        refreshMessages()
    }

    private fun updateThreadMenu() {
        val menu = binding.nearbyThreadToolbar.menu
        menu.findItem(R.id.nearby_thread_incognito)?.title = if (config.isNearbyIncognito(fingerprint)) {
            getString(R.string.nearby_incognito_thread) + " ✓"
        } else {
            getString(R.string.nearby_incognito_thread)
        }
        menu.findItem(R.id.nearby_thread_trust)?.title = if (config.isNearbyTrusted(fingerprint)) {
            getString(R.string.nearby_untrust_device)
        } else {
            getString(R.string.nearby_trust_device)
        }
        menu.findItem(R.id.nearby_thread_block)?.title = if (config.isNearbyBlocked(fingerprint)) {
            getString(R.string.nearby_unblock_device)
        } else {
            getString(R.string.nearby_block_device)
        }
    }

    private fun refreshMessages() {
        val messages = NearbyRepository.getMessages(this, fingerprint)
        (binding.nearbyThreadList.adapter as? NearbyMessagesAdapter)?.updateItems(messages)
        if (messages.isNotEmpty()) {
            binding.nearbyThreadList.scrollToPosition(messages.lastIndex)
        }
    }

    private fun peer(): NearbyPeer? {
        if (ip.isBlank()) {
            toast(R.string.nearby_peer_offline)
            return null
        }
        return NearbyPeer(
            fingerprint = fingerprint,
            alias = alias,
            ipAddress = ip,
            port = port,
        )
    }

    private fun sendText() {
        val text = binding.nearbyThreadInput.text?.toString()?.trim().orEmpty()
        if (text.isEmpty()) return
        val target = peer() ?: return
        binding.nearbyThreadInput.text?.clear()
        ensureBackgroundThread {
            val client = NearbyClient(this, target)
            val ok = client.sendText(target, text, NearbyManager.selfInfo(this))
            runOnUiThread {
                if (!ok) toast(R.string.nearby_send_failed)
            }
        }
    }

    private fun sendFile(uri: Uri) {
        val target = peer() ?: return
        val name = getFilenameFromUri(uri) ?: "file"
        val mime = contentResolver.getType(uri) ?: "application/octet-stream"
        ensureBackgroundThread {
            val client = NearbyClient(this, target)
            val ok = client.sendFile(target, uri, NearbyManager.selfInfo(this), name, mime)
            runOnUiThread {
                if (!ok) toast(R.string.nearby_send_failed)
            }
        }
    }

    private fun openMessageFile(path: String?, fileName: String?, mimeType: String?) {
        if (path.isNullOrBlank()) return
        ensureBackgroundThread {
            val bytes = runCatching { NearbyRepository.readFileBytes(this, path) }.getOrNull()
            runOnUiThread {
                if (bytes == null) {
                    toast(R.string.nearby_file_open_failed)
                    return@runOnUiThread
                }
                val safeName = fileName?.replace(Regex("[^a-zA-Z0-9._-]"), "_") ?: "file"
                val cacheFile = File(cacheDir, "nearby_open_$safeName")
                cacheFile.writeBytes(bytes)
                val uri = FileProvider.getUriForFile(
                    this,
                    "${BuildConfig.APPLICATION_ID}.provider",
                    cacheFile,
                )
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, mimeType ?: "*/*")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                runCatching { startActivity(intent) }
                    .onFailure { toast(R.string.nearby_file_open_failed) }
            }
        }
    }

    companion object {
        const val EXTRA_FINGERPRINT = "nearby_fingerprint"
        const val EXTRA_ALIAS = "nearby_alias"
        const val EXTRA_IP = "nearby_ip"
        const val EXTRA_PORT = "nearby_port"
    }
}

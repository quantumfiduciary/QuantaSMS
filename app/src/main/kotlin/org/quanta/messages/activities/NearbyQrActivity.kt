package org.quanta.messages.activities

import android.os.Bundle
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.helpers.ensureBackgroundThread
import org.quanta.messages.R
import org.quanta.messages.databinding.ActivityNearbyQrBinding
import org.quanta.messages.extensions.config
import org.quanta.messages.nearby.NearbyManager
import org.quanta.messages.nearby.NearbyPeer
import org.quanta.messages.nearby.NearbyPeerRegistry
import org.quanta.messages.nearby.NearbyQrHelper
import org.quanta.messages.nearby.NearbyQrPayload
import org.quanta.messages.nearby.client.NearbyClient
import java.net.Inet4Address
import java.net.NetworkInterface

class NearbyQrActivity : SimpleActivity() {

    private val binding by viewBinding(ActivityNearbyQrBinding::inflate)

    private val scanLauncher = registerForActivityResult(ScanContract()) { result ->
        val text = result.contents ?: return@registerForActivityResult
        val payload = NearbyQrHelper.decodePayload(text) ?: run {
            toast(R.string.nearby_qr_invalid)
            return@registerForActivityResult
        }
        val ip = payload.ip ?: binding.nearbyManualIp.text?.toString()?.trim().orEmpty()
        if (ip.isBlank()) {
            toast(R.string.nearby_manual_ip_required)
            return@registerForActivityResult
        }
        connectToRemote(ip, payload)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomSystem = listOf(binding.root))

        binding.nearbyQrScan.setOnClickListener { launchScan() }
        binding.nearbyManualConnect.setOnClickListener { connectManual() }
        refreshQr()
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.nearbyQrAppbar, NavigationIcon.Arrow)
        refreshQr()
    }

    private fun refreshQr() {
        val localIp = getLocalIpAddress()
        if (!localIp.isNullOrBlank()) {
            binding.nearbyManualIp.setText(localIp)
        }
        val payload = NearbyQrHelper.buildPayload(this, localIp)
        val encoded = NearbyQrHelper.encodePayload(payload)
        binding.nearbyQrImage.setImageBitmap(NearbyQrHelper.toBitmap(encoded))
    }

    private fun launchScan() {
        val options = ScanOptions().apply {
            setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            setPrompt(getString(R.string.nearby_qr_scan_prompt))
            setBeepEnabled(false)
        }
        scanLauncher.launch(options)
    }

    private fun connectManual() {
        val ip = binding.nearbyManualIp.text?.toString()?.trim().orEmpty()
        if (ip.isBlank()) {
            toast(R.string.nearby_manual_ip_required)
            return
        }
        connectToRemote(ip, null)
    }

    private fun connectToRemote(ip: String, payload: NearbyQrPayload?) {
        val port = payload?.port ?: config.nearbyPort
        val tempPeer = NearbyPeer(
            fingerprint = payload?.fingerprint.orEmpty(),
            alias = payload?.alias ?: ip,
            ipAddress = ip,
            port = port,
            protocol = payload?.protocol ?: "https",
        )
        ensureBackgroundThread {
            val client = NearbyClient(this, tempPeer)
            val remote = client.register(tempPeer, NearbyManager.selfInfo(this))
            runOnUiThread {
                if (remote == null) {
                    toast(R.string.nearby_connect_failed)
                    return@runOnUiThread
                }
                remote.publicKey?.let {
                    org.quanta.messages.nearby.crypto.NearbyPeerKeyStore.savePublicKey(
                        this,
                        remote.fingerprint,
                        it,
                    )
                }
                val peer = NearbyPeer(
                    fingerprint = remote.fingerprint,
                    alias = remote.alias,
                    ipAddress = ip,
                    port = remote.port,
                    protocol = remote.protocol,
                )
                NearbyPeerRegistry.upsert(peer)
                toast(R.string.nearby_device_added)
                finish()
            }
        }
    }

    private fun getLocalIpAddress(): String? {
        return runCatching {
            NetworkInterface.getNetworkInterfaces().toList().flatMap { it.inetAddresses.toList() }
                .firstOrNull { !it.isLoopbackAddress && it is Inet4Address }
                ?.hostAddress
        }.getOrNull()
    }
}

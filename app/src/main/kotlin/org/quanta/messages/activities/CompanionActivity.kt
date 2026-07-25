package org.quanta.messages.activities

import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeEncoder
import org.fossify.commons.extensions.copyToClipboard
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.quanta.messages.R
import org.quanta.messages.databinding.ActivityCompanionBinding
import org.quanta.messages.extensions.config
import org.quanta.messages.helpers.QuantaSettingsUi
import org.quanta.messages.nearby.NearbyManager
import org.quanta.messages.nearby.plugins.CompanionAuth

class CompanionActivity : SimpleActivity() {

    private val binding by viewBinding(ActivityCompanionBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomSystem = listOf(binding.companionScroll))
        setupMaterialScrollListener(binding.companionScroll, binding.companionAppbar)
        binding.companionCopyUrl.setOnClickListener {
            val url = binding.companionUrl.text?.toString().orEmpty()
            if (url.isNotBlank()) {
                copyToClipboard(url)
                toast(R.string.companion_url_copied)
            }
        }
        binding.companionIntegrationsLink.setOnClickListener {
            startActivity(Intent(this, IntegrationSettingsActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.companionAppbar, NavigationIcon.Arrow)
        QuantaSettingsUi.applySettingsChrome(this, binding.companionHolder, binding.companionAppbar)
        if (!config.nearbyEnabled) {
            binding.companionUrl.text = getString(R.string.nearby_disabled)
            binding.companionQr.setImageBitmap(null)
            return
        }
        val token = CompanionAuth.token()
        val base = NearbyManager.companionBaseUrl(this)
        val url = if (base != null) "$base/companion?token=$token" else getString(R.string.companion_no_network)
        binding.companionUrl.text = url
        if (base != null) {
            runCatching {
                val bitmap: Bitmap = BarcodeEncoder().encodeBitmap(url, BarcodeFormat.QR_CODE, 512, 512)
                binding.companionQr.setImageBitmap(bitmap)
            }
        }
    }
}

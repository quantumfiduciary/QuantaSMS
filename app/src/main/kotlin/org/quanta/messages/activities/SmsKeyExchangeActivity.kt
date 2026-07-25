package org.quanta.messages.activities

import android.os.Bundle
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.quanta.messages.R
import org.quanta.messages.crypto.SmsKeyQrHelper
import org.quanta.messages.databinding.ActivitySmsKeyExchangeBinding
import org.quanta.messages.helpers.QuantaSettingsUi

class SmsKeyExchangeActivity : SimpleActivity() {

    private val binding by viewBinding(ActivitySmsKeyExchangeBinding::inflate)
    private var contactPhone = ""

    private val scanLauncher = registerForActivityResult(ScanContract()) { result ->
        val text = result.contents ?: return@registerForActivityResult
        val payload = SmsKeyQrHelper.decodePayload(text) ?: run {
            toast(R.string.nearby_qr_invalid)
            return@registerForActivityResult
        }
        SmsKeyQrHelper.registerFromPayload(this, payload)
        toast(R.string.sms_key_saved)
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        contactPhone = intent.getStringExtra(EXTRA_PHONE).orEmpty()
        binding.smsKeyScan.setOnClickListener { launchScan() }
        refreshQr()
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.smsKeyAppbar, NavigationIcon.Arrow)
        QuantaSettingsUi.applySettingsChrome(this, binding.smsKeyHolder, binding.smsKeyAppbar)
        refreshQr()
    }

    private fun refreshQr() {
        val payload = SmsKeyQrHelper.buildPayload(this, contactPhone)
        binding.smsKeyQrImage.setImageBitmap(
            SmsKeyQrHelper.toBitmap(SmsKeyQrHelper.encodePayload(payload)),
        )
    }

    private fun launchScan() {
        val options = ScanOptions().apply {
            setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            setPrompt(getString(R.string.sms_key_scan_prompt))
            setBeepEnabled(false)
        }
        scanLauncher.launch(options)
    }

    companion object {
        const val EXTRA_PHONE = "contact_phone"
    }
}

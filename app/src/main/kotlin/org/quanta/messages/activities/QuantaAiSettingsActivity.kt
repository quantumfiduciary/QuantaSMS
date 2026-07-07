package org.quanta.messages.activities

import android.os.Bundle
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.models.RadioItem
import org.quanta.messages.R
import org.quanta.messages.ai.GgufDownloadManager
import org.quanta.messages.ai.QuantaAiEngine
import org.quanta.messages.ai.QuantaAiMode
import org.quanta.messages.ai.QuantaAiModelCatalog
import org.quanta.messages.databinding.ActivityQuantaAiSettingsBinding
import org.quanta.messages.extensions.config
import org.quanta.messages.helpers.SupportHelper

class QuantaAiSettingsActivity : SimpleActivity() {

    private val binding by viewBinding(ActivityQuantaAiSettingsBinding::inflate)
    private var downloading = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomSystem = listOf(binding.aiScroll))
        setupMaterialScrollListener(binding.aiScroll, binding.aiAppbar)

        binding.aiDonateButton.setOnClickListener { openDonationPage() }
        binding.aiModePicker.setOnClickListener { pickMode() }
        binding.aiModelPicker.setOnClickListener { pickModel() }
        binding.aiTestButton.setOnClickListener { testConnection() }
        binding.aiDownloadButton.setOnClickListener { startDownload() }
        binding.aiDeleteModelButton.setOnClickListener { deleteDownload() }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.aiAppbar, NavigationIcon.Arrow)
        org.quanta.messages.ui.theme.QuantaThemeBridge.applyTopToolbar(this, binding.aiAppbar)
        binding.aiHolder.setBackgroundColor(getProperBackgroundColor())
        updateTextColors(binding.aiHolder)
        refreshUi()
    }

    override fun onPause() {
        saveFields()
        super.onPause()
    }

    private fun refreshUi() {
        binding.aiUnlockStatus.text = getString(R.string.quanta_ai_free_notice)

        val mode = QuantaAiMode.fromId(config.aiMode)
        binding.aiModePicker.text = when (mode) {
            QuantaAiMode.OFF -> getString(R.string.ai_mode_off)
            QuantaAiMode.OPENAI_COMPAT -> getString(R.string.ai_mode_openai)
            QuantaAiMode.LOCAL_SERVER -> getString(R.string.ai_mode_local)
        }

        val preset = QuantaAiModelCatalog.fromId(config.aiModelPreset)
        binding.aiModelPicker.text = preset.displayName
        binding.aiModelDescription.text = getString(preset.descriptionRes)
        binding.aiCustomModelLayout.beVisibleIf(preset.id == "custom")
        binding.aiCustomModelInput.setText(config.aiCustomModelName)

        when (mode) {
            QuantaAiMode.LOCAL_SERVER -> {
                binding.aiEndpointLayout.hint = getString(R.string.ai_local_endpoint_hint)
                binding.aiEndpointInput.setText(config.aiLocalEndpoint)
                binding.aiApiKeyLayout.beGone()
            }
            QuantaAiMode.OPENAI_COMPAT -> {
                binding.aiEndpointLayout.hint = getString(R.string.ai_endpoint_hint)
                binding.aiEndpointInput.setText(config.aiEndpoint)
                binding.aiApiKeyLayout.beVisible()
                binding.aiApiKeyInput.setText(config.aiApiKey)
            }
            QuantaAiMode.OFF -> {
                binding.aiEndpointLayout.beVisible()
                binding.aiApiKeyLayout.beVisibleIf(false)
            }
        }

        refreshDownloadStatus()
    }

    private fun refreshDownloadStatus() {
        val preset = QuantaAiModelCatalog.fromId(config.aiModelPreset)
        if (preset.ggufUrl == null) {
            binding.aiDownloadButton.beGone()
            binding.aiDeleteModelButton.beGone()
            binding.aiDownloadStatus.text = getString(R.string.ai_no_download_for_model)
            return
        }
        binding.aiDownloadButton.beVisible()
        val downloaded = QuantaAiModelCatalog.isDownloaded(this, preset)
        binding.aiDeleteModelButton.beVisibleIf(downloaded)
        binding.aiDownloadStatus.text = if (downloaded) {
            getString(R.string.ai_model_downloaded, GgufDownloadManager.downloadedSize(this, preset))
        } else {
            getString(R.string.ai_model_not_downloaded, preset.sizeLabel.orEmpty())
        }
    }

    private fun saveFields() {
        val mode = QuantaAiMode.fromId(config.aiMode)
        when (mode) {
            QuantaAiMode.LOCAL_SERVER -> {
                config.aiLocalEndpoint = binding.aiEndpointInput.text?.toString()?.trim().orEmpty()
            }
            QuantaAiMode.OPENAI_COMPAT -> {
                config.aiEndpoint = binding.aiEndpointInput.text?.toString()?.trim().orEmpty()
                config.aiApiKey = binding.aiApiKeyInput.text?.toString()?.trim().orEmpty()
            }
            QuantaAiMode.OFF -> Unit
        }
        config.aiCustomModelName = binding.aiCustomModelInput.text?.toString()?.trim().orEmpty()
    }

    private fun openDonationPage() {
        SupportHelper.openDonationPage(this)
    }

    private fun pickMode() {
        val items = arrayListOf(
            RadioItem(0, getString(R.string.ai_mode_off), QuantaAiMode.OFF.id),
            RadioItem(1, getString(R.string.ai_mode_openai), QuantaAiMode.OPENAI_COMPAT.id),
            RadioItem(2, getString(R.string.ai_mode_local), QuantaAiMode.LOCAL_SERVER.id),
        )
        val checked = items.find { it.value == config.aiMode }?.id ?: 0
        RadioGroupDialog(this, items, checked) { selected ->
            config.aiMode = selected as String
            alignModelPresetWithMode()
            refreshUi()
        }
    }

    // Keep the selected model sensible for the chosen connection: cloud endpoints need a cloud
    // model name (e.g. gpt-4o-mini), while a local server needs a GGUF model. This makes each mode
    // work out of the box instead of sending a GGUF repo name to OpenAI (or vice versa).
    private fun alignModelPresetWithMode() {
        val preset = QuantaAiModelCatalog.fromId(config.aiModelPreset)
        if (preset.id == "custom") return
        val mode = QuantaAiMode.fromId(config.aiMode)
        val isLocalModel = QuantaAiModelCatalog.isLocalPreset(preset)
        when (mode) {
            QuantaAiMode.OPENAI_COMPAT -> if (isLocalModel) {
                config.aiModelPreset = QuantaAiModelCatalog.DEFAULT_CLOUD_ID
            }
            QuantaAiMode.LOCAL_SERVER -> if (!isLocalModel) {
                config.aiModelPreset = QuantaAiModelCatalog.DEFAULT_LOCAL_ID
            }
            QuantaAiMode.OFF -> Unit
        }
    }

    private fun pickModel() {
        val presets = QuantaAiModelCatalog.presets
        val items = ArrayList(presets.mapIndexed { index, preset ->
            RadioItem(index, preset.displayName, preset.id)
        })
        val checked = items.find { it.value == config.aiModelPreset }?.id ?: 0
        RadioGroupDialog(this, items, checked) { selected ->
            config.aiModelPreset = selected as String
            refreshUi()
        }
    }

    private fun testConnection() {
        saveFields()
        if (!QuantaAiEngine.isAvailable(this)) {
            toast(R.string.ai_not_configured)
            return
        }
        toast(org.fossify.commons.R.string.loading)
        ensureBackgroundThread {
            val result = QuantaAiEngine.createClient(this).complete(
                systemPrompt = "You are a helpful assistant.",
                userPrompt = "Reply with exactly: Quanta AI connected.",
            )
            runOnUiThread {
                result.fold(
                    onSuccess = { toast(R.string.ai_test_success) },
                    onFailure = { toast(getString(R.string.ai_test_failed, it.message ?: "error")) },
                )
            }
        }
    }

    private fun startDownload() {
        if (downloading) return
        val preset = QuantaAiModelCatalog.fromId(config.aiModelPreset)
        if (preset.ggufUrl == null) {
            toast(R.string.ai_no_download_for_model)
            return
        }
        downloading = true
        binding.aiDownloadProgress.beVisible()
        binding.aiDownloadProgress.progress = 0
        ensureBackgroundThread {
            GgufDownloadManager.download(this, preset) { progress ->
                runOnUiThread {
                    if (progress.totalBytes != null && progress.totalBytes > 0) {
                        binding.aiDownloadProgress.max = 100
                        binding.aiDownloadProgress.progress =
                            ((progress.bytesRead * 100) / progress.totalBytes).toInt().coerceIn(0, 100)
                    } else {
                        binding.aiDownloadProgress.isIndeterminate = true
                    }
                    if (progress.done) {
                        downloading = false
                        binding.aiDownloadProgress.beGone()
                        if (progress.error != null) {
                            toast(progress.error)
                        } else {
                            toast(R.string.ai_download_complete)
                        }
                        refreshDownloadStatus()
                    }
                }
            }
        }
    }

    private fun deleteDownload() {
        val preset = QuantaAiModelCatalog.fromId(config.aiModelPreset)
        GgufDownloadManager.deleteModel(this, preset)
        toast(R.string.ai_model_deleted)
        refreshDownloadStatus()
    }
}

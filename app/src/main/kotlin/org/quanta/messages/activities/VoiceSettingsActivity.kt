package org.quanta.messages.activities

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.setupDialogStuff
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.models.RadioItem
import org.quanta.messages.R
import org.quanta.messages.databinding.ActivityVoiceSettingsBinding
import org.quanta.messages.extensions.config
import org.quanta.messages.helpers.QuantaSettingsUi
import org.quanta.messages.helpers.READ_ALOUD_INCOMING_ONLY
import org.quanta.messages.helpers.READ_ALOUD_LAST_N
import org.quanta.messages.helpers.READ_ALOUD_LAST_ONE
import org.quanta.messages.helpers.READ_ALOUD_THREAD
import org.quanta.messages.helpers.ReadAloudHelper
import org.quanta.messages.helpers.TTS_ENGINE_EDGE
import org.quanta.messages.helpers.TTS_ENGINE_SYSTEM
import org.quanta.messages.voice.EdgeTtsClient
import org.quanta.messages.voice.TtsManager

class VoiceSettingsActivity : SimpleActivity() {

    private val binding by viewBinding(ActivityVoiceSettingsBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomSystem = listOf(binding.voiceScroll))
        setupMaterialScrollListener(binding.voiceScroll, binding.voiceAppbar)
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.voiceAppbar, NavigationIcon.Arrow)
        QuantaSettingsUi.applySettingsChrome(this, binding.voiceHolder, binding.voiceAppbar)
        setupTtsEngine()
        setupEdgeVoice()
        setupSpeechRate()
        setupSpeechPitch()
        binding.voiceInputEnabled.isChecked = config.voiceInputEnabled
        binding.voiceInputEnabled.setOnCheckedChangeListener { _, v -> config.voiceInputEnabled = v }
        binding.voiceReadAuto.isChecked = config.readAloudAuto
        binding.voiceReadAuto.setOnCheckedChangeListener { _, v -> config.readAloudAuto = v }
        binding.voiceReadLongPress.isChecked = config.readAloudLongPress
        binding.voiceReadLongPress.setOnCheckedChangeListener { _, v -> config.readAloudLongPress = v }
        setupReadAloudScope()
        setupReadAloudCount()
        binding.voiceTestTts.setOnClickListener {
            TtsManager.getInstance(this).speak(getString(R.string.tts_test_phrase))
        }
        setupMyNotes()
    }

    private fun setupMyNotes() {
        binding.voiceMyNotesOpen.text = getString(R.string.my_notes_open)
        binding.voiceMyNotesOpen.setOnClickListener {
            startActivity(Intent(this, PersonalNotesActivity::class.java))
        }

        binding.voiceMyNotesMirror.isChecked = config.myNotesSmsMirrorEnabled
        binding.voiceMyNotesMirror.setOnCheckedChangeListener { _, enabled ->
            config.myNotesSmsMirrorEnabled = enabled
            if (enabled && config.localOnlyMode) {
                toast(R.string.my_notes_mirror_local_only_blocked)
                config.myNotesSmsMirrorEnabled = false
                binding.voiceMyNotesMirror.isChecked = false
            }
            updateMyNotesMirrorUi()
        }

        updateMyNotesMirrorUi()
        binding.voiceMyNotesMirrorNumber.setOnClickListener {
            val input = EditText(this).apply {
                setText(config.myNotesSmsMirrorNumber)
                hint = getString(R.string.my_notes_mirror_number_hint)
                inputType = InputType.TYPE_CLASS_PHONE
            }
            getAlertDialogBuilder()
                .setPositiveButton(org.fossify.commons.R.string.ok) { _, _ ->
                    config.myNotesSmsMirrorNumber = input.text.toString().trim()
                    updateMyNotesMirrorUi()
                }
                .setNegativeButton(org.fossify.commons.R.string.cancel, null)
                .apply {
                    setupDialogStuff(input, this, R.string.my_notes_mirror_number)
                }
        }
    }

    private fun updateMyNotesMirrorUi() {
        val enabled = config.myNotesSmsMirrorEnabled
        binding.voiceMyNotesMirrorNumber.beVisibleIf(enabled)
        binding.voiceMyNotesMirrorSummary.beVisibleIf(enabled)
        if (enabled) {
            val number = config.myNotesSmsMirrorNumber
            binding.voiceMyNotesMirrorNumber.text = if (number.isBlank()) {
                getString(R.string.my_notes_mirror_number)
            } else {
                "${getString(R.string.my_notes_mirror_number)}: $number"
            }
        }
    }

    private fun setupTtsEngine() {
        val isEdge = config.ttsEngine == TTS_ENGINE_EDGE
        binding.voiceTtsEngine.text = getString(
            if (isEdge) R.string.tts_engine_edge else R.string.tts_engine_system
        )
        binding.voiceEdgeVoice.beVisibleIf(isEdge)
        binding.voiceEdgeDisclaimer.beVisibleIf(isEdge)
        binding.voiceTtsEngine.setOnClickListener {
            val items = arrayListOf(
                RadioItem(0, getString(R.string.tts_engine_system), TTS_ENGINE_SYSTEM),
                RadioItem(1, getString(R.string.tts_engine_edge), TTS_ENGINE_EDGE),
            )
            val checked = if (isEdge) 1 else 0
            RadioGroupDialog(this, items, checked) { selected ->
                if (selected == TTS_ENGINE_EDGE && config.localOnlyMode) {
                    toast(R.string.edge_tts_local_only_blocked)
                    return@RadioGroupDialog
                }
                config.ttsEngine = selected as String
                setupTtsEngine()
            }
        }
    }

    private fun setupEdgeVoice() {
        val label = EdgeTtsClient.POPULAR_VOICES.find { it.first == config.edgeTtsVoice }?.second
            ?: config.edgeTtsVoice
        binding.voiceEdgeVoice.text = "${getString(R.string.edge_tts_voice)}: $label"
        binding.voiceEdgeVoice.setOnClickListener {
            val items = EdgeTtsClient.POPULAR_VOICES.mapIndexed { index, (id, name) ->
                RadioItem(index, name, id)
            }
            val checked = items.find { it.value == config.edgeTtsVoice }?.id ?: 0
            RadioGroupDialog(this, ArrayList(items), checked) { selected ->
                config.edgeTtsVoice = selected as String
                setupEdgeVoice()
            }
        }
    }

    private fun setupSpeechRate() {
        val rate = config.ttsSpeechRate
        binding.voiceSpeechRate.text = "${getString(R.string.tts_speech_rate)}: ${"%.1f".format(rate)}x"
        binding.voiceSpeechRate.setOnClickListener {
            val items = arrayListOf(
                RadioItem(0, "0.8x", 0.8f),
                RadioItem(1, "1.0x", 1.0f),
                RadioItem(2, "1.2x", 1.2f),
                RadioItem(3, "1.5x", 1.5f),
            )
            val checked = when {
                rate < 0.9f -> 0
                rate < 1.1f -> 1
                rate < 1.35f -> 2
                else -> 3
            }
            RadioGroupDialog(this, items, checked) { selected ->
                config.ttsSpeechRate = selected as Float
                setupSpeechRate()
            }
        }
    }

    private fun setupSpeechPitch() {
        val pitch = config.ttsSpeechPitch
        binding.voiceSpeechPitch.text = "${getString(R.string.tts_speech_pitch)}: ${"%.1f".format(pitch)}x"
        binding.voiceSpeechPitch.setOnClickListener {
            val items = arrayListOf(
                RadioItem(0, "0.8x", 0.8f),
                RadioItem(1, "1.0x", 1.0f),
                RadioItem(2, "1.2x", 1.2f),
                RadioItem(3, "1.4x", 1.4f),
            )
            val checked = when {
                pitch < 0.9f -> 0
                pitch < 1.1f -> 1
                pitch < 1.3f -> 2
                else -> 3
            }
            RadioGroupDialog(this, items, checked) { selected ->
                config.ttsSpeechPitch = selected as Float
                setupSpeechPitch()
            }
        }
    }

    private fun setupReadAloudScope() {
        binding.voiceReadScope.text = "${getString(R.string.read_aloud_scope)}: ${ReadAloudHelper.scopeLabel(this)}"
        binding.voiceReadScope.setOnClickListener {
            val items = arrayListOf(
                RadioItem(0, getString(R.string.read_aloud_scope_last_one), READ_ALOUD_LAST_ONE),
                RadioItem(1, getString(R.string.read_aloud_scope_last_n, config.readAloudMessageCount), READ_ALOUD_LAST_N),
                RadioItem(2, getString(R.string.read_aloud_scope_incoming), READ_ALOUD_INCOMING_ONLY),
                RadioItem(3, getString(R.string.read_aloud_scope_thread), READ_ALOUD_THREAD),
            )
            val checked = when (config.readAloudScope) {
                READ_ALOUD_LAST_N -> 1
                READ_ALOUD_INCOMING_ONLY -> 2
                READ_ALOUD_THREAD -> 3
                else -> 0
            }
            RadioGroupDialog(this, items, checked) { selected ->
                config.readAloudScope = selected as String
                setupReadAloudScope()
                setupReadAloudCount()
            }
        }
    }

    private fun setupReadAloudCount() {
        val showCount = config.readAloudScope == READ_ALOUD_LAST_N
        binding.voiceReadCount.beVisibleIf(showCount)
        if (!showCount) return
        binding.voiceReadCount.text = getString(R.string.read_aloud_count_value, config.readAloudMessageCount)
        binding.voiceReadCount.setOnClickListener {
            val items = (1..10).map { count ->
                RadioItem(count - 1, count.toString(), count)
            }
            val checked = config.readAloudMessageCount.coerceIn(1, 10) - 1
            RadioGroupDialog(this, ArrayList(items), checked) { selected ->
                config.readAloudMessageCount = selected as Int
                setupReadAloudScope()
                setupReadAloudCount()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            TtsManager.getInstance(this).stop()
        }
    }
}

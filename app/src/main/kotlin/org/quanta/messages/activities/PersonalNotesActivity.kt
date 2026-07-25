package org.quanta.messages.activities

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.MotionEvent
import androidx.activity.result.contract.ActivityResultContracts
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.models.RadioItem
import org.quanta.messages.R
import org.quanta.messages.adapters.PersonalNotesAdapter
import org.quanta.messages.databinding.ActivityPersonalNotesBinding
import org.quanta.messages.helpers.PersonalNotesRepository
import org.quanta.messages.helpers.PersonalNotesShareHelper
import org.quanta.messages.models.PersonalNote
import org.quanta.messages.voice.VoiceNotePlayer
import org.quanta.messages.voice.VoiceNoteRecorder

class PersonalNotesActivity : SimpleActivity() {

    private val binding by viewBinding(ActivityPersonalNotesBinding::inflate)
    private lateinit var adapter: PersonalNotesAdapter
    private val voiceRecorder = VoiceNoteRecorder(this)
    private var pendingRecordStart = false

    private val recordPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && pendingRecordStart) {
            pendingRecordStart = false
            startRecording()
        } else if (!granted) {
            pendingRecordStart = false
            toast(R.string.voice_note_permission_required)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomSystem = listOf(binding.notesComposeCard))
        setupMaterialScrollListener(binding.notesRecyclerview, binding.notesAppbar)
        setupToolbarMenu()
        setupRecyclerView()
        setupCompose()
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.notesAppbar, NavigationIcon.Arrow)
        updateTextColors(binding.notesHolder)
        org.quanta.messages.ui.theme.QuantaThemeBridge.applyTopToolbar(this, binding.notesAppbar)
        org.quanta.messages.ui.theme.QuantaThemeBridge.applyBackground(this, binding.notesHolder, chat = true)
        applyNotesComposeTheme()
        loadNotes()
    }

    private fun applyNotesComposeTheme() {
        org.quanta.messages.ui.theme.QuantaThemeBridge.applyComposeField(
            context = this,
            field = binding.notesComposeCard,
            editText = binding.notesTypeMessage,
            icons = listOf(binding.notesRecordVoice),
            labeledButtons = listOf(binding.notesSendMessage),
        )
    }

    override fun onPause() {
        super.onPause()
        VoiceNotePlayer.stop()
    }

    override fun onDestroy() {
        adapter.release()
        voiceRecorder.cancel()
        VoiceNotePlayer.release()
        super.onDestroy()
    }

    private fun setupToolbarMenu() {
        binding.notesToolbar.inflateMenu(R.menu.menu_personal_notes)
        binding.notesToolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.notes_export_all -> {
                    PersonalNotesShareHelper.shareAllNotes(this)
                    true
                }
                R.id.notes_open_settings -> {
                    startActivity(Intent(this, VoiceSettingsActivity::class.java))
                    true
                }
                else -> false
            }
        }
    }

    private fun setupRecyclerView() {
        adapter = PersonalNotesAdapter(this) { note ->
            showNoteOptions(note)
        }
        binding.notesRecyclerview.adapter = adapter
    }

    private fun showNoteOptions(note: PersonalNote) {
        val items = arrayListOf(
            RadioItem(0, getString(R.string.share_note), ACTION_SHARE),
            RadioItem(1, getString(org.fossify.commons.R.string.delete), ACTION_DELETE),
        )
        RadioGroupDialog(this, items) { selected ->
            when (selected) {
                ACTION_SHARE -> PersonalNotesShareHelper.shareNote(this, note)
                ACTION_DELETE -> confirmDeleteNote(note)
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupCompose() {
        binding.notesSendMessage.setOnClickListener {
            sendTextNote()
        }

        binding.notesTypeMessage.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val hasText = !s.isNullOrBlank()
                binding.notesSendMessage.alpha = if (hasText) 1f else 0.4f
                binding.notesSendMessage.isClickable = hasText
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        binding.notesRecordVoice.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    requestRecording()
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    stopRecording()
                    true
                }
                else -> false
            }
        }
    }

    private fun requestRecording() {
        hideKeyboard()
        if (voiceRecorder.isRecording) return
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startRecording()
        } else {
            pendingRecordStart = true
            recordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun startRecording() {
        if (voiceRecorder.start()) {
            binding.notesRecordingBanner.beVisible()
            val primary = getProperPrimaryColor()
            val contrast = primary.getContrastColor()
            binding.notesRecordingBanner.setBackgroundColor(primary)
            binding.notesRecordingLabel.setTextColor(contrast)
            binding.notesRecordingIcon.applyColorFilter(contrast)
        } else {
            toast(R.string.voice_note_record_failed)
        }
    }

    private fun stopRecording() {
        if (!voiceRecorder.isRecording) return
        binding.notesRecordingBanner.beGone()
        val recording = voiceRecorder.stop()
        if (recording == null) {
            toast(R.string.voice_note_too_short)
            return
        }
        ensureBackgroundThread {
            val note = PersonalNote.voiceNote(recording.path, recording.durationMs)
            PersonalNotesRepository.insert(this, note)
            runOnUiThread { loadNotes() }
        }
    }

    private fun sendTextNote() {
        val body = binding.notesTypeMessage.text?.toString().orEmpty().trim()
        if (body.isEmpty()) return
        hideKeyboard()
        binding.notesTypeMessage.setText("")
        ensureBackgroundThread {
            PersonalNotesRepository.insert(this, PersonalNote.textNote(body))
            runOnUiThread { loadNotes() }
        }
    }

    private fun loadNotes() {
        ensureBackgroundThread {
            val notes = PersonalNotesRepository.getAll(this)
            runOnUiThread {
                adapter.submitList(notes) {
                    if (notes.isNotEmpty()) {
                        binding.notesRecyclerview.scrollToPosition(notes.lastIndex)
                    }
                }
            }
        }
    }

    private fun confirmDeleteNote(note: PersonalNote) {
        ConfirmationDialog(this, getString(R.string.delete_note_confirmation)) {
            ensureBackgroundThread {
                PersonalNotesRepository.delete(this, note)
                runOnUiThread { loadNotes() }
            }
        }
    }

    companion object {
        private const val ACTION_SHARE = "share"
        private const val ACTION_DELETE = "delete"
    }
}

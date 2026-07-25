package org.quanta.messages.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import androidx.appcompat.content.res.AppCompatResources
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.formatDateOrTime
import org.fossify.commons.extensions.getProperTextColor
import org.quanta.messages.BuildConfig
import org.quanta.messages.activities.SimpleActivity
import org.quanta.messages.databinding.ItemPersonalNoteTextBinding
import org.quanta.messages.databinding.ItemPersonalNoteVoiceBinding
import org.quanta.messages.helpers.PERSONAL_NOTE_TYPE_TEXT
import org.quanta.messages.helpers.PERSONAL_NOTE_TYPE_VOICE
import org.quanta.messages.models.PersonalNote
import org.quanta.messages.ui.theme.QuantaThemeBridge
import org.quanta.messages.voice.VoiceNotePlayer
import org.quanta.messages.voice.VoiceWaveformHelper

class PersonalNotesAdapter(
    private val activity: SimpleActivity,
    private val onNoteLongClick: (PersonalNote) -> Unit,
) : ListAdapter<PersonalNote, RecyclerView.ViewHolder>(DiffCallback) {

    private var activePath: String? = null
    private var activeProgress = 0f
    private var activeVoiceHolder: VoiceHolder? = null

    init {
        VoiceNotePlayer.onPlaybackChanged = { path ->
            activePath = path
            if (path == null) {
                activeProgress = 0f
                activeVoiceHolder = null
            }
            notifyDataSetChanged()
        }
        VoiceNotePlayer.onProgress = { path, positionMs, durationMs ->
            if (durationMs > 0) {
                activeProgress = positionMs.toFloat() / durationMs
                activeVoiceHolder?.updateProgress(activeProgress, positionMs, durationMs)
            }
        }
    }

    override fun getItemViewType(position: Int): Int = getItem(position).noteType

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            PERSONAL_NOTE_TYPE_VOICE -> VoiceHolder(
                ItemPersonalNoteVoiceBinding.inflate(inflater, parent, false)
            )
            else -> TextHolder(
                ItemPersonalNoteTextBinding.inflate(inflater, parent, false)
            )
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val note = getItem(position)
        when (holder) {
            is TextHolder -> holder.bind(note)
            is VoiceHolder -> {
                val path = note.audioPath.orEmpty()
                val isActive = path.isNotEmpty() && activePath == path
                holder.bind(note, isActive, if (isActive) activeProgress else 0f)
                if (isActive) {
                    activeVoiceHolder = holder
                }
            }
        }
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder === activeVoiceHolder) {
            activeVoiceHolder = null
        }
        super.onViewRecycled(holder)
    }

    fun release() {
        VoiceNotePlayer.onPlaybackChanged = null
        VoiceNotePlayer.onProgress = null
        activeVoiceHolder = null
    }

    private inner class TextHolder(
        private val binding: ItemPersonalNoteTextBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(note: PersonalNote) {
            binding.personalNoteBody.text = note.body
            if (BuildConfig.DEBUG) {
                binding.personalNoteBody.background =
                    QuantaThemeBridge.bubbleBackground(activity, sent = true)
                binding.personalNoteBody.setTextColor(
                    QuantaThemeBridge.bubbleTextColor(activity, sent = true)
                )
            } else {
                binding.personalNoteBody.setTextColor(activity.getProperTextColor())
            }
            binding.personalNoteTime.text = note.createdAt.formatDateOrTime(
                context = activity,
                hideTimeOnOtherDays = false,
                showCurrentYear = false,
            )
            binding.personalNoteTime.setTextColor(activity.getProperTextColor())
            binding.root.setOnLongClickListener {
                onNoteLongClick(note)
                true
            }
        }
    }

    private inner class VoiceHolder(
        private val binding: ItemPersonalNoteVoiceBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        private var boundPath = ""
        private var boundDurationMs = 0L

        fun bind(note: PersonalNote, isActive: Boolean, progress: Float) {
            val path = note.audioPath.orEmpty()
            boundPath = path
            boundDurationMs = note.audioDurationMs
            val isPlaying = path.isNotEmpty() && VoiceNotePlayer.isPlaying(path)

            if (path.isNotEmpty()) {
                binding.personalVoiceWaveform.setAmplitudes(VoiceWaveformHelper.getWaveform(path))
            }
            binding.personalVoiceWaveform.setProgress(progress)
            binding.personalVoiceWaveform.setOnSeekListener { fraction ->
                if (path.isNotEmpty()) {
                    VoiceNotePlayer.seekTo(path, fraction, boundDurationMs)
                    binding.personalVoiceWaveform.setProgress(fraction)
                    updateDurationLabel((boundDurationMs * fraction).toLong(), boundDurationMs, true)
                }
            }

            updateDurationLabel(
                if (isActive && progress > 0f) (boundDurationMs * progress).toLong() else 0L,
                boundDurationMs,
                isPlaying || isActive,
            )

            binding.personalVoicePlay.setImageDrawable(
                AppCompatResources.getDrawable(
                    activity,
                    if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                )
            )
            applyVoiceTheme()
            binding.personalVoicePlay.setOnClickListener {
                if (path.isNotEmpty()) {
                    VoiceNotePlayer.toggle(activity, path, boundDurationMs)
                }
            }
            if (!BuildConfig.DEBUG) {
                binding.personalVoiceDuration.setTextColor(activity.getProperTextColor())
            }
            binding.personalVoiceTime.text = note.createdAt.formatDateOrTime(
                context = activity,
                hideTimeOnOtherDays = false,
                showCurrentYear = false,
            )
            binding.personalVoiceTime.setTextColor(activity.getProperTextColor())
            binding.root.setOnLongClickListener {
                onNoteLongClick(note)
                true
            }
        }

        fun updateProgress(progress: Float, positionMs: Int, durationMs: Int) {
            if (boundPath.isEmpty()) return
            binding.personalVoiceWaveform.setProgress(progress)
            updateDurationLabel(positionMs.toLong(), durationMs.toLong(), true)
            binding.personalVoicePlay.setImageDrawable(
                AppCompatResources.getDrawable(
                    activity,
                    if (VoiceNotePlayer.isPlaying(boundPath)) {
                        android.R.drawable.ic_media_pause
                    } else {
                        android.R.drawable.ic_media_play
                    },
                )
            )
            applyVoiceTheme()
        }

        private fun applyVoiceTheme() {
            if (!BuildConfig.DEBUG) {
                return
            }
            val bubbleText = QuantaThemeBridge.bubbleTextColor(activity, sent = true)
            binding.personalVoiceBubble.background =
                QuantaThemeBridge.bubbleBackground(activity, sent = true)
            binding.personalVoiceDuration.setTextColor(bubbleText)
            binding.personalVoicePlay.applyColorFilter(bubbleText)
            binding.personalVoiceWaveform.setColors(bubbleText)
        }

        private fun updateDurationLabel(positionMs: Long, totalMs: Long, showElapsed: Boolean) {
            binding.personalVoiceDuration.text = if (showElapsed && positionMs > 0) {
                "${VoiceNotePlayer.formatDuration(positionMs)} / ${VoiceNotePlayer.formatDuration(totalMs)}"
            } else {
                VoiceNotePlayer.formatDuration(totalMs)
            }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<PersonalNote>() {
        override fun areItemsTheSame(oldItem: PersonalNote, newItem: PersonalNote) = oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: PersonalNote, newItem: PersonalNote) = oldItem == newItem
    }
}

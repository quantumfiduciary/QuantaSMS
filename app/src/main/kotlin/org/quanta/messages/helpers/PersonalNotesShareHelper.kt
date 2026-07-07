package org.quanta.messages.helpers

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import org.fossify.commons.extensions.formatDateOrTime
import org.fossify.commons.extensions.shareTextIntent
import org.fossify.commons.helpers.ensureBackgroundThread
import org.quanta.messages.R
import org.quanta.messages.models.PersonalNote
import org.quanta.messages.voice.VoiceNotePlayer
import java.io.File

object PersonalNotesShareHelper {

    fun shareNote(activity: Activity, note: PersonalNote) {
        if (note.isVoice()) {
            val path = note.audioPath.orEmpty()
            if (path.isEmpty() || !File(path).exists()) return
            val uri = FileProvider.getUriForFile(
                activity,
                "${activity.packageName}.provider",
                File(path),
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "audio/mp4"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                putExtra(Intent.EXTRA_SUBJECT, activity.getString(R.string.my_notes))
            }
            activity.startActivity(Intent.createChooser(intent, activity.getString(R.string.share_note)))
        } else {
            activity.shareTextIntent(note.body)
        }
    }

    fun exportAllAsText(context: Context, notes: List<PersonalNote>): String {
        if (notes.isEmpty()) {
            return context.getString(R.string.my_notes_empty_snippet)
        }
        val header = context.getString(R.string.my_notes_export_header)
        val body = notes.joinToString("\n\n") { note ->
            val time = note.createdAt.formatDateOrTime(
                context = context,
                hideTimeOnOtherDays = false,
                showCurrentYear = true,
            )
            if (note.isVoice()) {
                val duration = VoiceNotePlayer.formatDuration(note.audioDurationMs)
                "[$time] ${context.getString(R.string.my_notes_voice_snippet, duration)}"
            } else {
                "[$time] ${note.body}"
            }
        }
        return "$header\n\n$body"
    }

    fun shareAllNotes(activity: Activity) {
        ensureBackgroundThread {
            val notes = PersonalNotesRepository.getAll(activity)
            val text = exportAllAsText(activity, notes)
            activity.runOnUiThread {
                activity.shareTextIntent(text)
            }
        }
    }
}

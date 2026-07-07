package org.quanta.messages.helpers

import android.content.Context
import org.fossify.commons.helpers.ensureBackgroundThread
import org.quanta.messages.R
import org.quanta.messages.extensions.config
import org.quanta.messages.messaging.sendMessageCompat
import org.quanta.messages.models.PersonalNote
import org.quanta.messages.voice.VoiceNotePlayer

object PersonalNotesMirrorHelper {

    fun mirrorIfEnabled(context: Context, note: PersonalNote) {
        val config = context.config
        if (!config.myNotesSmsMirrorEnabled) return
        if (config.localOnlyMode) return
        val number = config.myNotesSmsMirrorNumber.trim()
        if (number.isEmpty()) return

        val body = when {
            note.isVoice() -> context.getString(
                R.string.my_notes_mirror_voice,
                VoiceNotePlayer.formatDuration(note.audioDurationMs),
            )
            else -> note.body
        }
        if (body.isBlank()) return

        ensureBackgroundThread {
            runCatching {
                context.sendMessageCompat(
                    text = body,
                    addresses = listOf(number),
                    subId = null,
                    attachments = emptyList(),
                )
            }
        }
    }
}

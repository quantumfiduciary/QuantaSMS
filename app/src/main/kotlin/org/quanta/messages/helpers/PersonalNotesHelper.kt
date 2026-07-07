package org.quanta.messages.helpers

import android.content.Context
import org.quanta.messages.R
import org.quanta.messages.extensions.config
import org.quanta.messages.models.Conversation
import org.quanta.messages.models.PersonalNote
import org.quanta.messages.voice.VoiceNotePlayer

object PersonalNotesHelper {
    const val THREAD_ID = PERSONAL_NOTES_THREAD_ID
    const val PHONE_PLACEHOLDER = PERSONAL_NOTES_PHONE

    fun ensurePinned(context: Context) {
        val id = THREAD_ID.toString()
        if (!context.config.pinnedConversations.contains(id)) {
            context.config.pinnedConversations = context.config.pinnedConversations + id
        }
    }

    fun buildInboxConversation(context: Context): Conversation {
        val latest = PersonalNotesRepository.getLatest(context)
        val snippet = formatSnippet(context, latest)
        val dateSeconds = ((latest?.createdAt ?: System.currentTimeMillis()) / 1000L).toInt()
        return Conversation(
            threadId = THREAD_ID,
            snippet = snippet,
            date = dateSeconds,
            read = true,
            title = context.getString(R.string.my_notes),
            photoUri = "",
            isGroupConversation = false,
            phoneNumber = PHONE_PLACEHOLDER,
        )
    }

    fun formatSnippet(context: Context, note: PersonalNote?): String {
        if (note == null) {
            return context.getString(R.string.my_notes_empty_snippet)
        }
        return if (note.isVoice()) {
            context.getString(
                R.string.my_notes_voice_snippet,
                VoiceNotePlayer.formatDuration(note.audioDurationMs),
            )
        } else {
            note.body
        }
    }

    fun isPersonalNotesThread(threadId: Long) = threadId == THREAD_ID
}

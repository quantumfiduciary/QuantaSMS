package org.quanta.messages.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import org.quanta.messages.helpers.PERSONAL_NOTE_TYPE_TEXT
import org.quanta.messages.helpers.PERSONAL_NOTE_TYPE_VOICE
import java.util.UUID

@Entity(tableName = "personal_notes")
data class PersonalNote(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "body") val body: String,
    @ColumnInfo(name = "audio_path") val audioPath: String?,
    @ColumnInfo(name = "audio_duration_ms") val audioDurationMs: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "note_type") val noteType: Int,
) {
    fun isVoice() = noteType == PERSONAL_NOTE_TYPE_VOICE

    companion object {
        fun textNote(body: String): PersonalNote {
            val trimmed = body.trim()
            return PersonalNote(
                id = UUID.randomUUID().toString(),
                body = trimmed,
                audioPath = null,
                audioDurationMs = 0,
                createdAt = System.currentTimeMillis(),
                noteType = PERSONAL_NOTE_TYPE_TEXT,
            )
        }

        fun voiceNote(path: String, durationMs: Long): PersonalNote {
            return PersonalNote(
                id = UUID.randomUUID().toString(),
                body = "",
                audioPath = path,
                audioDurationMs = durationMs,
                createdAt = System.currentTimeMillis(),
                noteType = PERSONAL_NOTE_TYPE_VOICE,
            )
        }
    }
}

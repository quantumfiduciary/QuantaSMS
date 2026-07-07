package org.quanta.messages.helpers

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.quanta.messages.extensions.personalNotesDB
import org.quanta.messages.models.Events
import org.quanta.messages.models.PersonalNote
import org.greenrobot.eventbus.EventBus
import java.io.File

object PersonalNotesRepository {

    fun getAll(context: Context): List<PersonalNote> = runBlocking(Dispatchers.IO) {
        context.personalNotesDB.getAll()
    }

    fun getLatest(context: Context): PersonalNote? = runBlocking(Dispatchers.IO) {
        context.personalNotesDB.getLatest()
    }

    fun insert(context: Context, note: PersonalNote) {
        runBlocking(Dispatchers.IO) {
            context.personalNotesDB.insert(note)
        }
        PersonalNotesMirrorHelper.mirrorIfEnabled(context, note)
        EventBus.getDefault().post(Events.RefreshConversations())
    }

    fun delete(context: Context, note: PersonalNote) {
        runBlocking(Dispatchers.IO) {
            context.personalNotesDB.delete(note)
            note.audioPath?.let { path ->
                runCatching { File(path).delete() }
            }
        }
        EventBus.getDefault().post(Events.RefreshConversations())
    }

    fun voiceNotesDir(context: Context): File {
        return File(context.filesDir, "voice-notes").apply { mkdirs() }
    }
}

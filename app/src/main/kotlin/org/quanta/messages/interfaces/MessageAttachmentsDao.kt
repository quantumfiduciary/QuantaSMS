package org.quanta.messages.interfaces

import androidx.room.Dao
import androidx.room.Query
import org.quanta.messages.models.MessageAttachment

@Dao
interface MessageAttachmentsDao {
    @Query("SELECT * FROM message_attachments")
    fun getAll(): List<MessageAttachment>
}

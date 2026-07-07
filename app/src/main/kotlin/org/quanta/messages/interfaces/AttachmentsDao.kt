package org.quanta.messages.interfaces

import androidx.room.Dao
import androidx.room.Query
import org.quanta.messages.models.Attachment

@Dao
interface AttachmentsDao {
    @Query("SELECT * FROM attachments")
    fun getAll(): List<Attachment>
}

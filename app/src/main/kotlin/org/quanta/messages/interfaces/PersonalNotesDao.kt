package org.quanta.messages.interfaces

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import org.quanta.messages.models.PersonalNote

@Dao
interface PersonalNotesDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: PersonalNote)

    @Query("SELECT * FROM personal_notes ORDER BY created_at ASC")
    suspend fun getAll(): List<PersonalNote>

    @Query("SELECT * FROM personal_notes ORDER BY created_at DESC LIMIT 1")
    suspend fun getLatest(): PersonalNote?

    @Delete
    suspend fun delete(note: PersonalNote)

    @Query("DELETE FROM personal_notes WHERE id = :id")
    suspend fun deleteById(id: String)
}

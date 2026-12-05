package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "local_chats")
data class LocalChatEntity(
    @PrimaryKey val id: String,
    val title: String,
    val mode: String,
    val lastMessagePreview: String,
    val updatedAtMillis: Long,
)

@Entity(tableName = "local_messages")
data class LocalMessageEntity(
    @PrimaryKey val id: String,
    val chatId: String,
    val role: String,
    val text: String,
    val modeTag: String,
    val attachmentLabel: String? = null,
    val createdAtMillis: Long,
)

@Entity(tableName = "local_notes")
data class LocalNoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val subject: String,
    val pinned: Boolean,
    val updatedAtMillis: Long,
)

@Dao
interface LocalWorkspaceDao {
    @Query("SELECT * FROM local_chats ORDER BY updatedAtMillis DESC")
    fun observeChats(): Flow<List<LocalChatEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChat(chat: LocalChatEntity)

    @Query("DELETE FROM local_chats WHERE id = :chatId")
    suspend fun deleteChat(chatId: String)

    @Query("DELETE FROM local_messages WHERE chatId = :chatId")
    suspend fun deleteMessagesForChat(chatId: String)

    @Query("SELECT * FROM local_messages WHERE chatId = :chatId ORDER BY createdAtMillis ASC")
    fun observeMessages(chatId: String): Flow<List<LocalMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: LocalMessageEntity)

    @Query("SELECT * FROM local_notes ORDER BY pinned DESC, updatedAtMillis DESC")
    fun observeNotes(): Flow<List<LocalNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: LocalNoteEntity)

    @Query("DELETE FROM local_notes WHERE id = :noteId")
    suspend fun deleteNote(noteId: String)
}

package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "knowledge_entries")
data class KnowledgeEntity(
    @PrimaryKey val id: String,
    val subject: String, // TOAN, LY, HOA, SINH, MEO_VAT
    val level: String, // Cơ bản, Nâng cao, Đời sống
    val title: String,
    val summary: String,
    val formula: String,
    val explanation: String,
    val example: String,
    val keywordsNormalized: String,
)

@Dao
interface KnowledgeDao {
    @Query("SELECT * FROM knowledge_entries ORDER BY subject ASC, id ASC")
    fun observeAll(): Flow<List<KnowledgeEntity>>

    @Query("SELECT * FROM knowledge_entries")
    suspend fun getAllSnapshot(): List<KnowledgeEntity>

    @Query("SELECT COUNT(*) FROM knowledge_entries")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<KnowledgeEntity>)
}

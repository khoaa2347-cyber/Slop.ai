package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

const val USER_KNOWLEDGE_ID_PREFIX = "user_"

@Entity(tableName = "knowledge_entries")
data class KnowledgeEntity(
    @PrimaryKey val id: String,
    val subject: String, // TOAN, VAN, LY, HOA, SINH, MEO_VAT, KHAC
    val level: String, // Cơ bản, Nâng cao, THCS, THPT, Kỹ năng, Đời sống, Tự thêm
    val title: String,
    val summary: String,
    val formula: String, // Công thức (STEM) hoặc Dàn ý / Khung luận điểm (Văn học)
    val explanation: String,
    val example: String, // Ví dụ minh họa hoặc Dẫn chứng thơ/văn tiêu biểu
    val keywordsNormalized: String,
)

val KnowledgeEntity.isUserCustom: Boolean
    get() = id.startsWith(USER_KNOWLEDGE_ID_PREFIX)

@Dao
interface KnowledgeDao {
    @Query("SELECT * FROM knowledge_entries ORDER BY CASE WHEN id LIKE 'user_%' THEN 0 ELSE 1 END, subject ASC, id ASC")
    fun observeAll(): Flow<List<KnowledgeEntity>>

    @Query("SELECT * FROM knowledge_entries WHERE id LIKE 'user_%' ORDER BY id ASC")
    fun observeUserCustom(): Flow<List<KnowledgeEntity>>

    @Query("SELECT * FROM knowledge_entries")
    suspend fun getAllSnapshot(): List<KnowledgeEntity>

    @Query("SELECT * FROM knowledge_entries WHERE id LIKE 'user_%' ORDER BY id ASC")
    suspend fun getUserCustomSnapshot(): List<KnowledgeEntity>

    @Query("SELECT COUNT(*) FROM knowledge_entries")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM knowledge_entries WHERE id NOT LIKE 'user_%'")
    suspend fun countBuiltIn(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<KnowledgeEntity>)

    @Query("DELETE FROM knowledge_entries WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM knowledge_entries WHERE id LIKE 'user_%'")
    suspend fun deleteAllUserCustom()
}

package com.shadow.os.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY completed ASC, dueAt ASC")
    fun observeAll(): Flow<List<ReminderEntity>>
    @Query("SELECT * FROM reminders WHERE completed = 0 ORDER BY dueAt ASC")
    fun observeActive(): Flow<List<ReminderEntity>>
    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun getById(id: Long): ReminderEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ReminderEntity): Long
    @Update
    suspend fun update(item: ReminderEntity)
    @Delete
    suspend fun delete(item: ReminderEntity)
    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteById(id: Long)
    @Query("SELECT * FROM reminders WHERE completed = 0")
    suspend fun getActiveOnce(): List<ReminderEntity>
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memories ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<MemoryEntity>>
    @Query("SELECT * FROM memories WHERE title LIKE '%' || :q || '%' OR content LIKE '%' || :q || '%' ORDER BY updatedAt DESC")
    fun search(q: String): Flow<List<MemoryEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: MemoryEntity): Long
    @Delete
    suspend fun delete(item: MemoryEntity)
    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deleteById(id: Long)
    @Query("DELETE FROM memories")
    suspend fun clearAll()
    @Query("SELECT * FROM memories ORDER BY updatedAt DESC")
    suspend fun getAllOnce(): List<MemoryEntity>
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<NoteEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: NoteEntity): Long
    @Delete
    suspend fun delete(item: NoteEntity)
    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface AutomationDao {
    @Query("SELECT * FROM automations ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<AutomationEntity>>
    @Query("SELECT * FROM automations WHERE enabled = 1")
    suspend fun getEnabledOnce(): List<AutomationEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AutomationEntity): Long
    @Update
    suspend fun update(item: AutomationEntity)
    @Delete
    suspend fun delete(item: AutomationEntity)
    @Query("DELETE FROM automations WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface AuditDao {
    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int = 200): Flow<List<AuditLogEntity>>
    @Insert
    suspend fun insert(item: AuditLogEntity)
    @Query("DELETE FROM audit_logs")
    suspend fun clearAll()
    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC")
    suspend fun getAllOnce(): List<AuditLogEntity>
}

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversations ORDER BY timestamp ASC")
    fun observeAll(): Flow<List<ConversationEntity>>
    @Query("SELECT * FROM conversations ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecent(limit: Int): List<ConversationEntity>
    @Insert
    suspend fun insert(item: ConversationEntity)
    @Query("DELETE FROM conversations")
    suspend fun clearAll()
    @Query("SELECT * FROM conversations WHERE content LIKE '%' || :q || '%' ORDER BY timestamp DESC LIMIT 50")
    suspend fun search(q: String): List<ConversationEntity>
}

@Dao
interface ClipboardDao {
    @Query("SELECT * FROM clipboard_history ORDER BY createdAt DESC LIMIT 200")
    fun observeAll(): Flow<List<ClipboardEntity>>
    @Insert
    suspend fun insert(item: ClipboardEntity)
    @Query("DELETE FROM clipboard_history WHERE id = :id")
    suspend fun deleteById(id: Long)
    @Query("DELETE FROM clipboard_history")
    suspend fun clearAll()
}

@Dao
interface ModelDao {
    @Query("SELECT * FROM models ORDER BY importedAt DESC")
    fun observeAll(): Flow<List<ModelEntity>>
    @Query("SELECT * FROM models WHERE isActive = 1 LIMIT 1")
    fun observeActive(): Flow<ModelEntity?>
    @Query("SELECT * FROM models WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveOnce(): ModelEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ModelEntity)
    @Query("UPDATE models SET isActive = 0")
    suspend fun clearActive()
    @Query("UPDATE models SET isActive = 1 WHERE id = :id")
    suspend fun setActive(id: String)
    @Query("DELETE FROM models WHERE id = :id")
    suspend fun deleteById(id: String)
}

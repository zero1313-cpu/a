package com.shadow.os.data.repo

import com.shadow.os.data.db.*
import com.shadow.os.domain.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ReminderRepository(private val dao: ReminderDao) {
    fun observeAll(): Flow<List<ReminderItem>> = dao.observeAll().map { it.map { e -> e.toModel() } }
    fun observeActive(): Flow<List<ReminderItem>> = dao.observeActive().map { it.map { e -> e.toModel() } }
    suspend fun upsert(item: ReminderItem): Long = dao.upsert(item.toEntity())
    suspend fun delete(id: Long) = dao.deleteById(id)
    suspend fun getById(id: Long): ReminderItem? = dao.getById(id)?.toModel()
    suspend fun setCompleted(id: Long, completed: Boolean) {
        val e = dao.getById(id) ?: return
        dao.update(e.copy(completed = completed))
    }
    suspend fun getActiveOnce(): List<ReminderItem> = dao.getActiveOnce().map { it.toModel() }
}

class MemoryRepository(private val dao: MemoryDao) {
    fun observeAll(): Flow<List<MemoryItem>> = dao.observeAll().map { it.map { e -> e.toModel() } }
    fun search(q: String): Flow<List<MemoryItem>> = dao.search(q).map { it.map { e -> e.toModel() } }
    suspend fun upsert(item: MemoryItem): Long = dao.upsert(item.toEntity())
    suspend fun delete(id: Long) = dao.deleteById(id)
    suspend fun clear() = dao.clearAll()
    suspend fun getAllOnce(): List<MemoryItem> = dao.getAllOnce().map { it.toModel() }
}

class NoteRepository(private val dao: NoteDao) {
    fun observeAll(): Flow<List<NoteItem>> = dao.observeAll().map { it.map { e -> e.toModel() } }
    suspend fun upsert(item: NoteItem): Long = dao.upsert(item.toEntity())
    suspend fun delete(id: Long) = dao.deleteById(id)
}

class AutomationRepository(private val dao: AutomationDao) {
    fun observeAll(): Flow<List<AutomationRule>> = dao.observeAll().map { it.map { e -> e.toModel() } }
    suspend fun upsert(item: AutomationRule): Long = dao.upsert(item.toEntity())
    suspend fun delete(id: Long) = dao.deleteById(id)
    suspend fun setEnabled(id: Long, enabled: Boolean, current: AutomationRule) = dao.upsert(current.copy(enabled = enabled).toEntity())
    suspend fun getEnabledOnce(): List<AutomationRule> = dao.getEnabledOnce().map { it.toModel() }
    suspend fun markRun(id: Long, rule: AutomationRule) = dao.upsert(rule.copy(lastRunAt = System.currentTimeMillis()).toEntity())
}

class AuditRepository(private val dao: AuditDao) {
    fun observeRecent(limit: Int = 200): Flow<List<AuditLogItem>> = dao.observeRecent(limit).map { it.map { e -> e.toModel() } }
    suspend fun log(category: String, action: String, detail: String, success: Boolean = true) {
        dao.insert(AuditLogEntity(category = category, action = action, detail = detail, success = success))
    }
    suspend fun clear() = dao.clearAll()
    suspend fun getAllOnce(): List<AuditLogItem> = dao.getAllOnce().map { it.toModel() }
}

class ConversationRepository(private val dao: ConversationDao) {
    fun observeAll(): Flow<List<ChatMessage>> = dao.observeAll().map { it.map { e -> e.toModel() } }
    suspend fun add(role: String, content: String, meta: String? = null) {
        dao.insert(ConversationEntity(role = role, content = content, meta = meta))
    }
    suspend fun recent(limit: Int = 20): List<ChatMessage> = dao.getRecent(limit).map { it.toModel() }.reversed()
    suspend fun clear() = dao.clearAll()
    suspend fun search(q: String): List<ChatMessage> = dao.search(q).map { it.toModel() }
}

class ClipboardRepository(private val dao: ClipboardDao) {
    fun observeAll(): Flow<List<ClipboardEntry>> = dao.observeAll().map { it.map { e -> e.toModel() } }
    suspend fun add(content: String, category: String = "Text") = dao.insert(ClipboardEntity(content = content, category = category))
    suspend fun delete(id: Long) = dao.deleteById(id)
    suspend fun clear() = dao.clearAll()
}

class ModelRepository(private val dao: ModelDao) {
    fun observeAll(): Flow<List<ModelInfo>> = dao.observeAll().map { it.map { e -> e.toModel() } }
    fun observeActive(): Flow<ModelInfo?> = dao.observeActive().map { it?.toModel() }
    suspend fun getActiveOnce(): ModelInfo? = dao.getActiveOnce()?.toModel()
    suspend fun upsert(model: ModelInfo, active: Boolean = false) = dao.upsert(model.toEntity(active))
    suspend fun setActive(id: String) { dao.clearActive(); dao.setActive(id) }
    suspend fun delete(id: String) = dao.deleteById(id)
}

private fun ReminderEntity.toModel() = ReminderItem(id, title, dueAt, repeatMinutes, category, createdAt, completed, notes)
private fun ReminderItem.toEntity() = ReminderEntity(id, title, dueAt, repeatMinutes, category, createdAt, completed, notes)
private fun MemoryEntity.toModel() = MemoryItem(id, title, content, category, createdAt, updatedAt, isUserApproved)
private fun MemoryItem.toEntity() = MemoryEntity(id, title, content, category, createdAt, updatedAt, isUserApproved)
private fun NoteEntity.toModel() = NoteItem(id, title, content, createdAt, updatedAt)
private fun NoteItem.toEntity() = NoteEntity(id, title, content, createdAt, updatedAt)
private fun AutomationEntity.toModel() = AutomationRule(id, name, enabled, triggerType, triggerValue, actionType, actionValue, conditionType, conditionValue, lastRunAt, createdAt)
private fun AutomationRule.toEntity() = AutomationEntity(id, name, enabled, triggerType, triggerValue, actionType, actionValue, conditionType, conditionValue, lastRunAt, createdAt)
private fun AuditLogEntity.toModel() = AuditLogItem(id, timestamp, category, action, detail, success)
private fun ConversationEntity.toModel() = ChatMessage(id.toString(), role, content, timestamp, meta)
private fun ClipboardEntity.toModel() = ClipboardEntry(id, content, category, createdAt)
private fun ModelEntity.toModel() = ModelInfo(id, name, path, sizeBytes, format, compatible, compatibilityNote, estimatedRamMb, importedAt)
private fun ModelInfo.toEntity(active: Boolean) = ModelEntity(id, name, path, sizeBytes, format, compatible, compatibilityNote, estimatedRamMb, importedAt, active)

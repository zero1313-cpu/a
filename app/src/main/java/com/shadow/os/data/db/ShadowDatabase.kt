package com.shadow.os.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ReminderEntity::class,
        MemoryEntity::class,
        NoteEntity::class,
        AutomationEntity::class,
        AuditLogEntity::class,
        ConversationEntity::class,
        ClipboardEntity::class,
        ModelEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ShadowDatabase : RoomDatabase() {
    abstract fun reminders(): ReminderDao
    abstract fun memories(): MemoryDao
    abstract fun notes(): NoteDao
    abstract fun automations(): AutomationDao
    abstract fun audit(): AuditDao
    abstract fun conversations(): ConversationDao
    abstract fun clipboard(): ClipboardDao
    abstract fun models(): ModelDao

    companion object {
        @Volatile private var INSTANCE: ShadowDatabase? = null
        fun get(context: Context): ShadowDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                ShadowDatabase::class.java,
                "shadow_os.db"
            ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
        }
    }
}

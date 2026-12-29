package com.legal.aichatbot.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ChatSessionEntity::class, MessageEntity::class],
    version = 1,
    exportSchema = false
)
abstract class LegalAssistantDatabase : RoomDatabase() {
    abstract fun legalDao(): LegalDao

    companion object {
        @Volatile
        private var INSTANCE: LegalAssistantDatabase? = null

        fun getInstance(context: Context): LegalAssistantDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LegalAssistantDatabase::class.java,
                    "legal_ai_assistant.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}

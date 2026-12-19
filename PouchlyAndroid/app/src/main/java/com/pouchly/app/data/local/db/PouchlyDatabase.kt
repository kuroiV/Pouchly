package com.pouchly.app.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        ApiKeyMetadataEntity::class,
        McpServerEntity::class,
        ArtifactEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class PouchlyDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun apiKeyMetadataDao(): ApiKeyMetadataDao
    abstract fun mcpServerDao(): McpServerDao
    abstract fun artifactDao(): ArtifactDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE mcp_servers ADD COLUMN protocolVersion TEXT")
                db.execSQL("ALTER TABLE mcp_servers ADD COLUMN serverInfoName TEXT")
            }
        }
    }
}

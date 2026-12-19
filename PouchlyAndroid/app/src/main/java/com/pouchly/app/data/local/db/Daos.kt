package com.pouchly.app.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversations ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<ConversationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ConversationEntity)

    @Query("UPDATE conversations SET title = :title, updatedAtMs = :updatedAtMs WHERE id = :id")
    suspend fun rename(id: String, title: String, updatedAtMs: Long)

    @Query("UPDATE conversations SET messageCount = :count, updatedAtMs = :updatedAtMs WHERE id = :id")
    suspend fun updateStats(id: String, count: Int, updatedAtMs: Long)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM conversations")
    suspend fun deleteAll()
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestampMs ASC")
    fun observeForConversation(conversationId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestampMs DESC LIMIT :limit")
    suspend fun getRecent(conversationId: String, limit: Int): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MessageEntity?

    @Query("SELECT attachmentsJson FROM messages WHERE conversationId = :conversationId")
    suspend fun getAttachmentsForConversation(conversationId: String): List<String>

    @Query("SELECT attachmentsJson FROM messages")
    suspend fun getAllAttachments(): List<String>

    @Query("SELECT COUNT(*) FROM messages WHERE conversationId = :conversationId")
    suspend fun countForConversation(conversationId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MessageEntity)

    @Query("DELETE FROM messages WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE messages SET liked = :liked WHERE id = :id")
    suspend fun setLiked(id: String, liked: Boolean)

    @Query("UPDATE messages SET toolCallsJson = :toolCallsJson WHERE id = :id")
    suspend fun updateToolCalls(id: String, toolCallsJson: String)
}

@Dao
interface ApiKeyMetadataDao {
    @Query("SELECT * FROM api_key_metadata ORDER BY providerId ASC")
    fun observeAll(): Flow<List<ApiKeyMetadataEntity>>

    @Query("SELECT * FROM api_key_metadata WHERE providerId = :providerId LIMIT 1")
    suspend fun getByProvider(providerId: String): ApiKeyMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ApiKeyMetadataEntity)

    @Query("DELETE FROM api_key_metadata WHERE providerId = :providerId")
    suspend fun deleteByProvider(providerId: String)
}

@Dao
interface McpServerDao {
    @Query("SELECT * FROM mcp_servers ORDER BY name ASC")
    fun observeAll(): Flow<List<McpServerEntity>>

    @Query("SELECT * FROM mcp_servers")
    suspend fun getAll(): List<McpServerEntity>

    @Query("SELECT * FROM mcp_servers WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): McpServerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: McpServerEntity)

    @Query("DELETE FROM mcp_servers WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ArtifactDao {
    @Query("SELECT * FROM artifacts ORDER BY updatedAtMs DESC LIMIT 1")
    fun observeLatest(): Flow<ArtifactEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ArtifactEntity)

    @Query("DELETE FROM artifacts")
    suspend fun clearAll()
}

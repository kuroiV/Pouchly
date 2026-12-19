package com.pouchly.app.domain.repository

import com.pouchly.app.data.remote.mcp.McpInitializeResult
import com.pouchly.app.domain.model.ApiKeyEntry
import com.pouchly.app.domain.model.AppSettings
import com.pouchly.app.domain.model.Artifact
import com.pouchly.app.domain.model.ChatMessage
import com.pouchly.app.domain.model.Conversation
import com.pouchly.app.domain.model.McpServer
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    fun observeConversations(): Flow<List<Conversation>>
    fun observeMessages(conversationId: String): Flow<List<ChatMessage>>
    suspend fun createConversation(title: String, modelName: String): Conversation
    suspend fun renameConversation(conversationId: String, newTitle: String)
    suspend fun deleteConversation(conversationId: String)
    suspend fun deleteAllConversations()
    suspend fun saveMessage(message: ChatMessage)
    suspend fun deleteMessage(messageId: String)
    suspend fun setMessageLiked(messageId: String, liked: Boolean)
    suspend fun updateToolCallApproval(messageId: String, toolCallJson: String)
    suspend fun getRecentMessages(conversationId: String, limit: Int): List<ChatMessage>
}

interface ApiKeyRepository {
    fun observeKeys(): Flow<List<ApiKeyEntry>>
    suspend fun getKeyEntry(providerId: String): ApiKeyEntry?
    fun getRawKey(providerId: String): String
    suspend fun saveKey(
        providerId: String,
        rawKey: String,
        modelOverride: String,
        baseUrlOverride: String
    ): ApiKeyEntry
    suspend fun deleteKey(providerId: String)
    suspend fun testKey(
        providerId: String,
        rawKey: String,
        modelOverride: String,
        baseUrlOverride: String
    ): Result<Unit>
    suspend fun testSavedKey(providerId: String): Result<Unit>
}

interface McpRepository {
    fun observeServers(): Flow<List<McpServer>>
    suspend fun saveServer(name: String, url: String, authHeader: String?, existingId: String? = null): McpServer
    suspend fun deleteServer(serverId: String)
    suspend fun testAndDiscover(serverId: String): Result<McpInitializeResult>
    suspend fun testEndpoint(url: String, authHeader: String?): Result<McpInitializeResult>
    suspend fun executeTool(serverId: String, toolName: String, argumentsJson: String): Result<String>
}

interface ArtifactRepository {
    fun observeLatestArtifact(): Flow<Artifact?>
    suspend fun saveArtifact(conversationId: String?, name: String, language: String, content: String)
    suspend fun clearArtifact()
}

interface SettingsRepository {
    fun observeSettings(): Flow<AppSettings>
    suspend fun updateSettings(transform: (AppSettings) -> AppSettings)
}

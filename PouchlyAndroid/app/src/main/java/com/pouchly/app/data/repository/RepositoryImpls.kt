package com.pouchly.app.data.repository

import com.pouchly.app.core.config.AppConfig
import com.pouchly.app.core.security.SecureKeyStore
import com.pouchly.app.core.util.AppError
import com.pouchly.app.core.util.FileUtils
import com.pouchly.app.data.local.db.ApiKeyMetadataDao
import com.pouchly.app.data.local.db.ApiKeyMetadataEntity
import com.pouchly.app.data.local.db.ArtifactDao
import com.pouchly.app.data.local.db.ArtifactEntity
import com.pouchly.app.data.local.db.ConversationDao
import com.pouchly.app.data.local.db.ConversationEntity
import com.pouchly.app.data.local.db.McpServerDao
import com.pouchly.app.data.local.db.McpServerEntity
import com.pouchly.app.data.local.db.MessageDao
import com.pouchly.app.data.local.db.MessageEntity
import com.pouchly.app.data.local.prefs.AppPreferences
import com.pouchly.app.data.remote.ai.AiClientFactory
import com.pouchly.app.data.remote.ai.AiCompletionRequest
import com.pouchly.app.data.remote.ai.AiRequestMessage
import com.pouchly.app.data.remote.mcp.McpClient
import com.pouchly.app.data.remote.mcp.McpInitializeResult
import com.pouchly.app.domain.model.AiProviderCatalog
import com.pouchly.app.domain.model.ApiKeyEntry
import com.pouchly.app.domain.model.AppSettings
import com.pouchly.app.domain.model.Artifact
import com.pouchly.app.domain.model.Attachment
import com.pouchly.app.domain.model.ChatMessage
import com.pouchly.app.domain.model.ConnectionStatus
import com.pouchly.app.domain.model.Conversation
import com.pouchly.app.domain.model.McpServer
import com.pouchly.app.domain.model.McpTool
import com.pouchly.app.domain.model.MessageRole
import com.pouchly.app.domain.model.ToolCallRecord
import com.pouchly.app.domain.repository.ApiKeyRepository
import com.pouchly.app.domain.repository.ArtifactRepository
import com.pouchly.app.domain.repository.ChatRepository
import com.pouchly.app.domain.repository.McpRepository
import com.pouchly.app.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class McpToolDto(
    val name: String,
    val description: String = "",
    val inputSchemaJson: String = "{}"
)

@Singleton
class ChatRepositoryImpl @Inject constructor(
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao,
    private val json: Json
) : ChatRepository {

    override fun observeConversations(): Flow<List<Conversation>> =
        conversationDao.observeAll().map { list ->
            list.map {
                Conversation(
                    id = it.id,
                    title = it.title,
                    modelName = it.modelName,
                    createdAtMs = it.createdAtMs,
                    updatedAtMs = it.updatedAtMs,
                    messageCount = it.messageCount
                )
            }
        }

    override fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        messageDao.observeForConversation(conversationId).map { list ->
            list.map(::toDomainMessage)
        }

    override suspend fun createConversation(title: String, modelName: String): Conversation {
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val cleanTitle = title.trim().take(120).ifBlank { "Chat baru" }
        val entity = ConversationEntity(
            id = id,
            title = cleanTitle,
            modelName = modelName,
            createdAtMs = now,
            updatedAtMs = now,
            messageCount = 0
        )
        conversationDao.upsert(entity)
        return Conversation(id, cleanTitle, modelName, now, now, 0)
    }

    override suspend fun renameConversation(conversationId: String, newTitle: String) {
        conversationDao.rename(conversationId, newTitle.trim().take(120), System.currentTimeMillis())
    }

    override suspend fun deleteConversation(conversationId: String) {
        val candidatePaths = extractLocalPaths(messageDao.getAttachmentsForConversation(conversationId))
        conversationDao.deleteById(conversationId)
        val remainingPaths = extractLocalPaths(messageDao.getAllAttachments())
        (candidatePaths - remainingPaths).forEach(FileUtils::deleteLocalAttachment)
    }

    override suspend fun deleteAllConversations() {
        val candidatePaths = extractLocalPaths(messageDao.getAllAttachments())
        conversationDao.deleteAll()
        candidatePaths.forEach(FileUtils::deleteLocalAttachment)
    }

    override suspend fun saveMessage(message: ChatMessage) {
        val entity = MessageEntity(
            id = message.id,
            conversationId = message.conversationId,
            role = message.role.name,
            content = message.content,
            timestampMs = message.timestampMs,
            modelName = message.modelName,
            durationSec = message.durationSec,
            tokensIn = message.tokensIn,
            tokensOut = message.tokensOut,
            liked = message.liked,
            attachmentsJson = json.encodeToString(message.attachments),
            toolCallsJson = json.encodeToString(message.toolCalls),
            isError = message.isError
        )
        messageDao.upsert(entity)
        val count = messageDao.countForConversation(message.conversationId)
        conversationDao.updateStats(message.conversationId, count, message.timestampMs)
    }

    override suspend fun deleteMessage(messageId: String) {
        val candidatePaths = messageDao.getById(messageId)
            ?.let { extractLocalPaths(listOf(it.attachmentsJson)) }
            .orEmpty()
        messageDao.deleteById(messageId)
        if (candidatePaths.isNotEmpty()) {
            val remainingPaths = extractLocalPaths(messageDao.getAllAttachments())
            (candidatePaths - remainingPaths).forEach(FileUtils::deleteLocalAttachment)
        }
    }

    override suspend fun setMessageLiked(messageId: String, liked: Boolean) {
        messageDao.setLiked(messageId, liked)
    }

    override suspend fun updateToolCallApproval(messageId: String, toolCallJson: String) {
        messageDao.updateToolCalls(messageId, toolCallJson)
    }

    override suspend fun getRecentMessages(conversationId: String, limit: Int): List<ChatMessage> =
        messageDao.getRecent(conversationId, limit).reversed().map(::toDomainMessage)

    private fun extractLocalPaths(attachmentJsonRows: List<String>): Set<String> {
        val paths = mutableSetOf<String>()
        attachmentJsonRows.forEach { row ->
            val list = runCatching {
                json.decodeFromString<List<Attachment>>(row)
            }.getOrDefault(emptyList())
            list.forEach { att ->
                att.localFilePath?.takeIf { it.isNotBlank() }?.let(paths::add)
            }
        }
        return paths
    }

    private fun toDomainMessage(entity: MessageEntity): ChatMessage {
        val attachments = runCatching {
            json.decodeFromString<List<Attachment>>(entity.attachmentsJson)
        }.getOrDefault(emptyList())
        val toolCalls = runCatching {
            json.decodeFromString<List<ToolCallRecord>>(entity.toolCallsJson)
        }.getOrDefault(emptyList())
        return ChatMessage(
            id = entity.id,
            conversationId = entity.conversationId,
            role = runCatching { MessageRole.valueOf(entity.role) }.getOrDefault(MessageRole.USER),
            content = entity.content,
            timestampMs = entity.timestampMs,
            modelName = entity.modelName,
            durationSec = entity.durationSec,
            tokensIn = entity.tokensIn,
            tokensOut = entity.tokensOut,
            liked = entity.liked,
            attachments = attachments,
            toolCalls = toolCalls,
            isError = entity.isError
        )
    }
}

@Singleton
class ApiKeyRepositoryImpl @Inject constructor(
    private val metadataDao: ApiKeyMetadataDao,
    private val secureKeyStore: SecureKeyStore,
    private val aiClientFactory: AiClientFactory
) : ApiKeyRepository {

    override fun observeKeys(): Flow<List<ApiKeyEntry>> =
        metadataDao.observeAll().map { rows ->
            rows.map {
                ApiKeyEntry(
                    providerId = it.providerId,
                    maskedKey = it.maskedKey,
                    modelOverride = it.modelOverride,
                    baseUrlOverride = it.baseUrlOverride,
                    status = runCatching { ConnectionStatus.valueOf(it.status) }
                        .getOrDefault(ConnectionStatus.UNTESTED),
                    lastTestedAtMs = it.lastTestedAtMs,
                    lastError = it.lastError
                )
            }
        }

    override suspend fun getKeyEntry(providerId: String): ApiKeyEntry? {
        val row = metadataDao.getByProvider(providerId) ?: return null
        return ApiKeyEntry(
            providerId = row.providerId,
            maskedKey = row.maskedKey,
            modelOverride = row.modelOverride,
            baseUrlOverride = row.baseUrlOverride,
            status = runCatching { ConnectionStatus.valueOf(row.status) }
                .getOrDefault(ConnectionStatus.UNTESTED),
            lastTestedAtMs = row.lastTestedAtMs,
            lastError = row.lastError
        )
    }

    override fun getRawKey(providerId: String): String =
        secureKeyStore.getApiKey(providerId)

    override suspend fun saveKey(
        providerId: String,
        rawKey: String,
        modelOverride: String,
        baseUrlOverride: String
    ): ApiKeyEntry {
        val cleanKey = rawKey.trim()
        secureKeyStore.saveApiKey(providerId, cleanKey)
        val masked = SecureKeyStore.maskSecret(cleanKey)
        val entry = ApiKeyEntry(
            providerId = providerId,
            maskedKey = masked,
            modelOverride = modelOverride.trim(),
            baseUrlOverride = baseUrlOverride.trim(),
            status = ConnectionStatus.UNTESTED,
            lastTestedAtMs = 0L,
            lastError = null
        )
        metadataDao.upsert(
            ApiKeyMetadataEntity(
                providerId = entry.providerId,
                maskedKey = entry.maskedKey,
                modelOverride = entry.modelOverride,
                baseUrlOverride = entry.baseUrlOverride,
                status = entry.status.name,
                lastTestedAtMs = entry.lastTestedAtMs,
                lastError = entry.lastError
            )
        )
        return entry
    }

    override suspend fun deleteKey(providerId: String) {
        secureKeyStore.deleteApiKey(providerId)
        metadataDao.deleteByProvider(providerId)
    }

    override suspend fun testKey(
        providerId: String,
        rawKey: String,
        modelOverride: String,
        baseUrlOverride: String
    ): Result<Unit> {
        val spec = AiProviderCatalog.providerOf(providerId)
            ?: return Result.failure(AppError.Validation("Provider tidak dikenal: $providerId"))
        if (rawKey.isBlank() && !spec.noKeyRequired) {
            return Result.failure(AppError.Validation("Isi kunci API dulu."))
        }
        val modelId = modelOverride.trim().ifBlank { spec.defaultModel }
        if (modelId.isBlank()) {
            return Result.failure(AppError.Validation("ID model untuk ${spec.label} belum diisi."))
        }
        val adapter = aiClientFactory.adapterFor(spec.kind)
        return adapter.completeOnce(
            AiCompletionRequest(
                provider = spec,
                modelId = modelId,
                apiKey = rawKey.trim(),
                baseUrlOverride = baseUrlOverride.trim(),
                systemPrompt = AppConfig.SYSTEM_PROMPT,
                messages = listOf(AiRequestMessage("user", "Balas satu kata: ok")),
                maxTokens = AppConfig.TEST_MAX_TOKENS,
                stream = false
            )
        ).map { }
    }

    override suspend fun testSavedKey(providerId: String): Result<Unit> {
        val existing = metadataDao.getByProvider(providerId)
            ?: return Result.failure(AppError.MissingApiKey(providerId))
        val raw = secureKeyStore.getApiKey(providerId)
        val result = testKey(providerId, raw, existing.modelOverride, existing.baseUrlOverride)
        val now = System.currentTimeMillis()
        val updatedStatus = when {
            result.isSuccess -> ConnectionStatus.CONNECTED
            (result.exceptionOrNull() as? AppError)?.isAuthError == true -> ConnectionStatus.REJECTED
            else -> ConnectionStatus.OFFLINE
        }
        metadataDao.upsert(
            existing.copy(
                status = updatedStatus.name,
                lastTestedAtMs = now,
                lastError = result.exceptionOrNull()?.message
            )
        )
        return result
    }
}

@Singleton
class McpRepositoryImpl @Inject constructor(
    private val dao: McpServerDao,
    private val secureKeyStore: SecureKeyStore,
    private val mcpClient: McpClient,
    private val json: Json
) : McpRepository {

    override fun observeServers(): Flow<List<McpServer>> =
        dao.observeAll().map { rows ->
            rows.map { row ->
                val tools = runCatching {
                    json.decodeFromString<List<McpToolDto>>(row.toolsJson)
                        .map { McpTool(it.name, it.description, it.inputSchemaJson) }
                }.getOrDefault(emptyList())
                McpServer(
                    id = row.id,
                    name = row.name,
                    url = row.url,
                    hasAuthHeader = row.hasAuthHeader,
                    status = runCatching { ConnectionStatus.valueOf(row.status) }
                        .getOrDefault(ConnectionStatus.OFFLINE),
                    latencyMs = row.latencyMs,
                    tools = tools,
                    lastError = row.lastError,
                    lastCheckedAtMs = row.lastCheckedAtMs,
                    protocolVersion = row.protocolVersion,
                    serverInfoName = row.serverInfoName
                )
            }
        }

    override suspend fun saveServer(
        name: String,
        url: String,
        authHeader: String?,
        existingId: String?
    ): McpServer {
        val id = existingId ?: UUID.randomUUID().toString()
        val existing = existingId?.let { dao.getById(it) }
        val cleanAuth = authHeader?.trim().orEmpty()
        val hasAuth = if (cleanAuth.isNotEmpty()) {
            secureKeyStore.saveMcpAuthHeader(id, cleanAuth)
            true
        } else {
            existing?.hasAuthHeader ?: false
        }
        val entity = McpServerEntity(
            id = id,
            name = name.trim(),
            url = url.trim(),
            hasAuthHeader = hasAuth,
            status = ConnectionStatus.UNTESTED.name,
            latencyMs = null,
            toolsJson = existing?.toolsJson ?: "[]",
            lastError = null,
            lastCheckedAtMs = 0L,
            protocolVersion = existing?.protocolVersion,
            serverInfoName = existing?.serverInfoName
        )
        dao.upsert(entity)
        return McpServer(
            id = id,
            name = entity.name,
            url = entity.url,
            hasAuthHeader = hasAuth,
            status = ConnectionStatus.UNTESTED,
            protocolVersion = entity.protocolVersion,
            serverInfoName = entity.serverInfoName
        )
    }

    override suspend fun deleteServer(serverId: String) {
        dao.getById(serverId)?.let { mcpClient.clearSession(it.url) }
        secureKeyStore.deleteMcpAuthHeader(serverId)
        dao.deleteById(serverId)
    }

    override suspend fun testAndDiscover(serverId: String): Result<McpInitializeResult> {
        val entity = dao.getById(serverId)
            ?: return Result.failure(AppError.Validation("Server MCP tidak ditemukan."))
        val auth = if (entity.hasAuthHeader) secureKeyStore.getMcpAuthHeader(serverId) else null
        val result = mcpClient.initializeAndListTools(entity.url, auth)
        val now = System.currentTimeMillis()
        result.onSuccess { info ->
            val toolsJson = json.encodeToString(
                info.tools.map { McpToolDto(it.name, it.description, it.inputSchemaJson) }
            )
            dao.upsert(
                entity.copy(
                    status = ConnectionStatus.CONNECTED.name,
                    latencyMs = info.latencyMs,
                    toolsJson = toolsJson,
                    lastError = null,
                    lastCheckedAtMs = now,
                    protocolVersion = info.protocolVersion,
                    serverInfoName = info.serverInfoName
                )
            )
        }.onFailure { err ->
            dao.upsert(
                entity.copy(
                    status = ConnectionStatus.OFFLINE.name,
                    latencyMs = null,
                    lastError = err.message,
                    lastCheckedAtMs = now
                )
            )
        }
        return result
    }

    override suspend fun testEndpoint(url: String, authHeader: String?): Result<McpInitializeResult> =
        mcpClient.initializeAndListTools(url, authHeader)

    override suspend fun executeTool(
        serverId: String,
        toolName: String,
        argumentsJson: String
    ): Result<String> {
        val entity = dao.getById(serverId)
            ?: return Result.failure(AppError.Validation("Server MCP tidak ditemukan."))
        val auth = if (entity.hasAuthHeader) secureKeyStore.getMcpAuthHeader(serverId) else null
        return mcpClient.callTool(entity.url, auth, toolName, argumentsJson)
    }
}

@Singleton
class ArtifactRepositoryImpl @Inject constructor(
    private val dao: ArtifactDao
) : ArtifactRepository {
    override fun observeLatestArtifact(): Flow<Artifact?> =
        dao.observeLatest().map { entity ->
            entity?.let {
                Artifact(
                    id = it.id,
                    conversationId = it.conversationId,
                    name = it.name,
                    language = it.language,
                    content = it.content,
                    updatedAtMs = it.updatedAtMs
                )
            }
        }

    override suspend fun saveArtifact(
        conversationId: String?,
        name: String,
        language: String,
        content: String
    ) {
        dao.upsert(
            ArtifactEntity(
                id = "latest_artifact",
                conversationId = conversationId,
                name = name,
                language = language,
                content = content,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    override suspend fun clearArtifact() {
        dao.clearAll()
    }
}

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val prefs: AppPreferences
) : SettingsRepository {
    override fun observeSettings(): Flow<AppSettings> = prefs.settings
    override suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        prefs.update(transform)
    }
}

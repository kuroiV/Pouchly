package com.pouchly.app.domain.model

import kotlinx.serialization.Serializable

enum class ProviderKind {
    ANTHROPIC,
    GOOGLE,
    OPENAI_COMPATIBLE
}

enum class ModelTier(val labelId: String) {
    FREE("Gratis"),
    PAID("Berbayar")
}

enum class ConnectionStatus(val labelId: String) {
    CONNECTED("Terhubung"),
    REJECTED("Ditolak"),
    UNTESTED("Belum diuji"),
    OFFLINE("Terputus")
}

enum class MessageRole {
    USER,
    ASSISTANT
}

enum class MascotMood {
    HAPPY,
    WORKING,
    SLEEPING,
    CONFUSED,
    SURPRISED
}

enum class McpApprovalState {
    PENDING,
    APPROVED,
    APPROVED_SESSION,
    REJECTED
}

enum class AppThemeMode {
    WARM_CHARCOAL,
    HIGH_CONTRAST_DARK,
    SYSTEM
}

data class AiProviderSpec(
    val id: String,
    val label: String,
    val kind: ProviderKind,
    val defaultUrl: String = "",
    val defaultModel: String = "",
    val tier: ModelTier = ModelTier.PAID,
    val noKeyRequired: Boolean = false,
    val isLocal: Boolean = false,
    val isCustom: Boolean = false,
    val supportsVision: Boolean = false,
    val description: String = ""
)

data class AiModel(
    val id: String,
    val displayName: String,
    val providerId: String,
    val tier: ModelTier,
    val contextWindow: String,
    val priceLabel: String,
    val description: String,
    val supportsVision: Boolean = false
)

@Serializable
data class Attachment(
    val id: String,
    val name: String,
    val mimeType: String = "text/plain",
    val extensionBadge: String = "TXT",
    val isImage: Boolean = false,
    val uriString: String? = null,
    val localFilePath: String? = null,
    val textContent: String? = null,
    val byteSize: Long = 0L,
    val isPasted: Boolean = false,
    val truncated: Boolean = false
)

@Serializable
data class ToolCallRecord(
    val id: String,
    val serverId: String,
    val serverName: String,
    val toolName: String,
    val argumentsJson: String,
    val resultText: String? = null,
    val durationMs: Long = 0L,
    val isError: Boolean = false,
    val approvalState: McpApprovalState = McpApprovalState.PENDING
)

data class ChatMessage(
    val id: String,
    val conversationId: String,
    val role: MessageRole,
    val content: String,
    val timestampMs: Long,
    val modelName: String? = null,
    val durationSec: Double? = null,
    val tokensIn: Int? = null,
    val tokensOut: Int? = null,
    val liked: Boolean = false,
    val attachments: List<Attachment> = emptyList(),
    val toolCalls: List<ToolCallRecord> = emptyList(),
    val isError: Boolean = false
)

data class Conversation(
    val id: String,
    val title: String,
    val modelName: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val messageCount: Int = 0
)

data class ApiKeyEntry(
    val providerId: String,
    val maskedKey: String,
    val modelOverride: String = "",
    val baseUrlOverride: String = "",
    val status: ConnectionStatus = ConnectionStatus.UNTESTED,
    val lastTestedAtMs: Long = 0L,
    val lastError: String? = null
)

data class McpTool(
    val name: String,
    val description: String = "",
    val inputSchemaJson: String = "{}"
)

data class McpServer(
    val id: String,
    val name: String,
    val url: String,
    val hasAuthHeader: Boolean = false,
    val status: ConnectionStatus = ConnectionStatus.OFFLINE,
    val latencyMs: Long? = null,
    val protocolVersion: String? = null,
    val serverInfoName: String? = null,
    val tools: List<McpTool> = emptyList(),
    val lastError: String? = null,
    val lastCheckedAtMs: Long = 0L
)

data class Artifact(
    val id: String,
    val conversationId: String?,
    val name: String,
    val language: String,
    val content: String,
    val updatedAtMs: Long
)

data class AppSettings(
    val defaultModelName: String = "Claude Sonnet 5.5",
    val languageCode: String = "id",
    val themeMode: AppThemeMode = AppThemeMode.WARM_CHARCOAL,
    val compactSidebar: Boolean = false,
    val saveHistory: Boolean = true,
    val streamingEnabled: Boolean = true,
    val showTokenUsage: Boolean = true,
    val onboardingDone: Boolean = false
)

package com.pouchly.app.data.local.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val modelName: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val messageCount: Int
)

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("conversationId")]
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val role: String,
    val content: String,
    val timestampMs: Long,
    val modelName: String?,
    val durationSec: Double?,
    val tokensIn: Int?,
    val tokensOut: Int?,
    val liked: Boolean,
    val attachmentsJson: String,
    val toolCallsJson: String,
    val isError: Boolean
)

@Entity(tableName = "api_key_metadata")
data class ApiKeyMetadataEntity(
    @PrimaryKey val providerId: String,
    val maskedKey: String,
    val modelOverride: String,
    val baseUrlOverride: String,
    val status: String,
    val lastTestedAtMs: Long,
    val lastError: String?
)

@Entity(tableName = "mcp_servers")
data class McpServerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val url: String,
    val hasAuthHeader: Boolean,
    val status: String,
    val latencyMs: Long?,
    val toolsJson: String,
    val lastError: String?,
    val lastCheckedAtMs: Long,
    val protocolVersion: String? = null,
    val serverInfoName: String? = null
)

@Entity(tableName = "artifacts")
data class ArtifactEntity(
    @PrimaryKey val id: String,
    val conversationId: String?,
    val name: String,
    val language: String,
    val content: String,
    val updatedAtMs: Long
)

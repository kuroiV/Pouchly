package com.pouchly.app.data.remote.ai

import com.pouchly.app.core.util.AppError
import com.pouchly.app.domain.model.AiProviderSpec
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Response

data class AiImagePart(
    val mimeType: String,
    val base64Data: String
)

data class AiRequestMessage(
    val role: String, // "user" or "assistant"
    val content: String,
    val images: List<AiImagePart> = emptyList()
)

data class AiCompletionRequest(
    val provider: AiProviderSpec,
    val modelId: String,
    val apiKey: String,
    val baseUrlOverride: String = "",
    val systemPrompt: String,
    val messages: List<AiRequestMessage>,
    val maxTokens: Int = 2048,
    val stream: Boolean = true
)

sealed interface AiStreamEvent {
    data class Delta(val text: String) : AiStreamEvent
    data class Complete(val fullText: String) : AiStreamEvent
    data class Error(val error: Throwable) : AiStreamEvent
}

interface AiProviderAdapter {
    fun streamCompletion(request: AiCompletionRequest): Flow<AiStreamEvent>
    suspend fun completeOnce(request: AiCompletionRequest): Result<String>
}

internal fun parseHttpError(providerLabel: String, response: Response, json: Json): AppError {
    val code = response.code
    val rawBody = runCatching { response.body?.string().orEmpty() }.getOrDefault("")
    val extracted = runCatching {
        val root = json.parseToJsonElement(rawBody).jsonObject
        val err = root["error"]
        when {
            err != null && runCatching { err.jsonObject }.isSuccess ->
                err.jsonObject["message"]?.jsonPrimitive?.content ?: err.toString()
            err != null -> err.jsonPrimitive.content
            else -> rawBody
        }
    }.getOrDefault(rawBody).ifBlank { response.message }.take(200)

    return if (code == 401 || code == 403) {
        AppError.Unauthorized(providerLabel, "$code: $extracted")
    } else {
        AppError.Network("$providerLabel ($code): $extracted")
    }
}

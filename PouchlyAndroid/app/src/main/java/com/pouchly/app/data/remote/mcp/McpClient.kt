package com.pouchly.app.data.remote.mcp

import com.pouchly.app.core.config.AppConfig
import com.pouchly.app.core.util.AppError
import com.pouchly.app.domain.model.McpTool
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

data class McpInitializeResult(
    val latencyMs: Long,
    val tools: List<McpTool>,
    val protocolVersion: String,
    val serverInfoName: String?,
    val sessionId: String?
)

private class McpHttpException(val code: Int, message: String) : AppError.Network(message)

/**
 * Real Model Context Protocol (MCP) JSON-RPC 2.0 over Streamable HTTP client.
 * Performs full lifecycle:
 *  1. initialize (validates jsonrpc 2.0, matching id, result, protocolVersion, serverInfo)
 *  2. notifications/initialized notification (strict 2xx verification)
 *  3. tools/list (strictly validates JSON-RPC 2.0, matching id, result.tools array)
 *  4. tools/call (auth-isolated session cache + 1x automatic recovery on HTTP 404 session expiry)
 *
 * Legacy pure SSE GET transport (pre-Streamable HTTP) is not supported.
 */
@Singleton
class McpClient @Inject constructor(
    private val client: OkHttpClient,
    private val json: Json
) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val idCounter = AtomicInteger(1)
    private val sessionCache = mutableMapOf<String, String>()

    private val mcpHttpClient: OkHttpClient by lazy {
        client.newBuilder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .callTimeout(45, TimeUnit.SECONDS)
            .build()
    }

    suspend fun initializeAndListTools(
        url: String,
        authHeader: String?
    ): Result<McpInitializeResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = validateUrl(url)
            val cacheKey = sessionCacheKey(cleanUrl, authHeader)
            val startNs = System.nanoTime()

            val initId = idCounter.getAndIncrement()
            val initPayload = buildInitializePayload(initId)
            val (initBody, sessionId) = sendJsonRpc(cleanUrl, authHeader, null, initPayload)
            val initInfo = parseInitializeResponse(initBody, expectedId = initId)

            if (!sessionId.isNullOrBlank()) {
                synchronized(sessionCache) { sessionCache[cacheKey] = sessionId }
            } else {
                synchronized(sessionCache) { sessionCache.remove(cacheKey) }
            }

            // Mandatory MCP notification after initialize
            sendNotification(cleanUrl, authHeader, sessionId, "notifications/initialized")

            val listId = idCounter.getAndIncrement()
            val listPayload = buildJsonObject {
                put("jsonrpc", "2.0")
                put("id", listId)
                put("method", "tools/list")
                put("params", buildJsonObject {})
            }.toString()

            val (listBody, listSessionId) = sendJsonRpc(cleanUrl, authHeader, sessionId, listPayload)
            val effectiveSession = listSessionId?.takeIf { it.isNotBlank() } ?: sessionId
            if (!effectiveSession.isNullOrBlank()) {
                synchronized(sessionCache) { sessionCache[cacheKey] = effectiveSession }
            }

            val tools = parseToolsList(listBody, expectedId = listId)
            val latencyMs = (System.nanoTime() - startNs) / 1_000_000L
            McpInitializeResult(
                latencyMs = latencyMs,
                tools = tools,
                protocolVersion = initInfo.first,
                serverInfoName = initInfo.second,
                sessionId = effectiveSession
            )
        }
    }

    suspend fun callTool(
        url: String,
        authHeader: String?,
        toolName: String,
        argumentsJson: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = validateUrl(url)
            val cacheKey = sessionCacheKey(cleanUrl, authHeader)
            if (toolName.isBlank()) {
                throw AppError.Validation("Nama tool MCP tidak boleh kosong.")
            }

            val parsedArgs: JsonObject = try {
                json.parseToJsonElement(argumentsJson.ifBlank { "{}" }).jsonObject
            } catch (e: Exception) {
                throw AppError.Validation("Argumen JSON tool tidak valid: ${e.message}")
            }

            fun executeWithSession(reinitialize: Boolean): String {
                val sessionId = if (reinitialize) {
                    synchronized(sessionCache) { sessionCache.remove(cacheKey) }
                    establishSession(cleanUrl, authHeader, cacheKey)
                } else {
                    synchronized(sessionCache) { sessionCache[cacheKey] }
                        ?: establishSession(cleanUrl, authHeader, cacheKey)
                }

                val callId = idCounter.getAndIncrement()
                val payload = buildJsonObject {
                    put("jsonrpc", "2.0")
                    put("id", callId)
                    put("method", "tools/call")
                    put("params", buildJsonObject {
                        put("name", toolName)
                        put("arguments", parsedArgs)
                    })
                }.toString()

                val (responseBody, nextSession) = sendJsonRpc(cleanUrl, authHeader, sessionId, payload)
                if (!nextSession.isNullOrBlank()) {
                    synchronized(sessionCache) { sessionCache[cacheKey] = nextSession }
                }
                return parseToolResult(responseBody, expectedId = callId)
            }

            try {
                executeWithSession(reinitialize = false)
            } catch (e: McpHttpException) {
                // Per MCP Streamable HTTP spec, HTTP 404 means the session expired; retry once cleanly.
                if (e.code == 404) {
                    executeWithSession(reinitialize = true)
                } else {
                    throw e
                }
            }
        }
    }

    private fun establishSession(cleanUrl: String, authHeader: String?, cacheKey: String): String? {
        val initId = idCounter.getAndIncrement()
        val initPayload = buildInitializePayload(initId)
        val (initBody, newSession) = sendJsonRpc(cleanUrl, authHeader, null, initPayload)
        parseInitializeResponse(initBody, expectedId = initId)
        if (!newSession.isNullOrBlank()) {
            synchronized(sessionCache) { sessionCache[cacheKey] = newSession }
        }
        sendNotification(cleanUrl, authHeader, newSession, "notifications/initialized")
        return newSession
    }

    fun clearSession(url: String) {
        val prefix = "${url.trim()}|"
        synchronized(sessionCache) {
            sessionCache.keys.removeAll { it.startsWith(prefix) }
        }
    }

    internal fun sessionCacheKey(url: String, authHeader: String?): String {
        val authMaterial = authHeader?.trim().orEmpty()
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(authMaterial.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .take(16)
        return "${url.trim()}|$digest"
    }

    internal fun buildInitializePayload(requestId: Int): String = buildJsonObject {
        put("jsonrpc", "2.0")
        put("id", requestId)
        put("method", "initialize")
        put("params", buildJsonObject {
            put("protocolVersion", AppConfig.MCP_PROTOCOL_VERSION)
            put("capabilities", buildJsonObject {})
            put("clientInfo", buildJsonObject {
                put("name", AppConfig.MCP_CLIENT_NAME)
                put("version", AppConfig.MCP_CLIENT_VERSION)
            })
        })
    }.toString()

    private fun validateUrl(raw: String): String {
        val cleanUrl = raw.trim()
        val parsed = cleanUrl.toHttpUrlOrNull()
            ?: throw AppError.Validation("URL server MCP tidak valid. Gunakan format https://... atau http://10.0.2.2:PORT/mcp")
        if (parsed.scheme != "https" && parsed.scheme != "http") {
            throw AppError.Validation("URL server MCP harus dimulai dengan https:// atau http://")
        }
        return cleanUrl
    }

    private fun sendNotification(
        url: String,
        authHeader: String?,
        sessionId: String?,
        method: String
    ) {
        val payload = buildJsonObject {
            put("jsonrpc", "2.0")
            put("method", method)
        }.toString()

        val builder = Request.Builder()
            .url(url)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json, text/event-stream")
            .post(payload.toRequestBody(jsonMedia))

        if (!authHeader.isNullOrBlank()) {
            builder.header("Authorization", authHeader.trim())
        }
        if (!sessionId.isNullOrBlank()) {
            builder.header("Mcp-Session-Id", sessionId)
        }

        // Streamable HTTP spec expects 202 Accepted, 204 No Content, or 200 OK.
        mcpHttpClient.newCall(builder.build()).execute().use { res ->
            if (!res.isSuccessful) {
                val rawBody = res.body?.string().orEmpty()
                throw McpHttpException(
                    res.code,
                    "MCP $method gagal (HTTP ${res.code}): ${rawBody.take(120).ifBlank { res.message }}"
                )
            }
        }
    }

    private fun sendJsonRpc(
        url: String,
        authHeader: String?,
        sessionId: String?,
        payload: String
    ): Pair<String, String?> {
        val builder = Request.Builder()
            .url(url)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json, text/event-stream")
            .post(payload.toRequestBody(jsonMedia))

        if (!authHeader.isNullOrBlank()) {
            builder.header("Authorization", authHeader.trim())
        }
        if (!sessionId.isNullOrBlank()) {
            builder.header("Mcp-Session-Id", sessionId)
        }

        mcpHttpClient.newCall(builder.build()).execute().use { res ->
            val rawBody = res.body?.string().orEmpty()
            if (!res.isSuccessful) {
                throw McpHttpException(
                    res.code,
                    "MCP HTTP ${res.code}: ${rawBody.take(160).ifBlank { res.message }}"
                )
            }
            val normalizedBody = if (res.header("Content-Type").orEmpty().lowercase().contains("event-stream")) {
                extractLastSseData(rawBody)
            } else {
                rawBody
            }
            if (normalizedBody.isBlank()) {
                throw AppError.Network("Server MCP mengembalikan respons kosong.")
            }
            return normalizedBody to res.header("Mcp-Session-Id")
        }
    }

    internal fun extractLastSseData(ssePayload: String): String {
        return ssePayload.lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("data:") }
            .map { it.removePrefix("data:").trim() }
            .filter { it.isNotEmpty() }
            .lastOrNull()
            ?: ssePayload
    }

    private fun validateEnvelope(rawJson: String, context: String, expectedId: Int?): JsonObject {
        val root = try {
            json.parseToJsonElement(rawJson).jsonObject
        } catch (e: Exception) {
            throw AppError.Network("Respons $context MCP bukan JSON-RPC valid: ${e.message}")
        }
        val version = root["jsonrpc"]?.jsonPrimitive?.content
        if (version != null && version != "2.0") {
            throw AppError.Network("Versi JSON-RPC $context tidak valid: $version (harus 2.0).")
        }
        if (expectedId != null) {
            val responseId = root["id"]?.jsonPrimitive?.intOrNull
            if (responseId != null && responseId != expectedId) {
                throw AppError.Network("ID respons JSON-RPC $context tidak cocok (diharapkan $expectedId, diterima $responseId).")
            }
        }
        val error = root["error"]?.jsonObject
        if (error != null) {
            throw AppError.Network("MCP $context error: ${error["message"]?.jsonPrimitive?.content ?: error}")
        }
        return root
    }

    internal fun parseInitializeResponse(rawJson: String, expectedId: Int? = null): Pair<String, String?> {
        val root = validateEnvelope(rawJson, "initialize", expectedId)
        val result = root["result"]?.jsonObject
            ?: throw AppError.Network("Respons initialize MCP tidak memiliki field 'result'.")
        val protocolVersion = result["protocolVersion"]?.jsonPrimitive?.content
            ?.takeIf { it.isNotBlank() }
            ?: throw AppError.Network("Respons initialize MCP tidak memiliki 'protocolVersion' yang valid.")
        val serverInfoName = result["serverInfo"]?.jsonObject?.get("name")?.jsonPrimitive?.content
            ?.takeIf { it.isNotBlank() }
        return protocolVersion to serverInfoName
    }

    internal fun parseToolsList(rawJson: String, expectedId: Int? = null): List<McpTool> {
        val root = validateEnvelope(rawJson, "tools/list", expectedId)
        val result = root["result"]?.jsonObject
            ?: throw AppError.Network("Respons tools/list MCP tidak memiliki field 'result'.")
        val toolsArray = result["tools"]?.jsonArray
            ?: throw AppError.Network("Respons tools/list MCP tidak memiliki array 'tools'.")
        return toolsArray.mapNotNull { element ->
            val obj = runCatching { element.jsonObject }.getOrNull() ?: return@mapNotNull null
            val name = obj["name"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            McpTool(
                name = name,
                description = obj["description"]?.jsonPrimitive?.content.orEmpty(),
                inputSchemaJson = obj["inputSchema"]?.toString() ?: "{}"
            )
        }
    }

    internal fun parseToolResult(rawJson: String, expectedId: Int? = null): String {
        val root = validateEnvelope(rawJson, "tools/call", expectedId)
        val result = root["result"]?.jsonObject
            ?: throw AppError.Network("Respons tools/call MCP tidak memiliki field 'result'.")
        val contentArr = result["content"]?.jsonArray
        if (contentArr != null) {
            return contentArr.mapNotNull { item ->
                runCatching { item.jsonObject["text"]?.jsonPrimitive?.content }.getOrNull()
            }.joinToString("\n").ifBlank { result.toString() }
        }
        return result.toString()
    }
}

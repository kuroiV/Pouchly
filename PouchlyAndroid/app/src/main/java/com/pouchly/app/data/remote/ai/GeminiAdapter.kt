package com.pouchly.app.data.remote.ai

import com.pouchly.app.core.util.AppError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.URLEncoder

class GeminiAdapter(
    private val client: OkHttpClient,
    private val json: Json
) : AiProviderAdapter {

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    internal fun buildPayloadJson(request: AiCompletionRequest): String {
        return buildJsonObject {
            put("systemInstruction", buildJsonObject {
                put("parts", buildJsonArray {
                    add(buildJsonObject { put("text", request.systemPrompt) })
                })
            })
            put("contents", buildJsonArray {
                request.messages.forEach { msg ->
                    add(buildJsonObject {
                        put("role", if (msg.role == "assistant") "model" else "user")
                        put("parts", buildJsonArray {
                            msg.images.forEach { image ->
                                add(buildJsonObject {
                                    put("inline_data", buildJsonObject {
                                        put("mime_type", image.mimeType)
                                        put("data", image.base64Data)
                                    })
                                })
                            }
                            if (msg.content.isNotBlank() || msg.images.isEmpty()) {
                                add(buildJsonObject { put("text", msg.content) })
                            }
                        })
                    })
                }
            })
            put("generationConfig", buildJsonObject {
                put("maxOutputTokens", request.maxTokens)
            })
        }.toString()
    }

    private fun buildHttpRequest(request: AiCompletionRequest, streaming: Boolean): Request {
        val base = request.baseUrlOverride.ifBlank { request.provider.defaultUrl }.trimEnd('/')
        if (request.modelId.isBlank()) {
            throw AppError.Validation("ID model Google Gemini belum diisi.")
        }
        val encodedKey = URLEncoder.encode(request.apiKey, Charsets.UTF_8.name())
        val action = if (streaming) "streamGenerateContent?alt=sse&key=$encodedKey"
        else "generateContent?key=$encodedKey"
        val url = "$base/models/${request.modelId}:$action"

        val payload = buildPayloadJson(request)

        return Request.Builder()
            .url(url)
            .header("Content-Type", "application/json")
            .apply { if (streaming) header("Accept", "text/event-stream") }
            .post(payload.toRequestBody(jsonMedia))
            .build()
    }

    override fun streamCompletion(request: AiCompletionRequest): Flow<AiStreamEvent> = callbackFlow {
        val httpRequest = try {
            buildHttpRequest(request, streaming = request.stream)
        } catch (e: Throwable) {
            trySend(AiStreamEvent.Error(e))
            close()
            return@callbackFlow
        }

        val call = client.newCall(httpRequest)
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (!call.isCanceled()) {
                    trySend(AiStreamEvent.Error(AppError.Network("Tidak bisa terhubung ke Google Gemini. Periksa koneksi internet.")))
                }
                close()
            }

            override fun onResponse(call: Call, response: Response) {
                response.use { res ->
                    if (!res.isSuccessful) {
                        trySend(AiStreamEvent.Error(parseHttpError("Google Gemini", res, json)))
                        close()
                        return
                    }
                    val body = res.body
                    if (body == null) {
                        trySend(AiStreamEvent.Complete(""))
                        close()
                        return
                    }
                    val full = StringBuilder()
                    try {
                        val contentType = res.header("Content-Type").orEmpty().lowercase()
                        if (!request.stream || !contentType.contains("event-stream")) {
                            val text = extractText(body.string())
                            trySend(AiStreamEvent.Complete(text))
                            close()
                            return
                        }
                        BufferedReader(InputStreamReader(body.byteStream(), Charsets.UTF_8)).use { reader ->
                            var line: String?
                            while (reader.readLine().also { line = it } != null && !call.isCanceled()) {
                                val current = line?.trim().orEmpty()
                                if (!current.startsWith("data:")) continue
                                val data = current.removePrefix("data:").trim()
                                if (data.isEmpty()) continue
                                val chunk = extractText(data)
                                if (chunk.isNotEmpty()) {
                                    full.append(chunk)
                                    trySend(AiStreamEvent.Delta(chunk))
                                }
                            }
                        }
                        trySend(AiStreamEvent.Complete(full.toString()))
                    } catch (e: Throwable) {
                        if (!call.isCanceled()) {
                            trySend(AiStreamEvent.Error(AppError.Network("Gagal membaca respons Gemini: ${e.message}")))
                        }
                    } finally {
                        close()
                    }
                }
            }
        })

        awaitClose { call.cancel() }
    }

    override suspend fun completeOnce(request: AiCompletionRequest): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val httpRequest = buildHttpRequest(request, streaming = false)
                client.newCall(httpRequest).execute().use { res ->
                    if (!res.isSuccessful) throw parseHttpError("Google Gemini", res, json)
                    extractText(res.body?.string().orEmpty())
                }
            }
        }

    internal fun extractText(rawJson: String): String = runCatching {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val candidates = root["candidates"]?.jsonArray ?: return ""
        val first = candidates.firstOrNull()?.jsonObject ?: return ""
        val parts = first["content"]?.jsonObject?.get("parts")?.jsonArray ?: return ""
        parts.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.content }.joinToString("")
    }.getOrDefault("")
}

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

class AnthropicAdapter(
    private val client: OkHttpClient,
    private val json: Json
) : AiProviderAdapter {

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    internal fun buildPayloadJson(request: AiCompletionRequest, streaming: Boolean): String {
        return buildJsonObject {
            put("model", request.modelId)
            put("max_tokens", request.maxTokens)
            put("stream", streaming)
            put("system", request.systemPrompt)
            put("messages", buildJsonArray {
                request.messages.forEach { msg ->
                    add(buildJsonObject {
                        put("role", msg.role)
                        if (msg.images.isEmpty()) {
                            put("content", msg.content)
                        } else {
                            put("content", buildJsonArray {
                                msg.images.forEach { image ->
                                    add(buildJsonObject {
                                        put("type", "image")
                                        put("source", buildJsonObject {
                                            put("type", "base64")
                                            put("media_type", image.mimeType)
                                            put("data", image.base64Data)
                                        })
                                    })
                                }
                                if (msg.content.isNotBlank()) {
                                    add(buildJsonObject {
                                        put("type", "text")
                                        put("text", msg.content)
                                    })
                                }
                            })
                        }
                    })
                }
            })
        }.toString()
    }

    private fun buildHttpRequest(request: AiCompletionRequest, streaming: Boolean): Request {
        val url = request.baseUrlOverride.ifBlank { request.provider.defaultUrl }
        if (request.modelId.isBlank()) {
            throw AppError.Validation("ID model Anthropic belum diisi.")
        }

        val payload = buildPayloadJson(request, streaming)

        return Request.Builder()
            .url(url)
            .header("Content-Type", "application/json")
            .header("x-api-key", request.apiKey)
            .header("anthropic-version", "2023-06-01")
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
                    trySend(AiStreamEvent.Error(AppError.Network("Tidak bisa terhubung ke Anthropic. Periksa koneksi internet.")))
                }
                close()
            }

            override fun onResponse(call: Call, response: Response) {
                response.use { res ->
                    if (!res.isSuccessful) {
                        trySend(AiStreamEvent.Error(parseHttpError("Anthropic", res, json)))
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
                            val text = parseNonStreamingText(body.string())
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
                                val delta = extractDelta(data)
                                if (delta.isNotEmpty()) {
                                    full.append(delta)
                                    trySend(AiStreamEvent.Delta(delta))
                                }
                            }
                        }
                        trySend(AiStreamEvent.Complete(full.toString()))
                    } catch (e: Throwable) {
                        if (!call.isCanceled()) {
                            trySend(AiStreamEvent.Error(AppError.Network("Gagal membaca respons Anthropic: ${e.message}")))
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
                    if (!res.isSuccessful) throw parseHttpError("Anthropic", res, json)
                    parseNonStreamingText(res.body?.string().orEmpty())
                }
            }
        }

    internal fun parseNonStreamingText(rawJson: String): String {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val content = root["content"]?.jsonArray ?: return ""
        return content
            .mapNotNull { el ->
                val obj = el.jsonObject
                if (obj["type"]?.jsonPrimitive?.content == "text") {
                    obj["text"]?.jsonPrimitive?.content
                } else null
            }
            .joinToString("")
            .trim()
    }

    internal fun extractDelta(dataJson: String): String = runCatching {
        val root = json.parseToJsonElement(dataJson).jsonObject
        if (root["type"]?.jsonPrimitive?.content != "content_block_delta") return ""
        val delta = root["delta"]?.jsonObject ?: return ""
        if (delta["type"]?.jsonPrimitive?.content != "text_delta") return ""
        delta["text"]?.jsonPrimitive?.content.orEmpty()
    }.getOrDefault("")
}

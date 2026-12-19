package com.pouchly.app.data.remote.ai

import com.pouchly.app.core.util.AppError
import com.pouchly.app.domain.model.AiProviderCatalog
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

class OpenAiCompatibleAdapter(
    private val client: OkHttpClient,
    private val json: Json
) : AiProviderAdapter {

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    internal fun buildPayloadJson(request: AiCompletionRequest, streaming: Boolean): String {
        return buildJsonObject {
            put("model", request.modelId)
            put("stream", streaming)
            put("max_tokens", request.maxTokens)
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", "system")
                    put("content", request.systemPrompt)
                })
                request.messages.forEach { msg ->
                    add(buildJsonObject {
                        put("role", msg.role)
                        if (msg.images.isEmpty()) {
                            put("content", msg.content)
                        } else {
                            put("content", buildJsonArray {
                                msg.images.forEach { image ->
                                    add(buildJsonObject {
                                        put("type", "image_url")
                                        put("image_url", buildJsonObject {
                                            put("url", "data:${image.mimeType};base64,${image.base64Data}")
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
        val rawUrl = request.baseUrlOverride.ifBlank { request.provider.defaultUrl }
        val url = AiProviderCatalog.normalizeOpenAiUrl(rawUrl)
        if (url.isBlank()) {
            throw AppError.Validation("Base URL untuk ${request.provider.label} belum diisi di halaman Kunci API.")
        }
        if (request.modelId.isBlank()) {
            throw AppError.Validation("ID model untuk ${request.provider.label} belum diisi di halaman Kunci API.")
        }

        val payload = buildPayloadJson(request, streaming)

        val builder = Request.Builder()
            .url(url)
            .header("Content-Type", "application/json")
            .post(payload.toRequestBody(jsonMedia))

        if (request.apiKey.isNotBlank()) {
            builder.header("Authorization", "Bearer ${request.apiKey}")
        }
        if (streaming) {
            builder.header("Accept", "text/event-stream")
        }
        return builder.build()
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
                    val hint = if (request.provider.isLocal) {
                        "Server lokal tidak terjangkau (${e.message ?: "koneksi gagal"}). Untuk Emulator gunakan 10.0.2.2; untuk HP fisik gunakan IP LAN komputer (mis. 192.168.1.x)."
                    } else {
                        "Tidak bisa terhubung ke ${request.provider.label}. Periksa koneksi internet."
                    }
                    trySend(AiStreamEvent.Error(AppError.Network(hint)))
                }
                close()
            }

            override fun onResponse(call: Call, response: Response) {
                response.use { res ->
                    if (!res.isSuccessful) {
                        trySend(AiStreamEvent.Error(parseHttpError(request.provider.label, res, json)))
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
                            full.append(text)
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
                                if (data == "[DONE]") break
                                if (data.isEmpty()) continue
                                val delta = extractSseDelta(data)
                                if (delta.isNotEmpty()) {
                                    full.append(delta)
                                    trySend(AiStreamEvent.Delta(delta))
                                }
                            }
                        }
                        trySend(AiStreamEvent.Complete(full.toString()))
                    } catch (e: Throwable) {
                        if (!call.isCanceled()) {
                            trySend(AiStreamEvent.Error(AppError.Network("Gagal membaca streaming: ${e.message}")))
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
                    if (!res.isSuccessful) {
                        throw parseHttpError(request.provider.label, res, json)
                    }
                    parseNonStreamingText(res.body?.string().orEmpty())
                }
            }
        }

    internal fun parseNonStreamingText(rawJson: String): String {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val choices = root["choices"]?.jsonArray ?: return ""
        val first = choices.firstOrNull()?.jsonObject ?: return ""
        val message = first["message"]?.jsonObject ?: return ""
        return message["content"]?.jsonPrimitive?.content.orEmpty().trim()
    }

    internal fun extractSseDelta(dataJson: String): String = runCatching {
        val root = json.parseToJsonElement(dataJson).jsonObject
        val choices = root["choices"]?.jsonArray ?: return ""
        val first = choices.firstOrNull()?.jsonObject ?: return ""
        val delta = first["delta"]?.jsonObject ?: return ""
        delta["content"]?.jsonPrimitive?.content.orEmpty()
    }.getOrDefault("")
}

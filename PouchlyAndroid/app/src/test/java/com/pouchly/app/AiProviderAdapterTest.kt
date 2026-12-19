package com.pouchly.app

import com.pouchly.app.data.remote.ai.AiCompletionRequest
import com.pouchly.app.data.remote.ai.AiImagePart
import com.pouchly.app.data.remote.ai.AiRequestMessage
import com.pouchly.app.data.remote.ai.AnthropicAdapter
import com.pouchly.app.data.remote.ai.GeminiAdapter
import com.pouchly.app.data.remote.ai.OpenAiCompatibleAdapter
import com.pouchly.app.domain.model.AiProviderCatalog
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiProviderAdapterTest {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val client = OkHttpClient()

    @Test
    fun normalizeOpenAiUrl_appendsChatCompletionsWhenMissing() {
        assertEquals(
            "https://example.com/v1/chat/completions",
            AiProviderCatalog.normalizeOpenAiUrl("https://example.com/v1/")
        )
        assertEquals(
            "https://example.com/v1/chat/completions",
            AiProviderCatalog.normalizeOpenAiUrl("https://example.com/v1/chat/completions")
        )
    }

    @Test
    fun openAiAdapter_extractsSseDelta() {
        val adapter = OpenAiCompatibleAdapter(client, json)
        val data = """{"choices":[{"delta":{"content":"Halo"}}]}"""
        assertEquals("Halo", adapter.extractSseDelta(data))
    }

    @Test
    fun openAiAdapter_serializesMultimodalImageUrl() {
        val adapter = OpenAiCompatibleAdapter(client, json)
        val provider = AiProviderCatalog.providerOf("openai")!!
        val payload = adapter.buildPayloadJson(
            AiCompletionRequest(
                provider = provider,
                modelId = provider.defaultModel,
                apiKey = "test-key",
                systemPrompt = "sys",
                messages = listOf(
                    AiRequestMessage(
                        role = "user",
                        content = "Jelaskan gambar ini",
                        images = listOf(AiImagePart("image/jpeg", "QUJD"))
                    )
                )
            ),
            streaming = true
        )
        val root = json.parseToJsonElement(payload).jsonObject
        val userMsg = root["messages"]!!.jsonArray[1].jsonObject
        val contentArr = userMsg["content"]!!.jsonArray
        assertEquals("image_url", contentArr[0].jsonObject["type"]!!.jsonPrimitive.content)
        assertEquals(
            "data:image/jpeg;base64,QUJD",
            contentArr[0].jsonObject["image_url"]!!.jsonObject["url"]!!.jsonPrimitive.content
        )
        assertEquals("text", contentArr[1].jsonObject["type"]!!.jsonPrimitive.content)
    }

    @Test
    fun anthropicAdapter_extractsTextDelta() {
        val adapter = AnthropicAdapter(client, json)
        val data = """{"type":"content_block_delta","delta":{"type":"text_delta","text":"Rakun"}}"""
        assertEquals("Rakun", adapter.extractDelta(data))
    }

    @Test
    fun anthropicAdapter_serializesBase64ImageBlock() {
        val adapter = AnthropicAdapter(client, json)
        val provider = AiProviderCatalog.providerOf("anthropic")!!
        val payload = adapter.buildPayloadJson(
            AiCompletionRequest(
                provider = provider,
                modelId = provider.defaultModel,
                apiKey = "test-key",
                systemPrompt = "sys",
                messages = listOf(
                    AiRequestMessage(
                        role = "user",
                        content = "Baca teks di foto",
                        images = listOf(AiImagePart("image/png", "UE5H"))
                    )
                )
            ),
            streaming = false
        )
        val root = json.parseToJsonElement(payload).jsonObject
        val contentArr = root["messages"]!!.jsonArray[0].jsonObject["content"]!!.jsonArray
        val imgBlock = contentArr[0].jsonObject
        assertEquals("image", imgBlock["type"]!!.jsonPrimitive.content)
        assertEquals("base64", imgBlock["source"]!!.jsonObject["type"]!!.jsonPrimitive.content)
        assertEquals("image/png", imgBlock["source"]!!.jsonObject["media_type"]!!.jsonPrimitive.content)
        assertEquals("UE5H", imgBlock["source"]!!.jsonObject["data"]!!.jsonPrimitive.content)
    }

    @Test
    fun geminiAdapter_extractsCandidateText() {
        val adapter = GeminiAdapter(client, json)
        val data = """{"candidates":[{"content":{"parts":[{"text":"Pouchly"}]}}]}"""
        assertEquals("Pouchly", adapter.extractText(data))
    }

    @Test
    fun geminiAdapter_serializesInlineDataImagePart() {
        val adapter = GeminiAdapter(client, json)
        val provider = AiProviderCatalog.providerOf("google")!!
        val payload = adapter.buildPayloadJson(
            AiCompletionRequest(
                provider = provider,
                modelId = provider.defaultModel,
                apiKey = "test-key",
                systemPrompt = "sys",
                messages = listOf(
                    AiRequestMessage(
                        role = "user",
                        content = "Apa isi gambar ini?",
                        images = listOf(AiImagePart("image/jpeg", "SlBFRw=="))
                    )
                )
            )
        )
        val root = json.parseToJsonElement(payload).jsonObject
        val parts = root["contents"]!!.jsonArray[0].jsonObject["parts"]!!.jsonArray
        assertEquals("image/jpeg", parts[0].jsonObject["inline_data"]!!.jsonObject["mime_type"]!!.jsonPrimitive.content)
        assertEquals("SlBFRw==", parts[0].jsonObject["inline_data"]!!.jsonObject["data"]!!.jsonPrimitive.content)
        assertEquals("Apa isi gambar ini?", parts[1].jsonObject["text"]!!.jsonPrimitive.content)
    }

    @Test
    fun localProviders_defaultToAndroidEmulatorLoopback() {
        val localIds = listOf("ollama", "lmstudio", "llamacpp", "jan", "vllm")
        localIds.forEach { id ->
            val spec = AiProviderCatalog.providerOf(id)!!
            assertTrue("Expected $id to use 10.0.2.2", spec.defaultUrl.contains("10.0.2.2"))
        }
    }
}

package com.pouchly.app.data.remote.ai

import com.pouchly.app.domain.model.ProviderKind
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AiClientFactory @Inject constructor(
    okHttpClient: OkHttpClient,
    json: Json
) {
    private val anthropic = AnthropicAdapter(okHttpClient, json)
    private val gemini = GeminiAdapter(okHttpClient, json)
    private val openAiCompatible = OpenAiCompatibleAdapter(okHttpClient, json)

    fun adapterFor(kind: ProviderKind): AiProviderAdapter = when (kind) {
        ProviderKind.ANTHROPIC -> anthropic
        ProviderKind.GOOGLE -> gemini
        ProviderKind.OPENAI_COMPATIBLE -> openAiCompatible
    }
}

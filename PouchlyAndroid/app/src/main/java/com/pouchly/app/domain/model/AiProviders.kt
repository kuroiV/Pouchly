package com.pouchly.app.domain.model

/**
 * Complete catalog of AI providers and featured models carried over from
 * Pouchly_Raccoon_AI_Workspace.html, audited for valid API model IDs,
 * vision capabilities, and Android-appropriate local LLM defaults.
 */
object AiProviderCatalog {

    val providers: Map<String, AiProviderSpec> = linkedMapOf(
        "Anthropic" to AiProviderSpec(
            id = "Anthropic",
            label = "Anthropic",
            kind = ProviderKind.ANTHROPIC,
            defaultUrl = "https://api.anthropic.com/v1/messages",
            defaultModel = "claude-sonnet-4-5-20250929",
            supportsVision = true
        ),
        "Google" to AiProviderSpec(
            id = "Google",
            label = "Google",
            kind = ProviderKind.GOOGLE,
            defaultUrl = "https://generativelanguage.googleapis.com/v1beta",
            defaultModel = "gemini-2.0-flash",
            tier = ModelTier.FREE,
            supportsVision = true
        ),
        "OpenAI" to AiProviderSpec(
            id = "OpenAI",
            label = "OpenAI",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://api.openai.com/v1/chat/completions",
            defaultModel = "gpt-4o-mini",
            supportsVision = true
        ),
        "Groq" to AiProviderSpec(
            id = "Groq",
            label = "Groq",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://api.groq.com/openai/v1/chat/completions",
            defaultModel = "llama-3.3-70b-versatile",
            tier = ModelTier.FREE
        ),
        "Mistral" to AiProviderSpec(
            id = "Mistral",
            label = "Mistral",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://api.mistral.ai/v1/chat/completions",
            defaultModel = "mistral-large-latest"
        ),
        "OpenRouter" to AiProviderSpec(
            id = "OpenRouter",
            label = "OpenRouter",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://openrouter.ai/api/v1/chat/completions",
            defaultModel = "openrouter/auto",
            supportsVision = true,
            description = "Gerbang ke ratusan model dari banyak provider."
        ),
        "DeepSeek" to AiProviderSpec(
            id = "DeepSeek",
            label = "DeepSeek",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://api.deepseek.com/chat/completions",
            defaultModel = "deepseek-chat",
            description = "Model DeepSeek untuk coding dan penalaran."
        ),
        "xAI" to AiProviderSpec(
            id = "xAI",
            label = "xAI (Grok)",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://api.x.ai/v1/chat/completions",
            defaultModel = "grok-3",
            supportsVision = true,
            description = "Model Grok dari xAI."
        ),
        "Together" to AiProviderSpec(
            id = "Together",
            label = "Together AI",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://api.together.xyz/v1/chat/completions",
            defaultModel = "meta-llama/Llama-3.3-70B-Instruct-Turbo",
            description = "Model open-weight di Together AI."
        ),
        "Fireworks" to AiProviderSpec(
            id = "Fireworks",
            label = "Fireworks",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://api.fireworks.ai/inference/v1/chat/completions",
            defaultModel = "accounts/fireworks/models/llama-v3p3-70b-instruct",
            description = "Model open-weight cepat di Fireworks."
        ),
        "Perplexity" to AiProviderSpec(
            id = "Perplexity",
            label = "Perplexity",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://api.perplexity.ai/chat/completions",
            defaultModel = "sonar",
            description = "Jawaban dengan pencarian web dari Perplexity."
        ),
        "Cerebras" to AiProviderSpec(
            id = "Cerebras",
            label = "Cerebras",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://api.cerebras.ai/v1/chat/completions",
            defaultModel = "llama-3.3-70b",
            tier = ModelTier.FREE,
            description = "Inferensi sangat cepat di Cerebras."
        ),
        "SambaNova" to AiProviderSpec(
            id = "SambaNova",
            label = "SambaNova",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://api.sambanova.ai/v1/chat/completions",
            defaultModel = "Meta-Llama-3.3-70B-Instruct",
            description = "Inferensi cepat di SambaNova."
        ),
        "Cohere" to AiProviderSpec(
            id = "Cohere",
            label = "Cohere",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://api.cohere.ai/compatibility/v1/chat/completions",
            defaultModel = "command-a-03-2025",
            description = "Model Command dari Cohere."
        ),
        "HuggingFace" to AiProviderSpec(
            id = "HuggingFace",
            label = "Hugging Face",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://router.huggingface.co/v1/chat/completions",
            defaultModel = "meta-llama/Llama-3.3-70B-Instruct",
            description = "Model di Hugging Face Inference Providers."
        ),
        "Moonshot" to AiProviderSpec(
            id = "Moonshot",
            label = "Moonshot (Kimi)",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://api.moonshot.ai/v1/chat/completions",
            defaultModel = "kimi-k2-0905-preview",
            description = "Model Kimi dari Moonshot AI."
        ),
        "Zhipu" to AiProviderSpec(
            id = "Zhipu",
            label = "Z.AI (GLM)",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://api.z.ai/api/paas/v4/chat/completions",
            defaultModel = "glm-4.6",
            description = "Model GLM dari Z.AI."
        ),
        "Qwen" to AiProviderSpec(
            id = "Qwen",
            label = "Qwen (Alibaba)",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://dashscope-intl.aliyuncs.com/compatible-mode/v1/chat/completions",
            defaultModel = "qwen-plus",
            description = "Model Qwen dari Alibaba Cloud."
        ),
        "NVIDIA" to AiProviderSpec(
            id = "NVIDIA",
            label = "NVIDIA",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://integrate.api.nvidia.com/v1/chat/completions",
            defaultModel = "meta/llama-3.3-70b-instruct",
            description = "Model di NVIDIA NIM."
        ),
        // Android Emulator uses 10.0.2.2 to reach host machine; physical devices must use host LAN IP (e.g. 192.168.1.x)
        "Ollama" to AiProviderSpec(
            id = "Ollama",
            label = "Ollama (lokal)",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "http://10.0.2.2:11434/v1/chat/completions",
            defaultModel = "llama3.2",
            tier = ModelTier.FREE,
            noKeyRequired = true,
            isLocal = true,
            description = "Ollama di komputer host. Emulator: 10.0.2.2:11434 · HP fisik: IP LAN komputer."
        ),
        "LMStudio" to AiProviderSpec(
            id = "LMStudio",
            label = "LM Studio (lokal)",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "http://10.0.2.2:1234/v1/chat/completions",
            defaultModel = "",
            tier = ModelTier.FREE,
            noKeyRequired = true,
            isLocal = true,
            description = "LM Studio di komputer host. Emulator: 10.0.2.2:1234 · HP fisik: IP LAN komputer."
        ),
        "LlamaCpp" to AiProviderSpec(
            id = "LlamaCpp",
            label = "llama.cpp (lokal)",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "http://10.0.2.2:8080/v1/chat/completions",
            defaultModel = "",
            tier = ModelTier.FREE,
            noKeyRequired = true,
            isLocal = true,
            description = "Server llama.cpp di host. Emulator: 10.0.2.2:8080 · HP fisik: IP LAN komputer."
        ),
        "Jan" to AiProviderSpec(
            id = "Jan",
            label = "Jan (lokal)",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "http://10.0.2.2:1337/v1/chat/completions",
            defaultModel = "",
            tier = ModelTier.FREE,
            noKeyRequired = true,
            isLocal = true,
            description = "Aplikasi Jan di host. Emulator: 10.0.2.2:1337 · HP fisik: IP LAN komputer."
        ),
        "VLLM" to AiProviderSpec(
            id = "VLLM",
            label = "vLLM (lokal)",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "http://10.0.2.2:8000/v1/chat/completions",
            defaultModel = "",
            tier = ModelTier.FREE,
            noKeyRequired = true,
            isLocal = true,
            description = "Server vLLM di host. Emulator: 10.0.2.2:8000 · HP fisik: IP LAN komputer."
        ),
        "Hyperbolic" to AiProviderSpec(
            id = "Hyperbolic",
            label = "Hyperbolic",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://api.hyperbolic.xyz/v1/chat/completions",
            defaultModel = "meta-llama/Llama-3.3-70B-Instruct",
            description = "Inferensi open-weight terjangkau di Hyperbolic."
        ),
        "DeepInfra" to AiProviderSpec(
            id = "DeepInfra",
            label = "DeepInfra",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://api.deepinfra.com/v1/openai/chat/completions",
            defaultModel = "meta-llama/Llama-3.3-70B-Instruct",
            description = "Banyak model open-weight di DeepInfra."
        ),
        "Nebius" to AiProviderSpec(
            id = "Nebius",
            label = "Nebius AI Studio",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://api.studio.nebius.com/v1/chat/completions",
            defaultModel = "meta-llama/Llama-3.3-70B-Instruct",
            description = "Model open-weight di Nebius AI Studio."
        ),
        "Novita" to AiProviderSpec(
            id = "Novita",
            label = "Novita AI",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://api.novita.ai/v3/openai/chat/completions",
            defaultModel = "meta-llama/llama-3.3-70b-instruct",
            description = "Model open-weight murah di Novita AI."
        ),
        "SiliconFlow" to AiProviderSpec(
            id = "SiliconFlow",
            label = "SiliconFlow",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://api.siliconflow.com/v1/chat/completions",
            defaultModel = "deepseek-ai/DeepSeek-V3",
            description = "DeepSeek, Qwen, dan model lain di SiliconFlow."
        ),
        "Venice" to AiProviderSpec(
            id = "Venice",
            label = "Venice AI",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://api.venice.ai/api/v1/chat/completions",
            defaultModel = "llama-3.3-70b",
            description = "Model berfokus privasi di Venice AI."
        ),
        "GitHubModels" to AiProviderSpec(
            id = "GitHubModels",
            label = "GitHub Models",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://models.github.ai/inference/chat/completions",
            defaultModel = "openai/gpt-4.1-mini",
            supportsVision = true,
            description = "Model lewat GitHub (pakai token GitHub)."
        ),
        "VercelAI" to AiProviderSpec(
            id = "VercelAI",
            label = "Vercel AI Gateway",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "https://ai-gateway.vercel.sh/v1/chat/completions",
            defaultModel = "openai/gpt-4o-mini",
            supportsVision = true,
            description = "Satu kunci untuk banyak provider via Vercel."
        ),
        "Kustom" to AiProviderSpec(
            id = "Kustom",
            label = "Kustom (kompatibel OpenAI)",
            kind = ProviderKind.OPENAI_COMPATIBLE,
            defaultUrl = "",
            defaultModel = "",
            tier = ModelTier.FREE,
            isCustom = true,
            supportsVision = true,
            description = "Endpoint apa pun yang memakai format OpenAI: isi Base URL dan ID model."
        )
    )

    private val featuredModels: List<AiModel> = listOf(
        AiModel(
            id = "claude-sonnet-4-5-20250929",
            displayName = "Claude Sonnet 5.5",
            providerId = "Anthropic",
            tier = ModelTier.PAID,
            contextWindow = "200K ctx",
            priceLabel = "$3/1M",
            description = "Coding mendalam & analisis (API ID: claude-sonnet-4-5-20250929). Bisa diubah di Kunci API.",
            supportsVision = true
        ),
        AiModel(
            id = "claude-haiku-4-5-20251001",
            displayName = "Claude Haiku 5.5",
            providerId = "Anthropic",
            tier = ModelTier.PAID,
            contextWindow = "200K ctx",
            priceLabel = "$0.8/1M",
            description = "Balasan cepat latensi rendah (API ID: claude-haiku-4-5-20251001). Bisa diubah di Kunci API.",
            supportsVision = true
        ),
        AiModel(
            id = "gemini-2.0-flash",
            displayName = "Gemini Flash",
            providerId = "Google",
            tier = ModelTier.FREE,
            contextWindow = "1M ctx",
            priceLabel = "Gratis",
            description = "Dokumen panjang, multimodal gambar, dan ringkasan cepat.",
            supportsVision = true
        ),
        AiModel(
            id = "gpt-4o-mini",
            displayName = "GPT mini",
            providerId = "OpenAI",
            tier = ModelTier.PAID,
            contextWindow = "128K ctx",
            priceLabel = "$0.15/1M",
            description = "Efisien untuk penulisan, ekstraksi data, gambar, dan tanya jawab.",
            supportsVision = true
        ),
        AiModel(
            id = "llama-3.3-70b-versatile",
            displayName = "Llama 70B",
            providerId = "Groq",
            tier = ModelTier.FREE,
            contextWindow = "128K ctx",
            priceLabel = "Gratis",
            description = "Model open-weight responsif untuk diskusi cepat."
        ),
        AiModel(
            id = "mistral-large-latest",
            displayName = "Mistral Large",
            providerId = "Mistral",
            tier = ModelTier.PAID,
            contextWindow = "128K ctx",
            priceLabel = "$2/1M",
            description = "Kuat untuk multibahasa dan penalaran bisnis."
        ),
        AiModel(
            id = "openrouter/auto",
            displayName = "OpenRouter Auto",
            providerId = "OpenRouter",
            tier = ModelTier.PAID,
            contextWindow = "Beragam",
            priceLabel = "Sesuai model",
            description = "OpenRouter memilihkan model terbaik untuk setiap pertanyaan.",
            supportsVision = true
        ),
        AiModel(
            id = "meta-llama/llama-3.3-70b-instruct:free",
            displayName = "OpenRouter Gratis",
            providerId = "OpenRouter",
            tier = ModelTier.FREE,
            contextWindow = "128K ctx",
            priceLabel = "Gratis",
            description = "Llama 70B gratis lewat OpenRouter, satu kunci untuk banyak model."
        ),
        AiModel(
            id = "deepseek-chat",
            displayName = "DeepSeek Chat",
            providerId = "DeepSeek",
            tier = ModelTier.PAID,
            contextWindow = "128K ctx",
            priceLabel = "Murah",
            description = "Model hemat biaya yang kuat untuk coding dan penalaran."
        ),
        AiModel(
            id = "grok-3",
            displayName = "Grok",
            providerId = "xAI",
            tier = ModelTier.PAID,
            contextWindow = "128K ctx",
            priceLabel = "Sesuai paket",
            description = "Model xAI untuk diskusi luas dan penalaran.",
            supportsVision = true
        ),
        AiModel(
            id = "meta-llama/Llama-3.3-70B-Instruct-Turbo",
            displayName = "Llama Turbo",
            providerId = "Together",
            tier = ModelTier.PAID,
            contextWindow = "128K ctx",
            priceLabel = "Murah",
            description = "Llama 70B cepat di infrastruktur Together AI."
        ),
        AiModel(
            id = "llama-3.3-70b",
            displayName = "Llama Cerebras",
            providerId = "Cerebras",
            tier = ModelTier.FREE,
            contextWindow = "128K ctx",
            priceLabel = "Gratis",
            description = "Llama 70B dengan kecepatan sangat tinggi."
        ),
        AiModel(
            id = "",
            displayName = "Model Kustom",
            providerId = "Kustom",
            tier = ModelTier.FREE,
            contextWindow = "Sesuai server",
            priceLabel = "Milikmu",
            description = "Server kompatibel OpenAI milikmu sendiri (Ollama, LM Studio, dll).",
            supportsVision = true
        )
    )

    val allModels: List<AiModel> by lazy {
        val covered = featuredModels.map { it.providerId }.toSet()
        val extras = providers.values
            .filter { it.id !in covered }
            .map { spec ->
                AiModel(
                    id = spec.defaultModel,
                    displayName = spec.label,
                    providerId = spec.id,
                    tier = spec.tier,
                    contextWindow = "—",
                    priceLabel = if (spec.noKeyRequired) "Gratis" else "Sesuai provider",
                    description = spec.description + " ID model bisa diubah di halaman Kunci API.",
                    supportsVision = spec.supportsVision
                )
            }
        featuredModels + extras
    }

    fun findModelByName(name: String): AiModel =
        allModels.firstOrNull { it.displayName == name } ?: featuredModels.first()

    fun providerOf(providerId: String): AiProviderSpec? = providers[providerId]

    fun normalizeOpenAiUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) return ""
        return if (trimmed.endsWith("/chat/completions")) trimmed else "$trimmed/chat/completions"
    }
}

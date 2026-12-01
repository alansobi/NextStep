package com.example.data.ai

enum class AiModelTier(
    val storageKey: String,
) {
    FAST(storageKey = "fast"),
    REASONING(storageKey = "reasoning");

    companion object {
        fun fromStorage(raw: String?): AiModelTier =
            entries.firstOrNull { it.storageKey.equals(raw, ignoreCase = true) } ?: FAST
    }
}

enum class AiProvider(
    val storageKey: String,
    val displayName: String,
    val fastModelId: String,
    val reasoningModelId: String,
    val fastLabel: String,
    val reasoningLabel: String,
) {
    GEMINI(
        storageKey = "gemini",
        displayName = "Gemini",
        fastModelId = "gemini-3.8-flash",
        reasoningModelId = "gemini-4-carbon",
        fastLabel = "Flash · Quick & low cost",
        reasoningLabel = "Pro · Deep reasoning",
    ),
    OPENAI(
        storageKey = "openai",
        displayName = "OpenAI",
        fastModelId = "gpt-6-luna",
        reasoningModelId = "gpt-6.2-sol",
        fastLabel = "Luna · Fast & efficient",
        reasoningLabel = "Sol · Deep reasoning",
    ),
    OPENROUTER(
        storageKey = "openrouter",
        displayName = "OpenRouter",
        fastModelId = "openai/gpt-4o-mini",
        reasoningModelId = "anthropic/claude-sonnet-5.5",
        fastLabel = "GPT-4o Mini · Fast",
        reasoningLabel = "Sonnet 5.5 · Deep reasoning",
    ),
    GROQ(
        storageKey = "groq",
        displayName = "Groq",
        fastModelId = "llama-3.1-8b-instant",
        reasoningModelId = "llama-3.3-70b-versatile",
        fastLabel = "Llama 8B · Ultra fast",
        reasoningLabel = "Llama 70B · Deep reasoning",
    ),
    ANTHROPIC(
        storageKey = "anthropic",
        displayName = "Anthropic",
        fastModelId = "claude-haiku-5-5",
        reasoningModelId = "claude-sonnet-5-5",
        fastLabel = "Haiku · Fast & concise",
        reasoningLabel = "Sonnet · Deep reasoning",
    );

    fun modelId(tier: AiModelTier): String = when (tier) {
        AiModelTier.FAST -> fastModelId
        AiModelTier.REASONING -> reasoningModelId
    }

    fun tierSubtitle(tier: AiModelTier): String = when (tier) {
        AiModelTier.FAST -> fastLabel
        AiModelTier.REASONING -> reasoningLabel
    }

    companion object {
        fun fromStorage(raw: String?): AiProvider =
            entries.firstOrNull { it.storageKey.equals(raw, ignoreCase = true) } ?: GEMINI

        fun detectFromKey(rawKey: String): AiProvider? {
            val k = rawKey.trim()
            if (k.isEmpty()) return null
            return when {
                k.startsWith("sk-or-") -> OPENROUTER
                k.startsWith("sk-ant-") -> ANTHROPIC
                k.startsWith("gsk_") -> GROQ
                k.startsWith("AIza") -> GEMINI
                k.startsWith("sk-proj-") -> OPENAI
                k.startsWith("sk-") &&
                    !k.startsWith("sk-o") &&
                    !k.startsWith("sk-a") &&
                    k.length >= 8 -> OPENAI
                else -> null
            }
        }
    }
}

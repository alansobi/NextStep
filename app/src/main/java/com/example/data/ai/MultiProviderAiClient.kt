package com.example.data.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.CookieJar
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit

data class AiChatTurn(
    val role: String, // "user" or "assistant"
    val text: String,
)

class MultiProviderAiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(CookieJar.NO_COOKIES)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build(),
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun streamGenerateContent(
        provider: AiProvider,
        apiKey: String,
        tier: AiModelTier,
        systemInstruction: String,
        turns: List<AiChatTurn>,
    ): Flow<String> = flow {
        val cleanKey = apiKey.trim()
        require(cleanKey.isNotEmpty()) { "${provider.displayName} API key is required." }

        val modelId = provider.modelId(tier)
        val request = when (provider) {
            AiProvider.GEMINI -> buildGeminiRequest(cleanKey, modelId, systemInstruction, turns)
            AiProvider.OPENAI -> buildOpenAiCompatibleRequest(
                url = "https://api.openai.com/v1/chat/completions",
                apiKey = cleanKey,
                modelId = modelId,
                systemInstruction = systemInstruction,
                turns = turns,
                // GPT-6 reasoning models reject custom temperature unless reasoning_effort == "none"
                includeTemperature = false,
                reasoningEffort = if (tier == AiModelTier.FAST) "none" else "medium",
            )
            AiProvider.OPENROUTER -> buildOpenAiCompatibleRequest(
                url = "https://openrouter.ai/api/v1/chat/completions",
                apiKey = cleanKey,
                modelId = modelId,
                systemInstruction = systemInstruction,
                turns = turns,
                // Anthropic 5.5 models routed via OpenRouter reject non-default temperature
                includeTemperature = tier != AiModelTier.REASONING,
                extraHeaders = mapOf("X-Title" to "NextStep"),
            )
            AiProvider.GROQ -> buildOpenAiCompatibleRequest(
                url = "https://api.groq.com/openai/v1/chat/completions",
                apiKey = cleanKey,
                modelId = modelId,
                systemInstruction = systemInstruction,
                turns = turns,
                includeTemperature = true,
                reasoningEffort = if (tier == AiModelTier.FAST) "low" else "medium",
                reasoningFormat = "hidden",
            )
            AiProvider.ANTHROPIC -> buildAnthropicRequest(
                apiKey = cleanKey,
                modelId = modelId,
                systemInstruction = systemInstruction,
                turns = turns,
            )
        }

        val call = httpClient.newCall(request)
        val job = currentCoroutineContext()[Job]
        val cancelHandle = job?.invokeOnCompletion { call.cancel() }
        var response: Response? = null

        try {
            response = call.execute()
            if (!response.isSuccessful) {
                val errorBody = response.body?.string().orEmpty()
                val parsedError = extractApiErrorMessage(errorBody)
                throw IOException(
                    parsedError ?: "${provider.displayName} API error (${response.code}): ${response.message}",
                )
            }

            val source = response.body?.source()
                ?: throw IOException("Empty response stream from ${provider.displayName} API.")

            val eventData = StringBuilder()
            while (true) {
                currentCoroutineContext().ensureActive()
                val line = source.readUtf8Line() ?: break
                if (line.isBlank()) {
                    if (eventData.isNotEmpty()) {
                        val textChunk = extractChunk(provider, eventData.toString())
                        if (textChunk.isNotEmpty()) {
                            emit(textChunk)
                        }
                        eventData.clear()
                    }
                } else if (line.startsWith("data:")) {
                    val dataPart = line.removePrefix("data:").trimStart()
                    if (dataPart != "[DONE]") {
                        if (eventData.isNotEmpty()) eventData.append('\n')
                        eventData.append(dataPart)
                    }
                }
            }

            if (eventData.isNotEmpty()) {
                val textChunk = extractChunk(provider, eventData.toString())
                if (textChunk.isNotEmpty()) {
                    emit(textChunk)
                }
            }
        } finally {
            cancelHandle?.dispose()
            response?.close()
        }
    }.flowOn(Dispatchers.IO)

    private fun buildGeminiRequest(
        apiKey: String,
        modelId: String,
        systemInstruction: String,
        turns: List<AiChatTurn>,
    ): Request {
        val payload = buildJsonObject {
            put(
                "systemInstruction",
                buildJsonObject {
                    put(
                        "parts",
                        buildJsonArray {
                            add(buildJsonObject { put("text", systemInstruction) })
                        },
                    )
                },
            )
            put(
                "contents",
                buildJsonArray {
                    turns.forEach { turn ->
                        add(
                            buildJsonObject {
                                put("role", if (turn.role == "user") "user" else "model")
                                put(
                                    "parts",
                                    buildJsonArray {
                                        add(buildJsonObject { put("text", turn.text) })
                                    },
                                )
                            },
                        )
                    }
                },
            )
            put(
                "generationConfig",
                buildJsonObject {
                    put("temperature", 0.35)
                },
            )
        }.toString()

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelId:streamGenerateContent?alt=sse"
        return Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Accept", "text/event-stream")
            .post(payload.toRequestBody(jsonMediaType))
            .build()
    }

    private fun buildOpenAiCompatibleRequest(
        url: String,
        apiKey: String,
        modelId: String,
        systemInstruction: String,
        turns: List<AiChatTurn>,
        includeTemperature: Boolean,
        reasoningEffort: String? = null,
        reasoningFormat: String? = null,
        extraHeaders: Map<String, String> = emptyMap(),
    ): Request {
        val payload = buildJsonObject {
            put("model", modelId)
            put("stream", true)
            if (includeTemperature) {
                put("temperature", 0.35)
            }
            if (reasoningEffort != null) {
                put("reasoning_effort", reasoningEffort)
            }
            if (reasoningFormat != null) {
                put("reasoning_format", reasoningFormat)
            }
            put(
                "messages",
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put("role", "system")
                            put("content", systemInstruction)
                        },
                    )
                    turns.forEach { turn ->
                        add(
                            buildJsonObject {
                                put("role", if (turn.role == "user") "user" else "assistant")
                                put("content", turn.text)
                            },
                        )
                    }
                },
            )
        }.toString()

        return Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Accept", "text/event-stream")
            .apply {
                extraHeaders.forEach { (name, value) -> addHeader(name, value) }
            }
            .post(payload.toRequestBody(jsonMediaType))
            .build()
    }

    private fun buildAnthropicRequest(
        apiKey: String,
        modelId: String,
        systemInstruction: String,
        turns: List<AiChatTurn>,
    ): Request {
        // Claude 5.5 models use adaptive thinking and reject custom sampling parameters like temperature
        val payload = buildJsonObject {
            put("model", modelId)
            put("max_tokens", 2048)
            put("stream", true)
            put("system", systemInstruction)
            put(
                "messages",
                buildJsonArray {
                    turns.forEach { turn ->
                        add(
                            buildJsonObject {
                                put("role", if (turn.role == "user") "user" else "assistant")
                                put("content", turn.text)
                            },
                        )
                    }
                },
            )
        }.toString()

        return Request.Builder()
            .url("https://api.anthropic.com/v1/messages")
            .addHeader("x-api-key", apiKey)
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("Accept", "text/event-stream")
            .post(payload.toRequestBody(jsonMediaType))
            .build()
    }

    private fun extractApiErrorMessage(rawBody: String): String? {
        if (rawBody.isBlank()) return null
        return runCatching {
            val root = json.parseToJsonElement(rawBody).jsonObject
            val errObj = root["error"]?.jsonObject
            errObj?.get("message")?.jsonPrimitive?.contentOrNull
                ?: errObj?.get("metadata")?.jsonObject?.get("raw")?.jsonPrimitive?.contentOrNull
                ?: root["message"]?.jsonPrimitive?.contentOrNull
        }.getOrNull()
    }

    private fun extractChunk(provider: AiProvider, payload: String): String {
        val trimmed = payload.trim()
        if (trimmed.isEmpty() || trimmed == "[DONE]") return ""
        return runCatching {
            val root = json.parseToJsonElement(trimmed).jsonObject
            root["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull?.let { errMsg ->
                throw IOException(errMsg)
            }
            when (provider) {
                AiProvider.GEMINI -> extractGeminiChunk(root)
                AiProvider.OPENAI,
                AiProvider.OPENROUTER,
                AiProvider.GROQ -> extractOpenAiCompatibleChunk(root)
                AiProvider.ANTHROPIC -> extractAnthropicChunk(root)
            }
        }.getOrElse { throwable ->
            if (throwable is IOException) throw throwable
            ""
        }
    }

    private fun extractGeminiChunk(root: JsonObject): String {
        val candidates = root["candidates"] as? JsonArray ?: return ""
        val firstCandidate = candidates.firstOrNull()?.jsonObject ?: return ""
        val content = firstCandidate["content"] as? JsonObject ?: return ""
        val parts = content["parts"]?.jsonArray ?: return ""
        return buildString {
            parts.forEach { element ->
                val partObj = element.jsonObject
                val isThought = partObj["thought"]?.jsonPrimitive?.booleanOrNull == true
                if (!isThought) {
                    append(partObj["text"]?.jsonPrimitive?.contentOrNull.orEmpty())
                }
            }
        }
    }

    private fun extractOpenAiCompatibleChunk(root: JsonObject): String {
        val choices = root["choices"] as? JsonArray ?: return ""
        val firstChoice = choices.firstOrNull()?.jsonObject ?: return ""
        val delta = firstChoice["delta"] as? JsonObject ?: return ""
        return delta["content"]?.jsonPrimitive?.contentOrNull.orEmpty()
    }

    private fun extractAnthropicChunk(root: JsonObject): String {
        val type = root["type"]?.jsonPrimitive?.contentOrNull ?: return ""
        if (type != "content_block_delta") return ""
        val delta = root["delta"] as? JsonObject ?: return ""
        val deltaType = delta["type"]?.jsonPrimitive?.contentOrNull
        if (deltaType != "text_delta") return ""
        return delta["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
    }
}

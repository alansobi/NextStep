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
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit

data class GeminiChatTurn(
    val role: String, // "user" or "model"
    val text: String,
)

class GeminiDirectClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build(),
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun streamGenerateContent(
        apiKey: String,
        modelId: String,
        systemInstruction: String,
        turns: List<GeminiChatTurn>,
    ): Flow<String> = flow {
        val cleanKey = apiKey.trim()
        require(cleanKey.isNotEmpty()) { "Gemini API key is required." }

        val requestPayload = buildJsonObject {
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
                                put("role", turn.role)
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
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", cleanKey)
            .addHeader("Accept", "text/event-stream")
            .post(requestPayload.toRequestBody(jsonMediaType))
            .build()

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
                    parsedError ?: "Gemini API error (${response.code}): ${response.message}",
                )
            }

            val source = response.body?.source()
                ?: throw IOException("Empty response stream from Gemini API.")

            val eventData = StringBuilder()
            while (true) {
                currentCoroutineContext().ensureActive()
                val line = source.readUtf8Line() ?: break
                if (line.isBlank()) {
                    if (eventData.isNotEmpty()) {
                        val textChunk = extractTextFromSsePayload(eventData.toString())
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
                val textChunk = extractTextFromSsePayload(eventData.toString())
                if (textChunk.isNotEmpty()) {
                    emit(textChunk)
                }
            }
        } finally {
            cancelHandle?.dispose()
            response?.close()
        }
    }.flowOn(Dispatchers.IO)

    private fun extractApiErrorMessage(rawBody: String): String? {
        if (rawBody.isBlank()) return null
        return runCatching {
            val root = json.parseToJsonElement(rawBody).jsonObject
            root["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
        }.getOrNull()
    }

    private fun extractTextFromSsePayload(payload: String): String {
        val trimmed = payload.trim()
        if (trimmed.isEmpty() || trimmed == "[DONE]") return ""
        return runCatching {
            val root = json.parseToJsonElement(trimmed).jsonObject
            root["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull?.let { errMsg ->
                throw IOException(errMsg)
            }
            val candidates = root["candidates"] as? JsonArray ?: return@runCatching ""
            val firstCandidate = candidates.firstOrNull()?.jsonObject ?: return@runCatching ""
            val content = firstCandidate["content"] as? JsonObject ?: return@runCatching ""
            val parts = content["parts"]?.jsonArray ?: return@runCatching ""
            buildString {
                parts.forEach { element ->
                    val partObj = element.jsonObject
                    val isThought = partObj["thought"]?.jsonPrimitive?.booleanOrNull == true
                    if (!isThought) {
                        append(partObj["text"]?.jsonPrimitive?.contentOrNull.orEmpty())
                    }
                }
            }
        }.getOrElse { throwable ->
            if (throwable is IOException) throw throwable
            ""
        }
    }
}

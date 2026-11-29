package com.example.data.remote

import com.example.domain.model.AiProviderType
import com.example.domain.model.PersonalApiKeys
import org.json.JSONArray
import org.json.JSONObject

/**
 * Optional Personal AI API Add-on supporting ChatGPT (OpenAI), Gemini, OpenRouter, Groq, Claude, DeepSeek, and Custom Endpoints.
 * Accepts any non-blank user personal API key without blocking validation, and provides a deterministic offline fallback.
 */
class PersonalAiAdvisorClient(private val client: NetworkClient) {

    suspend fun generateOptionalPersonalBrief(
        config: PersonalApiKeys,
        contextSummary: String
    ): String? {
        val cleanKey = config.personalAiKey.trim()
        if (!cleanKey.isConfiguredApiKey()) return null
        if (!config.personalAiEnabled && cleanKey.isBlank()) return null
        return dispatchPrompt(
            config = config,
            systemPrompt = "You are a concise meteorological safety advisor. Give 2 practical sentences covering safety, clothing, hydration, and food tips based ONLY on the provided data.",
            historyPairs = emptyList(),
            userPrompt = contextSummary,
            maxTokens = 240
        ).getOrNull()
    }

    suspend fun generateChatReply(
        config: PersonalApiKeys,
        weatherContext: String,
        historyPairs: List<Pair<String, String>>,
        userQuestion: String
    ): Result<String> {
        val cleanKey = config.personalAiKey.trim()
        if (!cleanKey.isConfiguredApiKey()) {
            return Result.failure(IllegalStateException("Personal AI key is blank. Enter your API key above or in API Manager."))
        }
        val systemPrompt = "You are SkyPulse Advisor, a helpful weather, hazard safety, hydration, clothing, gardening, and astronomy assistant. Answer clearly and concisely using the live local telemetry below.\n\nLIVE TELEMETRY:\n$weatherContext"
        return dispatchPrompt(
            config = config,
            systemPrompt = systemPrompt,
            historyPairs = historyPairs.takeLast(8),
            userPrompt = userQuestion,
            maxTokens = 520
        )
    }

    suspend fun testConnection(config: PersonalApiKeys): Result<String> {
        val cleanKey = config.personalAiKey.trim()
        if (!cleanKey.isConfiguredApiKey()) {
            return Result.failure(IllegalStateException("Please enter your API key first."))
        }
        return dispatchPrompt(
            config = config,
            systemPrompt = "Reply in one short sentence confirming connection.",
            historyPairs = emptyList(),
            userPrompt = "Ping",
            maxTokens = 40
        )
    }

    private fun resolveEndpoint(provider: AiProviderType, rawEndpoint: String): String {
        val trimmed = rawEndpoint.trim()
        if (trimmed.isBlank()) return provider.defaultEndpoint
        // Avoid stale endpoint left over from switching providers in settings
        val belongsToOtherDefault = AiProviderType.entries.any { other ->
            other != provider &&
                other.defaultEndpoint.isNotBlank() &&
                trimmed.equals(other.defaultEndpoint, ignoreCase = true)
        }
        return if (belongsToOtherDefault) provider.defaultEndpoint else trimmed
    }

    private fun resolveModel(provider: AiProviderType, rawModel: String): String {
        val trimmed = rawModel.trim()
        if (trimmed.isBlank()) return provider.defaultModel
        val belongsToOtherDefault = AiProviderType.entries.any { other ->
            other != provider &&
                other.defaultModel.isNotBlank() &&
                trimmed.equals(other.defaultModel, ignoreCase = true)
        }
        return if (belongsToOtherDefault) provider.defaultModel else trimmed
    }

    private suspend fun dispatchPrompt(
        config: PersonalApiKeys,
        systemPrompt: String,
        historyPairs: List<Pair<String, String>>,
        userPrompt: String,
        maxTokens: Int
    ): Result<String> {
        val provider = config.aiProvider
        val endpoint = resolveEndpoint(provider, config.personalAiEndpoint)
        val modelName = resolveModel(provider, config.personalAiModel)
        val apiKey = config.personalAiKey.trim()

        return when (provider) {
            AiProviderType.CLAUDE -> {
                val resolvedUrl = endpoint.ifBlank { "https://api.anthropic.com/v1/messages" }
                val messagesArray = JSONArray().apply {
                    historyPairs.forEach { (role, msg) ->
                        val clean = msg.trim()
                        if (clean.isNotBlank()) {
                            put(JSONObject().apply {
                                put("role", if (role.equals("user", ignoreCase = true)) "user" else "assistant")
                                put("content", clean)
                            })
                        }
                    }
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", userPrompt)
                    })
                }
                val payload = JSONObject().apply {
                    put("model", modelName.ifBlank { "claude-3-5-sonnet-20241022" })
                    put("max_tokens", maxTokens)
                    put("system", systemPrompt)
                    put("messages", messagesArray)
                }.toString()

                client.postJson(
                    url = resolvedUrl,
                    jsonBody = payload,
                    headers = mapOf(
                        "x-api-key" to apiKey,
                        "anthropic-version" to "2023-06-01",
                        "content-type" to "application/json"
                    )
                ).mapCatching { body ->
                    val root = JSONObject(body)
                    root.optJSONArray("content")
                        ?.optJSONObject(0)
                        ?.optString("text")
                        ?.trim()
                        ?.takeIf { it.isNotBlank() }
                        ?: throw IllegalStateException("Empty Claude response")
                }
            }
            AiProviderType.GEMINI -> {
                val modelSegment = modelName.ifBlank { "gemini-2.5-flash" }
                val baseUrl = if (endpoint.isNotBlank() && endpoint.contains("generativelanguage.googleapis.com")) {
                    endpoint.replace("gemini-2.5-flash", modelSegment)
                } else if (endpoint.isNotBlank() && provider == AiProviderType.GEMINI && !endpoint.startsWith("https://generativelanguage")) {
                    endpoint
                } else {
                    "https://generativelanguage.googleapis.com/v1beta/models/$modelSegment:generateContent"
                }
                val resolvedUrl = when {
                    baseUrl.contains("key=") -> baseUrl
                    baseUrl.contains("?") -> "$baseUrl&key=$apiKey"
                    else -> "$baseUrl?key=$apiKey"
                }
                val contentsArray = JSONArray().apply {
                    historyPairs.forEach { (role, msg) ->
                        val clean = msg.trim()
                        if (clean.isNotBlank()) {
                            put(JSONObject().apply {
                                put("role", if (role.equals("user", ignoreCase = true)) "user" else "model")
                                put("parts", JSONArray().apply {
                                    put(JSONObject().apply { put("text", clean) })
                                })
                            })
                        }
                    }
                    put(JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply { put("text", userPrompt) })
                        })
                    })
                }
                val payload = JSONObject().apply {
                    put("system_instruction", JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply { put("text", systemPrompt) })
                        })
                    })
                    put("contents", contentsArray)
                    put("generationConfig", JSONObject().apply {
                        put("temperature", 0.35)
                        put("maxOutputTokens", maxTokens)
                    })
                }.toString()

                client.postJson(
                    url = resolvedUrl,
                    jsonBody = payload,
                    headers = mapOf("content-type" to "application/json")
                ).mapCatching { body ->
                    val root = JSONObject(body)
                    val err = root.optJSONObject("error")?.optString("message")
                    if (!err.isNullOrBlank()) throw IllegalStateException(err)
                    root.optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                        ?.optJSONObject(0)
                        ?.optString("text")
                        ?.trim()
                        ?.takeIf { it.isNotBlank() }
                        ?: throw IllegalStateException("Empty Gemini response (check model name '$modelSegment' or key quota)")
                }
            }
            else -> {
                // OpenAI compatible format (ChatGPT, OpenRouter, Groq, DeepSeek, Custom)
                val resolvedUrl = endpoint.ifBlank { "https://api.openai.com/v1/chat/completions" }
                val messagesArray = JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "system")
                        put("content", systemPrompt)
                    })
                    historyPairs.forEach { (role, msg) ->
                        val clean = msg.trim()
                        if (clean.isNotBlank()) {
                            put(JSONObject().apply {
                                put("role", if (role.equals("user", ignoreCase = true)) "user" else "assistant")
                                put("content", clean)
                            })
                        }
                    }
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", userPrompt)
                    })
                }
                val payload = JSONObject().apply {
                    put("model", modelName.ifBlank { "gpt-4o-mini" })
                    put("temperature", 0.35)
                    put("max_tokens", maxTokens)
                    put("messages", messagesArray)
                }.toString()

                val headers = mutableMapOf(
                    "Authorization" to "Bearer $apiKey",
                    "content-type" to "application/json"
                )
                if (provider == AiProviderType.OPENROUTER) {
                    headers["HTTP-Referer"] = "https://skypulse.weather.app"
                    headers["X-Title"] = "SkyPulse Weather"
                }

                client.postJson(
                    url = resolvedUrl,
                    jsonBody = payload,
                    headers = headers
                ).mapCatching { body ->
                    val root = JSONObject(body)
                    val err = root.optJSONObject("error")?.optString("message")
                    if (!err.isNullOrBlank()) throw IllegalStateException(err)
                    root.optJSONArray("choices")
                        ?.optJSONObject(0)
                        ?.optJSONObject("message")
                        ?.optString("content")
                        ?.trim()
                        ?.takeIf { it.isNotBlank() }
                        ?: throw IllegalStateException("Empty ${provider.label} response")
                }
            }
        }
    }
}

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
        if (!config.personalAiEnabled || config.personalAiKey.isBlank()) return null
        return dispatchPrompt(
            config = config,
            systemPrompt = "You are a concise meteorological safety advisor. Give 2 practical sentences covering safety, clothing, hydration, and food tips based ONLY on the provided data.",
            userPrompt = contextSummary,
            maxTokens = 220
        ).getOrNull()
    }

    suspend fun generateChatReply(
        config: PersonalApiKeys,
        weatherContext: String,
        historyPairs: List<Pair<String, String>>,
        userQuestion: String
    ): Result<String> {
        if (!config.personalAiEnabled || config.personalAiKey.isBlank()) {
            return Result.failure(IllegalStateException("Personal AI key is not enabled."))
        }
        val historyText = if (historyPairs.isNotEmpty()) {
            historyPairs.takeLast(6).joinToString("\n") { (role, msg) -> "$role: $msg" } + "\n"
        } else ""
        val systemPrompt = "You are SkyPulse Advisor, a helpful weather, hazard safety, hydration, clothing, and astronomy assistant. Answer clearly using the live local telemetry below.\n\nLIVE TELEMETRY:\n$weatherContext"
        return dispatchPrompt(
            config = config,
            systemPrompt = systemPrompt,
            userPrompt = "${historyText}User: $userQuestion",
            maxTokens = 420
        )
    }

    private suspend fun dispatchPrompt(
        config: PersonalApiKeys,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int
    ): Result<String> {
        val provider = config.aiProvider
        val endpoint = config.personalAiEndpoint.trim().ifBlank { provider.defaultEndpoint }
        val modelName = config.personalAiModel.trim().ifBlank { provider.defaultModel }
        val apiKey = config.personalAiKey.trim()

        return when (provider) {
            AiProviderType.CLAUDE -> {
                val resolvedUrl = endpoint.ifBlank { "https://api.anthropic.com/v1/messages" }
                val payload = JSONObject().apply {
                    put("model", modelName.ifBlank { "claude-3-5-sonnet-20241022" })
                    put("max_tokens", maxTokens)
                    put("system", systemPrompt)
                    put("messages", JSONArray().apply {
                        put(JSONObject().apply {
                            put("role", "user")
                            put("content", userPrompt)
                        })
                    })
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
                val baseUrl = if (config.personalAiEndpoint.isNotBlank()) {
                    config.personalAiEndpoint.trim()
                } else {
                    val modelSegment = modelName.ifBlank { "gemini-2.5-flash" }
                    "https://generativelanguage.googleapis.com/v1beta/models/$modelSegment:generateContent"
                }
                val resolvedUrl = if (baseUrl.contains("key=")) {
                    baseUrl
                } else if (baseUrl.contains("?")) {
                    "$baseUrl&key=$apiKey"
                } else {
                    "$baseUrl?key=$apiKey"
                }
                val payload = JSONObject().apply {
                    put("contents", JSONArray().apply {
                        put(JSONObject().apply {
                            put("parts", JSONArray().apply {
                                put(JSONObject().apply {
                                    put("text", "$systemPrompt\n\n$userPrompt")
                                })
                            })
                        })
                    })
                }.toString()

                client.postJson(
                    url = resolvedUrl,
                    jsonBody = payload,
                    headers = mapOf("content-type" to "application/json")
                ).mapCatching { body ->
                    val root = JSONObject(body)
                    root.optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                        ?.optJSONObject(0)
                        ?.optString("text")
                        ?.trim()
                        ?.takeIf { it.isNotBlank() }
                        ?: throw IllegalStateException("Empty Gemini response")
                }
            }
            else -> {
                // OpenAI compatible format (ChatGPT, OpenRouter, Groq, DeepSeek, Custom)
                val resolvedUrl = endpoint.ifBlank { "https://api.openai.com/v1/chat/completions" }
                val payload = JSONObject().apply {
                    put("model", modelName.ifBlank { "gpt-4o-mini" })
                    put("temperature", 0.35)
                    put("max_tokens", maxTokens)
                    put(
                        "messages",
                        JSONArray().apply {
                            put(JSONObject().apply {
                                put("role", "system")
                                put("content", systemPrompt)
                            })
                            put(JSONObject().apply {
                                put("role", "user")
                                put("content", userPrompt)
                            })
                        }
                    )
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
                    root.optJSONArray("choices")
                        ?.optJSONObject(0)
                        ?.optJSONObject("message")
                        ?.optString("content")
                        ?.trim()
                        ?.takeIf { it.isNotBlank() }
                        ?: throw IllegalStateException("Empty AI response")
                }
            }
        }
    }
}

package com.example.taskplanner.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object GeminiApiClient {

    private const val INTERACTIONS_ENDPOINT = "https://generativelanguage.googleapis.com/v1/interactions"
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 45_000

    suspend fun sendMessage(
        apiKey: String,
        model: String,
        systemInstruction: String,
        userInput: String,
        previousInteractionId: String? = null
    ): Result<GeminiBotResult> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Missing API key"))
        }
        val payload = GeminiPromptBuilder.buildInteractionRequestJson(
            model = model,
            systemInstruction = systemInstruction,
            userInput = userInput,
            previousInteractionId = previousInteractionId
        )
        postJson(cleanKey, payload).mapCatching { responseBody ->
            GeminiActionParser.parseInteractionResponse(responseBody)
        }
    }

    suspend fun testConnection(
        apiKey: String,
        model: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Missing API key"))
        }
        val body = JSONObject()
            .put("model", model)
            .put("input", "Reply with OK.")
            .put("store", false)
            .toString()
        postJson(cleanKey, body).map { raw ->
            val root = runCatching { JSONObject(raw) }.getOrNull()
            val status = root?.optString("status").orEmpty().ifBlank { "completed" }
            "$model ($status)"
        }
    }

    private fun postJson(apiKey: String, jsonBody: String): Result<String> {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(INTERACTIONS_ENDPOINT)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("x-goog-api-key", apiKey)
            }
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(jsonBody)
                writer.flush()
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = if (stream != null) {
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            } else {
                ""
            }
            if (code in 200..299) {
                Result.success(body)
            } else {
                Result.failure(
                    IllegalStateException(
                        GeminiActionParser.extractErrorMessage(body, code)
                    )
                )
            }
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            connection?.disconnect()
        }
    }
}

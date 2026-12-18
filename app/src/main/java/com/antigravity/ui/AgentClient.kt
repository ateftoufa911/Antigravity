package com.antigravity.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class ChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String
)

object AgentClient {

    suspend fun sendToGemini(
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<ChatMessage>
    ): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("Missing Gemini API Key. Add your free key in Settings.")
            )
        }

        try {
            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20000
                readTimeout = 60000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-goog-api-key", apiKey)
            }

            val contentsArray = JSONArray()
            for (msg in history) {
                val partObj = JSONObject().put("text", msg.text)
                val partsArray = JSONArray().put(partObj)
                val contentObj = JSONObject()
                    .put("role", if (msg.isUser) "user" else "model")
                    .put("parts", partsArray)
                contentsArray.put(contentObj)
            }

            val payload = JSONObject().put("contents", contentsArray)
            if (systemPrompt.isNotBlank()) {
                val sysParts = JSONArray().put(JSONObject().put("text", systemPrompt))
                payload.put("system_instruction", JSONObject().put("parts", sysParts))
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            conn.disconnect()

            val json = JSONObject(body)
            if (code !in 200..299) {
                val errMsg = json.optJSONObject("error")?.optString("message") ?: "HTTP $code: $body"
                return@withContext Result.failure(RuntimeException(errMsg))
            }

            val candidates = json.optJSONArray("candidates")
            if (candidates == null || candidates.length() == 0) {
                return@withContext Result.failure(RuntimeException("No response returned from model."))
            }

            val parts = candidates.getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
            val reply = buildString {
                for (i in 0 until parts.length()) {
                    val t = parts.getJSONObject(i).optString("text", "")
                    if (t.isNotEmpty()) append(t)
                }
            }
            Result.success(reply.ifBlank { "(Empty response)" })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendToLocalBridge(
        bridgeUrl: String,
        systemPrompt: String,
        prompt: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(bridgeUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10000
                readTimeout = 60000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }

            val payload = JSONObject()
                .put("prompt", prompt)
                .put("system", systemPrompt)

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            conn.disconnect()

            if (code !in 200..299) {
                return@withContext Result.failure(RuntimeException("Bridge HTTP $code: $body"))
            }

            val reply = try {
                val json = JSONObject(body)
                json.optString("response").ifBlank {
                    json.optString("text").ifBlank {
                        json.optString("output").ifBlank { body }
                    }
                }
            } catch (_: Exception) {
                body
            }
            Result.success(reply)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

package com.homesphere.tv.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Direct HTTPS client for this TV's locally encrypted Claude API credential. */
object ClaudeApi {
    const val MODEL = "claude-3-5-sonnet-20241022"
    private const val ENDPOINT = "https://api.anthropic.com/v1/messages"
    private const val API_VERSION = "2023-06-01"

    data class Message(val role: String, val content: String)

    suspend fun validateKey(apiKey: String): Boolean = withContext(Dispatchers.IO) {
        val (status, body) = post(apiKey, JSONObject()
            .put("model", MODEL)
            .put("max_tokens", 1)
            .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", "OK"))))
        when (status) {
            200 -> true
            401, 403 -> false
            else -> {
                val detail = runCatching { JSONObject(body).optString("error", "") }.getOrElse { "" }
                if (detail.isNotBlank()) throw ApiException(status, detail)
                else throw ApiException(status)
            }
        }
    }

    suspend fun stream(apiKey: String, messages: List<Message>, onText: suspend (String) -> Unit) = withContext(Dispatchers.IO) {
        val coroutineContext = currentCoroutineContext()
        val body = JSONObject()
            .put("model", MODEL)
            .put("max_tokens", 2048)
            .put("stream", true)
            .put("system", "You are HomeSphere, a warm, family-friendly assistant for a TV. Keep answers clear and concise, use readable paragraphs or short lists, and do not request passwords or sensitive personal information.")
            .put("messages", JSONArray().apply {
                messages.takeLast(12).forEach { message ->
                    val role = if (message.role == "assistant") "assistant" else "user"
                    put(JSONObject().put("role", role).put("content", message.content.take(4000)))
                }
            })

        var connection: HttpURLConnection? = null
        try {
            connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 120_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "text/event-stream")
                setRequestProperty("x-api-key", apiKey)
                setRequestProperty("anthropic-version", API_VERSION)
            }
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            if (status !in 200..299) throw ApiException(status)

            var eventData = StringBuilder()
            var gotText = false
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                while (true) {
                    coroutineContext.ensureActive()
                    val line = reader.readLine() ?: break
                    if (line.isBlank()) {
                        val event = eventData.toString().trim()
                        eventData = StringBuilder()
                        if (event.isNotBlank()) {
                            val json = runCatching { JSONObject(event) }.getOrElse { throw IOException("Claude returned an unreadable response.") }
                            when (json.optString("type")) {
                                "content_block_delta" -> {
                                    val delta = json.optJSONObject("delta")
                                    if (delta?.optString("type") == "text_delta") {
                                        val text = delta.optString("text")
                                        if (text.isNotEmpty()) {
                                            gotText = true
                                            withContext(Dispatchers.Main) { onText(text) }
                                        }
                                    }
                                }
                                "error" -> {
                                    val msg = json.optString("message", "Claude API error.")
                                    throw IOException(msg)
                                }
                            }
                        }
                    } else if (line.startsWith("data:")) {
                        val data = line.removePrefix("data:").trim()
                        if (eventData.isNotEmpty()) eventData.append('\n')
                        eventData.append(data)
                    }
                }
            }
            if (!gotText) throw IOException("Claude returned an empty response.")
        } finally {
            connection?.disconnect()
        }
    }

    private suspend fun post(apiKey: String, body: JSONObject): Pair<Int, String> = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 45_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("x-api-key", apiKey)
                setRequestProperty("anthropic-version", API_VERSION)
            }
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val responseBody = runCatching {
                when (status) {
                    in 200..299 -> connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    else -> connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                }
            }.getOrElse { "" }
            status to responseBody
        } catch (_: Exception) {
            throw IOException("Could not reach Claude. Check the TV internet connection.")
        } finally {
            connection?.disconnect()
        }
    }

    fun friendlyError(error: Throwable): String = when (error) {
        is ApiException -> when (error.statusCode) {
            401 -> "Claude rejected this key. Replace it in settings."
            403 -> "This key does not have access to the selected Claude model."
            429 -> "Claude is rate limited. Wait a moment and try again."
            in 500..599 -> "Claude is temporarily unavailable. Try again shortly."
            else -> "Claude returned an API error (${error.statusCode})."
        }
        is IOException -> error.message ?: "Could not reach Claude. Check the TV internet connection."
        else -> "Something went wrong. Check the connection and try again."
    }

    class ApiException(val statusCode: Int, override val message: String? = null) : IOException(message ?: "Claude API request failed.")
}

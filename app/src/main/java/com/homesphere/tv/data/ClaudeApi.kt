package com.homesphere.tv.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Direct HTTPS client for this TV's locally encrypted Claude API credential. */
object ClaudeApi {
    const val MODEL = "claude-sonnet-5"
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
                val detail = ErrorResponse.parse(body).error?.message.orEmpty()
                if (detail.isNotBlank()) throw ApiException(status, detail)
                else throw ApiException(status, "Claude API error (${status}).")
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
            val errorBody = connection.errorStream?.bufferedReader()?.readText() ?: ""
            if (status !in 200..299) throw ApiException(status, ErrorResponse.parse(errorBody).error?.message.orEmpty())

            var eventData = StringBuilder()
            var gotText = false
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    coroutineContext.ensureActive()
                    val trimmedLine = line.orEmpty()
                    if (trimmedLine.isBlank()) {
                        // Blank line marks end of SSE event
                        val event = eventData.toString()
                        eventData = StringBuilder()
                        if (event.isNotBlank()) {
                            try {
                                val json = JSONObject(event.trim())
                                when (json.optString("type")) {
                                    "content_block_delta" -> {
                                        val delta = json.optJSONObject("delta")
                                        if (delta?.optString("type") == "text_delta") {
                                            val text = delta.optString("text", "")
                                            if (text.isNotEmpty()) {
                                                gotText = true
                                                withContext(Dispatchers.Main) { onText(text) }
                                            }
                                        }
                                    }
                                    "error" -> {
                                        val msg = json.optString("message", "Claude API error")
                                        throw IOException(msg)
                                    }
                                }
                            } catch (e: Exception) {
                                // Malformed SSE event - ignore partial data
                                eventData = StringBuilder()
                            }
                        }
                    } else if (trimmedLine.startsWith("data:")) {
                        // Data line for SSE stream
                        val data = trimmedLine.removePrefix("data:").trim()
                        // Only append non-null, non-empty data fragments
                        if (data.isNotEmpty()) {
                            if (eventData.isNotEmpty()) eventData.append('\n')
                            eventData.append(data)
                        }
                    }
                }
            }
            if (!gotText) throw IOException("Claude returned an empty response.")
        } finally {
            connection?.disconnect()
        }
    }

    /** Reads the full response body from either success or error stream, handling partial network chunks. */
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
            
            // Read response body from appropriate stream based on status code
            val responseBody = runCatching {
                when (status) {
                    in 200..299 -> {
                        connection.inputStream.bufferedReader().use { it.readText() }
                    }
                    else -> {
                        connection.errorStream?.bufferedReader()?.readText() ?: ""
                    }
                }
            }.getOrElse { "" }
            
            status to responseBody
        } catch (e: Exception) {
            throw IOException("Could not reach Claude. Check the TV internet connection.")
        } finally {
            connection?.disconnect()
        }
    }

    /** Parses error responses from Anthropic API, handling both JSON and non-JSON responses safely. */
    private data class ErrorResponse(val error: ErrorResponseData?) {
        companion object {
            fun parse(body: String): ErrorResponse {
                return try {
                    val json = JSONObject(body)
                    val type = json.optString("type")
                    if (type == "error") {
                        ErrorResponse(ErrorResponseData(
                            name = json.optString("error", ""),
                            message = json.optString("message", ""),
                            type = json.optString("type", "")
                        ))
                    } else {
                        ErrorResponse(null)
                    }
                } catch (_: Exception) {
                    // Non-JSON response - return null error
                    ErrorResponse(null)
                }
            }
        }
    }

    private data class ErrorResponseData(
        val name: String,
        val message: String,
        val type: String
    )

    fun friendlyError(error: Throwable): String = when (error) {
        is ApiException -> when (error.statusCode) {
            401 -> "Claude rejected this key. Replace it in settings."
            403 -> "This key does not have access to the selected Claude model."
            429 -> "Claude is rate limited. Wait a moment and try again."
            in 500..599 -> "Claude is temporarily unavailable. Try again shortly."
            else -> {
                val msg = error.message
                if (msg.isNullOrBlank()) "Claude returned an API error (${error.statusCode})." else msg
            }
        }
        is IOException -> error.message ?: "Could not reach Claude. Check the TV internet connection."
        else -> "Something went wrong. Check the connection and try again."
    }

    class ApiException(
        val statusCode: Int, 
        override val message: String? = null
    ) : IOException(message ?: "Claude API request failed (${statusCode})")
}

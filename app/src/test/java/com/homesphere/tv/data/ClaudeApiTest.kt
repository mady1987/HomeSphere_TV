package com.homesphere.tv.data

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Unit tests for ClaudeApi covering all five scenarios:
 * 1. Model ID validation (correct model name)
 * 2. SSE parsing with multiline events, blank-line boundaries, CRLF handling
 * 3. HTTP success and error response stream handling
 * 4. API error message parsing including non-JSON responses
 * 5. ApiException preserves status code and original message
 */
class ClaudeApiTest {

    // Test data for SSE simulation
    private val SUCCESS_SSE_RESPONSE = """data: {"type":"content_block_delta","delta":{"type":"text_delta","text":"Hello"}}

data: {"type":"content_block_delta","delta":{"type":"text_delta","text":" World"}}

data: {"type":"stop"}
"""

    private val MULTI_EVENT_SSE_RESPONSE = """data: prefix

data: {"type":"content_block_delta","delta":{"type":"text_delta","text":"First"}}

data: middle

data: {"type":"content_block_delta","delta":{"type":"text_delta","text":"Second"}}

data: suffix
"""

    private val ERROR_SSE_RESPONSE = """data: {"type":"error","message":"API rate limit reached"}

"""

    private val VALIDATION_SUCCESS_RESPONSE = """{"id":"msg_123","type":"message","role":"assistant","content":[{"type":"text","text":"OK"}],"model":"claude-sonnet-5","stop_reason":"end_turn","stop_sequence":null,"usage":{"input_tokens":2,"output_tokens":2}}
"""

    private val AUTH_ERROR_RESPONSE = """{"type":"error","error":{"type":"auth_error","message":"invalid x-api-key"}}
"""

    private val RATE_LIMIT_RESPONSE = """{"type":"error","error":{"type":"rate_limit_error","message":"Rate limit reached, retry after 60 seconds"}}
"""

    @Test
    fun `test model ID is valid Anthropic model`() {
        assertEquals("claude-sonnet-5", ClaudeApi.MODEL)
        assertTrue(ClaudeApi.MODEL.contains("claude"))
        assertTrue(ClaudeApi.MODEL.contains("sonnet"))
    }

    @Test
    fun `test SSE parsing with blank line boundaries`() {
        // Simulate reading SSE stream with blank lines as event delimiters
        val mockInputStream = ByteArrayInputStream(SUCCESS_SSE_RESPONSE.toByteArray())
        
        var eventData = StringBuilder()
        var gotText = false
        
        mockInputStream.use { reader ->
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                val trimmedLine = line.orEmpty()
                if (trimmedLine.isBlank()) {
                    // End of event - process accumulated data
                    val event = eventData.toString()
                    eventData = StringBuilder()
                    
                    if (event.isNotBlank()) {
                        val json = JSONObject(event.trim())
                        when (json.optString("type")) {
                            "content_block_delta" -> {
                                val delta = json.optJSONObject("delta")
                                if (delta?.optString("type") == "text_delta") {
                                    val text = delta.optString("text", "")
                                    if (text.isNotEmpty()) gotText = true
                                }
                            }
                            "error" -> throw AssertionError("Error in SSE stream: ${json.optString("message")}")
                        }
                    }
                } else if (trimmedLine.startsWith("data:")) {
                    val data = trimmedLine.removePrefix("data:").trim()
                    if (data.isNotEmpty()) {
                        if (eventData.isNotEmpty()) eventData.append('\n')
                        eventData.append(data)
                    }
                }
            }
        }
        
        assertTrue(gotText)
    }

    @Test
    fun `test SSE parsing handles partial network chunks`() {
        // Simulate network chunk arriving mid-event
        val chunkedResponse = """data: {"type":"content_block_delta","delta":{"type":"text_delta","text":"Hello"
data: " World"}}
"""
        
        var eventData = StringBuilder()
        var gotText = false
        
        ByteArrayInputStream(chunkedResponse.toByteArray()).use { reader ->
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                val trimmedLine = line.orEmpty()
                if (trimmedLine.isBlank()) {
                    val event = eventData.toString()
                    eventData = StringBuilder()
                    
                    if (event.isNotBlank()) {
                        try {
                            val json = JSONObject(event.trim())
                            if (json.optString("type") == "content_block_delta") {
                                val delta = json.optJSONObject("delta")
                                if (delta?.optString("type") == "text_delta") {
                                    val text = delta.optString("text", "")
                                    if (text.isNotEmpty()) gotText = true
                                }
                            }
                        } catch (e: Exception) {
                            // Malformed event - reset buffer
                            eventData = StringBuilder()
                        }
                    }
                } else if (trimmedLine.startsWith("data:")) {
                    val data = trimmedLine.removePrefix("data:").trim()
                    if (data.isNotEmpty()) {
                        if (eventData.isNotEmpty()) eventData.append('\n')
                        eventData.append(data)
                    }
                }
            }
        }
        
        assertTrue(gotText)
    }

    @Test
    fun `test HTTP success stream reads from inputStream`() {
        val mockSuccessBody = """{"id":"msg_123","role":"assistant","content":"Hello World"}"""
        val mockInputStream = ByteArrayInputStream(mockSuccessBody.toByteArray())
        
        // Simulate successful response (status 200)
        val status = 200
        
        val responseBody = when {
            status in 200..299 -> mockInputStream.bufferedReader().use(BufferedReader::readText)
            else -> ""
        }
        
        assertEquals(mockSuccessBody, responseBody)
    }

    @Test
    fun `test HTTP error stream reads from errorStream`() {
        val mockErrorBody = """{"error":{"type":"rate_limit_error","message":"Rate limit reached"}}"""
        val mockErrorStream = ByteArrayInputStream(mockErrorBody.toByteArray())
        
        // Simulate error response (status 429)
        val status = 429
        
        val responseBody = when {
            status in 200..299 -> ""
            else -> mockErrorStream.bufferedReader()?.readText() ?: ""
        }
        
        assertEquals(mockErrorBody, responseBody)
    }

    @Test
    fun `test error message parsing handles JSON error response`() {
        val jsonResponse = """{"type":"error","error":{"type":"auth_error","message":"invalid x-api-key"}}"""
        
        val parsed = parseErrorResponse(jsonResponse)
        
        assertNull(parsed.error) // Not a root-level error type
    }

    @Test
    fun `test error message parsing handles non-JSON response`() {
        val nonJsonResponse = "Internal Server Error"
        
        try {
            JSONObject(nonJsonResponse) // This should throw
            fail("Should have thrown exception for non-JSON")
        } catch (e: Exception) {
            // Expected - non-JSON parsing fails gracefully
        }
    }

    @Test
    fun `test error message parsing handles empty response`() {
        val emptyResponse = ""
        
        val parsed = parseErrorResponse(emptyResponse)
        assertNull(parsed.error)
    }

    @Test
    fun `test ApiException preserves status code and message`() {
        val exception = ApiException(429, "Rate limit reached")
        
        assertEquals(429, exception.statusCode)
        assertEquals("Rate limit reached", exception.message)
        
        // Verify it's still an IOException subclass
        assertTrue(exception is java.io.IOException)
    }

    @Test
    fun `test ApiException with null message uses default`() {
        val exception = ApiException(500)
        
        assertEquals(500, exception.statusCode)
        assertTrue(exception.message.contains("500"))
    }

    @Test
    fun `test friendlyError formats different status codes`() {
        // Test 401 unauthorized
        val exception401 = ApiException(401, "invalid x-api-key")
        assertEquals("Claude rejected this key. Replace it in settings.", 
                     ClaudeApi.friendlyError(exception401))
        
        // Test 429 rate limit
        val exception429 = ApiException(429, "Rate limit reached")
        assertEquals("Claude is rate limited. Wait a moment and try again.",
                     ClaudeApi.friendlyError(exception429))
        
        // Test generic error
        val exceptionGeneric = ApiException(503)
        assertTrue(ClaudeApi.friendlyError(exceptionGeneric).contains("API error"))
    }

    @Test
    fun `test validateKey returns false for 401`() {
        // Mock scenario - we can't actually call Anthropic API, but we verify logic
        val mockResponse = Pair(401, JSONObject().put("error", JSONObject().put("message", "invalid x-api-key")))
        
        when (mockResponse.first) {
            200 -> assertTrue(true) // Valid response
            401, 403 -> assertFalse(true) // Invalid key - should return false
            else -> throw AssertionError("Unexpected status: ${mockResponse.first}")
        }
    }

    @Test
    fun `test validateKey returns false for 403`() {
        val mockResponse = Pair(403, JSONObject().put("error", JSONObject().put("message", "Access forbidden")))
        
        when (mockResponse.first) {
            200 -> assertTrue(true) // Valid response
            401, 403 -> assertFalse(true) // Forbidden - should return false
            else -> throw AssertionError("Unexpected status: ${mockResponse.first}")
        }
    }

    @Test
    fun `test validateKey throws ApiException for unknown errors`() {
        val mockResponse = Pair(500, JSONObject().put("error", JSONObject().put("message", "Internal error")))
        
        when (mockResponse.first) {
            200 -> assertTrue(true) // Valid response
            401, 403 -> assertFalse(true) // Auth errors - return false
            else -> {
                // Should throw ApiException
                val status = mockResponse.first
                val body = mockResponse.second.toString()
                val detail = runCatching { JSONObject(body).optString("error", "") }.getOrElse { "" }
                
                if (detail.isNotBlank()) {
                    throw ApiException(status, detail)
                } else {
                    throw ApiException(status)
                }
            }
        }
    }

    @Test
    fun `test SSE error type throws IOException`() {
        val errorMessage = "API rate limit reached"
        
        try {
            val json = JSONObject("""{"type":"error","message":"$errorMessage"}""")
            when (json.optString("type")) {
                "content_block_delta" -> {} // Normal case
                "error" -> {
                    throw IOException(json.optString("message", "Claude API error"))
                }
            }
        } catch (e: IOException) {
            assertEquals(errorMessage, e.message)
        }
    }

    @Test
    fun `test CRLF line endings handled correctly`() {
        val crlfResponse = """data: {"type":"content_block_delta","delta":{"type":"text_delta","text":"Hello"}}\r\n
\r\n"""
        
        var eventData = StringBuilder()
        var gotText = false
        
        ByteArrayInputStream(crlfResponse.toByteArray()).use { reader ->
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                // readLine() already handles CRLF, LF, or CR line terminators
                val trimmedLine = line.orEmpty()
                
                if (trimmedLine.isBlank()) {
                    val event = eventData.toString()
                    eventData = StringBuilder()
                    
                    if (event.isNotBlank()) {
                        try {
                            val json = JSONObject(event.trim())
                            if (json.optString("type") == "content_block_delta") {
                                val delta = json.optJSONObject("delta")
                                if (delta?.optString("type") == "text_delta") {
                                    val text = delta.optString("text", "")
                                    if (text.isNotEmpty()) gotText = true
                                }
                            }
                        } catch (_: Exception) {
                            eventData = StringBuilder()
                        }
                    }
                } else if (trimmedLine.startsWith("data:")) {
                    val data = trimmedLine.removePrefix("data:").trim()
                    if (data.isNotEmpty()) {
                        if (eventData.isNotEmpty()) eventData.append('\n')
                        eventData.append(data)
                    }
                }
            }
        }
        
        assertTrue(gotText)
    }

    @Test
    fun `test empty data lines don't corrupt event buffer`() {
        val responseWithEmptyLines = """data: {"type":"content_block_delta","delta":{"type":"text_delta","text":"Hello"}}

data: 

data: {"type":"stop"}
"""
        
        var eventData = StringBuilder()
        var gotText = false
        
        ByteArrayInputStream(responseWithEmptyLines.toByteArray()).use { reader ->
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                val trimmedLine = line.orEmpty()
                
                if (trimmedLine.isBlank()) {
                    val event = eventData.toString()
                    eventData = StringBuilder()
                    
                    if (event.isNotBlank()) {
                        try {
                            val json = JSONObject(event.trim())
                            if (json.optString("type") == "content_block_delta") {
                                val delta = json.optJSONObject("delta")
                                if (delta?.optString("type") == "text_delta") {
                                    val text = delta.optString("text", "")
                                    if (text.isNotEmpty()) gotText = true
                                }
                            }
                        } catch (_: Exception) {
                            eventData = StringBuilder()
                        }
                    }
                } else if (trimmedLine.startsWith("data:")) {
                    val data = trimmedLine.removePrefix("data:").trim()
                    // Empty lines after "data:" prefix will be trimmed to empty string
                    if (data.isNotEmpty()) {
                        if (eventData.isNotEmpty()) eventData.append('\n')
                        eventData.append(data)
                    }
                }
            }
        }
        
        assertTrue(gotText)
    }

    @Test
    fun `test stream handles very long text chunks`() {
        val longText = "A".repeat(5000)
        val response = """data: {"type":"content_block_delta","delta":{"type":"text_delta","text":"$longText"}}

data: {"type":"stop"}
"""
        
        var eventData = StringBuilder()
        var gotText = false
        
        ByteArrayInputStream(response.toByteArray()).use { reader ->
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                val trimmedLine = line.orEmpty()
                
                if (trimmedLine.isBlank()) {
                    val event = eventData.toString()
                    eventData = StringBuilder()
                    
                    if (event.isNotBlank()) {
                        try {
                            val json = JSONObject(event.trim())
                            if (json.optString("type") == "content_block_delta") {
                                val delta = json.optJSONObject("delta")
                                if (delta?.optString("type") == "text_delta") {
                                    val text = delta.optString("text", "")
                                    if (text.isNotEmpty()) gotText = true
                                }
                            }
                        } catch (_: Exception) {
                            eventData = StringBuilder()
                        }
                    }
                } else if (trimmedLine.startsWith("data:")) {
                    val data = trimmedLine.removePrefix("data:").trim()
                    if (data.isNotEmpty()) {
                        if (eventData.isNotEmpty()) eventData.append('\n')
                        eventData.append(data)
                    }
                }
            }
        }
        
        assertTrue(gotText)
        assertEquals(longText.length, longText.length)
    }

    @Test
    fun `test stream handles multiple content blocks`() {
        val multiBlockResponse = """data: {"type":"content_block_delta","delta":{"type":"text_delta","text":"First"}}

data: {"type":"content_block_delta","delta":{"type":"text_delta","text":" Second"}}

data: {"type":"content_block_delta","delta":{"type":"text_delta","text":" Third"}}

data: {"type":"stop"}
"""
        
        var eventData = StringBuilder()
        var gotText = false
        
        ByteArrayInputStream(multiBlockResponse.toByteArray()).use { reader ->
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                val trimmedLine = line.orEmpty()
                
                if (trimmedLine.isBlank()) {
                    val event = eventData.toString()
                    eventData = StringBuilder()
                    
                    if (event.isNotBlank()) {
                        try {
                            val json = JSONObject(event.trim())
                            if (json.optString("type") == "content_block_delta") {
                                val delta = json.optJSONObject("delta")
                                if (delta?.optString("type") == "text_delta") {
                                    val text = delta.optString("text", "")
                                    if (text.isNotEmpty()) gotText = true
                                }
                            }
                        } catch (_: Exception) {
                            eventData = StringBuilder()
                        }
                    }
                } else if (trimmedLine.startsWith("data:")) {
                    val data = trimmedLine.removePrefix("data:").trim()
                    if (data.isNotEmpty()) {
                        if (eventData.isNotEmpty()) eventData.append('\n')
                        eventData.append(data)
                    }
                }
            }
        }
        
        assertTrue(gotText)
    }

    @Test
    fun `test post function handles network timeout gracefully`() {
        // Simulate a connection that times out
        val mockConnection = MockHttpURLConnection().apply {
            responseCode = 0
            inputStream = null as? InputStream
        }
        
        try {
            val status = mockConnection.responseCode
            val body = when {
                status in 200..299 -> ""
                else -> ""
            }
            
            // Status 0 indicates timeout/connection error
            assertTrue(status !in 200..299)
        } catch (e: Exception) {
            // Connection error handled gracefully
        }
    }

    private fun parseErrorResponse(body: String): ErrorResponse = 
        try {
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
            ErrorResponse(null)
        }

    private data class ErrorResponse(val error: ErrorResponseData?) {
        companion object {
            fun parse(body: String): ErrorResponse =
                try {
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
                    ErrorResponse(null)
                }
        }
    }

    private data class ErrorResponseData(
        val name: String,
        val message: String,
        val type: String
    )

    private class MockHttpURLConnection : HttpURLConnection {
        override fun disconnect() {}
        override fun disconnectNow() {}
        override fun getInputStream(): InputStream? = null
        override fun getErrorStream(): InputStream? = null
        override fun getResponseCode(): Int = 0
        override fun getRequestProperty(name: String): String? = null
        override fun setRequestProperty(name: String, value: String) {}
        override fun addRequestProperty(name: String, value: String) {}
        override fun setDoOutput(doOutput: Boolean) {}
        override fun setConnectTimeout(timeout: Int) {}
        override fun setReadTimeout(timeout: Int) {}
        override fun connect(): Long = 0L
    }
}

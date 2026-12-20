package com.example.portableai.service

import com.example.portableai.data.AppStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.nio.charset.StandardCharsets

class LocalApiServerService(
    private val llmService: LlmService,
    private val storage: AppStorage,
    private val wakeLockService: WakeLockService,
    private val logService: LogService
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true }

    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _isStarting = MutableStateFlow(false)
    val isStarting: StateFlow<Boolean> = _isStarting.asStateFlow()

    private val _errorMessage = MutableStateFlow("")
    val errorMessage: StateFlow<String> = _errorMessage.asStateFlow()

    private val _port = MutableStateFlow(DEFAULT_PORT)
    val port: StateFlow<Int> = _port.asStateFlow()

    private val _allInterfaces = MutableStateFlow(false)
    val allInterfaces: StateFlow<Boolean> = _allInterfaces.asStateFlow()

    val host: String get() = if (_allInterfaces.value) "0.0.0.0" else DEFAULT_HOST
    val baseUrl: String
        get() = if (_allInterfaces.value) {
            "http://<device-ip>:${_port.value}/v1"
        } else {
            "http://$DEFAULT_HOST:${_port.value}/v1"
        }

    val isBusy: Boolean get() = llmService.isGenerating.value
    val hasLoadedModel: Boolean get() = llmService.isLoaded.value
    val modelId: String get() = llmService.publicModelId

    suspend fun init() {
        _port.value = normalizePort(storage.localApiServerPort)
        _allInterfaces.value = storage.localApiAllInterfaces
        if (storage.localApiServerEnabled) {
            start()
        }
    }

    suspend fun start(requestedPort: Int? = null) = withContext(Dispatchers.IO) {
        val nextPort = normalizePort(requestedPort ?: _port.value)
        if (_isRunning.value && nextPort == _port.value) return@withContext
        if (_isRunning.value) {
            stop(persist = false)
        }

        _isStarting.value = true
        _errorMessage.value = ""

        try {
            val bindAddress = if (_allInterfaces.value) {
                InetAddress.getByName("0.0.0.0")
            } else {
                InetAddress.getByName(DEFAULT_HOST)
            }
            val socket = ServerSocket(nextPort, 50, bindAddress)
            serverSocket = socket
            _port.value = nextPort
            storage.localApiServerPort = nextPort
            storage.localApiServerEnabled = true
            _isRunning.value = true

            logService.info("Local API server listening on ${bindAddress.hostAddress}:$nextPort", source = "API")
            wakeLockService.enableForInference()

            acceptJob = scope.launch {
                while (!socket.isClosed) {
                    try {
                        val client = socket.accept()
                        launch { handleClient(client) }
                    } catch (_: SocketException) {
                        break
                    } catch (e: Exception) {
                        _errorMessage.value = e.message ?: "Accept error"
                        logService.error("API accept error: ${e.message}", source = "API")
                    }
                }
            }
        } catch (e: Exception) {
            serverSocket = null
            _isRunning.value = false
            _errorMessage.value = e.message ?: "Failed to bind port $nextPort"
            logService.error("Local API failed to start: ${e.message}", source = "API")
        } finally {
            _isStarting.value = false
        }
    }

    suspend fun stop(persist: Boolean = true) = withContext(Dispatchers.IO) {
        acceptJob?.cancel()
        acceptJob = null
        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null
        _isRunning.value = false
        if (persist) {
            storage.localApiServerEnabled = false
        }
        logService.info("Local API server stopped", source = "API")
        wakeLockService.disable()
    }

    suspend fun setPort(nextPort: Int) {
        val normalized = normalizePort(nextPort)
        _port.value = normalized
        storage.localApiServerPort = normalized
        if (_isRunning.value) {
            start(normalized)
        }
    }

    suspend fun setAllInterfaces(enabled: Boolean) {
        _allInterfaces.value = enabled
        storage.localApiAllInterfaces = enabled
        if (_isRunning.value) {
            stop(persist = false)
            start()
        }
    }

    suspend fun getDeviceIp(): String? = withContext(Dispatchers.IO) {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@withContext null
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addresses = iface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val addr = addresses.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        return@withContext addr.hostAddress
                    }
                }
            }
        } catch (_: Exception) {
        }
        null
    }

    private fun normalizePort(value: Int): Int {
        return if (value in 1024..65535) value else DEFAULT_PORT
    }

    private suspend fun handleClient(socket: Socket) {
        socket.use { client ->
            try {
                client.soTimeout = 15_000
                val input = BufferedInputStream(client.getInputStream())
                val output = BufferedOutputStream(client.getOutputStream())

                val requestLine = readLineAscii(input) ?: return
                val parts = requestLine.split(" ")
                if (parts.size < 2) return
                val method = parts[0].uppercase()
                val rawTarget = parts[1]
                val path = rawTarget.substringBefore('?')

                var contentLength = 0
                while (true) {
                    val headerLine = readLineAscii(input) ?: break
                    if (headerLine.isEmpty()) break
                    val colon = headerLine.indexOf(':')
                    if (colon > 0) {
                        val name = headerLine.substring(0, colon).trim().lowercase()
                        val value = headerLine.substring(colon + 1).trim()
                        if (name == "content-length") {
                            contentLength = value.toIntOrNull()?.coerceIn(0, MAX_BODY_BYTES) ?: 0
                        }
                    }
                }

                val body = if (contentLength > 0) {
                    val bytes = ByteArray(contentLength)
                    var readTotal = 0
                    while (readTotal < contentLength) {
                        val r = input.read(bytes, readTotal, contentLength - readTotal)
                        if (r == -1) break
                        readTotal += r
                    }
                    String(bytes, 0, readTotal, StandardCharsets.UTF_8)
                } else ""

                if (method == "OPTIONS") {
                    writeResponse(output, 204, "No Content", "text/plain", "")
                    return
                }

                when {
                    method == "GET" && path == "/healthz" -> {
                        writeJson(output, 200, "OK", healthJson())
                    }
                    method == "GET" && path == "/v1/models" -> {
                        writeJson(output, 200, "OK", modelsJson())
                    }
                    method == "POST" && path == "/v1/chat/completions" -> {
                        handleChatCompletions(output, body)
                    }
                    else -> {
                        writeError(
                            output,
                            404,
                            "Not Found",
                            "No route for `$method $path`.",
                            type = "invalid_request_error",
                            code = "not_found"
                        )
                    }
                }
            } catch (e: OpenAiRequestException) {
                try {
                    val out = BufferedOutputStream(client.getOutputStream())
                    writeError(out, 400, "Bad Request", e.message ?: "Bad request", param = e.param)
                } catch (_: Exception) {
                }
            } catch (_: Exception) {
                // Ignore client disconnect
            }
        }
    }

    private fun healthJson(): JsonObject = buildJsonObject {
        put("status", "ok")
        put("ready", hasLoadedModel)
        put("model", if (hasLoadedModel) JsonPrimitive(modelId) else JsonNull)
        put("busy", isBusy)
        put("host", host)
        put("port", _port.value)
        put("base_url", baseUrl)
    }

    private fun modelsJson(): JsonObject = buildJsonObject {
        put("object", "list")
        put("data", buildJsonArray {
            if (hasLoadedModel) {
                add(buildJsonObject {
                    put("id", modelId)
                    put("object", "model")
                    put("created", 0)
                    put("owned_by", "uncensored-local-ai")
                })
            }
        })
    }

    private suspend fun handleChatCompletions(output: BufferedOutputStream, rawBody: String) {
        if (!hasLoadedModel) {
            writeError(
                output,
                503,
                "Service Unavailable",
                "No model loaded. Load a model in Uncensored Local AI first.",
                type = "invalid_request_error",
                code = "model_not_loaded"
            )
            return
        }

        if (isBusy) {
            writeError(
                output,
                429,
                "Too Many Requests",
                "Another generation is already in progress. Retry shortly.",
                type = "server_error",
                code = "busy"
            )
            return
        }

        val obj = try {
            json.parseToJsonElement(rawBody).jsonObject
        } catch (_: Exception) {
            throw OpenAiRequestException("Request body must be valid JSON.")
        }

        val tools = obj["tools"]
        if (tools is JsonArray && tools.isNotEmpty()) {
            throw OpenAiRequestException(
                "Tool calling is not supported by this local API server yet.",
                param = "tools"
            )
        }

        val rawMessages = obj["messages"] as? JsonArray
            ?: throw OpenAiRequestException("`messages` must be a non-empty array.", param = "messages")
        if (rawMessages.isEmpty()) {
            throw OpenAiRequestException("`messages` must be a non-empty array.", param = "messages")
        }

        val messages = rawMessages.map { element ->
            val msgObj = element as? JsonObject
                ?: throw OpenAiRequestException("Each message must be an object.")
            val role = msgObj["role"]?.jsonPrimitive?.contentOrNull?.trim()
            if (role.isNullOrEmpty()) {
                throw OpenAiRequestException("Message role must be a non-empty string.", param = "messages.role")
            }
            if (role !in listOf("developer", "system", "user", "assistant", "tool")) {
                throw OpenAiRequestException("Unsupported message role `$role`.", param = "messages.role")
            }
            val content = parseMessageContent(msgObj["content"])
            mapOf("role" to if (role == "developer") "system" else role, "content" to content)
        }

        val stream = obj["stream"]?.jsonPrimitive?.booleanOrNull ?: false
        val temperature = obj["temperature"]?.jsonPrimitive?.doubleOrNull?.toFloat() ?: storage.defaultTemperature

        val created = System.currentTimeMillis() / 1000L
        val completionId = "chatcmpl-${System.nanoTime()}"

        if (stream) {
            streamChatCompletion(output, completionId, created, messages, temperature)
        } else {
            val buffer = StringBuilder()
            try {
                llmService.generate(messages, systemPrompt = null, temperature = temperature).collect { token ->
                    buffer.append(token)
                }
            } catch (e: Exception) {
                writeError(output, 500, "Internal Server Error", e.message ?: "Generation failed", type = "server_error")
                return
            }
            val content = buffer.toString().trim()
            val promptTokens = llmService.countTokens(messages.joinToString("\n") { "${it["role"]}: ${it["content"]}" })
            val completionTokens = llmService.countTokens(content)

            val payload = buildJsonObject {
                put("id", completionId)
                put("object", "chat.completion")
                put("created", created)
                put("model", modelId)
                put("choices", buildJsonArray {
                    add(buildJsonObject {
                        put("index", 0)
                        put("message", buildJsonObject {
                            put("role", "assistant")
                            put("content", content)
                        })
                        put("finish_reason", "stop")
                    })
                })
                put("usage", buildJsonObject {
                    put("prompt_tokens", promptTokens)
                    put("completion_tokens", completionTokens)
                    put("total_tokens", promptTokens + completionTokens)
                })
            }
            writeJson(output, 200, "OK", payload)
        }
    }

    private suspend fun streamChatCompletion(
        output: BufferedOutputStream,
        id: String,
        created: Long,
        messages: List<Map<String, String>>,
        temperature: Float
    ) {
        val headers = buildString {
            append("HTTP/1.1 200 OK\r\n")
            append("Content-Type: text/event-stream; charset=utf-8\r\n")
            append("Cache-Control: no-cache\r\n")
            append("Connection: close\r\n")
            appendCorsHeaders(this)
            append("\r\n")
        }
        output.write(headers.toByteArray(StandardCharsets.UTF_8))

        fun sendEvent(payload: JsonObject) {
            output.write("data: $payload\n\n".toByteArray(StandardCharsets.UTF_8))
            output.flush()
        }

        sendEvent(streamChunk(id, created, buildJsonObject { put("role", "assistant") }, null))
        try {
            llmService.generate(messages, systemPrompt = null, temperature = temperature).collect { token ->
                if (token.isNotEmpty()) {
                    sendEvent(streamChunk(id, created, buildJsonObject { put("content", token) }, null))
                }
            }
            sendEvent(streamChunk(id, created, buildJsonObject {}, "stop"))
            output.write("data: [DONE]\n\n".toByteArray(StandardCharsets.UTF_8))
            output.flush()
        } catch (e: Exception) {
            sendEvent(buildJsonObject {
                put("error", buildJsonObject {
                    put("message", "Model generation failed: ${e.message}")
                    put("type", "server_error")
                    put("param", JsonNull)
                    put("code", "generation_failed")
                })
            })
            output.write("data: [DONE]\n\n".toByteArray(StandardCharsets.UTF_8))
            output.flush()
        }
    }

    private fun streamChunk(id: String, created: Long, delta: JsonObject, finishReason: String?): JsonObject {
        return buildJsonObject {
            put("id", id)
            put("object", "chat.completion.chunk")
            put("created", created)
            put("model", modelId)
            put("choices", buildJsonArray {
                add(buildJsonObject {
                    put("index", 0)
                    put("delta", delta)
                    put("finish_reason", finishReason?.let { JsonPrimitive(it) } ?: JsonNull)
                })
            })
        }
    }

    private fun parseMessageContent(raw: JsonElement?): String {
        return when (raw) {
            null, JsonNull -> ""
            is JsonPrimitive -> raw.contentOrNull
                ?: throw OpenAiRequestException("Message content must be a string.", param = "messages.content")
            is JsonArray -> buildString {
                for (part in raw) {
                    val obj = part as? JsonObject
                        ?: throw OpenAiRequestException("Message content parts must be objects.")
                    val type = obj["type"]?.jsonPrimitive?.contentOrNull
                    val text = obj["text"]?.jsonPrimitive?.contentOrNull
                    if (type == "text" && text != null) {
                        append(text)
                    } else {
                        throw OpenAiRequestException(
                            "Only text message content is supported by this local API server.",
                            param = "messages.content"
                        )
                    }
                }
            }
            else -> throw OpenAiRequestException(
                "Message content must be a string or text content parts.",
                param = "messages.content"
            )
        }
    }

    private fun writeJson(output: BufferedOutputStream, status: Int, reason: String, body: JsonObject) {
        writeResponse(output, status, reason, "application/json; charset=utf-8", body.toString())
    }

    private fun writeError(
        output: BufferedOutputStream,
        status: Int,
        reason: String,
        message: String,
        type: String = "invalid_request_error",
        code: String? = null,
        param: String? = null
    ) {
        val payload = buildJsonObject {
            put("error", buildJsonObject {
                put("message", message)
                put("type", type)
                put("param", param?.let { JsonPrimitive(it) } ?: JsonNull)
                put("code", code?.let { JsonPrimitive(it) } ?: JsonNull)
            })
        }
        writeJson(output, status, reason, payload)
    }

    private fun writeResponse(
        output: BufferedOutputStream,
        status: Int,
        reason: String,
        contentType: String,
        body: String
    ) {
        val bodyBytes = body.toByteArray(StandardCharsets.UTF_8)
        val headers = buildString {
            append("HTTP/1.1 $status $reason\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${bodyBytes.size}\r\n")
            append("Connection: close\r\n")
            appendCorsHeaders(this)
            append("\r\n")
        }
        output.write(headers.toByteArray(StandardCharsets.UTF_8))
        if (bodyBytes.isNotEmpty()) {
            output.write(bodyBytes)
        }
        output.flush()
    }

    private fun appendCorsHeaders(sb: StringBuilder) {
        sb.append("Access-Control-Allow-Origin: *\r\n")
        sb.append("Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n")
        sb.append("Access-Control-Allow-Headers: authorization, content-type\r\n")
    }

    private fun readLineAscii(input: BufferedInputStream): String? {
        val baos = ByteArrayOutputStream()
        var foundAny = false
        while (true) {
            val b = input.read()
            if (b == -1) return if (foundAny) baos.toString(StandardCharsets.UTF_8.name()) else null
            foundAny = true
            if (b == '\n'.code) {
                val bytes = baos.toByteArray()
                val len = if (bytes.isNotEmpty() && bytes.last() == '\r'.code.toByte()) bytes.size - 1 else bytes.size
                return String(bytes, 0, len, StandardCharsets.UTF_8)
            }
            baos.write(b)
            if (baos.size() > 8192) break
        }
        return baos.toString(StandardCharsets.UTF_8.name())
    }

    private class OpenAiRequestException(message: String, val param: String? = null) : Exception(message)

    companion object {
        const val DEFAULT_HOST = "127.0.0.1"
        const val DEFAULT_PORT = 4891
        private const val MAX_BODY_BYTES = 2 * 1024 * 1024
    }
}

package com.example.portableai.service

import com.example.portableai.data.AppStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.util.Locale

/**
 * Native model lifecycle and inference gateway.
 *
 * NOTE: The original Flutter app depended on `llamadart` (native llama.cpp binaries via Dart FFI hooks).
 * No prebuilt `libllama.so` binary is included in this repository.
 * TODO: Wire compiled llama.cpp JNI bindings (`libllama.so` in `app/src/main/jniLibs/arm64-v8a/`)
 *       into `loadNativeEngine`, `generate`, `generateChatCompletion`, and `countTokens`.
 */
class LlmService(
    private val storage: AppStorage,
    private val wakeLockService: WakeLockService,
    private val logService: LogService
) {
    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _loadedModelPath = MutableStateFlow("")
    val loadedModelPath: StateFlow<String> = _loadedModelPath.asStateFlow()

    private val _tokensPerSecond = MutableStateFlow(0.0)
    val tokensPerSecond: StateFlow<Double> = _tokensPerSecond.asStateFlow()

    private val _lastGenerationTokens = MutableStateFlow(0)
    val lastGenerationTokens: StateFlow<Int> = _lastGenerationTokens.asStateFlow()

    private val _lastGenerationSpeed = MutableStateFlow(0.0)
    val lastGenerationSpeed: StateFlow<Double> = _lastGenerationSpeed.asStateFlow()

    private val _isLoadingModel = MutableStateFlow(false)
    val isLoadingModel: StateFlow<Boolean> = _isLoadingModel.asStateFlow()

    private val _loadingProgress = MutableStateFlow(0f)
    val loadingProgress: StateFlow<Float> = _loadingProgress.asStateFlow()

    private val _loadingStatusMsg = MutableStateFlow("")
    val loadingStatusMsg: StateFlow<String> = _loadingStatusMsg.asStateFlow()

    @Volatile
    private var loadingCancelled = false

    @Volatile
    private var generationCancelled = false

    val loadedModelFilename: String
        get() {
            val path = _loadedModelPath.value
            return if (path.isEmpty()) "" else File(path).name
        }

    val publicModelId: String
        get() {
            val filename = loadedModelFilename
            if (filename.isEmpty()) return "local"
            val stem = if (filename.lowercase(Locale.US).endsWith(".gguf")) {
                filename.dropLast(5)
            } else {
                File(filename).nameWithoutExtension
            }
            return stem
                .replace(Regex("[^A-Za-z0-9._-]+"), "-")
                .replace(Regex("-+"), "-")
                .trim('-')
                .ifEmpty { "local" }
        }

    fun init() {
        logService.info("LLM engine gateway ready (awaiting native llama.cpp JNI binary)", source = "LLM")
    }

    fun cancelLoading() {
        loadingCancelled = true
    }

    suspend fun loadModel(path: String) = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.exists()) {
            logService.error("Model file not found: $path", source = "LLM")
            throw IllegalStateException("Model file not found: $path")
        }

        val filename = file.name
        logService.info("Loading model: $filename", source = "LLM")

        loadingCancelled = false
        _isLoadingModel.value = true
        _loadingProgress.value = 0f
        _loadingStatusMsg.value = "Preparing..."

        try {
            if (_isLoaded.value) {
                _loadingStatusMsg.value = "Unloading previous model..."
                _loadingProgress.value = 0.05f
                fullTeardown()
                delay(300)
                if (loadingCancelled) return@withContext
            }

            _loadingStatusMsg.value = "Validating GGUF header..."
            _loadingProgress.value = 0.2f
            val isValidGguf = validateGgufHeader(file)
            if (!isValidGguf) {
                logService.warn("File does not start with GGUF magic header: $filename", source = "LLM")
                throw IllegalStateException("Invalid GGUF file: missing GGUF magic header.")
            }

            if (loadingCancelled) return@withContext

            val sizeGb = String.format(Locale.US, "%.1f", file.length() / (1024.0 * 1024.0 * 1024.0))
            _loadingStatusMsg.value = "Checking $sizeGb GB model configuration..."
            _loadingProgress.value = 0.6f

            val backend = storage.backendType
            val gpuLayers = storage.gpuLayers
            val cores = Runtime.getRuntime().availableProcessors()
            val threads = if (cores > 4) 4 else 0
            logService.info(
                "Backend=$backend, GPU layers=$gpuLayers, ctx=1024, threads=$threads",
                source = "LLM"
            )

            // TODO: Initialize native llama.cpp JNI backend here once libllama.so is bundled in jniLibs.
            // Without the native runtime library we fail explicitly instead of faking model state.
            throw IllegalStateException(
                "On-device inference requires the native llama.cpp library (libllama.so), " +
                    "which is not bundled in this Android build. GGUF header for $filename is valid."
            )
        } catch (e: Exception) {
            _isLoaded.value = false
            _loadedModelPath.value = ""
            fullTeardown()
            logService.error("Model load failed: ${e.message}", source = "LLM")
            throw e
        } finally {
            resetLoadingState()
        }
    }

    private fun validateGgufHeader(file: File): Boolean {
        if (file.length() < 4L) return false
        return try {
            RandomAccessFile(file, "r").use { raf ->
                val magic = ByteArray(4)
                raf.readFully(magic)
                magic[0] == 'G'.code.toByte() &&
                    magic[1] == 'G'.code.toByte() &&
                    magic[2] == 'U'.code.toByte() &&
                    magic[3] == 'F'.code.toByte()
            }
        } catch (_: Exception) {
            false
        }
    }

    fun generate(
        messages: List<Map<String, String>>,
        systemPrompt: String?,
        temperature: Float = 0.7f
    ): Flow<String> = flow {
        if (!_isLoaded.value) {
            throw IllegalStateException(
                "No model loaded. Load a model in the Models tab first. " +
                    "(Note: native llama.cpp JNI runtime libllama.so is required for on-device token generation.)"
            )
        }
        if (_isGenerating.value) {
            throw IllegalStateException("Another generation is already in progress.")
        }
        generationCancelled = false
        _isGenerating.value = true
        _tokensPerSecond.value = 0.0
        try {
            // TODO: Stream tokens from native llama.cpp JNI engine using buildPrompt(messages, systemPrompt)
            // and filter stopPatterns / userTurnPattern.
            val prompt = buildPrompt(messages, systemPrompt)
            logService.info(
                "Prompt built (${prompt.length} chars, temp=$temperature), awaiting native runtime",
                source = "LLM"
            )
            throw IllegalStateException(
                "Native llama.cpp inference engine (libllama.so) is not linked in this build."
            )
        } finally {
            _isGenerating.value = false
        }
    }

    fun countTokens(text: String): Int {
        if (!_isLoaded.value || text.isEmpty()) return 0
        // TODO: Use native llama.cpp tokenizer when libllama.so is linked.
        return (text.length / 4).coerceAtLeast(1)
    }

    fun stopGeneration() {
        generationCancelled = true
        _isGenerating.value = false
    }

    suspend fun unloadModel() = withContext(Dispatchers.IO) {
        fullTeardown()
        wakeLockService.disable()
    }

    private fun fullTeardown() {
        _isLoaded.value = false
        _loadedModelPath.value = ""
        _tokensPerSecond.value = 0.0
    }

    private fun resetLoadingState() {
        _isLoadingModel.value = false
        _loadingProgress.value = 0f
        _loadingStatusMsg.value = ""
        loadingCancelled = false
    }

    fun buildPrompt(
        messages: List<Map<String, String>>,
        systemPrompt: String?
    ): String = buildString {
        if (!systemPrompt.isNullOrEmpty()) {
            appendLine("<|system|>")
            appendLine(systemPrompt)
            appendLine("<|end|>")
        }
        for (msg in messages) {
            val role = msg["role"] ?: "user"
            val content = msg["content"] ?: ""
            appendLine("<|$role|>")
            appendLine(content)
            appendLine("<|end|>")
        }
        appendLine("<|assistant|>")
    }

    companion object {
        val STOP_PATTERNS = Regex(
            "<\\|end\\|>|<\\|eot_id\\|>|<\\|endoftext\\|>|<\\|im_end\\|>|<\\|im_start\\|>" +
                "|<end_of_turn>|<start_of_turn>|<\\|assistant\\|>|<\\|user\\|>|<\\|system\\|>" +
                "|<\\|pad\\|>|</s>|<s>|\\[INST\\]|\\[/INST\\]|\\[end\\]"
        )

        val USER_TURN_PATTERN = Regex(
            "<\\|user\\|>|<\\|im_start\\|>\\s*user|<start_of_turn>\\s*user|\\[INST\\]"
        )

        fun cleanResponse(raw: String): String {
            return raw.replace(STOP_PATTERNS, "").trim()
        }
    }
}

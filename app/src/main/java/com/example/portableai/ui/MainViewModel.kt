package com.example.portableai.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.portableai.ServiceContainer
import com.example.portableai.data.model.AiModelInfo
import com.example.portableai.data.model.ChatModel
import com.example.portableai.data.model.MessageModel
import com.example.portableai.data.model.MessageRole
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LargeModelWarning(
    val sizeGb: Double,
    val onConfirm: () -> Unit
)

class MainViewModel(val container: ServiceContainer) : ViewModel() {
    private val storage = container.storage
    private val logService = container.logService
    private val wakeLockService = container.wakeLockService
    private val modelManager = container.modelManager
    private val llmService = container.llmService
    private val apiServer = container.localApiServerService

    // ── Splash / Init State ──────────────────────────────────────
    private val _splashStatus = MutableStateFlow("Initializing...")
    val splashStatus: StateFlow<String> = _splashStatus.asStateFlow()

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    // ── Theme State ──────────────────────────────────────────────
    private val _isDarkMode = MutableStateFlow(storage.isDarkMode)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    // ── Chat State ───────────────────────────────────────────────
    private val _chats = MutableStateFlow<List<ChatModel>>(emptyList())
    val chats: StateFlow<List<ChatModel>> = _chats.asStateFlow()

    private val _activeChatId = MutableStateFlow<String?>(null)
    val activeChatId: StateFlow<String?> = _activeChatId.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _temperature = MutableStateFlow(storage.defaultTemperature)
    val temperature: StateFlow<Float> = _temperature.asStateFlow()

    private val _systemPrompt = MutableStateFlow(storage.globalSystemPrompt)
    val systemPrompt: StateFlow<String> = _systemPrompt.asStateFlow()

    // ── Model State ──────────────────────────────────────────────
    private val _selectedModelFilename = MutableStateFlow(
        storage.lastModelId.takeIf { it.isNotEmpty() }
    )
    val selectedModelFilename: StateFlow<String?> = _selectedModelFilename.asStateFlow()

    private val _loadingModelFilename = MutableStateFlow<String?>(null)
    val loadingModelFilename: StateFlow<String?> = _loadingModelFilename.asStateFlow()

    private val _isImportingModel = MutableStateFlow(false)
    val isImportingModel: StateFlow<Boolean> = _isImportingModel.asStateFlow()

    private val _importProgress = MutableStateFlow(0f)
    val importProgress: StateFlow<Float> = _importProgress.asStateFlow()

    private val _importStatusMsg = MutableStateFlow("")
    val importStatusMsg: StateFlow<String> = _importStatusMsg.asStateFlow()

    private val _importFilename = MutableStateFlow<String?>(null)
    val importFilename: StateFlow<String?> = _importFilename.asStateFlow()

    private val _largeModelWarning = MutableStateFlow<LargeModelWarning?>(null)
    val largeModelWarning: StateFlow<LargeModelWarning?> = _largeModelWarning.asStateFlow()

    // ── Hardware Settings ────────────────────────────────────────
    private val _backendType = MutableStateFlow(storage.backendType)
    val backendType: StateFlow<String> = _backendType.asStateFlow()

    private val _gpuLayers = MutableStateFlow(storage.gpuLayers)
    val gpuLayers: StateFlow<Int> = _gpuLayers.asStateFlow()

    // ── Snackbar / One-shot Events ───────────────────────────────
    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    // Exposed service flows
    val catalog = modelManager.catalog
    val downloadedModels = modelManager.downloadedModels
    val activeDownloads = modelManager.activeDownloads
    val isModelLoaded = llmService.isLoaded
    val isLoadingModel = llmService.isLoadingModel
    val llmLoadingProgress = llmService.loadingProgress
    val llmLoadingStatusMsg = llmService.loadingStatusMsg
    val llmIsGenerating = llmService.isGenerating
    val tokensPerSecond = llmService.tokensPerSecond
    val lastGenerationSpeed = llmService.lastGenerationSpeed
    val logs = logService.logs
    val apiIsRunning = apiServer.isRunning
    val apiIsStarting = apiServer.isStarting
    val apiErrorMessage = apiServer.errorMessage
    val apiPort = apiServer.port
    val apiAllInterfaces = apiServer.allInterfaces

    private var generationJob: Job? = null
    private var pulseJob: Job? = null
    @Volatile private var importCancelled = false

    private val pulseMessages = listOf(
        "System is caching the file. Please wait...",
        "Android is preparing the model...",
        "Almost there, checking file integrity...",
        "Allocating temporary space...",
        "Wrapping up system preparation..."
    )

    val activeChat: ChatModel?
        get() = _activeChatId.value?.let { id -> _chats.value.firstOrNull { it.id == id } }

    fun initializeApp() {
        if (_isInitialized.value) return
        viewModelScope.launch {
            try {
                logService.init()
                _splashStatus.value = "Setting up storage..."
                logService.info("Initializing storage...", source = "Splash")
                _chats.value = storage.loadAllChats()
                _temperature.value = storage.defaultTemperature
                _systemPrompt.value = storage.globalSystemPrompt

                _splashStatus.value = "Loading model catalog..."
                logService.info("Loading model catalog...", source = "Splash")
                modelManager.init()

                _splashStatus.value = "Preparing AI engine..."
                logService.info("Preparing AI engine...", source = "Splash")
                llmService.init()

                _splashStatus.value = "Preparing local API..."
                logService.info("Preparing local API...", source = "Splash")
                apiServer.init()

                _splashStatus.value = "Setting up background services..."
                logService.info("Setting up background services...", source = "Splash")
                wakeLockService.init()

                _splashStatus.value = "Ready!"
                logService.info("All services initialized successfully", source = "Splash")
                delay(450)
                _isInitialized.value = true
            } catch (e: Exception) {
                _splashStatus.value = "Error: ${e.message}"
                logService.error("Init failed: ${e.message}", source = "Splash")
            }
        }
    }

    fun shouldPromptBatteryOpt(): Boolean = !storage.batteryOptPrompted
    fun markBatteryOptPrompted() {
        storage.batteryOptPrompted = true
    }

    // ── Theme ────────────────────────────────────────────────────

    fun toggleTheme() {
        val next = !_isDarkMode.value
        _isDarkMode.value = next
        storage.isDarkMode = next
    }

    // ── Chat Actions ─────────────────────────────────────────────

    fun newChat() {
        val chat = ChatModel(
            id = System.currentTimeMillis().toString(),
            systemPrompt = _systemPrompt.value
        )
        _chats.update { listOf(chat) + it }
        storage.saveAllChats(_chats.value)
        _activeChatId.value = chat.id
    }

    fun switchChat(id: String) {
        _activeChatId.value = id
        val chat = _chats.value.firstOrNull { it.id == id }
        if (chat != null) {
            _systemPrompt.value = chat.systemPrompt
        }
    }

    fun deleteChat(id: String) {
        _chats.update { list -> list.filterNot { it.id == id } }
        storage.saveAllChats(_chats.value)
        if (_activeChatId.value == id) {
            _activeChatId.value = _chats.value.firstOrNull()?.id
        }
    }

    fun deleteAllChats() {
        _chats.value = emptyList()
        _activeChatId.value = null
        storage.deleteAllChats()
        emitSnackbar("All chats deleted.")
    }

    fun sendMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || _isGenerating.value) return

        var chatId = _activeChatId.value
        if (chatId == null || _chats.value.none { it.id == chatId }) {
            newChat()
            chatId = _activeChatId.value ?: return
        }

        val userMsg = MessageModel(role = MessageRole.USER, content = text)
        val modelFilename = _selectedModelFilename.value

        var targetChat: ChatModel? = null
        _chats.update { list ->
            list.map { c ->
                if (c.id == chatId) {
                    val updated = c.copy(
                        messages = c.messages + userMsg,
                        modelId = if (c.modelId.isEmpty() && !modelFilename.isNullOrEmpty()) modelFilename else c.modelId,
                        updatedAtMillis = System.currentTimeMillis()
                    ).withAutoTitle()
                    targetChat = updated
                    updated
                } else c
            }.sortedByDescending { it.updatedAtMillis }
        }
        storage.saveAllChats(_chats.value)

        val currentChat = targetChat ?: return
        val history = currentChat.messages
            .filterNot { it.isSystem }
            .map { it.toLlamaMessage() }
        val promptToUse = currentChat.systemPrompt.ifEmpty { _systemPrompt.value }

        val aiPlaceholder = MessageModel(role = MessageRole.ASSISTANT, content = "")
        _chats.update { list ->
            list.map { c ->
                if (c.id == chatId) c.copy(messages = c.messages + aiPlaceholder) else c
            }
        }
        _isGenerating.value = true

        generationJob = viewModelScope.launch {
            val accumulated = StringBuilder()
            try {
                llmService.generate(
                    messages = history,
                    systemPrompt = promptToUse,
                    temperature = _temperature.value
                ).collect { token ->
                    accumulated.append(token)
                    updateLastAssistantMessage(chatId, accumulated.toString())
                }
            } catch (e: Exception) {
                if (accumulated.isEmpty()) {
                    accumulated.append("⚠ Error: ${e.message}")
                    updateLastAssistantMessage(chatId, accumulated.toString())
                }
            } finally {
                val cleaned = com.example.portableai.service.LlmService.cleanResponse(accumulated.toString())
                updateLastAssistantMessage(chatId, cleaned)
                _isGenerating.value = false
                storage.saveAllChats(_chats.value)
            }
        }
    }

    private fun updateLastAssistantMessage(chatId: String, content: String) {
        _chats.update { list ->
            list.map { c ->
                if (c.id == chatId && c.messages.isNotEmpty()) {
                    val msgs = c.messages.toMutableList()
                    val last = msgs.last()
                    if (last.isAssistant) {
                        msgs[msgs.lastIndex] = last.copy(content = content)
                    }
                    c.copy(messages = msgs, updatedAtMillis = System.currentTimeMillis())
                } else c
            }
        }
    }

    fun stopGeneration() {
        generationJob?.cancel()
        generationJob = null
        llmService.stopGeneration()
        _isGenerating.value = false
    }

    fun setGlobalSystemPrompt(prompt: String) {
        _systemPrompt.value = prompt
        storage.globalSystemPrompt = prompt
    }

    fun clearGlobalSystemPrompt() {
        _systemPrompt.value = ""
        storage.globalSystemPrompt = ""
        emitSnackbar("Global system prompt removed.")
    }

    fun updateTemperature(temp: Float) {
        _temperature.value = temp
        storage.defaultTemperature = temp
    }

    // ── Hardware Settings ────────────────────────────────────────

    fun applyAutoHardwareConfig() {
        val (backend, layers, reason) = detectBestHardwareConfig()
        _backendType.value = backend
        _gpuLayers.value = layers
        storage.backendType = backend
        storage.gpuLayers = layers
        emitSnackbar(reason)
    }

    fun setBackendType(backend: String) {
        _backendType.value = backend
        storage.backendType = backend
        if (backend == "cpu") {
            _gpuLayers.value = 0
            storage.gpuLayers = 0
        } else if (_gpuLayers.value == 0) {
            _gpuLayers.value = 33
            storage.gpuLayers = 33
        }
    }

    fun setGpuLayers(layers: Int) {
        _gpuLayers.value = layers.coerceIn(0, 99)
        storage.gpuLayers = _gpuLayers.value
    }

    fun detectBestHardwareConfig(): Triple<String, Int, String> {
        val cores = Runtime.getRuntime().availableProcessors()
        return when {
            cores >= 8 -> Triple(
                "opencl",
                33,
                "OpenCL GPU — best for high-end SoC ($cores cores detected)"
            )
            cores >= 6 -> Triple(
                "cpu",
                0,
                "CPU mode — safe for mid-range devices ($cores cores)"
            )
            else -> Triple(
                "cpu",
                0,
                "CPU mode — optimized for lower-end devices ($cores cores)"
            )
        }
    }

    // ── Model Actions ────────────────────────────────────────────

    fun dismissLargeModelWarning() {
        _largeModelWarning.value = null
    }

    private fun confirmIfLarge(sizeGb: Double, action: () -> Unit) {
        if (sizeGb >= 3.5) {
            _largeModelWarning.value = LargeModelWarning(sizeGb = sizeGb, onConfirm = {
                _largeModelWarning.value = null
                action()
            })
        } else {
            action()
        }
    }

    fun getModelInfo(filename: String): AiModelInfo? {
        return catalog.value.firstOrNull { it.filename == filename }
    }

    fun downloadModel(model: AiModelInfo) {
        confirmIfLarge(model.sizeGb) {
            viewModelScope.launch {
                logService.info("Starting download: ${model.name} (${model.sizeGb} GB)", source = "Download")
                try {
                    modelManager.downloadModel(model)
                    logService.info("Download complete: ${model.name}", source = "Download")
                    emitSnackbar("${model.name} is ready!")
                } catch (e: Exception) {
                    logService.error("Download failed: ${model.name} — ${e.message}", source = "Download")
                    emitSnackbar("Download failed: ${e.message}")
                }
            }
        }
    }

    fun cancelDownload(filename: String) {
        modelManager.cancelDownload(filename)
    }

    fun deleteModel(filename: String) {
        viewModelScope.launch {
            modelManager.deleteModel(filename)
            if (_selectedModelFilename.value == filename) {
                llmService.unloadModel()
                _selectedModelFilename.value = null
            }
        }
    }

    fun deleteCustomModel(model: AiModelInfo) {
        viewModelScope.launch {
            modelManager.deleteModel(model.filename)
            modelManager.removeCustomModel(model.id)
            if (_selectedModelFilename.value == model.filename) {
                llmService.unloadModel()
                _selectedModelFilename.value = null
            }
            emitSnackbar("${model.name} removed from library.")
        }
    }

    fun loadModel(filename: String) {
        val path = modelManager.getModelPathByFilename(filename)
        val file = java.io.File(path)
        val sizeGb = if (file.exists()) file.length() / (1024.0 * 1024.0 * 1024.0) else 0.0

        confirmIfLarge(sizeGb) {
            viewModelScope.launch {
                if (llmService.isLoadingModel.value) {
                    cancelLoadModel()
                    delay(200)
                }
                _loadingModelFilename.value = filename
                try {
                    llmService.loadModel(path)
                    if (llmService.isLoaded.value) {
                        _selectedModelFilename.value = filename
                        storage.lastModelId = filename
                    }
                } catch (e: Exception) {
                    emitSnackbar("Load failed: ${e.message}")
                } finally {
                    _loadingModelFilename.value = null
                }
            }
        }
    }

    fun cancelLoadModel() {
        llmService.cancelLoading()
        _loadingModelFilename.value = null
    }

    fun unloadCurrentModel() {
        viewModelScope.launch {
            llmService.unloadModel()
        }
    }

    fun importModelFromUri(uri: Uri) {
        val sizeGb = modelManager.getFileSizeGb(uri)
        confirmIfLarge(sizeGb) {
            viewModelScope.launch {
                importCancelled = false
                _isImportingModel.value = true
                _importProgress.value = 0f
                _importFilename.value = modelManager.getDisplayName(uri)
                startCachingPulse()
                try {
                    val result = modelManager.importModelFromUri(
                        uri = uri,
                        onProgress = { progress, fname, msg ->
                            stopCachingPulse()
                            _importProgress.value = progress
                            _importFilename.value = fname
                            _importStatusMsg.value = msg
                        },
                        isCancelled = { importCancelled }
                    )
                    if (!importCancelled && result != null) {
                        emitSnackbar("Model imported successfully!")
                    }
                } catch (e: Exception) {
                    emitSnackbar("Import error: ${e.message}")
                } finally {
                    stopCachingPulse()
                    _isImportingModel.value = false
                    _importProgress.value = 0f
                    _importStatusMsg.value = ""
                    _importFilename.value = null
                }
            }
        }
    }

    fun importFromDirectoryUri(treeUri: Uri) {
        viewModelScope.launch {
            importCancelled = false
            _isImportingModel.value = true
            _importProgress.value = 0f
            _importFilename.value = "Scanning folder..."
            _importStatusMsg.value = "Looking for .gguf files..."
            try {
                val count = modelManager.importFromDirectoryUri(
                    treeUri = treeUri,
                    onProgress = { progress, fname, msg ->
                        _importProgress.value = progress
                        _importFilename.value = fname
                        _importStatusMsg.value = msg
                    },
                    isCancelled = { importCancelled }
                )
                if (!importCancelled) {
                    if (count == 0) {
                        emitSnackbar("No .gguf files found in that directory.")
                    } else {
                        emitSnackbar("$count model(s) imported!")
                    }
                }
            } catch (e: Exception) {
                emitSnackbar("Import error: ${e.message}")
            } finally {
                _isImportingModel.value = false
                _importProgress.value = 0f
                _importStatusMsg.value = ""
                _importFilename.value = null
            }
        }
    }

    fun cancelImport() {
        importCancelled = true
        stopCachingPulse()
        _isImportingModel.value = false
        _importProgress.value = 0f
        _importStatusMsg.value = ""
        _importFilename.value = null
    }

    private fun startCachingPulse() {
        stopCachingPulse()
        pulseJob = viewModelScope.launch {
            var idx = 0
            while (_isImportingModel.value && _importProgress.value <= 0f) {
                _importStatusMsg.value = pulseMessages[idx % pulseMessages.size]
                idx++
                delay(4000)
            }
        }
    }

    private fun stopCachingPulse() {
        pulseJob?.cancel()
        pulseJob = null
    }

    fun addCustomUrlModel(name: String, url: String) {
        viewModelScope.launch {
            try {
                val model = modelManager.probeAndAddCustomUrlModel(name, url)
                val sizeStr = if (model.sizeGb > 0) " (${model.sizeGb} GB)" else ""
                emitSnackbar("${model.name}$sizeStr added to your library!")
            } catch (e: Exception) {
                emitSnackbar("Failed to add URL: ${e.message}")
            }
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            try {
                val cleared = modelManager.clearTemporaryCache()
                val formatted = com.example.portableai.data.model.DownloadState.formatBytes(cleared.toDouble())
                emitSnackbar("Cache cleared ($formatted freed).")
            } catch (e: Exception) {
                emitSnackbar("Clear failed: ${e.message}")
            }
        }
    }

    // ── Local API Server ─────────────────────────────────────────

    fun toggleApiServer(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) apiServer.start() else apiServer.stop()
        }
    }

    fun setApiAllInterfaces(enabled: Boolean) {
        viewModelScope.launch {
            apiServer.setAllInterfaces(enabled)
        }
    }

    fun setApiPort(nextPort: Int) {
        if (nextPort !in 1024..65535) {
            emitSnackbar("Choose a port from 1024 to 65535.")
            return
        }
        viewModelScope.launch {
            apiServer.setPort(nextPort)
            emitSnackbar("Base URL is ${apiServer.baseUrl}")
        }
    }

    suspend fun getDeviceIp(): String? = apiServer.getDeviceIp()

    // ── Logs ─────────────────────────────────────────────────────

    fun exportLogs(): String = logService.exportAll()

    fun clearLogs() {
        logService.clear()
        emitSnackbar("All logs cleared.")
    }

    fun emitSnackbar(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    class Factory(private val container: ServiceContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(container) as T
        }
    }
}

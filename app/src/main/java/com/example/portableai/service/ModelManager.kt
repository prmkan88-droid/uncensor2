package com.example.portableai.service

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import com.example.portableai.data.AppStorage
import com.example.portableai.data.model.AiModelInfo
import com.example.portableai.data.model.DownloadState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.ceil
import kotlin.math.round

class ModelManager(
    private val context: Context,
    private val storage: AppStorage,
    private val wakeLockService: WakeLockService,
    private val logService: LogService
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val _catalog = MutableStateFlow<List<AiModelInfo>>(emptyList())
    val catalog: StateFlow<List<AiModelInfo>> = _catalog.asStateFlow()

    private val _downloadedModels = MutableStateFlow<List<String>>(emptyList())
    val downloadedModels: StateFlow<List<String>> = _downloadedModels.asStateFlow()

    private val _activeDownloads = MutableStateFlow<Map<String, DownloadState>>(emptyMap())
    val activeDownloads: StateFlow<Map<String, DownloadState>> = _activeDownloads.asStateFlow()

    private val activeConnections = ConcurrentHashMap<String, HttpURLConnection>()
    private val cancelledDownloads = ConcurrentHashMap.newKeySet<String>()

    val modelsDirFile: File by lazy {
        File(context.filesDir, "PortableAI/models").apply { mkdirs() }
    }

    val modelsDir: String get() = modelsDirFile.absolutePath

    suspend fun init() = withContext(Dispatchers.IO) {
        modelsDirFile.mkdirs()
        loadCatalog()
        scanDownloaded()
    }

    private fun loadCatalog() {
        val loaded = mutableListOf<AiModelInfo>()
        try {
            val jsonStr = context.assets.open("models_catalog.json").bufferedReader().use { it.readText() }
            loaded.addAll(json.decodeFromString<List<AiModelInfo>>(jsonStr))
        } catch (e: Exception) {
            logService.error("Failed to load models_catalog.json: ${e.message}", source = "Models")
        }

        val customModels = storage.loadCustomModels()
        for (model in customModels) {
            if (loaded.none { it.id == model.id }) {
                loaded.add(model)
            }
        }
        _catalog.value = loaded
    }

    suspend fun scanDownloaded() = withContext(Dispatchers.IO) {
        if (!modelsDirFile.exists()) {
            _downloadedModels.value = emptyList()
            return@withContext
        }
        val files = modelsDirFile.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".gguf", ignoreCase = true) }
            ?.map { it.name }
            ?.sorted()
            ?: emptyList()
        _downloadedModels.value = files
    }

    fun getModelPath(model: AiModelInfo): String = File(modelsDirFile, model.filename).absolutePath
    fun getModelPathByFilename(filename: String): String = File(modelsDirFile, filename).absolutePath
    fun isModelDownloaded(model: AiModelInfo): Boolean = _downloadedModels.value.contains(model.filename)
    fun isDownloading(filename: String): Boolean = _activeDownloads.value[filename]?.isActive == true
    fun getDownloadState(filename: String): DownloadState? = _activeDownloads.value[filename]

    suspend fun downloadModel(model: AiModelInfo) = withContext(Dispatchers.IO) {
        if (isDownloading(model.filename)) return@withContext

        cancelledDownloads.remove(model.filename)
        val estimatedTotal = (model.sizeGb * 1024.0 * 1024.0 * 1024.0).toLong()
        _activeDownloads.update { current ->
            current + (model.filename to DownloadState(
                filename = model.filename,
                totalBytes = estimatedTotal
            ))
        }

        wakeLockService.enableForDownload(model.name)

        val destFile = File(modelsDirFile, model.filename)
        val partFile = File(modelsDirFile, "${model.filename}.part")

        var connection: HttpURLConnection? = null
        try {
            var existingBytes = if (partFile.exists()) partFile.length() else 0L
            connection = openFollowingRedirects(model.url, existingBytes)
            activeConnections[model.filename] = connection

            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK && existingBytes > 0L) {
                // Server ignored Range header; restart cleanly.
                existingBytes = 0L
            } else if (responseCode != HttpURLConnection.HTTP_OK && responseCode != HttpURLConnection.HTTP_PARTIAL) {
                throw IllegalStateException("HTTP $responseCode while downloading ${model.name}")
            }

            val contentLength = connection.contentLengthLong.coerceAtLeast(0L)
            val totalBytes = when {
                contentLength > 0L -> existingBytes + contentLength
                estimatedTotal > 0L -> estimatedTotal
                else -> 0L
            }

            _activeDownloads.update { current ->
                val state = current[model.filename] ?: return@update current
                current + (model.filename to state.copy(
                    totalBytes = totalBytes,
                    receivedBytes = existingBytes
                ))
            }

            var receivedBytes = existingBytes
            var lastCheckMillis = System.currentTimeMillis()
            var lastCheckBytes = existingBytes
            val buffer = ByteArray(64 * 1024)

            connection.inputStream.use { input ->
                FileOutputStream(partFile, existingBytes > 0L).use { output ->
                    while (true) {
                        if (cancelledDownloads.contains(model.filename)) break
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        receivedBytes += read

                        val now = System.currentTimeMillis()
                        val elapsedMs = now - lastCheckMillis
                        if (elapsedMs >= 500L) {
                            val bytesDelta = receivedBytes - lastCheckBytes
                            val speed = bytesDelta / (elapsedMs / 1000.0)
                            lastCheckMillis = now
                            lastCheckBytes = receivedBytes

                            _activeDownloads.update { current ->
                                val state = current[model.filename] ?: return@update current
                                current + (model.filename to state.copy(
                                    receivedBytes = receivedBytes,
                                    speedBytesPerSec = speed
                                ))
                            }

                            if (totalBytes > 0L) {
                                val progress = (receivedBytes.toDouble() / totalBytes.toDouble()).toFloat()
                                val speedMb = String.format(java.util.Locale.US, "%.1f MB/s", speed / (1024.0 * 1024.0))
                                wakeLockService.updateDownloadProgress(model.name, progress, speedMb)
                            }
                        }
                    }
                    output.flush()
                }
            }

            if (!cancelledDownloads.contains(model.filename)) {
                if (destFile.exists()) destFile.delete()
                if (!partFile.renameTo(destFile)) {
                    partFile.copyTo(destFile, overwrite = true)
                    partFile.delete()
                }
                _downloadedModels.update { list ->
                    if (list.contains(model.filename)) list else (list + model.filename).sorted()
                }
            }
        } catch (e: Exception) {
            if (cancelledDownloads.contains(model.filename)) {
                // Swallow cancel exception
                return@withContext
            }
            if (e is CancellationException) throw e
            throw e
        } finally {
            connection?.disconnect()
            activeConnections.remove(model.filename)
            cancelledDownloads.remove(model.filename)
            _activeDownloads.update { it - model.filename }
            if (_activeDownloads.value.isEmpty()) {
                wakeLockService.disable()
            }
        }
    }

    private fun openFollowingRedirects(initialUrl: String, rangeStart: Long): HttpURLConnection {
        var currentUrl = initialUrl
        var redirects = 0
        while (redirects < 10) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 20_000
                readTimeout = 30_000
                requestMethod = "GET"
                if (rangeStart > 0L) {
                    setRequestProperty("Range", "bytes=$rangeStart-")
                }
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) throw IllegalStateException("Redirect missing Location header")
                currentUrl = URL(URL(currentUrl), location).toString()
                redirects++
            } else {
                return conn
            }
        }
        throw IllegalStateException("Too many HTTP redirects")
    }

    fun cancelDownload(filename: String) {
        cancelledDownloads.add(filename)
        activeConnections.remove(filename)?.disconnect()
        _activeDownloads.update { it - filename }
    }

    suspend fun deleteModel(filename: String) = withContext(Dispatchers.IO) {
        val file = File(modelsDirFile, filename)
        if (file.exists()) file.delete()
        val partFile = File(modelsDirFile, "$filename.part")
        if (partFile.exists()) partFile.delete()
        _downloadedModels.update { it - filename }
    }

    fun addCustomModel(model: AiModelInfo) {
        _catalog.update { current ->
            if (current.any { it.id == model.id }) current else current + model
        }
        persistCustomModels()
    }

    fun removeCustomModel(id: String) {
        _catalog.update { current -> current.filterNot { it.id == id } }
        persistCustomModels()
    }

    private fun persistCustomModels() {
        val customs = _catalog.value.filter { it.isCustom }
        storage.saveCustomModels(customs)
    }

    suspend fun importModelFromUri(
        uri: Uri,
        onProgress: (Float, String, String) -> Unit,
        isCancelled: () -> Boolean
    ): AiModelInfo? = withContext(Dispatchers.IO) {
        val (displayName, reportedSize) = queryFileMeta(uri)
        val safeName = sanitizeFilename(displayName)
        if (!safeName.endsWith(".gguf", ignoreCase = true)) {
            throw IllegalArgumentException("Please select a .gguf model file.")
        }

        val destFile = File(modelsDirFile, safeName)
        val partFile = File(modelsDirFile, "$safeName.part")
        var copied = 0L

        onProgress(0f, safeName, "Copying to models folder...")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(partFile).use { output ->
                val buffer = ByteArray(128 * 1024)
                while (true) {
                    if (isCancelled()) {
                        partFile.delete()
                        return@withContext null
                    }
                    val read = input.read(buffer)
                    if (read == -1) break
                    output.write(buffer, 0, read)
                    copied += read
                    val progress = if (reportedSize > 0L) {
                        (copied.toDouble() / reportedSize.toDouble()).coerceIn(0.0, 1.0).toFloat()
                    } else 0f
                    onProgress(progress, safeName, "Importing ${DownloadState.formatBytes(copied.toDouble())}...")
                }
                output.flush()
            }
        } ?: throw IllegalStateException("Unable to read selected file.")

        if (destFile.exists()) destFile.delete()
        if (!partFile.renameTo(destFile)) {
            partFile.copyTo(destFile, overwrite = true)
            partFile.delete()
        }

        _downloadedModels.update { list ->
            if (list.contains(safeName)) list else (list + safeName).sorted()
        }

        val sizeGb = round((destFile.length() / (1024.0 * 1024.0 * 1024.0)) * 100.0) / 100.0
        val existing = _catalog.value.firstOrNull { it.filename == safeName }
        if (existing != null) return@withContext existing

        val customModel = AiModelInfo(
            id = "custom_${System.currentTimeMillis()}",
            name = safeName.removeSuffix(".gguf"),
            filename = safeName,
            url = "local",
            sizeGb = sizeGb,
            minRamGb = 0,
            label = "CUSTOM",
            badge = "LOCAL",
            systemPrompt = "You are a helpful AI assistant."
        )
        addCustomModel(customModel)
        customModel
    }

    suspend fun importFromDirectoryUri(
        treeUri: Uri,
        onProgress: (Float, String, String) -> Unit,
        isCancelled: () -> Boolean
    ): Int = withContext(Dispatchers.IO) {
        val rootDoc = DocumentFile.fromTreeUri(context, treeUri)
            ?: throw IllegalStateException("Unable to access selected folder.")

        val ggufFiles = mutableListOf<DocumentFile>()
        fun collect(dir: DocumentFile) {
            for (doc in dir.listFiles()) {
                if (doc.isDirectory) {
                    collect(doc)
                } else if (doc.isFile && doc.name?.endsWith(".gguf", ignoreCase = true) == true) {
                    ggufFiles.add(doc)
                }
            }
        }
        collect(rootDoc)
        if (ggufFiles.isEmpty()) return@withContext 0

        var imported = 0
        ggufFiles.forEachIndexed { index, doc ->
            if (isCancelled()) return@withContext imported
            val name = doc.name ?: return@forEachIndexed
            onProgress(0f, name, "Importing ${index + 1} of ${ggufFiles.size}...")
            val result = importModelFromUri(
                uri = doc.uri,
                onProgress = { p, fname, _ ->
                    onProgress(p, fname, "Importing ${index + 1} of ${ggufFiles.size}...")
                },
                isCancelled = isCancelled
            )
            if (result != null) imported++
        }
        imported
    }

    suspend fun probeAndAddCustomUrlModel(name: String, url: String): AiModelInfo = withContext(Dispatchers.IO) {
        val parsed = URL(url)
        val pathLast = parsed.path.substringAfterLast('/').takeIf { it.isNotBlank() } ?: ""
        val filename = if (pathLast.endsWith(".gguf", ignoreCase = true)) {
            sanitizeFilename(pathLast)
        } else {
            "${name.lowercase().replace(Regex("[^a-z0-9]"), "_")}.gguf"
        }

        var sizeGb = 0.0
        try {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                instanceFollowRedirects = true
                connectTimeout = 10_000
                readTimeout = 10_000
            }
            val length = conn.contentLengthLong
            conn.disconnect()
            if (length > 0L) {
                sizeGb = round((length / (1024.0 * 1024.0 * 1024.0)) * 100.0) / 100.0
            }
        } catch (_: Exception) {
            // HEAD failed — keep size unknown (0.0)
        }

        var minRam = 4
        if (sizeGb > 0.0) {
            minRam = ceil((sizeGb * 1.2) / 2.0).toInt() * 2
            if (minRam < 4) minRam = 4
        }

        val model = AiModelInfo(
            id = "custom_${System.currentTimeMillis()}",
            name = name,
            filename = filename,
            url = url,
            sizeGb = sizeGb,
            minRamGb = minRam,
            label = "CUSTOM",
            badge = "USER ADDED",
            systemPrompt = ""
        )
        addCustomModel(model)
        model
    }

    suspend fun clearTemporaryCache(): Long = withContext(Dispatchers.IO) {
        var cleared = 0L
        context.cacheDir?.walkBottomUp()?.forEach { file ->
            if (file != context.cacheDir) {
                val len = if (file.isFile) file.length() else 0L
                if (file.delete()) cleared += len
            }
        }
        modelsDirFile.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".part") && !isDownloading(it.name.removeSuffix(".part")) }
            ?.forEach { file ->
                val len = file.length()
                if (file.delete()) cleared += len
            }
        cleared
    }

    fun getFileSizeGb(uri: Uri): Double {
        val (_, size) = queryFileMeta(uri)
        return size / (1024.0 * 1024.0 * 1024.0)
    }

    fun getDisplayName(uri: Uri): String = queryFileMeta(uri).first

    private fun queryFileMeta(uri: Uri): Pair<String, Long> {
        var name = uri.lastPathSegment?.substringAfterLast('/') ?: "model.gguf"
        var size = -1L
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) name = cursor.getString(nameIdx)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                }
            }
        return name to size
    }

    private fun sanitizeFilename(raw: String): String {
        return raw.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .ifBlank { "model.gguf" }
    }
}

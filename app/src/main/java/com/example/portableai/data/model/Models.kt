package com.example.portableai.data.model

import kotlinx.serialization.Serializable
import java.util.Locale

@Serializable
data class AiModelInfo(
    val id: String,
    val name: String,
    val filename: String,
    val url: String,
    val sizeGb: Double,
    val minRamGb: Int,
    val label: String = "STANDARD",
    val badge: String = "",
    val systemPrompt: String = "",
    val recommended: Boolean = false
) {
    val isUncensored: Boolean get() = label == "UNCENSORED"
    val isStandard: Boolean get() = label == "STANDARD"
    val isCustom: Boolean get() = label == "CUSTOM"
}

@Serializable
enum class MessageRole(val apiName: String) {
    USER("user"),
    ASSISTANT("assistant"),
    SYSTEM("system")
}

@Serializable
data class MessageModel(
    val role: MessageRole,
    val content: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val imageBase64: String? = null,
    val imageMimeType: String? = null
) {
    val isUser: Boolean get() = role == MessageRole.USER
    val isAssistant: Boolean get() = role == MessageRole.ASSISTANT
    val isSystem: Boolean get() = role == MessageRole.SYSTEM

    fun toLlamaMessage(): Map<String, String> = mapOf(
        "role" to role.apiName,
        "content" to content
    )
}

@Serializable
data class ChatModel(
    val id: String,
    val title: String = "New Chat",
    val modelId: String = "",
    val systemPrompt: String = "",
    val messages: List<MessageModel> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun withAutoTitle(): ChatModel {
        if (title != "New Chat") return this
        val firstUserMsg = messages.firstOrNull { it.isUser } ?: return this
        val raw = firstUserMsg.content.trim()
        if (raw.isEmpty()) return this
        val nextTitle = if (raw.length > 40) "${raw.take(40)}…" else raw
        return copy(title = nextTitle)
    }
}

data class DownloadState(
    val filename: String,
    val totalBytes: Long,
    val receivedBytes: Long = 0L,
    val speedBytesPerSec: Double = 0.0,
    val startedAtMillis: Long = System.currentTimeMillis(),
    val isActive: Boolean = true,
    val isCancelled: Boolean = false
) {
    val progress: Float
        get() = if (totalBytes > 0) {
            (receivedBytes.toDouble() / totalBytes.toDouble()).coerceIn(0.0, 1.0).toFloat()
        } else 0f

    val percent: Double get() = progress * 100.0
    val downloadedStr: String get() = formatBytes(receivedBytes.toDouble())
    val totalStr: String get() = formatBytes(totalBytes.toDouble())
    val remainingStr: String get() = formatBytes((totalBytes - receivedBytes).coerceAtLeast(0L).toDouble())
    val speedStr: String get() = "${formatBytes(speedBytesPerSec)}/s"

    val etaSeconds: Long
        get() {
            if (speedBytesPerSec <= 0.0) return 0L
            val remaining = (totalBytes - receivedBytes).coerceAtLeast(0L).toDouble()
            return kotlin.math.ceil(remaining / speedBytesPerSec).toLong()
        }

    val etaStr: String
        get() {
            val totalSec = etaSeconds
            val hours = totalSec / 3600
            val minutes = (totalSec % 3600) / 60
            val seconds = totalSec % 60
            return when {
                hours > 0 -> "${hours}h ${minutes}m"
                minutes > 0 -> "${minutes}m ${seconds}s"
                else -> "${seconds}s"
            }
        }

    companion object {
        fun formatBytes(bytes: Double): String {
            if (bytes <= 0.0) return "0 B"
            if (bytes < 1024.0) return String.format(Locale.US, "%.0f B", bytes)
            if (bytes < 1024.0 * 1024.0) return String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            if (bytes < 1024.0 * 1024.0 * 1024.0) {
                return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
            }
            return String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
        }
    }
}

enum class LogLevel {
    INFO,
    WARN,
    ERROR
}

data class LogEntry(
    val timestampMillis: Long = System.currentTimeMillis(),
    val level: LogLevel,
    val message: String,
    val source: String? = null
) {
    fun formattedTime(): String {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = timestampMillis }
        return String.format(
            Locale.US,
            "%02d:%02d:%02d",
            cal.get(java.util.Calendar.HOUR_OF_DAY),
            cal.get(java.util.Calendar.MINUTE),
            cal.get(java.util.Calendar.SECOND)
        )
    }

    val formatted: String
        get() {
            val src = if (source != null) " ($source)" else ""
            return "[${formattedTime()}] [${level.name}]$src $message"
        }
}

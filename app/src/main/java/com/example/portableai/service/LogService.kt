package com.example.portableai.service

import com.example.portableai.data.model.LogEntry
import com.example.portableai.data.model.LogLevel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.Instant

class LogService {
    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logs: StateFlow<List<LogEntry>> = _logs.asStateFlow()

    fun init() {
        if (_logs.value.isEmpty()) {
            info("App started", source = "System")
        }
    }

    fun info(message: String, source: String? = null) = add(LogLevel.INFO, message, source)
    fun warn(message: String, source: String? = null) = add(LogLevel.WARN, message, source)
    fun error(message: String, source: String? = null) = add(LogLevel.ERROR, message, source)

    private fun add(level: LogLevel, message: String, source: String?) {
        val entry = LogEntry(
            timestampMillis = System.currentTimeMillis(),
            level = level,
            message = message,
            source = source
        )
        _logs.update { current ->
            val updated = current + entry
            if (updated.size > MAX_LOGS) updated.drop(updated.size - MAX_LOGS) else updated
        }
    }

    fun exportAll(): String {
        val snapshot = _logs.value
        return buildString {
            appendLine("=== Portable AI Logs ===")
            appendLine("Exported: ${Instant.now()}")
            appendLine("Total entries: ${snapshot.size}")
            appendLine()
            for (entry in snapshot) {
                appendLine(entry.formatted)
            }
        }
    }

    fun clear() {
        _logs.value = emptyList()
    }

    companion object {
        const val MAX_LOGS = 1000
    }
}

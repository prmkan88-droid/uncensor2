package com.example.portableai.service

import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class WakeLockService(private val context: Context) {
    private val _isWakeLockActive = MutableStateFlow(false)
    val isWakeLockActive: StateFlow<Boolean> = _isWakeLockActive.asStateFlow()

    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    fun init() {
        LocalAiForegroundService.ensureChannel(context)
    }

    fun enableForDownload(modelName: String = "model") {
        acquireLocks()
        startForeground(
            title = "Downloading $modelName",
            text = "Download in progress — keep the app open",
            progress = 0
        )
    }

    fun updateDownloadProgress(modelName: String, progress: Float, speedText: String?) {
        val pct = (progress * 100f).toInt().coerceIn(0, 100)
        val suffix = if (!speedText.isNullOrBlank()) " • $speedText" else ""
        try {
            val intent = Intent(context, LocalAiForegroundService::class.java).apply {
                action = LocalAiForegroundService.ACTION_UPDATE
                putExtra(LocalAiForegroundService.EXTRA_TITLE, "Downloading $modelName — $pct%")
                putExtra(LocalAiForegroundService.EXTRA_TEXT, "Download in progress$suffix")
                putExtra(LocalAiForegroundService.EXTRA_PROGRESS, pct)
            }
            context.startService(intent)
        } catch (_: Exception) {
        }
    }

    fun enableForInference(modelName: String = "AI model") {
        acquireLocks()
        startForeground(
            title = "AI Model Active",
            text = "$modelName is loaded and ready",
            progress = -1
        )
    }

    fun disable() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {
        }
        wakeLock = null

        try {
            if (wifiLock?.isHeld == true) wifiLock?.release()
        } catch (_: Exception) {
        }
        wifiLock = null

        _isWakeLockActive.value = false

        try {
            val stopIntent = Intent(context, LocalAiForegroundService::class.java).apply {
                action = LocalAiForegroundService.ACTION_STOP
            }
            context.startService(stopIntent)
        } catch (_: Exception) {
        }
    }

    private fun acquireLocks() {
        try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            if (wakeLock == null) {
                wakeLock = pm.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "UncensoredLocalAI::BackgroundTask"
                )
            }
            if (wakeLock?.isHeld != true) {
                wakeLock?.acquire(4 * 60 * 60 * 1000L) // 4h cap
            }
        } catch (_: Exception) {
        }

        try {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            if (wifiLock == null) {
                val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                } else {
                    @Suppress("DEPRECATION")
                    WifiManager.WIFI_MODE_FULL_HIGH_PERF
                }
                wifiLock = wm.createWifiLock(mode, "UncensoredLocalAI::WifiTask")
            }
            if (wifiLock?.isHeld != true) {
                wifiLock?.acquire()
            }
        } catch (_: Exception) {
        }

        _isWakeLockActive.value = true
    }

    private fun startForeground(title: String, text: String, progress: Int) {
        try {
            val intent = Intent(context, LocalAiForegroundService::class.java).apply {
                action = LocalAiForegroundService.ACTION_START
                putExtra(LocalAiForegroundService.EXTRA_TITLE, title)
                putExtra(LocalAiForegroundService.EXTRA_TEXT, text)
                putExtra(LocalAiForegroundService.EXTRA_PROGRESS, progress)
            }
            ContextCompat.startForegroundService(context, intent)
        } catch (_: Exception) {
        }
    }
}

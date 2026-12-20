package com.example.portableai

import android.app.Application
import com.example.portableai.data.AppStorage
import com.example.portableai.service.LlmService
import com.example.portableai.service.LocalApiServerService
import com.example.portableai.service.LogService
import com.example.portableai.service.ModelManager
import com.example.portableai.service.WakeLockService

class ServiceContainer(app: Application) {
    val storage = AppStorage(app)
    val logService = LogService()
    val wakeLockService = WakeLockService(app)
    val llmService = LlmService(storage, wakeLockService, logService)
    val modelManager = ModelManager(app, storage, wakeLockService, logService)
    val localApiServerService = LocalApiServerService(llmService, storage, wakeLockService, logService)
}

class PortableAiApp : Application() {
    lateinit var container: ServiceContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = ServiceContainer(this)
    }
}

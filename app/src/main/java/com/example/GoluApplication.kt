package com.example

import android.app.Application
import com.example.data.ai.LocalAiCoordinator
import com.example.data.ai.LocalModelStorageManager
import com.example.data.entertainment.EntertainmentEngine
import com.example.data.local.GoluDatabase
import com.example.data.phone.AdvancedPhoneEngine
import com.example.data.phone.PhoneControlManager
import com.example.data.repository.GoluRepository
import com.example.data.studios.PdfStudioEngine
import com.example.data.studios.WhatsAppHelper
import com.example.data.system.DeviceTelemetryProvider
import com.example.data.system.FuturisticSoundEngine
import com.example.data.tools.PhotoStudioEngine
import com.example.data.tools.VideoStudioEngine
import com.example.data.tools.VoiceRecorderHelper
import com.example.data.voice.GoluVoiceManager

class AppContainer(application: Application) {
    private val database: GoluDatabase = GoluDatabase.getInstance(application)
    val repository: GoluRepository = GoluRepository(
        settingsDao = database.settingsDao(),
        memoryDao = database.memoryDao(),
        conversationDao = database.conversationDao(),
        activityLogDao = database.activityLogDao(),
        localModelDao = database.localModelDao(),
        productivityDao = database.productivityDao(),
        financeDao = database.financeDao(),
        studioDataDao = database.studioDataDao(),
        personalLifeDao = database.personalLifeDao(),
        novaExpansionDao = database.novaExpansionDao()
    )
    val telemetryProvider = DeviceTelemetryProvider(application)
    val soundEngine = FuturisticSoundEngine()
    val voiceManager = GoluVoiceManager(application)
    val modelStorageManager = LocalModelStorageManager(application)
    val aiCoordinator = LocalAiCoordinator()
    val phoneControl = PhoneControlManager(application)
    val advancedPhone = AdvancedPhoneEngine(application)
    val entertainment = EntertainmentEngine(application)
    val whatsAppHelper = WhatsAppHelper(application)
    val pdfStudio = PdfStudioEngine(application)
    val photoStudio = PhotoStudioEngine(application)
    val videoStudio = VideoStudioEngine(application)
    val voiceRecorder = VoiceRecorderHelper(application)
}

class GoluApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

package com.example.data.model

object GoluRoadmapCatalog {
    val phases: List<RoadmapPhase> = listOf(
        RoadmapPhase(
            phaseNumber = 1,
            title = "NOVA AI Dashboard & Core",
            status = PhaseStatus.COMPLETED,
            connectivity = "100% Offline",
            summary = "Animated holographic AI Orb, adaptive navigation, local database, live Android telemetry, and custom visual themes.",
            items = listOf(
                "Holographic animated AI Orb & avatar backdrop",
                "Encrypted-ready local Room database with smooth upgrades",
                "Live Battery, RAM, Storage & Network monitors",
                "Custom themes (Arc Cyan, Neural Indigo, Bio Emerald)",
                "English, Hindi & Marathi deterministic commands"
            )
        ),
        RoadmapPhase(
            phaseNumber = 2,
            title = "Voice Assistant & Offline AI",
            status = PhaseStatus.COMPLETED,
            connectivity = "Offline (optional speech packs)",
            summary = "Multilingual speech input, natural TextToSpeech, voice speed control, live voice-reactive Orb, and local model manager.",
            items = listOf(
                "EN/HI/MR SpeechRecognizer & TextToSpeech with speed control",
                "Live microphone amplitude connected to AI Orb",
                "Modular offline AI engine with RAM/storage checks",
                "Zero-permission SAF local model import (.gguf/.task/.bin)",
                "Conversation search, message delete & memory controls"
            )
        ),
        RoadmapPhase(
            phaseNumber = 3,
            title = "Phone Control, Tasks & Autopilot",
            status = PhaseStatus.COMPLETED,
            connectivity = "100% Offline",
            summary = "Installed app launcher, torch, volume, system shortcuts, tasks/alarms/timers/stopwatch, and customizable Autopilot routines.",
            items = listOf(
                "Installed app search/launch & Android system shortcuts",
                "Torch toggle, media volume slider, alarms, timer & stopwatch",
                "Basic, Smart & Advanced Autopilot routines with confirmations"
            )
        ),
        RoadmapPhase(
            phaseNumber = 4,
            title = "WhatsApp Assistant, PDF & Translator",
            status = PhaseStatus.COMPLETED,
            connectivity = "Hybrid",
            summary = "WhatsApp message drafts & audio sharing, local PDF Studio (Photo→PDF, merge, split, viewer), and EN/HI/MR translator.",
            items = listOf(
                "WhatsApp draft preparation & TTS/recorded audio share",
                "Photo-to-PDF, merge, split & PdfRenderer viewer",
                "EN ↔ HI ↔ MR phrasebook with voice & browser translation"
            )
        ),
        RoadmapPhase(
            phaseNumber = 5,
            title = "Photo Studio, Video Studio & Finance",
            status = PhaseStatus.COMPLETED,
            connectivity = "100% Offline",
            summary = "Photo editor, video trim/audio extract/frames, QR generator, voice recorder, unit & finance calculators, ZIP extractor, and expense tracker.",
            items = listOf(
                "Photo crop, passport sheet, filters & JPEG export",
                "Video metadata, trim, audio track extract & frame grab",
                "QR encoder, recorder, units, EMI/salary/wage & safe ZIP extract",
                "Expense/income tracker & shopping list (local database)"
            )
        ),
        RoadmapPhase(
            phaseNumber = 6,
            title = "3D Hologram & Gesture Controls",
            status = PhaseStatus.COMPLETED,
            connectivity = "100% Offline",
            summary = "Interactive rotatable 3D sphere hologram canvas, shake-gesture response toggle, and low-performance rendering mode.",
            items = listOf(
                "Interactive 3D wireframe hologram sphere",
                "Accelerometer shake-gesture response toggle",
                "Low-performance mode to reduce animation overhead"
            )
        ),
        RoadmapPhase(
            phaseNumber = 7,
            title = "Live Web, Learning, Travel & Security",
            status = PhaseStatus.COMPLETED,
            connectivity = "Hybrid (Internet optional)",
            summary = "Free weather & currency sources (respecting Offline-Only Lock), Study Tutor, Travel Planner, PIN Security Vault, and Dev Studio.",
            items = listOf(
                "Live Open-Meteo weather, currency rates & browser search",
                "Salted SHA-256 PIN vault, password gen, link check & perm audit",
                "Flashcards, quiz, extractive summarizer & speaking practice",
                "JSON formatter/validator & offline sandboxed HTML/CSS/JS preview"
            )
        ),
        RoadmapPhase(
            phaseNumber = 8,
            title = "Reliability, Privacy & Performance",
            status = PhaseStatus.COMPLETED,
            connectivity = "100% Offline",
            summary = "Verified core utilities, least-privilege Android permissions, local-first storage, and optimized offline performance.",
            items = listOf(
                "Automated checks for calculators, QR, translator, security & JSON",
                "Least-privilege manifest (zero broad storage permissions)",
                "Lightweight offline-first Android build"
            )
        )
    )

    val capabilitiesMatrix: List<CapabilityEntry> = listOf(
        CapabilityEntry("AI Orb, Local DB & Telemetry", "Dashboard", "Offline", "ACCESS_NETWORK_STATE"),
        CapabilityEntry("Notes, Memory & AI Settings", "Memory", "Offline", "None (App-private Room DB)"),
        CapabilityEntry("Voice Assistant (STT/TTS)", "Voice", "Offline*", "RECORD_AUDIO (*system packs vary)"),
        CapabilityEntry("Local Model Import & Advisor", "Offline AI", "Offline", "None (SAF picker; JNI runtime opt.)"),
        CapabilityEntry("Torch, Alarms & App Shortcuts", "Phone Control", "Offline", "CAMERA / POST_NOTIFICATIONS"),
        CapabilityEntry("WhatsApp Draft & Audio Share", "Messaging", "Hybrid", "None (Intent / FileProvider)"),
        CapabilityEntry("PDF Studio (View, Merge, Split)", "Documents", "Offline", "None (Photo Picker / SAF)"),
        CapabilityEntry("Photo Studio & Video Studio", "Media", "Offline", "None (Photo Picker / SAF)"),
        CapabilityEntry("QR Gen, Recorder & Finance", "Utilities", "Offline", "RECORD_AUDIO (recorder only)"),
        CapabilityEntry("3D Hologram & Shake Gesture", "Visuals", "Offline", "None (SensorManager)"),
        CapabilityEntry("Weather, Currency & Web Search", "Live Web", "Internet", "INTERNET (respects Offline Lock)"),
        CapabilityEntry("Security Vault & Perm Audit", "Privacy", "Offline", "None (Salted SHA-256 + PackageMgr)")
    )
}

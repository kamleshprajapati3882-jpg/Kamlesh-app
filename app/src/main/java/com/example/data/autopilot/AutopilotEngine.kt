package com.example.data.autopilot

import com.example.data.model.DeviceTelemetry

enum class AutopilotLevel(val label: String) {
    LEVEL_1_BASIC("LEVEL 1 • BASIC"),
    LEVEL_2_SMART("LEVEL 2 • SMART"),
    LEVEL_3_ADVANCED("LEVEL 3 • ADVANCED")
}

enum class AutopilotStepStatus { READY, RUNNING, DONE, NEEDS_CONFIRM, ERROR }

data class AutopilotStep(
    val id: String,
    val label: String,
    val actionType: String, // "speak", "battery", "torch_on", "torch_off", "open_wifi", "open_bt", "open_app", "timer_note", "summary"
    val payload: String = "",
    val requiresConfirmation: Boolean = false,
    val status: AutopilotStepStatus = AutopilotStepStatus.READY
)

data class AutopilotRoutine(
    val id: String,
    val name: String,
    val level: AutopilotLevel,
    val description: String,
    val steps: List<AutopilotStep>
)

object AutopilotCatalog {
    val routines: List<AutopilotRoutine> = listOf(
        AutopilotRoutine(
            id = "basic_status",
            name = "Quick Status Check",
            level = AutopilotLevel.LEVEL_1_BASIC,
            description = "Offline predefined report for battery, RAM, and storage.",
            steps = listOf(
                AutopilotStep("b1", "Check battery & charging state", "battery"),
                AutopilotStep("b2", "Generate device telemetry summary", "summary")
            )
        ),
        AutopilotRoutine(
            id = "smart_morning",
            name = "Good Morning Routine",
            level = AutopilotLevel.LEVEL_2_SMART,
            description = "Morning briefing with date, battery, and open tasks.",
            steps = listOf(
                AutopilotStep("m1", "Speak morning greeting", "speak", "Good morning! Preparing your offline briefing."),
                AutopilotStep("m2", "Read battery percentage", "battery"),
                AutopilotStep("m3", "Prepare daily task summary", "summary")
            )
        ),
        AutopilotRoutine(
            id = "smart_college",
            name = "College Study Mode",
            level = AutopilotLevel.LEVEL_2_SMART,
            description = "Check battery, summarize pending tasks, and open Focus note.",
            steps = listOf(
                AutopilotStep("c1", "Check battery before class", "battery"),
                AutopilotStep("c2", "Log 45-minute study block", "timer_note", "Study block: 45 min focused session"),
                AutopilotStep("c3", "Display study summary", "summary")
            )
        ),
        AutopilotRoutine(
            id = "smart_work",
            name = "Work Mode Briefing",
            level = AutopilotLevel.LEVEL_2_SMART,
            description = "Review open tasks, battery health, and quick productivity tip.",
            steps = listOf(
                AutopilotStep("w1", "Check battery & thermal state", "battery"),
                AutopilotStep("w2", "Open WhatsApp shortcut (optional)", "open_app", "com.whatsapp", requiresConfirmation = true),
                AutopilotStep("w3", "Show task summary", "summary")
            )
        ),
        AutopilotRoutine(
            id = "smart_focus",
            name = "Deep Focus Routine",
            level = AutopilotLevel.LEVEL_2_SMART,
            description = "Log distraction-free session & prompt DND/Wi-Fi settings.",
            steps = listOf(
                AutopilotStep("f1", "Record 25-min Pomodoro note", "timer_note", "Focus sprint: 25 minutes"),
                AutopilotStep("f2", "Open Wi-Fi settings if you want offline focus", "open_wifi", requiresConfirmation = true),
                AutopilotStep("f3", "Speak focus start cue", "speak", "Focus routine initialized. Stay sharp.")
            )
        ),
        AutopilotRoutine(
            id = "adv_night",
            name = "Night Lockdown Routine",
            level = AutopilotLevel.LEVEL_3_ADVANCED,
            description = "Permission-aware night wrap-up with explicit confirmation for hardware actions.",
            steps = listOf(
                AutopilotStep("n1", "Turn OFF flashlight torch", "torch_off", requiresConfirmation = true),
                AutopilotStep("n2", "Check battery level for overnight charge", "battery"),
                AutopilotStep("n3", "Open Bluetooth settings shortcut", "open_bt", requiresConfirmation = true),
                AutopilotStep("n4", "Speak night wrap-up", "speak", "Night routine complete. All data remains local.")
            )
        )
    )

    fun buildSummary(telemetry: DeviceTelemetry, openTaskCount: Int, memoryCount: Int): String {
        return "Battery ${telemetry.batteryPercent}% (${telemetry.chargingSource}) • " +
            "RAM free ${telemetry.availableRamMb} MB • " +
            "$openTaskCount pending tasks • $memoryCount local memories."
    }
}

package com.example.data.model

enum class ConnectionState {
    NO_TV,
    DISCONNECTED,
    CONNECTING,
    RECONNECTING,
    CONNECTED,
    STANDBY,
    AUTH_ERROR,
    OFFLINE
}

enum class NavMode(val label: String) {
    DPAD("D-Pad"),
    TOUCHPAD("Touchpad"),
    SPLIT("Both")
}

enum class ControlDensity(val label: String, val scaleFactor: Float) {
    COMPACT("Compact", 0.88f),
    STANDARD("Standard", 1.0f),
    LARGE("Large", 1.12f)
}

enum class RemoteModuleType(val title: String, val subtitle: String, val defaultOrder: Int, val defaultVisible: Boolean = true) {
    POWER_BAR("Power & Quick Bar", "Power, Sleep, Picture Off, Voice, Text", 0),
    NAV_PAD("Navigation / Touchpad", "Radial D-Pad or swipe touchpad", 1),
    VOLUME_CHANNEL("Volume & Channel", "Volume slider, Vol/Ch rockers, Mute", 2),
    PLAYBACK("Media Playback", "Play/Pause, Rewind, Forward, Skip, Stop", 3),
    INPUTS("Inputs", "HDMI 1–4, Live TV, Audio/AV", 4),
    QUICK_APPS("Streaming Apps", "Netflix, YouTube, Prime, Disney+, Home", 5),
    COLOR_OPTIONS("Options & Color Keys", "Options, Guide, Info, CC, R/G/Y/B", 6),
    NUMPAD("Number Pad", "Channels 0–9, Jump, Dot", 7, defaultVisible = false)
}

enum class WidgetThemeStyle(val label: String) {
    OBSIDIAN("Obsidian"),
    SLATE("Slate"),
    CYAN("Cyan Glow")
}

enum class WidgetAction(val id: String, val label: String, val shortLabel: String, val isPower: Boolean = false) {
    POWER("POWER", "Power Toggle", "POWER", isPower = true),
    WAKE("WAKE", "Wake TV (WoL)", "WAKE", isPower = true),
    MUTE("MUTE", "Mute Toggle", "MUTE"),
    VOL_UP("VOL_UP", "Volume +", "VOL +"),
    VOL_DOWN("VOL_DOWN", "Volume −", "VOL −"),
    HOME("HOME", "Home Menu", "HOME"),
    BACK("BACK", "Back / Return", "BACK"),
    PLAY_PAUSE("PLAY_PAUSE", "Play / Pause", "PLAY"),
    HDMI_1("HDMI_1", "HDMI 1", "HDMI 1"),
    HDMI_2("HDMI_2", "HDMI 2", "HDMI 2"),
    HDMI_3("HDMI_3", "HDMI 3", "HDMI 3"),
    NETFLIX("NETFLIX", "Netflix", "NFLX"),
    YOUTUBE("YOUTUBE", "YouTube", "YT"),
    INPUT("INPUT", "Input Menu", "INPUT");

    companion object {
        fun fromId(id: String): WidgetAction = entries.firstOrNull { it.id == id } ?: POWER
    }
}

/**
 * Standard Sony Bravia IRCC-IP remote key codes (Base64 encoded command payloads).
 */
enum class BraviaIrcc(val code: String, val label: String) {
    POWER("AAAAAQAAAAEAAAAVAw==", "Power"),
    POWER_OFF("AAAAAQAAAAEAAAAvAw==", "Power Off"),
    WAKE_UP("AAAAAQAAAAEAAAAuAw==", "Wake Up"),
    TV_POWER("AAAAAQAAAAEAAAAVAw==", "TV Power"),
    VOLUME_UP("AAAAAQAAAAEAAAASAw==", "Volume Up"),
    VOLUME_DOWN("AAAAAQAAAAEAAAATAw==", "Volume Down"),
    MUTE("AAAAAQAAAAEAAAAUAw==", "Mute"),
    CHANNEL_UP("AAAAAQAAAAEAAAAQAw==", "Channel Up"),
    CHANNEL_DOWN("AAAAAQAAAAEAAAARAw==", "Channel Down"),
    UP("AAAAAQAAAAEAAAB0Aw==", "Up"),
    DOWN("AAAAAQAAAAEAAAB1Aw==", "Down"),
    LEFT("AAAAAQAAAAEAAAA0Aw==", "Left"),
    RIGHT("AAAAAQAAAAEAAAAzAw==", "Right"),
    CONFIRM("AAAAAQAAAAEAAABlAw==", "Confirm"),
    RETURN("AAAAAgAAAJcAAAAjAw==", "Return"),
    HOME("AAAAAQAAAAEAAABgAw==", "Home"),
    EXIT("AAAAAQAAAAEAAABjAw==", "Exit"),
    OPTIONS("AAAAAgAAAJcAAAA2Aw==", "Options"),
    ACTION_MENU("AAAAAgAAAMQAAABLAw==", "Action Menu"),
    DISPLAY("AAAAAQAAAAEAAAA6Aw==", "Display / Info"),
    INPUT("AAAAAQAAAAEAAAAlAw==", "Input"),
    HDMI_1("AAAAAgAAABoAAABaAw==", "HDMI 1"),
    HDMI_2("AAAAAgAAABoAAABbAw==", "HDMI 2"),
    HDMI_3("AAAAAgAAABoAAABcAw==", "HDMI 3"),
    HDMI_4("AAAAAgAAABoAAABdAw==", "HDMI 4"),
    TV("AAAAAQAAAAEAAAAkAw==", "Live TV"),
    AUDIO("AAAAAQAAAAEAAAAXAw==", "Audio"),
    SUBTITLE("AAAAAgAAAJcAAAAoAw==", "CC / Subtitles"),
    GUIDE("AAAAAgAAAKQAAABbAw==", "Guide"),
    PLAY("AAAAAgAAAJcAAAAaAw==", "Play"),
    PAUSE("AAAAAgAAAJcAAAAZAw==", "Pause"),
    STOP("AAAAAgAAAJcAAAAYAw==", "Stop"),
    REWIND("AAAAAgAAAJcAAAAbAw==", "Rewind"),
    FORWARD("AAAAAgAAAJcAAAAcAw==", "Forward"),
    PREV("AAAAAgAAAJcAAAA8Aw==", "Previous"),
    NEXT("AAAAAgAAAJcAAAA9Aw==", "Next"),
    NETFLIX("AAAAAgAAABoAAAB8Aw==", "Netflix"),
    YOUTUBE("AAAAAgAAAMQAAABHAw==", "YouTube"),
    NUM_0("AAAAAQAAAAEAAAAJAw==", "0"),
    NUM_1("AAAAAQAAAAEAAAAAAw==", "1"),
    NUM_2("AAAAAQAAAAEAAAABAw==", "2"),
    NUM_3("AAAAAQAAAAEAAAACAw==", "3"),
    NUM_4("AAAAAQAAAAEAAAADAw==", "4"),
    NUM_5("AAAAAQAAAAEAAAAEAw==", "5"),
    NUM_6("AAAAAQAAAAEAAAAFAw==", "6"),
    NUM_7("AAAAAQAAAAEAAAAGAw==", "7"),
    NUM_8("AAAAAQAAAAEAAAAHAw==", "8"),
    NUM_9("AAAAAQAAAAEAAAAIAw==", "9"),
    DOT("AAAAAgAAAJcAAAAdAw==", "."),
    JUMP("AAAAAQAAAAEAAAA7Aw==", "Jump / Prev Ch"),
    RED("AAAAAgAAAJcAAAAlAw==", "Red"),
    GREEN("AAAAAgAAAJcAAAAmAw==", "Green"),
    YELLOW("AAAAAgAAAJcAAAAnAw==", "Yellow"),
    BLUE("AAAAAgAAAJcAAAAkAw==", "Blue"),
    SLEEP("AAAAAQAAAAEAAAAvAw==", "Sleep"),
    PICTURE_OFF("AAAAAQAAAAEAAAA+Aw==", "Picture Off"),
    SYNC_MENU("AAAAAgAAABoAAABYAw==", "BRAVIA Sync"),
    WIDE("AAAAAgAAAKQAAAA9Aw==", "Wide"),
    THEATER("AAAAAgAAAHcAAABgAw==", "Theater")
}

data class TvStatusSnapshot(
    val isPoweredOn: Boolean = false,
    val volume: Int = 0,
    val maxVolume: Int = 100,
    val isMuted: Boolean = false,
    val activeInput: String = "",
    val modelName: String = "",
    val latencyMs: Long = 0L,
    val lastUpdatedMs: Long = 0L
)

data class DiscoveredTv(
    val ipAddress: String,
    val friendlyName: String,
    val modelName: String = "Sony Bravia TV",
    val port: Int = 80,
    val locationUrl: String = "",
    val udn: String = ""
)

data class ExternalInputInfo(
    val uri: String,
    val title: String,
    val label: String,
    val connection: Boolean
)

data class InstalledTvApp(
    val title: String,
    val uri: String
)

enum class DiagnosticStatus {
    PENDING, RUNNING, PASS, WARN, FAIL
}

data class DiagnosticStepResult(
    val id: String,
    val title: String,
    val status: DiagnosticStatus = DiagnosticStatus.PENDING,
    val detail: String = "",
    val recommendation: String = "",
    val fixActionLabel: String? = null,
    val fixActionType: DiagnosticFixType? = null
)

enum class DiagnosticFixType {
    OPEN_WIFI_SETTINGS,
    SEND_WOL,
    RESCAN_SUBNET,
    EDIT_PSK,
    PAIR_PIN,
    FIX_PORT_80,
    RETRY
}

enum class AutomationActionType(val label: String) {
    POWER_ON("Power On (Wake)"),
    POWER_OFF("Power Off"),
    SET_VOLUME("Set Volume"),
    MUTE("Mute TV"),
    UNMUTE("Unmute TV"),
    INPUT_HDMI_1("Switch to HDMI 1"),
    INPUT_HDMI_2("Switch to HDMI 2"),
    INPUT_HDMI_3("Switch to HDMI 3"),
    INPUT_HDMI_4("Switch to HDMI 4"),
    INPUT_TV("Switch to Live TV"),
    LAUNCH_NETFLIX("Launch Netflix"),
    LAUNCH_YOUTUBE("Launch YouTube"),
    LAUNCH_PRIME("Launch Prime Video"),
    LAUNCH_DISNEY("Launch Disney+"),
    SEND_HOME("Go Home"),
    PICTURE_OFF("Turn Screen Off")
}

data class AutomationActionStep(
    val type: AutomationActionType,
    val value: Int = 20 // used for SET_VOLUME
)

data class CommandFeedback(
    val message: String,
    val isError: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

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

enum class RemoteStyle(val label: String, val subtitle: String) {
    MODULAR("Modular", "Reorderable sections & sliders"),
    FIT_ONE("One Screen", "Essentials with zero scrolling"),
    X800H("X800H", "Sony Android TV full remote"),
    CLASSIC_W630B("Classic", "KDL-60W630B BRAVIA layout")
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
 * Optional [apiNames] match Sony's `/sony/system` `getRemoteControllerInfo` response so
 * each TV's exact model-specific Base64 code is used automatically when available.
 */
enum class BraviaIrcc(
    val code: String,
    val label: String,
    val apiNames: List<String> = emptyList()
) {
    POWER("AAAAAQAAAAEAAAAVAw==", "Power", listOf("TvPower", "Power")),
    POWER_OFF("AAAAAQAAAAEAAAAvAw==", "Power Off", listOf("PowerOff")),
    WAKE_UP("AAAAAQAAAAEAAAAuAw==", "Wake Up", listOf("WakeUp")),
    TV_POWER("AAAAAQAAAAEAAAAVAw==", "TV Power", listOf("TvPower")),
    VOLUME_UP("AAAAAQAAAAEAAAASAw==", "Volume Up", listOf("VolumeUp")),
    VOLUME_DOWN("AAAAAQAAAAEAAAATAw==", "Volume Down", listOf("VolumeDown")),
    MUTE("AAAAAQAAAAEAAAAUAw==", "Mute", listOf("Mute")),
    CHANNEL_UP("AAAAAQAAAAEAAAAQAw==", "Channel Up", listOf("ChannelUp")),
    CHANNEL_DOWN("AAAAAQAAAAEAAAARAw==", "Channel Down", listOf("ChannelDown")),
    UP("AAAAAQAAAAEAAAB0Aw==", "Up", listOf("Up")),
    DOWN("AAAAAQAAAAEAAAB1Aw==", "Down", listOf("Down")),
    LEFT("AAAAAQAAAAEAAAA0Aw==", "Left", listOf("Left")),
    RIGHT("AAAAAQAAAAEAAAAzAw==", "Right", listOf("Right")),
    CONFIRM("AAAAAQAAAAEAAABlAw==", "Confirm", listOf("Confirm")),
    RETURN("AAAAAgAAAJcAAAAjAw==", "Return", listOf("Return")),
    HOME("AAAAAQAAAAEAAABgAw==", "Home", listOf("Home")),
    EXIT("AAAAAQAAAAEAAABjAw==", "Exit", listOf("Exit")),
    OPTIONS("AAAAAgAAAJcAAAA2Aw==", "Options", listOf("Options")),
    ACTION_MENU("AAAAAgAAAMQAAABLAw==", "Action Menu", listOf("ActionMenu", "Options")),
    SETTINGS("AAAAAgAAAMQAAABLAw==", "Settings", listOf("ActionMenu", "Settings", "QuickSettings", "Home")),
    DISPLAY("AAAAAQAAAAEAAAA6Aw==", "Display / Info", listOf("Display")),
    INPUT("AAAAAQAAAAEAAAAlAw==", "Input", listOf("Input")),
    HDMI_1("AAAAAgAAABoAAABaAw==", "HDMI 1", listOf("Hdmi1")),
    HDMI_2("AAAAAgAAABoAAABbAw==", "HDMI 2", listOf("Hdmi2")),
    HDMI_3("AAAAAgAAABoAAABcAw==", "HDMI 3", listOf("Hdmi3")),
    HDMI_4("AAAAAgAAABoAAABdAw==", "HDMI 4", listOf("Hdmi4")),
    TV("AAAAAQAAAAEAAAAkAw==", "Live TV", listOf("Tv", "Tv_Radio", "Digital")),
    AUDIO("AAAAAQAAAAEAAAAXAw==", "Audio", listOf("Audio", "AudioMixUp")),
    SUBTITLE("AAAAAgAAAJcAAAAoAw==", "CC / Subtitles", listOf("ClosedCaption", "Subtitle")),
    GUIDE("AAAAAgAAAKQAAABbAw==", "Guide", listOf("EPG", "GGuide", "Guide")),
    PLAY("AAAAAgAAAJcAAAAaAw==", "Play", listOf("Play")),
    PAUSE("AAAAAgAAAJcAAAAZAw==", "Pause", listOf("Pause")),
    STOP("AAAAAgAAAJcAAAAYAw==", "Stop", listOf("Stop")),
    REWIND("AAAAAgAAAJcAAAAbAw==", "Rewind", listOf("Rewind")),
    FORWARD("AAAAAgAAAJcAAAAcAw==", "Forward", listOf("Forward")),
    PREV("AAAAAgAAAJcAAAA8Aw==", "Previous", listOf("Prev")),
    NEXT("AAAAAgAAAJcAAAA9Aw==", "Next", listOf("Next")),
    REC("AAAAAgAAAJcAAAAgAw==", "REC", listOf("Rec", "OneTouchRec")),
    DVR("AAAAAgAAAKQAAABbAw==", "DVR", listOf("RecordedTitleList", "DVR", "EPG", "TopMenu")),
    NETFLIX("AAAAAgAAABoAAAB8Aw==", "Netflix", listOf("Netflix")),
    YOUTUBE("AAAAAgAAAMQAAABHAw==", "YouTube", listOf("YouTube")),
    GOOGLE_PLAY("AAAAAgAAAMQAAABGAw==", "Google Play", listOf("GooglePlay", "FeaturedAppVOD")),
    APPS("AAAAAgAAAMQAAABGAw==", "APPS", listOf("ApplicationLauncher", "MediaApps", "Apps", "MyApps", "Home")),
    HELP("AAAAAgAAAMQAAABNAw==", "Help", listOf("Help", "iManual")),
    I_MANUAL("AAAAAgAAABoAAAB7Aw==", "i-Manual", listOf("iManual", "Help")),
    RELATED_SEARCH("AAAAAgAAABoAAAB7Aw==", "Related Search", listOf("RelatedSearch", "Search")),
    SOCIAL_VIEW("AAAAAgAAABoAAAB7Aw==", "Social View", listOf("Social", "SocialView", "OneTouchView")),
    FOOTBALL("AAAAAgAAABoAAAB2Aw==", "Football", listOf("FootballMode", "Mode3D")),
    DISCOVER("AAAAAgAAABoAAABAAw==", "Discover", listOf("TopMenu", "Discover", "ContentBar")),
    SEN("AAAAAgAAABoAAABAAw==", "SEN", listOf("SEN", "SonyEntertainmentNetwork", "MediaApps", "ApplicationLauncher")),
    KEYPAD("AAAAAgAAABoAAABAAw==", "Key Pad", listOf("TenKey", "KeyPad", "Keypad", "Display")),
    NUM_0("AAAAAQAAAAEAAAAJAw==", "0", listOf("Num0")),
    NUM_1("AAAAAQAAAAEAAAAAAw==", "1", listOf("Num1")),
    NUM_2("AAAAAQAAAAEAAAABAw==", "2", listOf("Num2")),
    NUM_3("AAAAAQAAAAEAAAACAw==", "3", listOf("Num3")),
    NUM_4("AAAAAQAAAAEAAAADAw==", "4", listOf("Num4")),
    NUM_5("AAAAAQAAAAEAAAAEAw==", "5", listOf("Num5")),
    NUM_6("AAAAAQAAAAEAAAAFAw==", "6", listOf("Num6")),
    NUM_7("AAAAAQAAAAEAAAAGAw==", "7", listOf("Num7")),
    NUM_8("AAAAAQAAAAEAAAAHAw==", "8", listOf("Num8")),
    NUM_9("AAAAAQAAAAEAAAAIAw==", "9", listOf("Num9")),
    DOT("AAAAAgAAAJcAAAAdAw==", ".", listOf("DOT")),
    JUMP("AAAAAQAAAAEAAAA7Aw==", "Jump", listOf("Jump")),
    RED("AAAAAgAAAJcAAAAlAw==", "Red", listOf("Red")),
    GREEN("AAAAAgAAAJcAAAAmAw==", "Green", listOf("Green")),
    YELLOW("AAAAAgAAAJcAAAAnAw==", "Yellow", listOf("Yellow")),
    BLUE("AAAAAgAAAJcAAAAkAw==", "Blue", listOf("Blue")),
    SLEEP("AAAAAQAAAAEAAAAvAw==", "Sleep", listOf("Sleep", "PowerOff")),
    PICTURE_OFF("AAAAAQAAAAEAAAA+Aw==", "Pic Off", listOf("PicOff", "PictureOff")),
    SYNC_MENU("AAAAAgAAABoAAABYAw==", "Sync Menu", listOf("SyncMenu")),
    WIDE("AAAAAgAAAKQAAAA9Aw==", "Wide", listOf("Wide")),
    THEATER("AAAAAgAAAHcAAABgAw==", "Theater", listOf("Theater"))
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

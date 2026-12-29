package com.example.voice

import com.example.data.model.BraviaIrcc

sealed class ParsedVoiceCommand(val summary: String) {
    data object PowerOn : ParsedVoiceCommand("Power On TV")
    data object PowerOff : ParsedVoiceCommand("Power Off TV")
    data class SetVolume(val level: Int) : ParsedVoiceCommand("Set Volume to $level")
    data object VolumeUp : ParsedVoiceCommand("Volume Up")
    data object VolumeDown : ParsedVoiceCommand("Volume Down")
    data object Mute : ParsedVoiceCommand("Mute TV")
    data object Unmute : ParsedVoiceCommand("Unmute TV")
    data class SwitchHdmi(val port: Int) : ParsedVoiceCommand("Switch to HDMI $port")
    data class LaunchApp(val appName: String) : ParsedVoiceCommand("Launch $appName")
    data class SendIrcc(val ircc: BraviaIrcc) : ParsedVoiceCommand("Press ${ircc.label}")
    data class TypeText(val text: String) : ParsedVoiceCommand("Type \"$text\"")
    data class Unknown(val raw: String) : ParsedVoiceCommand("Unrecognized command")
}

object VoiceCommandParser {
    private val volumeNumberRegex = Regex("(?:volume|sound)\\s*(?:to|at)?\\s*(\\d{1,3})")
    private val hdmiRegex = Regex("hdmi\\s*([1-4]|one|two|three|four)")
    private val typeRegex = Regex("^(?:type|search|enter|write|paste)\\s+(.+)$")

    fun parse(rawTranscript: String): ParsedVoiceCommand {
        val text = rawTranscript.trim()
        val lower = text.lowercase()

        // Direct text dictation for TV search fields
        typeRegex.find(lower)?.let {
            val spokenPart = text.substring(it.groups[1]!!.range.first).trim()
            if (spokenPart.isNotEmpty()) return ParsedVoiceCommand.TypeText(spokenPart)
        }

        // Power commands
        if (lower.contains("turn on") || lower.contains("power on") || lower.contains("wake")) {
            return ParsedVoiceCommand.PowerOn
        }
        if (lower.contains("turn off") || lower.contains("power off") || lower.contains("shut down") || lower.contains("sleep")) {
            return ParsedVoiceCommand.PowerOff
        }

        // Volume explicit level
        volumeNumberRegex.find(lower)?.let { match ->
            val level = match.groupValues[1].toIntOrNull()?.coerceIn(0, 100)
            if (level != null) return ParsedVoiceCommand.SetVolume(level)
        }

        if (lower.contains("unmute")) return ParsedVoiceCommand.Unmute
        if (lower.contains("mute")) return ParsedVoiceCommand.Mute
        if (lower.contains("volume up") || lower.contains("louder") || lower.contains("turn up")) {
            return ParsedVoiceCommand.VolumeUp
        }
        if (lower.contains("volume down") || lower.contains("quieter") || lower.contains("softer") || lower.contains("turn down")) {
            return ParsedVoiceCommand.VolumeDown
        }

        // HDMI inputs
        hdmiRegex.find(lower)?.let { match ->
            val port = when (match.groupValues[1]) {
                "1", "one" -> 1
                "2", "two" -> 2
                "3", "three" -> 3
                "4", "four" -> 4
                else -> 1
            }
            return ParsedVoiceCommand.SwitchHdmi(port)
        }
        if (lower.contains("live tv") || lower.contains("switch to tv")) {
            return ParsedVoiceCommand.SendIrcc(BraviaIrcc.TV)
        }
        if (lower.contains("input")) return ParsedVoiceCommand.SendIrcc(BraviaIrcc.INPUT)

        // Apps
        when {
            lower.contains("netflix") -> return ParsedVoiceCommand.LaunchApp("Netflix")
            lower.contains("youtube") -> return ParsedVoiceCommand.LaunchApp("YouTube")
            lower.contains("prime") || lower.contains("amazon") -> return ParsedVoiceCommand.LaunchApp("Prime")
            lower.contains("disney") -> return ParsedVoiceCommand.LaunchApp("Disney")
            lower.contains("spotify") -> return ParsedVoiceCommand.LaunchApp("Spotify")
            lower.contains("hulu") -> return ParsedVoiceCommand.LaunchApp("Hulu")
        }

        // Navigation & Playback
        return when {
            lower.contains("home") -> ParsedVoiceCommand.SendIrcc(BraviaIrcc.HOME)
            lower.contains("back") || lower.contains("return") -> ParsedVoiceCommand.SendIrcc(BraviaIrcc.RETURN)
            lower.contains("pause") -> ParsedVoiceCommand.SendIrcc(BraviaIrcc.PAUSE)
            lower.contains("play") || lower.contains("resume") -> ParsedVoiceCommand.SendIrcc(BraviaIrcc.PLAY)
            lower.contains("stop") -> ParsedVoiceCommand.SendIrcc(BraviaIrcc.STOP)
            lower.contains("rewind") -> ParsedVoiceCommand.SendIrcc(BraviaIrcc.REWIND)
            lower.contains("fast forward") || lower.contains("forward") -> ParsedVoiceCommand.SendIrcc(BraviaIrcc.FORWARD)
            lower.contains("next channel") || lower.contains("channel up") -> ParsedVoiceCommand.SendIrcc(BraviaIrcc.CHANNEL_UP)
            lower.contains("previous channel") || lower.contains("channel down") -> ParsedVoiceCommand.SendIrcc(BraviaIrcc.CHANNEL_DOWN)
            lower.contains("next") || lower.contains("skip") -> ParsedVoiceCommand.SendIrcc(BraviaIrcc.NEXT)
            lower.contains("subtitle") || lower.contains("caption") -> ParsedVoiceCommand.SendIrcc(BraviaIrcc.SUBTITLE)
            lower.contains("screen off") || lower.contains("picture off") -> ParsedVoiceCommand.SendIrcc(BraviaIrcc.PICTURE_OFF)
            lower.contains("up") -> ParsedVoiceCommand.SendIrcc(BraviaIrcc.UP)
            lower.contains("down") -> ParsedVoiceCommand.SendIrcc(BraviaIrcc.DOWN)
            lower.contains("left") -> ParsedVoiceCommand.SendIrcc(BraviaIrcc.LEFT)
            lower.contains("right") -> ParsedVoiceCommand.SendIrcc(BraviaIrcc.RIGHT)
            lower.contains("select") || lower.contains("enter") || lower.contains("okay") || lower == "ok" ->
                ParsedVoiceCommand.SendIrcc(BraviaIrcc.CONFIRM)
            else -> ParsedVoiceCommand.Unknown(text)
        }
    }
}

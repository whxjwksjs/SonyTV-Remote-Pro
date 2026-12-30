package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ContentPasteGo
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Input
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TvOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.BraviaIrcc
import com.example.data.model.NavMode
import com.example.ui.components.GestureTouchpad
import com.example.ui.components.RadialDpad
import com.example.ui.components.TactileRemoteButton
import com.example.ui.theme.BraviaCyan
import com.example.ui.theme.DisneyIndigo
import com.example.ui.theme.KeyBlue
import com.example.ui.theme.KeyGreen
import com.example.ui.theme.KeyRed
import com.example.ui.theme.KeyYellow
import com.example.ui.theme.NetflixRed
import com.example.ui.theme.PowerRed
import com.example.ui.theme.PowerRedContainer
import com.example.ui.theme.PrimeBlue
import com.example.ui.theme.YouTubeRed
import kotlin.math.roundToInt

@Composable
fun PowerQuickBarModule(
    isPoweredOn: Boolean,
    scale: Float,
    onPowerToggle: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenText: () -> Unit,
    onPasteAndSend: () -> Unit,
    onSleep: () -> Unit,
    onPictureOff: () -> Unit
) {
    val h = (52 * scale).dp
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TactileRemoteButton(
                onClick = onPowerToggle,
                icon = Icons.Rounded.PowerSettingsNew,
                label = if (isPoweredOn) "On" else "Power",
                containerColor = if (isPoweredOn) PowerRed.copy(alpha = 0.22f) else PowerRedContainer,
                contentColor = PowerRed,
                borderColor = PowerRed.copy(alpha = 0.55f),
                minHeight = h,
                modifier = Modifier.weight(1.2f),
                testTag = "btn_power"
            )
            TactileRemoteButton(
                onClick = onOpenVoice,
                icon = Icons.Rounded.Mic,
                label = "Voice",
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                minHeight = h,
                modifier = Modifier.weight(1f),
                testTag = "btn_voice_remote"
            )
            TactileRemoteButton(
                onClick = onOpenText,
                icon = Icons.Rounded.Keyboard,
                label = "Text",
                minHeight = h,
                modifier = Modifier.weight(1f),
                testTag = "btn_text_keyboard"
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TactileRemoteButton(
                onClick = onPasteAndSend,
                icon = Icons.Rounded.ContentPasteGo,
                label = "Paste",
                minHeight = (48 * scale).dp,
                contentColor = BraviaCyan,
                modifier = Modifier.weight(1.2f),
                testTag = "btn_quick_paste"
            )
            TactileRemoteButton(
                onClick = onPictureOff,
                icon = Icons.Rounded.TvOff,
                label = "Screen Off",
                minHeight = (48 * scale).dp,
                modifier = Modifier.weight(1.2f)
            )
            TactileRemoteButton(
                onClick = onSleep,
                icon = Icons.Rounded.Bedtime,
                contentDescription = "Sleep timer",
                minHeight = (48 * scale).dp,
                modifier = Modifier.weight(0.75f)
            )
        }
    }
}

@Composable
fun NavigationModule(
    navMode: NavMode,
    scale: Float,
    onNavModeChange: (NavMode) -> Unit,
    onIrcc: (BraviaIrcc) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NavMode.entries.forEach { mode ->
                FilterChip(
                    selected = navMode == mode,
                    onClick = { onNavModeChange(mode) },
                    label = { Text(mode.label, style = MaterialTheme.typography.labelLarge) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("nav_mode_${mode.name.lowercase()}")
                )
            }
        }
        when (navMode) {
            NavMode.DPAD -> RadialDpad(onCommand = onIrcc, scale = scale)
            NavMode.TOUCHPAD -> GestureTouchpad(onCommand = onIrcc, scale = scale)
            NavMode.SPLIT -> {
                RadialDpad(onCommand = onIrcc, scale = scale * 0.88f)
                Spacer(modifier = Modifier.height(6.dp))
                GestureTouchpad(onCommand = onIrcc, scale = scale * 0.72f)
            }
        }
    }
}

@Composable
fun VolumeChannelModule(
    volume: Int,
    maxVolume: Int,
    isMuted: Boolean,
    scale: Float,
    onSetVolume: (Int) -> Unit,
    onIrcc: (BraviaIrcc) -> Unit
) {
    var sliderVal by remember(volume) { mutableFloatStateOf(volume.toFloat()) }
    val btnH = (50 * scale).dp

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isMuted) "VOLUME · MUTED" else "VOLUME",
                style = MaterialTheme.typography.labelMedium,
                color = if (isMuted) PowerRed else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${sliderVal.roundToInt()} / $maxVolume",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = sliderVal,
            onValueChange = { sliderVal = it },
            onValueChangeFinished = { onSetVolume(sliderVal.roundToInt()) },
            valueRange = 0f..maxVolume.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TactileRemoteButton(
                onClick = { onIrcc(BraviaIrcc.VOLUME_DOWN) },
                icon = Icons.Rounded.Remove,
                label = "Vol −",
                minHeight = btnH,
                modifier = Modifier.weight(1f),
                testTag = "btn_vol_down"
            )
            TactileRemoteButton(
                onClick = { onIrcc(BraviaIrcc.MUTE) },
                icon = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Mute toggle",
                containerColor = if (isMuted) PowerRedContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = if (isMuted) PowerRed else MaterialTheme.colorScheme.onSurface,
                minHeight = btnH,
                modifier = Modifier.weight(0.75f),
                testTag = "btn_mute"
            )
            TactileRemoteButton(
                onClick = { onIrcc(BraviaIrcc.VOLUME_UP) },
                icon = Icons.Rounded.Add,
                label = "Vol +",
                contentColor = MaterialTheme.colorScheme.primary,
                minHeight = btnH,
                modifier = Modifier.weight(1f),
                testTag = "btn_vol_up"
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TactileRemoteButton(
                onClick = { onIrcc(BraviaIrcc.CHANNEL_DOWN) },
                icon = Icons.Rounded.KeyboardArrowDown,
                label = "CH −",
                minHeight = btnH,
                modifier = Modifier.weight(1f)
            )
            TactileRemoteButton(
                onClick = { onIrcc(BraviaIrcc.JUMP) },
                label = "LAST",
                minHeight = btnH,
                modifier = Modifier.weight(0.75f)
            )
            TactileRemoteButton(
                onClick = { onIrcc(BraviaIrcc.CHANNEL_UP) },
                icon = Icons.Rounded.KeyboardArrowUp,
                label = "CH +",
                minHeight = btnH,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun PlaybackModule(scale: Float, onIrcc: (BraviaIrcc) -> Unit) {
    val h = (48 * scale).dp
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("PLAYBACK", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TactileRemoteButton(onClick = { onIrcc(BraviaIrcc.PREV) }, icon = Icons.Rounded.SkipPrevious, contentDescription = "Previous", minHeight = h, modifier = Modifier.weight(1f))
            TactileRemoteButton(onClick = { onIrcc(BraviaIrcc.REWIND) }, icon = Icons.Rounded.FastRewind, contentDescription = "Rewind", minHeight = h, modifier = Modifier.weight(1f))
            TactileRemoteButton(onClick = { onIrcc(BraviaIrcc.PLAY) }, icon = Icons.Rounded.PlayArrow, contentDescription = "Play", contentColor = MaterialTheme.colorScheme.primary, minHeight = h, modifier = Modifier.weight(1.2f))
            TactileRemoteButton(onClick = { onIrcc(BraviaIrcc.PAUSE) }, icon = Icons.Rounded.Pause, contentDescription = "Pause", minHeight = h, modifier = Modifier.weight(1f))
            TactileRemoteButton(onClick = { onIrcc(BraviaIrcc.FORWARD) }, icon = Icons.Rounded.FastForward, contentDescription = "Forward", minHeight = h, modifier = Modifier.weight(1f))
            TactileRemoteButton(onClick = { onIrcc(BraviaIrcc.NEXT) }, icon = Icons.Rounded.SkipNext, contentDescription = "Next", minHeight = h, modifier = Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TactileRemoteButton(onClick = { onIrcc(BraviaIrcc.STOP) }, icon = Icons.Rounded.Stop, label = "Stop", minHeight = h, modifier = Modifier.weight(1f))
            TactileRemoteButton(onClick = { onIrcc(BraviaIrcc.SUBTITLE) }, icon = Icons.Rounded.ClosedCaption, label = "CC", minHeight = h, modifier = Modifier.weight(1f))
            TactileRemoteButton(onClick = { onIrcc(BraviaIrcc.AUDIO) }, icon = Icons.AutoMirrored.Rounded.VolumeDown, label = "Audio", minHeight = h, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun InputsModule(
    scale: Float,
    activeInput: String,
    onSwitchInput: (String, String) -> Unit,
    onInputMenu: () -> Unit,
    onLiveTv: () -> Unit
) {
    val h = (48 * scale).dp
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("INPUTS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (activeInput.isNotBlank()) {
                Text(activeInput, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1, 2, 3, 4).forEach { port ->
                val label = "HDMI $port"
                val selected = activeInput.equals(label, ignoreCase = true)
                TactileRemoteButton(
                    onClick = { onSwitchInput("extInput:hdmi?port=$port", label) },
                    label = label,
                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    minHeight = h,
                    modifier = Modifier.weight(1f),
                    testTag = "btn_hdmi_$port"
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TactileRemoteButton(onClick = onLiveTv, icon = Icons.Rounded.LiveTv, label = "Live TV", minHeight = h, modifier = Modifier.weight(1f))
            TactileRemoteButton(onClick = onInputMenu, icon = Icons.Rounded.Input, label = "Input Menu", minHeight = h, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun QuickAppsModule(scale: Float, onLaunchApp: (String) -> Unit) {
    val h = (48 * scale).dp
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("STREAMING APPS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TactileRemoteButton(onClick = { onLaunchApp("Netflix") }, label = "NETFLIX", contentColor = NetflixRed, borderColor = NetflixRed.copy(alpha = 0.4f), minHeight = h, modifier = Modifier.weight(1f), testTag = "btn_app_netflix")
            TactileRemoteButton(onClick = { onLaunchApp("YouTube") }, label = "YouTube", contentColor = YouTubeRed, borderColor = YouTubeRed.copy(alpha = 0.4f), minHeight = h, modifier = Modifier.weight(1f), testTag = "btn_app_youtube")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TactileRemoteButton(onClick = { onLaunchApp("Prime") }, label = "Prime Video", contentColor = PrimeBlue, borderColor = PrimeBlue.copy(alpha = 0.4f), minHeight = h, modifier = Modifier.weight(1f))
            TactileRemoteButton(onClick = { onLaunchApp("Disney") }, label = "Disney+", contentColor = DisneyIndigo, borderColor = DisneyIndigo.copy(alpha = 0.4f), minHeight = h, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun OptionsAndColorKeysModule(scale: Float, onIrcc: (BraviaIrcc) -> Unit) {
    val h = (48 * scale).dp
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TactileRemoteButton(onClick = { onIrcc(BraviaIrcc.GUIDE) }, label = "Guide", minHeight = h, modifier = Modifier.weight(1f))
            TactileRemoteButton(onClick = { onIrcc(BraviaIrcc.DISPLAY) }, icon = Icons.Rounded.Info, label = "Info", minHeight = h, modifier = Modifier.weight(1f))
            TactileRemoteButton(onClick = { onIrcc(BraviaIrcc.EXIT) }, label = "Exit", minHeight = h, modifier = Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TactileRemoteButton(onClick = { onIrcc(BraviaIrcc.SETTINGS) }, label = "Settings", minHeight = h, modifier = Modifier.weight(1f))
            TactileRemoteButton(onClick = { onIrcc(BraviaIrcc.HELP) }, label = "Help", minHeight = h, modifier = Modifier.weight(1f))
            TactileRemoteButton(onClick = { onIrcc(BraviaIrcc.SYNC_MENU) }, label = "Sync Menu", minHeight = h, modifier = Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TactileRemoteButton(onClick = { onIrcc(BraviaIrcc.DISCOVER) }, label = "Discover", minHeight = h, modifier = Modifier.weight(1f))
            TactileRemoteButton(onClick = { onIrcc(BraviaIrcc.I_MANUAL) }, label = "i-Manual", minHeight = h, modifier = Modifier.weight(1f))
            TactileRemoteButton(onClick = { onIrcc(BraviaIrcc.FOOTBALL) }, label = "Football", minHeight = h, modifier = Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TactileRemoteButton(onClick = { onIrcc(BraviaIrcc.REC) }, label = "REC", contentColor = PowerRed, borderColor = PowerRed.copy(alpha = 0.5f), minHeight = h, modifier = Modifier.weight(1f))
            TactileRemoteButton(onClick = { onIrcc(BraviaIrcc.DVR) }, label = "DVR", minHeight = h, modifier = Modifier.weight(1f))
            TactileRemoteButton(onClick = { onIrcc(BraviaIrcc.APPS) }, label = "Apps", minHeight = h, modifier = Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val colors = listOf(
                Triple(BraviaIrcc.YELLOW, "Y", KeyYellow),
                Triple(BraviaIrcc.BLUE, "B", KeyBlue),
                Triple(BraviaIrcc.RED, "R", KeyRed),
                Triple(BraviaIrcc.GREEN, "G", KeyGreen)
            )
            colors.forEach { (ircc, lbl, color) ->
                TactileRemoteButton(
                    onClick = { onIrcc(ircc) },
                    label = lbl,
                    containerColor = color.copy(alpha = 0.16f),
                    contentColor = color,
                    borderColor = color.copy(alpha = 0.55f),
                    minHeight = h,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun NumpadModule(scale: Float, onIrcc: (BraviaIrcc) -> Unit) {
    val h = (48 * scale).dp
    val rows = listOf(
        listOf(BraviaIrcc.NUM_1, BraviaIrcc.NUM_2, BraviaIrcc.NUM_3),
        listOf(BraviaIrcc.NUM_4, BraviaIrcc.NUM_5, BraviaIrcc.NUM_6),
        listOf(BraviaIrcc.NUM_7, BraviaIrcc.NUM_8, BraviaIrcc.NUM_9),
        listOf(BraviaIrcc.DOT, BraviaIrcc.NUM_0, BraviaIrcc.JUMP)
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    TactileRemoteButton(
                        onClick = { onIrcc(key) },
                        label = if (key == BraviaIrcc.JUMP) "PREV" else key.label,
                        minHeight = h,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

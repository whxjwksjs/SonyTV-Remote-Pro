package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentPasteGo
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.TvOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BraviaIrcc
import com.example.data.model.NavMode
import com.example.ui.theme.BraviaCyan
import com.example.ui.theme.DisneyIndigo
import com.example.ui.theme.NetflixRed
import com.example.ui.theme.PowerRed
import com.example.ui.theme.PowerRedContainer
import com.example.ui.theme.PrimeBlue
import com.example.ui.theme.YouTubeRed
import kotlin.math.abs

/**
 * Compact all-in-one Sony remote designed to fit completely on a single phone screen with zero scrolling.
 */
@Composable
fun FitScreenRemoteContent(
    isPoweredOn: Boolean,
    isMuted: Boolean,
    navMode: NavMode,
    onNavModeChange: (NavMode) -> Unit,
    onPowerToggle: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenText: () -> Unit,
    onPasteQuick: () -> Unit,
    onIrcc: (BraviaIrcc) -> Unit,
    onSwitchInputUri: (String, String) -> Unit,
    onLaunchApp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val useTouchpad = navMode == NavMode.TOUCHPAD

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Row 1: Power, Voice, Text, Paste, Screen Off
        Row(
            modifier = Modifier.fillMaxWidth().weight(0.85f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CompactCap(
                onClick = onPowerToggle,
                icon = Icons.Rounded.PowerSettingsNew,
                contentDescription = "Power",
                containerColor = if (isPoweredOn) PowerRed.copy(alpha = 0.24f) else PowerRedContainer,
                contentColor = PowerRed,
                borderColor = PowerRed.copy(alpha = 0.55f),
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("fit_power")
            )
            CompactCap(
                onClick = onOpenVoice,
                icon = Icons.Rounded.Mic,
                contentDescription = "Voice",
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("fit_voice")
            )
            CompactCap(
                onClick = onOpenText,
                icon = Icons.Rounded.Keyboard,
                contentDescription = "Text",
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            CompactCap(
                onClick = onPasteQuick,
                icon = Icons.Rounded.ContentPasteGo,
                contentDescription = "Paste",
                contentColor = BraviaCyan,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            CompactCap(
                onClick = { onIrcc(BraviaIrcc.PICTURE_OFF) },
                icon = Icons.Rounded.TvOff,
                contentDescription = "Screen off",
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }

        // Center Area: D-Pad / Touchpad (takes bulk of screen cleanly)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().weight(3.1f)
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                // Quick D-Pad / Touchpad switch in corner
                Surface(
                    onClick = {
                        onNavModeChange(if (useTouchpad) NavMode.DPAD else NavMode.TOUCHPAD)
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                        Text(
                            text = if (useTouchpad) "PAD" else "DPAD",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (useTouchpad) {
                    CompactTouchpad(onIrcc = onIrcc, modifier = Modifier.fillMaxSize())
                } else {
                    CompactDpad(onIrcc = onIrcc, modifier = Modifier.fillMaxSize())
                }
            }
        }

        // Row 2: Back / Home / Menu
        Row(
            modifier = Modifier.fillMaxWidth().weight(0.8f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CompactCap(onClick = { onIrcc(BraviaIrcc.RETURN) }, icon = Icons.AutoMirrored.Rounded.ArrowBack, label = "Back", modifier = Modifier.weight(1f).fillMaxHeight())
            CompactCap(onClick = { onIrcc(BraviaIrcc.HOME) }, icon = Icons.Rounded.Home, label = "Home", contentColor = MaterialTheme.colorScheme.primary, borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), modifier = Modifier.weight(1.1f).fillMaxHeight())
            CompactCap(onClick = { onIrcc(BraviaIrcc.ACTION_MENU) }, icon = Icons.Rounded.MoreHoriz, label = "Menu", modifier = Modifier.weight(1f).fillMaxHeight())
        }

        // Row 3: Volume & Mute
        Row(
            modifier = Modifier.fillMaxWidth().weight(0.85f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CompactCap(onClick = { onIrcc(BraviaIrcc.VOLUME_DOWN) }, icon = Icons.Rounded.Remove, label = "VOL −", modifier = Modifier.weight(1.1f).fillMaxHeight())
            CompactCap(
                onClick = { onIrcc(BraviaIrcc.MUTE) },
                icon = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Mute",
                containerColor = if (isMuted) PowerRedContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = if (isMuted) PowerRed else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(0.8f).fillMaxHeight()
            )
            CompactCap(onClick = { onIrcc(BraviaIrcc.VOLUME_UP) }, icon = Icons.Rounded.Add, label = "VOL +", contentColor = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1.1f).fillMaxHeight())
        }

        // Row 4: Channels & Last
        Row(
            modifier = Modifier.fillMaxWidth().weight(0.75f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CompactCap(onClick = { onIrcc(BraviaIrcc.CHANNEL_DOWN) }, icon = Icons.Rounded.KeyboardArrowDown, label = "CH −", modifier = Modifier.weight(1f).fillMaxHeight())
            CompactCap(onClick = { onIrcc(BraviaIrcc.JUMP) }, label = "LAST", modifier = Modifier.weight(0.75f).fillMaxHeight())
            CompactCap(onClick = { onIrcc(BraviaIrcc.CHANNEL_UP) }, icon = Icons.Rounded.KeyboardArrowUp, label = "CH +", modifier = Modifier.weight(1f).fillMaxHeight())
        }

        // Row 5: Playback
        Row(
            modifier = Modifier.fillMaxWidth().weight(0.75f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CompactCap(onClick = { onIrcc(BraviaIrcc.REWIND) }, icon = Icons.Rounded.FastRewind, contentDescription = "Rewind", modifier = Modifier.weight(1f).fillMaxHeight())
            CompactCap(onClick = { onIrcc(BraviaIrcc.PLAY) }, icon = Icons.Rounded.PlayArrow, contentDescription = "Play", contentColor = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1.1f).fillMaxHeight())
            CompactCap(onClick = { onIrcc(BraviaIrcc.PAUSE) }, icon = Icons.Rounded.Pause, contentDescription = "Pause", modifier = Modifier.weight(1f).fillMaxHeight())
            CompactCap(onClick = { onIrcc(BraviaIrcc.FORWARD) }, icon = Icons.Rounded.FastForward, contentDescription = "Forward", modifier = Modifier.weight(1f).fillMaxHeight())
        }

        // Row 6: HDMI Inputs
        Row(
            modifier = Modifier.fillMaxWidth().weight(0.7f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(1, 2, 3, 4).forEach { port ->
                CompactCap(
                    onClick = { onSwitchInputUri("extInput:hdmi?port=$port", "HDMI $port") },
                    label = "HDMI $port",
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        }

        // Row 7: Streaming Apps
        Row(
            modifier = Modifier.fillMaxWidth().weight(0.7f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CompactCap(onClick = { onLaunchApp("Netflix") }, label = "NFLX", contentColor = NetflixRed, borderColor = NetflixRed.copy(alpha = 0.4f), modifier = Modifier.weight(1f).fillMaxHeight())
            CompactCap(onClick = { onLaunchApp("YouTube") }, label = "YT", contentColor = YouTubeRed, borderColor = YouTubeRed.copy(alpha = 0.4f), modifier = Modifier.weight(1f).fillMaxHeight())
            CompactCap(onClick = { onLaunchApp("Prime") }, label = "Prime", contentColor = PrimeBlue, borderColor = PrimeBlue.copy(alpha = 0.4f), modifier = Modifier.weight(1f).fillMaxHeight())
            CompactCap(onClick = { onLaunchApp("Disney") }, label = "Disney+", contentColor = DisneyIndigo, borderColor = DisneyIndigo.copy(alpha = 0.4f), modifier = Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun CompactCap(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    label: String? = null,
    contentDescription: String = label ?: "",
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = contentDescription, tint = contentColor, modifier = Modifier.size(20.dp))
            }
            if (!label.isNullOrBlank()) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (icon != null) Modifier.padding(start = 3.dp) else Modifier
                )
            }
        }
    }
}

@Composable
private fun CompactDpad(onIrcc: (BraviaIrcc) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CompactCap(onClick = { onIrcc(BraviaIrcc.UP) }, icon = Icons.Rounded.KeyboardArrowUp, contentDescription = "Up", modifier = Modifier.fillMaxWidth(0.46f).weight(1f))
        Row(modifier = Modifier.fillMaxWidth().weight(1.1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CompactCap(onClick = { onIrcc(BraviaIrcc.LEFT) }, icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Left", modifier = Modifier.weight(1f).fillMaxHeight())
            CompactCap(
                onClick = { onIrcc(BraviaIrcc.CONFIRM) },
                label = "OK",
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                modifier = Modifier.weight(1.15f).fillMaxHeight()
            )
            CompactCap(onClick = { onIrcc(BraviaIrcc.RIGHT) }, icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Right", modifier = Modifier.weight(1f).fillMaxHeight())
        }
        CompactCap(onClick = { onIrcc(BraviaIrcc.DOWN) }, icon = Icons.Rounded.KeyboardArrowDown, contentDescription = "Down", modifier = Modifier.fillMaxWidth(0.46f).weight(1f))
    }
}

@Composable
private fun CompactTouchpad(onIrcc: (BraviaIrcc) -> Unit, modifier: Modifier = Modifier) {
    var hint by remember { mutableStateOf("Swipe to move · Tap OK") }
    var dxAcc by remember { mutableStateOf(0f) }
    var dyAcc by remember { mutableStateOf(0f) }
    val threshold = 70f

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { hint = "OK"; onIrcc(BraviaIrcc.CONFIRM) },
                    onDoubleTap = { hint = "Back"; onIrcc(BraviaIrcc.RETURN) }
                )
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { dxAcc = 0f; dyAcc = 0f },
                    onDragCancel = { dxAcc = 0f; dyAcc = 0f },
                    onDrag = { change, amount ->
                        change.consume()
                        dxAcc += amount.x
                        dyAcc += amount.y
                        if (abs(dxAcc) >= threshold || abs(dyAcc) >= threshold) {
                            if (abs(dxAcc) > abs(dyAcc)) {
                                if (dxAcc > 0) { hint = "Right →"; onIrcc(BraviaIrcc.RIGHT) } else { hint = "← Left"; onIrcc(BraviaIrcc.LEFT) }
                                dxAcc = 0f
                            } else {
                                if (dyAcc > 0) { hint = "Down ↓"; onIrcc(BraviaIrcc.DOWN) } else { hint = "↑ Up"; onIrcc(BraviaIrcc.UP) }
                                dyAcc = 0f
                            }
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.TouchApp, contentDescription = "Touchpad", tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), modifier = Modifier.size(28.dp))
            Text(hint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

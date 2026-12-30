package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentPasteGo
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BraviaIrcc
import com.example.data.model.NavMode
import com.example.ui.components.GestureTouchpad
import com.example.ui.components.RadialDpad
import com.example.ui.theme.BraviaCyan
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.KeyBlue
import com.example.ui.theme.KeyGreen
import com.example.ui.theme.KeyRed
import com.example.ui.theme.KeyYellow
import com.example.ui.theme.NetflixRed
import com.example.ui.theme.PowerRed
import com.example.ui.theme.PowerRedContainer

/**
 * Full Sony XBR-55X800H Android TV remote layout modeled after the physical remote.
 */
@Composable
fun X800hRemoteContent(
    isPoweredOn: Boolean,
    isMuted: Boolean,
    navMode: NavMode,
    onNavModeChange: (NavMode) -> Unit,
    onPowerToggle: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenText: () -> Unit,
    onPasteQuick: () -> Unit,
    onIrcc: (BraviaIrcc) -> Unit,
    onLaunchApp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val useTouchpad = navMode == NavMode.TOUCHPAD

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 28.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().testTag("remote_style_x800h")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header: Voice / Text / Paste + Signature Green Power
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SonyKey(
                            onClick = onOpenText,
                            icon = Icons.Rounded.Keyboard,
                            contentDescription = "Type text",
                            modifier = Modifier.weight(1f)
                        )
                        SonyKey(
                            onClick = onPasteQuick,
                            icon = Icons.Rounded.ContentPasteGo,
                            contentDescription = "Paste to TV",
                            contentColor = BraviaCyan,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "X800H",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                        SonyKey(
                            onClick = onPowerToggle,
                            icon = Icons.Rounded.PowerSettingsNew,
                            contentDescription = "Power",
                            containerColor = if (isPoweredOn) EmeraldOnline.copy(alpha = 0.25f) else EmeraldOnline.copy(alpha = 0.14f),
                            contentColor = EmeraldOnline,
                            borderColor = EmeraldOnline.copy(alpha = 0.65f),
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).testTag("x800h_power")
                        )
                    }

                    // 12-key Number Pad + APPS
                    SonyNumpad(
                        bottomRightLabel = "APPS",
                        bottomRightIrcc = BraviaIrcc.APPS,
                        onIrcc = onIrcc
                    )

                    // Branded Pills: Google Play & NETFLIX
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SonyKey(
                            onClick = { onIrcc(BraviaIrcc.GOOGLE_PLAY) },
                            label = "Google Play",
                            containerColor = PowerRedContainer,
                            contentColor = PowerRed,
                            borderColor = PowerRed.copy(alpha = 0.55f),
                            modifier = Modifier.weight(1f)
                        )
                        SonyKey(
                            onClick = { onLaunchApp("Netflix") },
                            label = "NETFLIX",
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = NetflixRed,
                            borderColor = NetflixRed.copy(alpha = 0.65f),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Color row in exact X800H order: Yellow, Blue, Red, Green
                    SonyColorRow(onIrcc = onIrcc)

                    // GUIDE / Assistant Mic / DVR
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SonyKey(onClick = { onIrcc(BraviaIrcc.GUIDE) }, label = "GUIDE", modifier = Modifier.weight(1f))
                        SonyKey(
                            onClick = onOpenVoice,
                            icon = Icons.Rounded.Mic,
                            contentDescription = "Voice assistant",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary,
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                            shape = CircleShape,
                            modifier = Modifier.weight(0.9f).testTag("x800h_voice")
                        )
                        SonyKey(onClick = { onIrcc(BraviaIrcc.DVR) }, label = "DVR", modifier = Modifier.weight(1f))
                    }

                    // INPUT / Touchpad switch / Settings gear
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SonyKey(onClick = { onIrcc(BraviaIrcc.INPUT) }, label = "INPUT", modifier = Modifier.weight(1f))
                        SonyKey(
                            onClick = { onNavModeChange(if (useTouchpad) NavMode.DPAD else NavMode.TOUCHPAD) },
                            icon = Icons.Rounded.TouchApp,
                            label = if (useTouchpad) "PAD" else "DPAD",
                            contentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        SonyKey(
                            onClick = { onIrcc(BraviaIrcc.SETTINGS) },
                            icon = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Navigation Pad (Radial D-Pad or Gesture Touchpad)
                    if (useTouchpad) {
                        GestureTouchpad(onCommand = onIrcc, scale = 0.85f)
                    } else {
                        RadialDpad(onCommand = onIrcc, scale = 0.88f)
                    }

                    // BACK / TV / HOME
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SonyKey(onClick = { onIrcc(BraviaIrcc.RETURN) }, icon = Icons.AutoMirrored.Rounded.ArrowBack, label = "BACK", modifier = Modifier.weight(1f))
                        SonyKey(onClick = { onIrcc(BraviaIrcc.TV) }, label = "TV", modifier = Modifier.weight(0.85f))
                        SonyKey(
                            onClick = { onIrcc(BraviaIrcc.HOME) },
                            icon = Icons.Rounded.Home,
                            label = "HOME",
                            contentColor = MaterialTheme.colorScheme.primary,
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Dual Vertical Rockers: VOL | JUMP / MUTE | CH
                    SonyVolumeChannelRockers(isMuted = isMuted, onIrcc = onIrcc)

                    // AUDIO / SUBTITLE (CC) / HELP
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SonyKey(onClick = { onIrcc(BraviaIrcc.AUDIO) }, label = "AUDIO", modifier = Modifier.weight(1f))
                        SonyKey(onClick = { onIrcc(BraviaIrcc.SUBTITLE) }, label = "CC / SUB", modifier = Modifier.weight(1f))
                        SonyKey(onClick = { onIrcc(BraviaIrcc.HELP) }, label = "HELP", modifier = Modifier.weight(1f))
                    }

                    // Transport Row 1: Rewind / Play / Forward
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SonyKey(onClick = { onIrcc(BraviaIrcc.REWIND) }, icon = Icons.Rounded.FastRewind, contentDescription = "Rewind", modifier = Modifier.weight(1f))
                        SonyKey(onClick = { onIrcc(BraviaIrcc.PLAY) }, icon = Icons.Rounded.PlayArrow, contentDescription = "Play", contentColor = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1.2f))
                        SonyKey(onClick = { onIrcc(BraviaIrcc.FORWARD) }, icon = Icons.Rounded.FastForward, contentDescription = "Forward", modifier = Modifier.weight(1f))
                    }

                    // Transport Row 2: REC / Pause / Display
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SonyKey(
                            onClick = { onIrcc(BraviaIrcc.REC) },
                            icon = Icons.Rounded.FiberManualRecord,
                            label = "REC",
                            contentColor = PowerRed,
                            borderColor = PowerRed.copy(alpha = 0.5f),
                            modifier = Modifier.weight(1f)
                        )
                        SonyKey(onClick = { onIrcc(BraviaIrcc.PAUSE) }, icon = Icons.Rounded.Pause, label = "PAUSE", modifier = Modifier.weight(1f))
                        SonyKey(onClick = { onIrcc(BraviaIrcc.DISPLAY) }, label = "DISPLAY", modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/**
 * Full Sony KDL-60W630B Classic BRAVIA remote layout modeled after the physical remote.
 */
@Composable
fun ClassicBraviaRemoteContent(
    isPoweredOn: Boolean,
    isMuted: Boolean,
    navMode: NavMode,
    onNavModeChange: (NavMode) -> Unit,
    onPowerToggle: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenText: () -> Unit,
    onPasteQuick: () -> Unit,
    onIrcc: (BraviaIrcc) -> Unit,
    onLaunchApp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val useTouchpad = navMode == NavMode.TOUCHPAD

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 28.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().testTag("remote_style_classic")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    // Top Row: INPUT, Voice/Text/Paste, Signature Green POWER
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SonyKey(onClick = { onIrcc(BraviaIrcc.INPUT) }, label = "INPUT", modifier = Modifier.weight(1.1f))
                        SonyKey(onClick = onOpenVoice, icon = Icons.Rounded.Mic, contentDescription = "Voice", contentColor = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(0.75f))
                        SonyKey(onClick = onOpenText, icon = Icons.Rounded.Keyboard, contentDescription = "Text", modifier = Modifier.weight(0.75f))
                        SonyKey(onClick = onPasteQuick, icon = Icons.Rounded.ContentPasteGo, contentDescription = "Paste", contentColor = BraviaCyan, modifier = Modifier.weight(0.75f))
                        SonyKey(
                            onClick = onPowerToggle,
                            label = "PWR",
                            containerColor = if (isPoweredOn) EmeraldOnline.copy(alpha = 0.28f) else EmeraldOnline.copy(alpha = 0.16f),
                            contentColor = EmeraldOnline,
                            borderColor = EmeraldOnline.copy(alpha = 0.65f),
                            modifier = Modifier.weight(1.05f).testTag("classic_power")
                        )
                    }

                    // Classic Utility Row: PIC OFF / SYNC MENU / i-MANUAL / RELATED SEARCH
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SonyKey(onClick = { onIrcc(BraviaIrcc.PICTURE_OFF) }, label = "PIC\nOFF", compactText = true, modifier = Modifier.weight(1f))
                        SonyKey(onClick = { onIrcc(BraviaIrcc.SYNC_MENU) }, label = "SYNC\nMENU", compactText = true, modifier = Modifier.weight(1f))
                        SonyKey(onClick = { onIrcc(BraviaIrcc.I_MANUAL) }, label = "i-MAN\n?", compactText = true, modifier = Modifier.weight(1f))
                        SonyKey(onClick = { onIrcc(BraviaIrcc.RELATED_SEARCH) }, label = "REL.\nSRCH", compactText = true, modifier = Modifier.weight(1f))
                    }

                    // Media Top Row: PREV / PAUSE / STOP / NEXT
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SonyKey(onClick = { onIrcc(BraviaIrcc.PREV) }, icon = Icons.Rounded.SkipPrevious, contentDescription = "Previous", modifier = Modifier.weight(1f))
                        SonyKey(onClick = { onIrcc(BraviaIrcc.PAUSE) }, icon = Icons.Rounded.Pause, contentDescription = "Pause", modifier = Modifier.weight(1f))
                        SonyKey(onClick = { onIrcc(BraviaIrcc.STOP) }, icon = Icons.Rounded.Stop, contentDescription = "Stop", modifier = Modifier.weight(1f))
                        SonyKey(onClick = { onIrcc(BraviaIrcc.NEXT) }, icon = Icons.Rounded.SkipNext, contentDescription = "Next", modifier = Modifier.weight(1f))
                    }

                    // Media Main Row: Rewind / PLAY / Forward
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SonyKey(onClick = { onIrcc(BraviaIrcc.REWIND) }, icon = Icons.Rounded.FastRewind, contentDescription = "Rewind", modifier = Modifier.weight(1f))
                        SonyKey(onClick = { onIrcc(BraviaIrcc.PLAY) }, icon = Icons.Rounded.PlayArrow, label = "PLAY", contentColor = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1.3f))
                        SonyKey(onClick = { onIrcc(BraviaIrcc.FORWARD) }, icon = Icons.Rounded.FastForward, contentDescription = "Forward", modifier = Modifier.weight(1f))
                    }

                    // Color row in exact W630B order: Yellow, Blue, Red, Green
                    SonyColorRow(onIrcc = onIrcc)

                    // Mode row: SOCIAL VIEW / APPS / FOOTBALL
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SonyKey(onClick = { onIrcc(BraviaIrcc.SOCIAL_VIEW) }, label = "SOCIAL", compactText = true, modifier = Modifier.weight(1f))
                        SonyKey(onClick = { onIrcc(BraviaIrcc.APPS) }, label = "APPS", compactText = true, modifier = Modifier.weight(1f))
                        SonyKey(
                            onClick = { onNavModeChange(if (useTouchpad) NavMode.DPAD else NavMode.TOUCHPAD) },
                            label = if (useTouchpad) "PAD" else "DPAD",
                            contentColor = MaterialTheme.colorScheme.primary,
                            compactText = true,
                            modifier = Modifier.weight(0.85f)
                        )
                        SonyKey(onClick = { onIrcc(BraviaIrcc.FOOTBALL) }, label = "FOOTBALL", compactText = true, modifier = Modifier.weight(1.1f))
                    }

                    // Signature W630B Ring Cluster: DISCOVER / NETFLIX + SEN / D-Pad / OPTIONS + RETURN / HOME
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SonyKey(
                                    onClick = { onIrcc(BraviaIrcc.DISCOVER) },
                                    label = "DISCOVER",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                SonyKey(
                                    onClick = { onLaunchApp("Netflix") },
                                    label = "NETFLIX",
                                    containerColor = PowerRedContainer,
                                    contentColor = NetflixRed,
                                    borderColor = NetflixRed.copy(alpha = 0.6f),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SonyKey(
                                    onClick = { onIrcc(BraviaIrcc.SEN) },
                                    label = "SEN",
                                    compactText = true,
                                    modifier = Modifier.weight(0.75f).height(88.dp)
                                )
                                Box(modifier = Modifier.weight(2.5f)) {
                                    if (useTouchpad) {
                                        GestureTouchpad(onCommand = onIrcc, scale = 0.72f)
                                    } else {
                                        RadialDpad(onCommand = onIrcc, scale = 0.74f)
                                    }
                                }
                                SonyKey(
                                    onClick = { onIrcc(BraviaIrcc.OPTIONS) },
                                    label = "OPT",
                                    compactText = true,
                                    modifier = Modifier.weight(0.75f).height(88.dp)
                                )
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SonyKey(onClick = { onIrcc(BraviaIrcc.RETURN) }, label = "RETURN", modifier = Modifier.weight(1f))
                                SonyKey(
                                    onClick = { onIrcc(BraviaIrcc.HOME) },
                                    label = "HOME",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Info Strip: KEY PAD / DISPLAY / GUIDE
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SonyKey(onClick = { onIrcc(BraviaIrcc.KEYPAD) }, label = "KEY PAD", compactText = true, modifier = Modifier.weight(1f))
                        SonyKey(onClick = { onIrcc(BraviaIrcc.DISPLAY) }, label = "DISPLAY", compactText = true, modifier = Modifier.weight(1f))
                        SonyKey(onClick = { onIrcc(BraviaIrcc.GUIDE) }, label = "GUIDE", compactText = true, modifier = Modifier.weight(1f))
                    }

                    // 12-key Number Pad + CC
                    SonyNumpad(
                        bottomRightLabel = "CC",
                        bottomRightIrcc = BraviaIrcc.SUBTITLE,
                        onIrcc = onIrcc
                    )

                    // Bottom Rockers: MUTING, VOL +/-, CH +/-, JUMP
                    SonyVolumeChannelRockers(isMuted = isMuted, onIrcc = onIrcc)
                }
            }
        }
    }
}

@Composable
private fun SonyColorRow(onIrcc: (BraviaIrcc) -> Unit) {
    // Matches the exact Yellow / Blue / Red / Green physical order on both Sony remotes.
    val buttons = listOf(
        Triple(BraviaIrcc.YELLOW, "Y", KeyYellow),
        Triple(BraviaIrcc.BLUE, "B", KeyBlue),
        Triple(BraviaIrcc.RED, "R", KeyRed),
        Triple(BraviaIrcc.GREEN, "G", KeyGreen)
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        buttons.forEach { (ircc, label, tint) ->
            SonyKey(
                onClick = { onIrcc(ircc) },
                label = label,
                containerColor = tint.copy(alpha = 0.2f),
                contentColor = tint,
                borderColor = tint.copy(alpha = 0.65f),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SonyNumpad(
    bottomRightLabel: String,
    bottomRightIrcc: BraviaIrcc,
    onIrcc: (BraviaIrcc) -> Unit
) {
    val rows = listOf(
        listOf(BraviaIrcc.NUM_1 to "1", BraviaIrcc.NUM_2 to "2", BraviaIrcc.NUM_3 to "3"),
        listOf(BraviaIrcc.NUM_4 to "4", BraviaIrcc.NUM_5 to "5", BraviaIrcc.NUM_6 to "6"),
        listOf(BraviaIrcc.NUM_7 to "7", BraviaIrcc.NUM_8 to "8", BraviaIrcc.NUM_9 to "9"),
        listOf(BraviaIrcc.DOT to "•", BraviaIrcc.NUM_0 to "0", bottomRightIrcc to bottomRightLabel)
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { (ircc, label) ->
                    SonyKey(
                        onClick = { onIrcc(ircc) },
                        label = label,
                        compactText = label.length > 2,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SonyVolumeChannelRockers(
    isMuted: Boolean,
    onIrcc: (BraviaIrcc) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // VOL rocker
        Column(
            modifier = Modifier
                .weight(1f)
                .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(18.dp))
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SonyKey(onClick = { onIrcc(BraviaIrcc.VOLUME_UP) }, icon = Icons.Rounded.Add, contentDescription = "Volume Up", contentColor = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth())
            Text("VOL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SonyKey(onClick = { onIrcc(BraviaIrcc.VOLUME_DOWN) }, icon = Icons.Rounded.Remove, contentDescription = "Volume Down", modifier = Modifier.fillMaxWidth())
        }

        // Center JUMP / MUTE
        Column(
            modifier = Modifier.weight(0.9f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SonyKey(onClick = { onIrcc(BraviaIrcc.JUMP) }, label = "JUMP", compactText = true, modifier = Modifier.fillMaxWidth())
            SonyKey(
                onClick = { onIrcc(BraviaIrcc.MUTE) },
                icon = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                label = if (isMuted) "MUTED" else "MUTE",
                compactText = true,
                containerColor = if (isMuted) PowerRedContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = if (isMuted) PowerRed else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // CH rocker
        Column(
            modifier = Modifier
                .weight(1f)
                .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(18.dp))
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SonyKey(onClick = { onIrcc(BraviaIrcc.CHANNEL_UP) }, icon = Icons.Rounded.KeyboardArrowUp, contentDescription = "Channel Up", modifier = Modifier.fillMaxWidth())
            Text("CH", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SonyKey(onClick = { onIrcc(BraviaIrcc.CHANNEL_DOWN) }, icon = Icons.Rounded.KeyboardArrowDown, contentDescription = "Channel Down", modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SonyKey(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    label: String? = null,
    contentDescription: String = label ?: "",
    compactText: Boolean = false,
    shape: Shape = RoundedCornerShape(14.dp),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
) {
    Surface(
        onClick = onClick,
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (!label.isNullOrBlank()) {
                if (icon != null) Spacer(Modifier.size(3.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = if (compactText) 10.sp else 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 12.sp
                    ),
                    color = contentColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

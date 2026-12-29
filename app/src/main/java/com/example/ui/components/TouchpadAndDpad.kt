package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.TouchApp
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.BraviaIrcc
import com.example.ui.theme.BraviaCyan
import kotlin.math.abs

@Composable
fun RadialDpad(
    onCommand: (BraviaIrcc) -> Unit,
    scale: Float = 1f,
    modifier: Modifier = Modifier
) {
    val outerSize = (212 * scale).dp
    val centerSize = (78 * scale).dp

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(outerSize),
            contentAlignment = Alignment.Center
        ) {
            // Subtle radial metallic ring backdrop
            val ringColor = MaterialTheme.colorScheme.outline
            val surfaceHi = MaterialTheme.colorScheme.surfaceContainerHighest
            val surfaceLo = MaterialTheme.colorScheme.surfaceContainerLow
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(surfaceHi, surfaceLo),
                        center = Offset(size.width * 0.4f, size.height * 0.3f),
                        radius = r * 1.1f
                    ),
                    radius = r
                )
                drawCircle(
                    color = ringColor.copy(alpha = 0.8f),
                    radius = r - 2f,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5f)
                )
                drawCircle(
                    color = BraviaCyan.copy(alpha = 0.14f),
                    radius = r * 0.62f,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f)
                )
            }

            // Up
            Surface(
                onClick = { onCommand(BraviaIrcc.UP) },
                shape = CircleShape,
                color = Color.Transparent,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
                    .size(56.dp)
                    .testTag("dpad_up_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Navigate up",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            // Down
            Surface(
                onClick = { onCommand(BraviaIrcc.DOWN) },
                shape = CircleShape,
                color = Color.Transparent,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
                    .size(56.dp)
                    .testTag("dpad_down_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Navigate down",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            // Left
            Surface(
                onClick = { onCommand(BraviaIrcc.LEFT) },
                shape = CircleShape,
                color = Color.Transparent,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
                    .size(56.dp)
                    .testTag("dpad_left_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Navigate left",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            // Right
            Surface(
                onClick = { onCommand(BraviaIrcc.RIGHT) },
                shape = CircleShape,
                color = Color.Transparent,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp)
                    .size(56.dp)
                    .testTag("dpad_right_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Navigate right",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            // OK Center
            Surface(
                onClick = { onCommand(BraviaIrcc.CONFIRM) },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
                tonalElevation = 6.dp,
                modifier = Modifier
                    .size(centerSize)
                    .testTag("dpad_ok_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "OK",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TactileRemoteButton(
                onClick = { onCommand(BraviaIrcc.RETURN) },
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                label = "Back",
                modifier = Modifier.weight(1f),
                testTag = "btn_back"
            )
            TactileRemoteButton(
                onClick = { onCommand(BraviaIrcc.HOME) },
                icon = Icons.Rounded.Home,
                label = "Home",
                contentColor = MaterialTheme.colorScheme.primary,
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                modifier = Modifier.weight(1f),
                testTag = "btn_home"
            )
            TactileRemoteButton(
                onClick = { onCommand(BraviaIrcc.ACTION_MENU) },
                icon = Icons.Rounded.MoreHoriz,
                label = "Menu",
                modifier = Modifier.weight(1f),
                testTag = "btn_menu"
            )
        }
    }
}

/**
 * Responsive gesture touchpad: swipe up/down/left/right to navigate, tap to Confirm (OK), double-tap for Back.
 */
@Composable
fun GestureTouchpad(
    onCommand: (BraviaIrcc) -> Unit,
    scale: Float = 1f,
    modifier: Modifier = Modifier
) {
    var fingerPos by remember { mutableStateOf<Offset?>(null) }
    var lastGesture by remember { mutableStateOf("Swipe to navigate · Tap for OK · 2× Tap for Back") }
    var dragAccumX by remember { mutableStateOf(0f) }
    var dragAccumY by remember { mutableStateOf(0f) }

    val padHeight = (212 * scale).dp
    val stepThresholdPx = 78f
    val borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(padHeight)
                .clip(RoundedCornerShape(22.dp))
                .background(surfaceColor)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            lastGesture = "OK"
                            onCommand(BraviaIrcc.CONFIRM)
                        },
                        onDoubleTap = {
                            lastGesture = "Back"
                            onCommand(BraviaIrcc.RETURN)
                        },
                        onLongPress = {
                            lastGesture = "Options"
                            onCommand(BraviaIrcc.OPTIONS)
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            fingerPos = offset
                            dragAccumX = 0f
                            dragAccumY = 0f
                        },
                        onDragEnd = {
                            fingerPos = null
                            dragAccumX = 0f
                            dragAccumY = 0f
                        },
                        onDragCancel = {
                            fingerPos = null
                            dragAccumX = 0f
                            dragAccumY = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            fingerPos = change.position
                            dragAccumX += dragAmount.x
                            dragAccumY += dragAmount.y
                            if (abs(dragAccumX) >= stepThresholdPx || abs(dragAccumY) >= stepThresholdPx) {
                                if (abs(dragAccumX) > abs(dragAccumY)) {
                                    if (dragAccumX > 0) {
                                        lastGesture = "Right →"
                                        onCommand(BraviaIrcc.RIGHT)
                                    } else {
                                        lastGesture = "← Left"
                                        onCommand(BraviaIrcc.LEFT)
                                    }
                                    dragAccumX = 0f
                                    dragAccumY *= 0.3f
                                } else {
                                    if (dragAccumY > 0) {
                                        lastGesture = "Down ↓"
                                        onCommand(BraviaIrcc.DOWN)
                                    } else {
                                        lastGesture = "↑ Up"
                                        onCommand(BraviaIrcc.UP)
                                    }
                                    dragAccumY = 0f
                                    dragAccumX *= 0.3f
                                }
                            }
                        }
                    )
                }
                .testTag("gesture_touchpad"),
            contentAlignment = Alignment.Center
        ) {
            // Subtle dot grid + glow cursor
            val gridDot = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.16f)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cols = 9
                val rows = 6
                val dx = size.width / (cols + 1)
                val dy = size.height / (rows + 1)
                for (r in 1..rows) {
                    for (c in 1..cols) {
                        drawCircle(
                            color = gridDot,
                            radius = 3f,
                            center = Offset(c * dx, r * dy)
                        )
                    }
                }
                fingerPos?.let { pos ->
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(BraviaCyan.copy(alpha = 0.45f), Color.Transparent),
                            center = pos,
                            radius = 90f
                        ),
                        radius = 90f,
                        center = pos
                    )
                    drawCircle(color = BraviaCyan, radius = 10f, center = pos)
                }
                drawRoundRect(
                    color = borderColor,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(22.dp.toPx(), 22.dp.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5f)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = "Touchpad surface",
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = lastGesture,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TactileRemoteButton(
                onClick = { onCommand(BraviaIrcc.RETURN) },
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                label = "Back",
                modifier = Modifier.weight(1f)
            )
            TactileRemoteButton(
                onClick = { onCommand(BraviaIrcc.HOME) },
                icon = Icons.Rounded.Home,
                label = "Home",
                contentColor = MaterialTheme.colorScheme.primary,
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                modifier = Modifier.weight(1f)
            )
            TactileRemoteButton(
                onClick = { onCommand(BraviaIrcc.OPTIONS) },
                icon = Icons.Rounded.MoreHoriz,
                label = "Options",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

package com.mhbaji.stikenyong.features.control

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

enum class JoystickOrientation { VERTICAL, HORIZONTAL }

private val KnobRadius = 28.dp

/**
 * One-axis joystick. [value] runs from -1 to 1 and is 0 at rest.
 * Vertical: up is +1. Horizontal: right is +1.
 * Letting go reports 0 and the knob springs back to the centre.
 * Every joystick tracks its own finger, so two can be used at once.
 */
@Composable
fun AxisJoystick(
    orientation: JoystickOrientation,
    value: Float,
    onValueChange: (Float) -> Unit,
    startLabel: String,
    endLabel: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val vertical = orientation == JoystickOrientation.VERTICAL
    var dragging by remember { mutableStateOf(false) }
    val shown by animateFloatAsState(
        targetValue = value,
        animationSpec = if (dragging) {
            snap()
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
        },
        label = "knob",
    )
    val latestOnChange by rememberUpdatedState(onValueChange)

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val tickColor = MaterialTheme.colorScheme.outline
    val knobColor = if (dragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier.alpha(if (enabled) 1f else 0.4f).pointerInput(vertical, enabled) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val knobRadius = KnobRadius.toPx()
                val extent = (if (vertical) size.height else size.width).toFloat()
                val half = (extent / 2f - knobRadius).coerceAtLeast(1f)

                fun valueAt(p: Offset): Float {
                    val raw = if (vertical) (extent / 2f - p.y) / half else (p.x - extent / 2f) / half
                    return raw.coerceIn(-1f, 1f)
                }

                val down = awaitFirstDown()
                down.consume()
                dragging = true
                latestOnChange(valueAt(down.position))
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break
                    latestOnChange(valueAt(change.position))
                    change.consume()
                }
                dragging = false
                latestOnChange(0f)
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = KnobRadius.toPx()
            val w = size.width
            val h = size.height
            val c = Offset(w / 2f, h / 2f)

            drawRoundRect(color = trackColor, cornerRadius = CornerRadius(minOf(w, h) / 2f))

            val tick = 3.dp.toPx()
            if (vertical) {
                drawLine(tickColor, Offset(w * 0.3f, c.y), Offset(w * 0.7f, c.y), strokeWidth = tick)
            } else {
                drawLine(tickColor, Offset(c.x, h * 0.3f), Offset(c.x, h * 0.7f), strokeWidth = tick)
            }

            val half = (if (vertical) h else w) / 2f - r
            val knob = if (vertical) Offset(c.x, c.y - shown * half) else Offset(c.x + shown * half, c.y)
            drawCircle(color = knobColor, radius = r, center = knob)
        }

        val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
        if (vertical) {
            Column(
                modifier = Modifier.fillMaxSize().padding(vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(startLabel, style = MaterialTheme.typography.labelMedium, color = labelColor)
                Text(endLabel, style = MaterialTheme.typography.labelMedium, color = labelColor)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(startLabel, style = MaterialTheme.typography.labelMedium, color = labelColor)
                Text(endLabel, style = MaterialTheme.typography.labelMedium, color = labelColor)
            }
        }
    }
}

/** Press and hold: reports true on touch down and false on release. */
@Composable
fun HoldButton(
    label: String,
    pressed: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val latestOnChange by rememberUpdatedState(onChange)
    val color = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer
    Box(
        modifier = modifier
            .size(width = 96.dp, height = 56.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RoundedCornerShape(16.dp))
            .background(color)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(onPress = {
                    latestOnChange(true)
                    tryAwaitRelease()
                    latestOnChange(false)
                })
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

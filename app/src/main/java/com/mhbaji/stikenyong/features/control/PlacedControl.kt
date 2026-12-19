package com.mhbaji.stikenyong.features.control

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.mhbaji.stikenyong.data.profiles.WidgetLayout
import kotlin.math.roundToInt

/**
 * Puts a control at its saved place inside an area of [areaWidth] x [areaHeight] pixels.
 * While [editing], dragging the control moves it ([onMove]) and dragging the dot in its
 * bottom-right corner resizes it ([onResize]). Both report changes as fractions of the area.
 */
@Composable
fun PlacedControl(
    layout: WidgetLayout,
    areaWidth: Float,
    areaHeight: Float,
    editing: Boolean,
    onMove: (dx: Float, dy: Float) -> Unit,
    onResize: (dw: Float, dh: Float) -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val latestMove by rememberUpdatedState(onMove)
    val latestResize by rememberUpdatedState(onResize)
    val latestWidth by rememberUpdatedState(areaWidth)
    val latestHeight by rememberUpdatedState(areaHeight)

    Box(
        modifier = Modifier
            .offset { IntOffset((layout.x * areaWidth).roundToInt(), (layout.y * areaHeight).roundToInt()) }
            .size(
                width = with(density) { (layout.width * areaWidth).toDp() },
                height = with(density) { (layout.height * areaHeight).toDp() },
            ),
    ) {
        content()

        if (editing) {
            // Drag anywhere on the control to move it.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                    .pointerInput(Unit) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            latestMove(drag.x / latestWidth, drag.y / latestHeight)
                        }
                    },
            )
            // Drag the corner dot to resize.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(44.dp)
                    .pointerInput(Unit) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            latestResize(drag.x / latestWidth, drag.y / latestHeight)
                        }
                    }
                    .padding(13.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
            )
        }
    }
}

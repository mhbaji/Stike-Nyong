package com.mhbaji.stikenyong.features.control

import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.mhbaji.stikenyong.R
import com.mhbaji.stikenyong.data.profiles.Background

/**
 * Covers the screen while the picture is being adjusted: drag to move it, pinch to zoom it in or out.
 * The controls underneath do not react, so nothing is sent by accident.
 */
@Composable
fun PictureAdjustOverlay(
    background: Background,
    onChange: (Background) -> Unit,
    onDone: () -> Unit,
) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    val current by rememberUpdatedState(background)
    val change by rememberUpdatedState(onChange)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { size = it }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (size.width > 0 && size.height > 0) {
                        change(current.adjusted(zoom, pan.x / size.width, pan.y / size.height))
                    }
                }
            },
    ) {
        Surface(
            modifier = Modifier.align(Alignment.TopCenter).padding(8.dp).widthIn(max = 560.dp),
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 6.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.adjust_hint),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                OutlinedButton(onClick = { onChange(current.withPictureReset()) }) {
                    Text(stringResource(R.string.picture_reset))
                }
                Button(onClick = onDone, modifier = Modifier.padding(start = 8.dp)) {
                    Text(stringResource(R.string.done))
                }
            }
        }
    }
}

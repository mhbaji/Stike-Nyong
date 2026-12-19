package com.mhbaji.stikenyong.features.control

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.mhbaji.stikenyong.R
import com.mhbaji.stikenyong.core.protocol.Action
import com.mhbaji.stikenyong.core.protocol.SendMode
import com.mhbaji.stikenyong.core.protocol.Steering
import com.mhbaji.stikenyong.core.protocol.Throttle
import com.mhbaji.stikenyong.core.transport.ConnectionStatus

/**
 * Phase 1 test screen: temporary hold-buttons stand in for the joysticks
 * (Phase 2), and the log shows exactly what would be sent to the car.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen() {
    val scope = rememberCoroutineScope()
    val session = remember { ControlSession(scope) }
    val status by session.transport.status.collectAsState()
    val log by session.transport.log.collectAsState()
    val state by session.state.collectAsState()
    var mode by remember { mutableStateOf(SendMode.ON_PRESS) }
    val connected = status == ConnectionStatus.CONNECTED

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatusIndicator(status)
                Button(onClick = { if (connected) session.disconnect() else session.connect() }) {
                    Text(stringResource(if (connected) R.string.disconnect else R.string.connect))
                }
                FilterChip(
                    selected = mode == SendMode.STREAM,
                    onClick = { mode = SendMode.STREAM; session.setMode(mode) },
                    label = { Text(stringResource(R.string.mode_stream)) },
                )
                FilterChip(
                    selected = mode == SendMode.ON_PRESS,
                    onClick = { mode = SendMode.ON_PRESS; session.setMode(mode) },
                    label = { Text(stringResource(R.string.mode_on_press)) },
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HoldButton(stringResource(R.string.action_gas), state.throttle == Throttle.GAS) {
                    session.setThrottle(if (it) Throttle.GAS else Throttle.NEUTRAL)
                }
                HoldButton(stringResource(R.string.action_brake), state.throttle == Throttle.BRAKE) {
                    session.setThrottle(if (it) Throttle.BRAKE else Throttle.NEUTRAL)
                }
                HoldButton(stringResource(R.string.action_left), state.steering == Steering.LEFT) {
                    session.setSteering(if (it) Steering.LEFT else Steering.NEUTRAL)
                }
                HoldButton(stringResource(R.string.action_right), state.steering == Steering.RIGHT) {
                    session.setSteering(if (it) Steering.RIGHT else Steering.NEUTRAL)
                }
                HoldButton(stringResource(R.string.action_button, 1), Action.BUTTON_1 in state.pressedButtons) {
                    session.setButton(Action.BUTTON_1, it)
                }
                HoldButton(stringResource(R.string.action_button, 2), Action.BUTTON_2 in state.pressedButtons) {
                    session.setButton(Action.BUTTON_2, it)
                }
                HoldButton(stringResource(R.string.action_button, 3), Action.BUTTON_3 in state.pressedButtons) {
                    session.setButton(Action.BUTTON_3, it)
                }
            }

            Text(
                text = stringResource(R.string.log_title),
                style = MaterialTheme.typography.titleSmall,
            )
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (log.isEmpty()) {
                    item { Text(stringResource(R.string.log_empty)) }
                }
                items(log.asReversed()) { line ->
                    Text(text = line, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}

@Composable
private fun StatusIndicator(status: ConnectionStatus) {
    val (color, labelRes) = when (status) {
        ConnectionStatus.CONNECTED -> Color(0xFF4CAF50) to R.string.status_connected
        ConnectionStatus.CONNECTING -> Color(0xFFFFC107) to R.string.status_connecting
        ConnectionStatus.FAILED -> Color(0xFFF44336) to R.string.status_failed
        ConnectionStatus.DISCONNECTED -> MaterialTheme.colorScheme.outline to R.string.status_disconnected
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(color))
        Text(stringResource(labelRes))
    }
}

/** Press and hold: reports true on touch down and false on release. */
@Composable
private fun HoldButton(label: String, pressed: Boolean, onChange: (Boolean) -> Unit) {
    val color = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    Box(
        modifier = Modifier
            .size(width = 96.dp, height = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(color)
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    onChange(true)
                    tryAwaitRelease()
                    onChange(false)
                })
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(label)
    }
}

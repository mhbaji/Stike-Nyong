package com.mhbaji.stikenyong.features.control

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import android.bluetooth.BluetoothManager
import android.net.ConnectivityManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.mhbaji.stikenyong.R
import com.mhbaji.stikenyong.core.protocol.Action
import com.mhbaji.stikenyong.core.protocol.AxisMapping
import com.mhbaji.stikenyong.core.protocol.SendMode
import com.mhbaji.stikenyong.core.transport.ConnectionStatus
import com.mhbaji.stikenyong.features.connection.ConnectionDialog
import com.mhbaji.stikenyong.features.connection.ConnectionForm

/**
 * Main control screen. Left: steering. Right: gas (up) and brake (down).
 * Middle: three custom buttons and, for now, a log of what is sent to the test connection.
 */
@Composable
fun HomeScreen() {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val session = remember {
        ControlSession(
            scope = scope,
            connectivityManager = context.getSystemService(ConnectivityManager::class.java),
            bluetoothAdapter = context.getSystemService(BluetoothManager::class.java)?.adapter,
        )
    }
    val form = remember { ConnectionForm() }
    var showDialog by remember { mutableStateOf(false) }
    val status by session.status.collectAsState()
    val log by session.log.lines.collectAsState()
    val state by session.state.collectAsState()
    var mode by remember { mutableStateOf(SendMode.ON_PRESS) }
    var steeringAxis by remember { mutableFloatStateOf(0f) }
    var throttleAxis by remember { mutableFloatStateOf(0f) }
    val busy = status == ConnectionStatus.CONNECTED || status == ConnectionStatus.CONNECTING

    // Whenever the link is not connected, the joysticks go back to the centre.
    LaunchedEffect(status) {
        if (status != ConnectionStatus.CONNECTED) {
            steeringAxis = 0f
            throttleAxis = 0f
        }
    }

    // Safety: leaving the app releases everything and sends the neutral characters.
    val lifecycleOwner = context as? LifecycleOwner
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                steeringAxis = 0f
                throttleAxis = 0f
                session.releaseControls()
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose { lifecycleOwner?.lifecycle?.removeObserver(observer) }
    }

    if (showDialog) {
        ConnectionDialog(
            form = form,
            onConnect = {
                form.toConfig()?.let { session.connect(it) }
                showDialog = false
            },
            onDismiss = { showDialog = false },
        )
    }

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
                Button(onClick = { if (busy) session.disconnect() else showDialog = true }) {
                    Text(stringResource(if (busy) R.string.disconnect else R.string.connect))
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

            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Left: steering
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    AxisJoystick(
                        orientation = JoystickOrientation.HORIZONTAL,
                        value = steeringAxis,
                        onValueChange = {
                            steeringAxis = it
                            session.setSteering(AxisMapping.steering(it))
                        },
                        startLabel = stringResource(R.string.action_left),
                        endLabel = stringResource(R.string.action_right),
                        modifier = Modifier.fillMaxWidth().height(112.dp),
                    )
                }

                // Middle: custom buttons and log
                Column(
                    modifier = Modifier.weight(1.2f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for ((index, action) in listOf(Action.BUTTON_1, Action.BUTTON_2, Action.BUTTON_3).withIndex()) {
                            HoldButton(
                                label = stringResource(R.string.action_button, index + 1),
                                pressed = action in state.pressedButtons,
                                onChange = { session.setButton(action, it) },
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.log_title),
                        style = MaterialTheme.typography.labelMedium,
                    )
                    LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (log.isEmpty()) {
                            item { Text(stringResource(R.string.log_empty), style = MaterialTheme.typography.bodySmall) }
                        }
                        items(log.asReversed()) { line ->
                            Text(text = line, fontFamily = FontFamily.Monospace)
                        }
                    }
                }

                // Right: gas (up) and brake (down)
                Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    AxisJoystick(
                        orientation = JoystickOrientation.VERTICAL,
                        value = throttleAxis,
                        onValueChange = {
                            throttleAxis = it
                            session.setThrottle(AxisMapping.throttle(it))
                        },
                        startLabel = stringResource(R.string.action_gas),
                        endLabel = stringResource(R.string.action_brake),
                        modifier = Modifier.fillMaxHeight().width(112.dp),
                    )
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

package com.mhbaji.stikenyong.features.connection

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.mhbaji.stikenyong.R

@Composable
fun ConnectionDialog(
    form: ConnectionForm,
    onConnect: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val adapter = remember { context.getSystemService(BluetoothManager::class.java)?.adapter }

    // Android 12 and newer ask for BLUETOOTH_CONNECT at runtime; older versions need nothing here.
    val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    var permissionGranted by remember {
        mutableStateOf(
            !needsPermission || ContextCompat.checkSelfPermission(
                context, Manifest.permission.BLUETOOTH_CONNECT,
            ) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> permissionGranted = granted }
    val requestPermission = { permissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_connect_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = form.type == ConnectionType.WIFI,
                        onClick = { form.type = ConnectionType.WIFI },
                        label = { Text(stringResource(R.string.connection_wifi)) },
                    )
                    FilterChip(
                        selected = form.type == ConnectionType.BLUETOOTH,
                        onClick = {
                            form.type = ConnectionType.BLUETOOTH
                            if (!permissionGranted) requestPermission()
                        },
                        label = { Text(stringResource(R.string.connection_bluetooth)) },
                    )
                    FilterChip(
                        selected = form.type == ConnectionType.TEST,
                        onClick = { form.type = ConnectionType.TEST },
                        label = { Text(stringResource(R.string.connection_test)) },
                    )
                }
                when (form.type) {
                    ConnectionType.WIFI -> WifiFields(form)
                    ConnectionType.BLUETOOTH -> BluetoothSection(
                        form = form,
                        adapter = adapter,
                        permissionGranted = permissionGranted,
                        onRequestPermission = requestPermission,
                    )
                    ConnectionType.TEST -> Unit
                }
            }
        },
        confirmButton = {
            Button(onClick = onConnect, enabled = form.toConfig() != null) {
                Text(stringResource(R.string.connect))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun WifiFields(form: ConnectionForm) {
    OutlinedTextField(
        value = form.host,
        onValueChange = { form.host = it },
        label = { Text(stringResource(R.string.field_host)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        modifier = Modifier.fillMaxWidth(),
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = form.port,
            onValueChange = { form.port = it.filter(Char::isDigit).take(5) },
            label = { Text(stringResource(R.string.field_port)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.width(120.dp),
        )
        FilterChip(
            selected = !form.udp,
            onClick = { form.udp = false },
            label = { Text(stringResource(R.string.protocol_tcp)) },
        )
        FilterChip(
            selected = form.udp,
            onClick = { form.udp = true },
            label = { Text(stringResource(R.string.protocol_udp)) },
        )
    }
    Text(text = stringResource(R.string.hint_wifi), style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun BluetoothSection(
    form: ConnectionForm,
    adapter: BluetoothAdapter?,
    permissionGranted: Boolean,
    onRequestPermission: () -> Unit,
) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    val enabled = remember(permissionGranted, refresh) { adapter?.isEnabled == true }
    val paired = remember(permissionGranted, enabled, refresh) { pairedDevices(adapter) }

    when {
        adapter == null -> Text(stringResource(R.string.bt_no_adapter))

        !permissionGranted -> {
            Text(stringResource(R.string.bt_permission_needed))
            Button(onClick = onRequestPermission) { Text(stringResource(R.string.bt_allow)) }
        }

        !enabled -> {
            Text(stringResource(R.string.bt_off))
            TextButton(onClick = { refresh++ }) { Text(stringResource(R.string.bt_refresh)) }
        }

        else -> {
            if (paired.isEmpty()) {
                Text(stringResource(R.string.bt_no_paired))
            }
            paired.forEach { device ->
                val selected = form.btAddress == device.address
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = selected,
                            role = Role.RadioButton,
                            onClick = {
                                form.btAddress = device.address
                                form.btName = device.name
                            },
                        )
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = selected, onClick = null)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(device.name)
                        Text(device.address, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { refresh++ }) { Text(stringResource(R.string.bt_refresh)) }
                TextButton(onClick = {
                    context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                }) { Text(stringResource(R.string.bt_open_settings)) }
            }
            Text(text = stringResource(R.string.bt_hint), style = MaterialTheme.typography.bodySmall)
        }
    }
}

package com.mhbaji.stikenyong.features.connection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mhbaji.stikenyong.R

@Composable
fun ConnectionDialog(
    form: ConnectionForm,
    onConnect: () -> Unit,
    onDismiss: () -> Unit,
) {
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
                        selected = form.useWifi,
                        onClick = { form.useWifi = true },
                        label = { Text(stringResource(R.string.connection_wifi)) },
                    )
                    FilterChip(
                        selected = !form.useWifi,
                        onClick = { form.useWifi = false },
                        label = { Text(stringResource(R.string.connection_test)) },
                    )
                }
                if (form.useWifi) {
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
                    Text(
                        text = stringResource(R.string.hint_wifi),
                        style = MaterialTheme.typography.bodySmall,
                    )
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

package com.mhbaji.stikenyong.features.control

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.mhbaji.stikenyong.R

/** Shows what was sent, newest first. Handy for checking a connection without a car. */
@Composable
fun SendLogDialog(lines: List<String>, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.log_title)) },
        text = {
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp)) {
                if (lines.isEmpty()) {
                    item { Text(stringResource(R.string.log_empty)) }
                }
                items(lines.asReversed()) { line ->
                    Text(text = line, fontFamily = FontFamily.Monospace)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) { Text(stringResource(R.string.done)) }
        },
    )
}

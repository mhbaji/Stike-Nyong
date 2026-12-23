package com.mhbaji.stikenyong.features.ads

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mhbaji.stikenyong.R

private enum class Stage { INFO, PARENT }

/**
 * Asks before a rewarded ad: explains the deal, then asks a parent to answer a question.
 * [onWatchAd] starts the ad; it calls its argument if no ad could be shown.
 */
@Composable
fun UnlockGalleryDialog(
    canShowAd: Boolean,
    onWatchAd: (onUnavailable: () -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var stage by remember { mutableStateOf(Stage.INFO) }
    var gate by remember { mutableStateOf(ParentGate()) }
    var answer by remember { mutableStateOf("") }
    var problem by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.unlock_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    !canShowAd -> Text(stringResource(R.string.unlock_disconnect_first))

                    stage == Stage.INFO -> Text(stringResource(R.string.unlock_message))

                    else -> {
                        Text(stringResource(R.string.parent_check_message, gate.a, gate.b))
                        OutlinedTextField(
                            value = answer,
                            onValueChange = {
                                answer = it.filter(Char::isDigit).take(3)
                                problem = null
                            },
                            label = { Text(stringResource(R.string.parent_check_answer)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = problem != null,
                        )
                    }
                }
                problem?.let {
                    Text(
                        text = stringResource(it),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            when {
                !canShowAd -> TextButton(onClick = onDismiss) { Text(stringResource(R.string.done)) }

                stage == Stage.INFO -> TextButton(onClick = { stage = Stage.PARENT }) {
                    Text(stringResource(R.string.unlock_continue))
                }

                else -> TextButton(
                    enabled = answer.isNotBlank(),
                    onClick = {
                        if (gate.check(answer)) {
                            onWatchAd { problem = R.string.unlock_ad_unavailable }
                        } else {
                            // A new question each time, so guessing does not help.
                            gate = ParentGate()
                            answer = ""
                            problem = R.string.parent_check_wrong
                        }
                    },
                ) { Text(stringResource(R.string.unlock_watch_ad)) }
            }
        },
        dismissButton = {
            if (canShowAd) TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.mhbaji.stikenyong.features.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mhbaji.stikenyong.R
import com.mhbaji.stikenyong.core.protocol.Action
import com.mhbaji.stikenyong.core.protocol.SendMode
import com.mhbaji.stikenyong.core.protocol.Terminator
import com.mhbaji.stikenyong.data.profiles.Background
import com.mhbaji.stikenyong.data.profiles.BackgroundKind
import com.mhbaji.stikenyong.data.profiles.ControlLayout
import com.mhbaji.stikenyong.data.profiles.Profile
import com.mhbaji.stikenyong.data.profiles.ThemeMode
import com.mhbaji.stikenyong.features.connection.ConnectionEditor
import kotlin.math.roundToInt

/**
 * Settings for the profile being edited. Every change goes to [onChange] as a new draft;
 * nothing is saved until the user taps Save on the main screen.
 */
@Composable
fun SettingsDialog(
    draft: Profile,
    onChange: (Profile) -> Unit,
    language: String,
    onLanguageChange: (String) -> Unit,
    onPickImage: () -> Unit,
    galleryLocked: Boolean,
    galleryNote: String?,
    editing: Boolean,
    canSave: Boolean,
    onEdit: () -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    onEditLayout: () -> Unit,
    onAdjustPicture: () -> Unit,
    onClose: () -> Unit,
    bannerSlot: (@Composable () -> Unit)? = null,
) {
    // Drawn over the main screen instead of in a separate window, so closing it can never leave a window behind.
    BackHandler(onBack = onClose)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .pointerInput(editing) { detectTapGestures { if (!editing) onClose() } }
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(12.dp)
                .pointerInput(Unit) { detectTapGestures { } },
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 6.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    if (editing) {
                        TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
                        Button(onClick = onSave, enabled = canSave) { Text(stringResource(R.string.save)) }
                    } else {
                        OutlinedButton(onClick = onEdit) { Text(stringResource(R.string.edit)) }
                        Button(onClick = onClose) { Text(stringResource(R.string.done)) }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (!editing) {
                        Text(stringResource(R.string.settings_view_hint), style = MaterialTheme.typography.bodySmall)
                    }
                    Box {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.alpha(if (editing) 1f else 0.7f),
                    ) {
                    SectionTitle(R.string.section_profile)
                    OutlinedTextField(
                        value = draft.name,
                        onValueChange = { onChange(draft.copy(name = it.take(Profile.MAX_NAME_LENGTH))) },
                        label = { Text(stringResource(R.string.setting_profile_name)) },
                        singleLine = true,
                        isError = draft.name.isBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    SectionTitle(R.string.section_connection)
                    ConnectionEditor(
                        settings = draft.connection,
                        onChange = { onChange(draft.copy(connection = it)) },
                    )

                    SectionTitle(R.string.section_sending)
                    SendingSection(draft, onChange)

                    SectionTitle(R.string.section_characters)
                    CharactersSection(draft, onChange)

                    SectionTitle(R.string.section_buttons)
                    ButtonsSection(draft, onChange)

                    SectionTitle(R.string.section_appearance)
                    AppearanceSection(
                        draft, onChange, language, onLanguageChange, onPickImage, galleryLocked, galleryNote, editing, onEditLayout, onAdjustPicture,
                    )
                    }
                    // Read-only: swallow taps so nothing can be changed without pressing Edit.
                    if (!editing) {
                        Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { } })
                    }
                    }
                }
                // The ad sits at the bottom, far from Edit / Save / Cancel, and never while editing.
                if (!editing && bannerSlot != null) {
                    Box(Modifier.padding(top = 8.dp)) { bannerSlot() }
                }
            }
        }
        }
}

@Composable
private fun SectionTitle(textRes: Int) {
    Text(
        text = stringResource(textRes),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun SendingSection(draft: Profile, onChange: (Profile) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.setting_send_mode))
        FilterChip(
            selected = draft.sendMode == SendMode.STREAM,
            onClick = { onChange(draft.copy(sendMode = SendMode.STREAM)) },
            label = { Text(stringResource(R.string.mode_stream)) },
        )
        FilterChip(
            selected = draft.sendMode == SendMode.ON_PRESS,
            onClick = { onChange(draft.copy(sendMode = SendMode.ON_PRESS)) },
            label = { Text(stringResource(R.string.mode_on_press)) },
        )
    }

    Text(stringResource(R.string.setting_interval, draft.streamIntervalMs.toInt()))
    Slider(
        value = draft.streamIntervalMs.toFloat(),
        onValueChange = {
            val rounded = ((it / 10f).roundToInt() * 10).toLong()
            onChange(draft.copy(streamIntervalMs = rounded.coerceIn(Profile.MIN_INTERVAL_MS, Profile.MAX_INTERVAL_MS)))
        },
        valueRange = Profile.MIN_INTERVAL_MS.toFloat()..Profile.MAX_INTERVAL_MS.toFloat(),
    )

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.setting_terminator))
        Terminator.entries.forEach { terminator ->
            FilterChip(
                selected = draft.terminator == terminator,
                onClick = { onChange(draft.copy(terminator = terminator)) },
                label = {
                    Text(
                        stringResource(
                            when (terminator) {
                                Terminator.NONE -> R.string.terminator_none
                                Terminator.LF -> R.string.terminator_lf
                                Terminator.CRLF -> R.string.terminator_crlf
                            },
                        ),
                    )
                },
            )
        }
    }
}

@Composable
private fun CharactersSection(draft: Profile, onChange: (Profile) -> Unit) {
    val problems = draft.commands.conflicts().values.flatten().toSet() + draft.commands.invalidActions().toSet()

    Action.entries.filterNot { it.isButton }.forEach { action ->
        CharRow(
            label = stringResource(actionLabelRes(action)),
            char = draft.commands[action],
            isError = action in problems,
            onChange = { onChange(draft.copy(commands = draft.commands.with(action, it))) },
        )
    }
    if (!draft.commands.isValid) {
        Text(
            text = stringResource(R.string.chars_invalid),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun ButtonsSection(draft: Profile, onChange: (Profile) -> Unit) {
    val problems = draft.commands.conflicts().values.flatten().toSet() + draft.commands.invalidActions().toSet()
    val buttons = Action.entries.filter { it.isButton }

    buttons.forEachIndexed { index, action ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = draft.buttonLabels.getOrElse(index) { "" },
                onValueChange = { text ->
                    val labels = draft.buttonLabels.toMutableList()
                    while (labels.size <= index) labels.add("")
                    labels[index] = text.take(Profile.MAX_BUTTON_LABEL_LENGTH)
                    onChange(draft.copy(buttonLabels = labels))
                },
                label = { Text(stringResource(R.string.action_button, index + 1)) },
                placeholder = { Text(stringResource(R.string.button_name_hint)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            CharField(
                char = draft.commands[action],
                isError = action in problems,
                onChange = { onChange(draft.copy(commands = draft.commands.with(action, it))) },
            )
        }
    }
}

@Composable
private fun AppearanceSection(
    draft: Profile,
    onChange: (Profile) -> Unit,
    language: String,
    onLanguageChange: (String) -> Unit,
    onPickImage: () -> Unit,
    galleryLocked: Boolean,
    galleryNote: String?,
    editing: Boolean,
    onEditLayout: () -> Unit,
    onAdjustPicture: () -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.setting_theme))
        FilterChip(
            selected = draft.theme == ThemeMode.DARK,
            onClick = { onChange(draft.copy(theme = ThemeMode.DARK)) },
            label = { Text(stringResource(R.string.theme_dark)) },
        )
        FilterChip(
            selected = draft.theme == ThemeMode.LIGHT,
            onClick = { onChange(draft.copy(theme = ThemeMode.LIGHT)) },
            label = { Text(stringResource(R.string.theme_light)) },
        )
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.setting_background))
        FilterChip(
            selected = draft.background.kind == BackgroundKind.NONE,
            onClick = { onChange(draft.copy(background = draft.background.copy(kind = BackgroundKind.NONE))) },
            label = { Text(stringResource(R.string.background_default)) },
        )
        FilterChip(
            selected = draft.background.kind == BackgroundKind.COLOR,
            onClick = { onChange(draft.copy(background = draft.background.copy(kind = BackgroundKind.COLOR))) },
            label = { Text(stringResource(R.string.background_color)) },
        )
        FilterChip(
            selected = draft.background.kind == BackgroundKind.IMAGE,
            onClick = { onChange(draft.copy(background = draft.background.copy(kind = BackgroundKind.IMAGE))) },
            label = { Text(stringResource(R.string.background_image)) },
        )
    }
    when (draft.background.kind) {
        BackgroundKind.COLOR -> Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Background.SWATCHES.forEach { swatch ->
                val selected = draft.background.color == swatch
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(swatch))
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = CircleShape,
                        )
                        .clickable { onChange(draft.copy(background = draft.background.copy(color = swatch))) },
                )
            }
        }

        BackgroundKind.IMAGE -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Button(onClick = onPickImage) {
                    Text(stringResource(if (galleryLocked) R.string.unlock_pictures else R.string.choose_image))
                }
                OutlinedButton(
                    onClick = onAdjustPicture,
                    enabled = editing && draft.background.image.isNotBlank(),
                ) { Text(stringResource(R.string.adjust_picture)) }
                Text(
                    stringResource(if (draft.background.image.isBlank()) R.string.image_none else R.string.image_selected),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (galleryNote != null) {
                Text(galleryNote, style = MaterialTheme.typography.bodySmall)
            }
        }

        BackgroundKind.NONE -> Unit
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.setting_language))
        FilterChip(
            selected = language == "en",
            onClick = { onLanguageChange("en") },
            label = { Text(stringResource(R.string.language_english)) },
        )
        FilterChip(
            selected = language == "id",
            onClick = { onLanguageChange("id") },
            label = { Text(stringResource(R.string.language_indonesian)) },
        )
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Button(onClick = onEditLayout, enabled = editing) { Text(stringResource(R.string.edit_layout)) }
        OutlinedButton(onClick = { onChange(draft.copy(layout = ControlLayout())) }) {
            Text(stringResource(R.string.reset_layout))
        }
    }
    Text(stringResource(R.string.layout_hint), style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun CharRow(label: String, char: Char, isError: Boolean, onChange: (Char) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, modifier = Modifier.weight(1f))
        CharField(char, isError, onChange)
    }
}

/** One character. Typing a new character replaces the old one; clearing the box does nothing. */
@Composable
private fun CharField(char: Char, isError: Boolean, onChange: (Char) -> Unit) {
    OutlinedTextField(
        value = char.toString(),
        onValueChange = { text -> text.lastOrNull()?.let(onChange) },
        singleLine = true,
        isError = isError,
        textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center),
        modifier = Modifier.width(76.dp),
    )
}

private fun actionLabelRes(action: Action): Int = when (action) {
    Action.GAS -> R.string.action_gas
    Action.BRAKE -> R.string.action_brake
    Action.THROTTLE_NEUTRAL -> R.string.action_throttle_neutral
    Action.LEFT -> R.string.action_left
    Action.RIGHT -> R.string.action_right
    Action.STEER_NEUTRAL -> R.string.action_steer_neutral
    Action.BUTTON_1, Action.BUTTON_2, Action.BUTTON_3 -> R.string.action_button
}

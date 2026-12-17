package com.matijasokol.notes.ui.components

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow

/**
 * A [TextFieldState] for the state-based text fields that owns its text: [initialText] seeds it once, and every
 * change, including the restored text after recreation, is reported through [onTextChange]. Wrap the caller in
 * `key` when a different value must replace the field's content.
 */
@Composable
fun rememberReportingTextFieldState(
    initialText: String,
    onTextChange: (String) -> Unit,
): TextFieldState {
    val textFieldState = rememberTextFieldState(initialText)
    val currentOnTextChange by rememberUpdatedState(onTextChange)

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }.collect { currentOnTextChange(it) }
    }

    return textFieldState
}

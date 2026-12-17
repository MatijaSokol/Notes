package com.matijasokol.notes.details

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.matijasokol.notes.ui.components.rememberReportingTextFieldState
import com.matijasokol.notes.ui.components.withSharedBounds
import com.matijasokol.notes.ui.sharedelement.SHARED_ELEMENT_KEY_FAB
import com.matijasokol.notes.ui.sharedelement.buildSharedElementKeyContent
import com.matijasokol.notes.ui.sharedelement.buildSharedElementKeyTitle

@Composable
fun DetailsScreen(
    state: NoteDetailsState,
    onEvent: (NoteDetailsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DetailsTopAppBar(
                state = state,
                onTitleChange = { onEvent(NoteDetailsEvent.OnTitleChanged(it)) },
                onBackClick = { onEvent(NoteDetailsEvent.OnBackClick) },
                onSaveClick = { onEvent(NoteDetailsEvent.OnSaveClick(state.title, state.text)) },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .then(
                    when (state.noteId == null) {
                        true -> Modifier.withSharedBounds(SHARED_ELEMENT_KEY_FAB)
                        false -> Modifier.withSharedBounds(buildSharedElementKeyContent(state.noteId))
                    },
                )
                .background(color = Color.LightGray),
        ) {
            BasicTextField(
                state = rememberReportingTextFieldState(state.text) { onEvent(NoteDetailsEvent.OnTextChanged(it)) },
                readOnly = state.saveActive,
                modifier = Modifier.fillMaxSize().padding(16.dp),
            )
        }
    }
}

@Composable
private fun DetailsTopAppBar(
    state: NoteDetailsState,
    onTitleChange: (String) -> Unit,
    onBackClick: () -> Unit,
    onSaveClick: () -> Unit,
) {
    val titleState = rememberReportingTextFieldState(state.title, onTitleChange)
    val noteId = state.noteId
    TopAppBar(
        title = {
            BasicTextField(
                state = titleState,
                lineLimits = TextFieldLineLimits.SingleLine,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        when (noteId != null) {
                            true -> Modifier.withSharedBounds(buildSharedElementKeyTitle(noteId))
                            false -> Modifier
                        },
                    ),
                decorator = { innerTextField ->
                    if (titleState.text.isNotEmpty()) {
                        innerTextField()
                    } else {
                        Text(state.titleLabel)
                    }
                },
                textStyle = TextStyle.Default.copy(fontSize = 20.sp),
            )
        },
        navigationIcon = {
            IconButton(
                onClick = onBackClick,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.Black,
                )
            }
        },
        actions = {
            when (state.saveActive) {
                true -> CircularProgressIndicator(
                    color = Color.Black,
                    modifier = Modifier.padding(end = 10.dp).size(30.dp),
                    strokeWidth = 3.dp,
                )
                false -> IconButton(
                    onClick = onSaveClick,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Save",
                        tint = Color.Black,
                    )
                }
            }
        },
    )
}

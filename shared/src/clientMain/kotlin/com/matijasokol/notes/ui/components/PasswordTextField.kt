package com.matijasokol.notes.ui.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType

@Composable
fun PasswordTextField(
    initialValue: String,
    onValueChange: (String) -> Unit,
    onValueVisibleToggle: () -> Unit,
    modifier: Modifier = Modifier,
    valueVisible: Boolean = false,
    labelValue: String = "",
    icon: ImageVector = Icons.Default.Lock,
    keyboardOptions: KeyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
    trailingIcon: ImageVector = when (valueVisible) {
        true -> Icons.Filled.Visibility
        false -> Icons.Outlined.VisibilityOff
    },
) {
    OutlinedSecureTextField(
        state = rememberReportingTextFieldState(initialValue, onValueChange),
        modifier = modifier,
        textObfuscationMode = when (valueVisible) {
            true -> TextObfuscationMode.Visible
            false -> TextObfuscationMode.Hidden
        },
        label = { Text(text = labelValue) },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = "Password",
            )
        },
        trailingIcon = {
            IconButton(onClick = onValueVisibleToggle) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = if (valueVisible) "Show Password" else "Hide Password",
                )
            }
        },
        keyboardOptions = keyboardOptions,
    )
}

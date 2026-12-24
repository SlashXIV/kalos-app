package com.kalos.app.core.ui.component

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import com.kalos.app.core.ui.theme.KalosShape
import com.kalos.app.core.ui.theme.KalosTheme

/**
 * Outlined text field for entering a short value that selects its whole content on focus,
 * so tapping an existing value to change it doesn't drop the cursor mid-number and append
 * digits (the miss-click that plagued the workout set inputs).
 *
 * String-based API (callers keep their own `String` state and any filtering in [onValueChange]);
 * the select-all behaviour is handled internally via [TextFieldValue].
 * Value in the fixed-width metric face so digits don't shift while typing.
 */
@Composable
fun KalosNumberField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    prefix: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    singleLine: Boolean = true,
    isError: Boolean = false,
    enabled: Boolean = true,
) {
    var tfv by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    // The tap that gives the focus also places the cursor, just after: that one move is ignored,
    // or it would undo the selection ("5" typed over 61,25 gave 61,255).
    var justFocused by remember { mutableStateOf(false) }
    // Keep the internal buffer in sync when the external value diverges (reset, caller-side
    // filtering, programmatic change). Cursor goes to the end in that case.
    if (value != tfv.text) {
        tfv = tfv.copy(text = value, selection = TextRange(value.length))
    }

    OutlinedTextField(
        value = tfv,
        onValueChange = { newValue ->
            tfv = if (justFocused && newValue.text == tfv.text) tfv else newValue
            justFocused = false
            if (newValue.text != value) onValueChange(newValue.text)
        },
        modifier = modifier.onFocusChanged { focusState ->
            justFocused = focusState.isFocused && tfv.text.isNotEmpty()
            if (justFocused) tfv = tfv.copy(selection = TextRange(0, tfv.text.length))
        },
        textStyle = KalosTheme.type.metric,
        label = label,
        placeholder = placeholder,
        prefix = prefix,
        suffix = suffix,
        supportingText = supportingText,
        keyboardOptions = keyboardOptions,
        singleLine = singleLine,
        isError = isError,
        enabled = enabled,
        shape = KalosShape.control,
    )
}

package com.vikas.cloudnotes.ui.components

import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle

data class RichTextState(
    val textFieldValue: TextFieldValue = TextFieldValue(),
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false
) {
    fun updateText(newValue: TextFieldValue): RichTextState {
        return copy(textFieldValue = newValue)
    }

    fun toggleBold(): RichTextState {
        return copy(isBold = !isBold)
    }

    fun toggleItalic(): RichTextState {
        return copy(isItalic = !isItalic)
    }

    fun toggleUnderline(): RichTextState {
        return copy(isUnderline = !isUnderline)
    }

    fun getCurrentStyle(): SpanStyle {
        return SpanStyle(
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
            fontStyle = if (isItalic) FontStyle.Italic else FontStyle.Normal,
            textDecoration = if (isUnderline) TextDecoration.Underline else TextDecoration.None
        )
    }

    fun toPlainText(): String = textFieldValue.text

    fun setPlainText(text: String): RichTextState {
        return copy(textFieldValue = TextFieldValue(text))
    }
}

@Composable
fun rememberRichTextState(
    initialText: String = ""
): MutableState<RichTextState> {
    return remember {
        mutableStateOf(
            RichTextState(
                textFieldValue = TextFieldValue(initialText)
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RichTextEditor(
    state: MutableState<RichTextState>,
    modifier: Modifier = Modifier,
    placeholder: @Composable (() -> Unit)? = null,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge
) {
    val currentState = state.value

    BasicTextField(
        value = currentState.textFieldValue,
        onValueChange = { newValue ->
            state.value = currentState.updateText(newValue)
        },
        modifier = modifier,
        textStyle = textStyle.copy(
            color = MaterialTheme.colorScheme.onSurface
        ),
        keyboardOptions = KeyboardOptions.Default,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        decorationBox = { innerTextField ->
            if (currentState.textFieldValue.text.isEmpty() && placeholder != null) {
                placeholder()
            }
            innerTextField()
        }
    )
}

package com.kalos.app.core.ui.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kalos.app.core.ui.theme.KalosTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KalosNumberFieldTest {

    @get:Rule val rule = createComposeRule()

    @Test
    fun typingAfterATapReplacesTheValue() {
        var value by mutableStateOf("61,25")
        rule.setContent { KalosTheme(darkTheme = false) { KalosNumberField(value = value, onValueChange = { value = it }) } }

        // Sur les chiffres : à côté du texte, le curseur ne se pose pas et le défaut n'apparaît pas.
        rule.onNode(hasSetTextAction()).performTouchInput { click(Offset(32.dp.toPx(), centerY)) }
        rule.onNode(hasSetTextAction()).performTextInput("70")

        rule.runOnIdle { assertEquals("70", value) }
    }
}

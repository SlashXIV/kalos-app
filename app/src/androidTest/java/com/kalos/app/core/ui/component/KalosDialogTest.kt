package com.kalos.app.core.ui.component

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kalos.app.core.ui.theme.KalosTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KalosDialogTest {

    @get:Rule val rule = createComposeRule()

    /** Un contenu plus haut que l'écran défile : les boutons restent à portée. */
    @Test
    fun theButtonsStayOnScreenUnderALongContent() {
        val calls = mutableListOf<String>()
        rule.setContent {
            KalosTheme(darkTheme = false) {
                KalosDialog("Titre", onDismiss = { calls += "fermer" }, confirm = DialogAction("Valider") { calls += "valider" }) {
                    repeat(100) { Text("Ligne $it") }
                }
            }
        }

        rule.onNodeWithText("VALIDER").assertIsDisplayed().performClick()
        rule.onNodeWithText("ANNULER").assertIsDisplayed().performClick()

        rule.runOnIdle { assertEquals(listOf("valider", "fermer"), calls) }
    }
}

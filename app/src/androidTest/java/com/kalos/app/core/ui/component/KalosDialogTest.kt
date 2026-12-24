package com.kalos.app.core.ui.component

import androidx.compose.material3.Text
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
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

    /** La fenêtre couvre l'écran : c'est au dialogue de se centrer et de distinguer la carte du dehors. */
    @Test
    fun onlyATapOutsideTheCardDismisses() {
        var dismissed = 0
        rule.setContent {
            KalosTheme(darkTheme = false) { KalosDialog("Titre", "Une phrase.", onDismiss = { dismissed++ }) }
        }

        val screen = rule.onNode(isDialog()).fetchSemanticsNode().boundsInRoot
        val card = rule.onNode(hasAnyDescendant(hasText("Une phrase.")) and SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle)).fetchSemanticsNode().boundsInRoot
        assertEquals(screen.center.y, card.center.y, 60f)

        rule.onNodeWithText("Une phrase.").performTouchInput { click() }
        rule.runOnIdle { assertEquals(0, dismissed) }
        rule.onNode(isDialog()).performTouchInput { click(Offset(centerX, 200f)) }
        rule.runOnIdle { assertEquals(1, dismissed) }
    }
}

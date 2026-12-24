package com.kalos.app.core.ui.theme

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Retour de pression de toute l'app : un voile d'encre aux coins arrondis, sans ondulation.
 * Il marque aussi l'élément atteint au clavier.
 */
internal object PressIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = PressNode(interactionSource)
    override fun equals(other: Any?) = other === this
    override fun hashCode() = javaClass.hashCode()
}

private class PressNode(private val source: InteractionSource) :
    Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {

    private var alpha = 0f

    override fun onAttach() {
        coroutineScope.launch {
            var presses = 0
            var focuses = 0
            var release: Job? = null
            source.interactions.collect {
                when (it) {
                    is PressInteraction.Press -> presses++
                    is PressInteraction.Release, is PressInteraction.Cancel -> presses--
                    is FocusInteraction.Focus -> focuses++
                    is FocusInteraction.Unfocus -> focuses--
                }
                release?.cancel()
                if (presses > 0 || focuses > 0) show(0.10f)
                // Un appui bref se relâche avant la première image : le voile tient un instant.
                else release = launch { delay(100); show(0f) }
            }
        }
    }

    private fun show(value: Float) {
        alpha = value
        invalidateDraw()
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        if (alpha > 0f) drawRoundRect(currentValueOf(LocalContentColor), cornerRadius = CornerRadius(6.dp.toPx()), alpha = alpha)
    }
}

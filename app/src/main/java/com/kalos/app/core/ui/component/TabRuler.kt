package com.kalos.app.core.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kalos.app.core.ui.motion.LocalMotionLevel
import com.kalos.app.core.ui.motion.Motion
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Règle sous une rangée d'onglets : seuls les crans de l'onglet choisi, de [start] sur [width], sont
 * allumés. Quand [index] change, le curseur y glisse cran par cran et la règle se devine pendant le
 * trajet ; en Sobre il s'éteint et se rallume à sa place. Purement visuel : l'onglet dit son état.
 */
@Composable
fun TabRuler(index: Int, start: Dp, width: Dp, modifier: Modifier = Modifier, spacing: Dp = 5.dp) {
    val level = LocalMotionLevel.current
    val lit = MaterialTheme.colorScheme.primary
    val faint = MaterialTheme.colorScheme.outline
    val left = remember { Animatable(start.value) }
    val right = remember { Animatable((start + width).value) }
    val reveal = remember { Animatable(0f) }
    val glow = remember { Animatable(1f) }
    val last = remember { intArrayOf(index) }
    LaunchedEffect(index, start, width, level) {
        val moved = index != last[0]
        last[0] = index
        val to = (start + width).value
        // Une rotation ou une autre taille de police déplace l'onglet sans qu'on en ait changé : pas de trajet.
        if (moved && level.decorative) coroutineScope {
            launch { glow.snapTo(1f) }
            launch { left.animateTo(start.value, tween(Motion.CURSOR_MS, easing = Motion.Transition)) }
            launch { right.animateTo(to, tween(Motion.CURSOR_MS, easing = Motion.Transition)) }
            launch {
                reveal.animateTo(1f, tween(Motion.CURSOR_MS / 2))
                reveal.animateTo(0f, tween(Motion.CURSOR_MS / 2))
            }
        } else {
            if (moved && level.animates) glow.animateTo(0f, tween(Motion.CONTENT_OUT_MS))
            left.snapTo(start.value)
            right.snapTo(to)
            reveal.snapTo(0f)
            if (moved && level.animates) glow.animateTo(1f, tween(Motion.CONTENT_OUT_MS)) else glow.snapTo(1f)
        }
    }
    Canvas(modifier) {
        val step = spacing.toPx()
        val stroke = 1.dp.toPx()
        val first = (left.value.dp.toPx() / step).roundToInt()
        val count = ((right.value - left.value).dp.toPx() / step).toInt()
        for (i in 0..(size.width / step).toInt()) {
            val on = i in first..first + count
            if (!on && reveal.value == 0f) continue
            val x = i * step + stroke / 2
            val h = size.height * (if (i % 5 == 0) 1f else 0.55f) * (if (on) 1f else 0.6f)
            drawLine(if (on) lit else faint, Offset(x, size.height), Offset(x, size.height - h), stroke, alpha = if (on) glow.value else reveal.value * 0.7f)
        }
    }
}

package com.kalos.app.core.ui.motion

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Changer d'écran ou d'onglet : l'ancien contenu s'efface, puis le nouveau apparaît, jamais l'un sur
 * l'autre. Plus court en Sobre, d'un coup sans animations.
 */
fun MotionLevel.contentIn(): EnterTransition = when (this) {
    MotionLevel.FULL -> fadeIn(tween(Motion.CONTENT_IN_MS, Motion.CONTENT_OUT_MS, Motion.Enter))
    MotionLevel.REDUCED -> fadeIn(tween(Motion.CONTENT_OUT_MS, Motion.CONTENT_OUT_MS))
    MotionLevel.NONE -> EnterTransition.None
}

fun MotionLevel.contentOut(): ExitTransition =
    if (animates) fadeOut(tween(Motion.CONTENT_OUT_MS)) else ExitTransition.None

/** Ce qui est écrit à l'écran ([content]) et le mouvement à poser dessus ([modifier]). */
class DayShift<T>(val content: T, val modifier: Modifier)

/**
 * Passage d'un jour à l'autre : ce qui est écrit s'efface du côté du jour quitté, puis revient du
 * côté où l'on va. L'ancien jour reste écrit tant qu'il s'efface. En Sobre, un fondu sans décalage ;
 * au premier chargement ([ready] encore faux) et en feuilletant vite, directement le bon jour.
 */
@Composable
fun <T> rememberDayShift(day: String, ready: Boolean, content: T): DayShift<T> {
    val level = LocalMotionLevel.current
    val state = remember { ShiftState(day, content, ready) }
    val direct = !state.ready || !level.animates
    if (day == state.day || direct) {
        @Suppress("UNCHECKED_CAST")
        state.content = content
        state.ready = ready
    }
    LaunchedEffect(day, level) {
        val now = withFrameMillis { it }
        val quick = day != state.day && now - state.changedAt < QUICK_MS
        if (day != state.day) state.changedAt = now
        when {
            day == state.day -> state.settle()
            direct || quick -> { state.day = day; state.alpha.snapTo(1f); state.offset.snapTo(0f) }
            else -> {
                val side = (if (day > state.day) 1 else -1) * (if (level.decorative) SHIFT_DP else 0f)
                state.move(alpha = 0f, offset = -side / 2, ms = if (level.decorative) SHIFT_OUT_MS else Motion.CONTENT_OUT_MS)
                state.day = day
                state.offset.snapTo(side)
                state.move(alpha = 1f, offset = 0f, ms = if (level.decorative) SHIFT_IN_MS else Motion.CONTENT_OUT_MS)
            }
        }
    }
    return DayShift(state.content, state.modifier)
}

@Stable
private class ShiftState<T>(day: String, var content: T, var ready: Boolean) {
    /** Jour écrit à l'écran : il suit le jour choisi une fois l'ancien effacé. */
    var day by mutableStateOf(day)
    var changedAt = Long.MIN_VALUE / 2
    val alpha = Animatable(1f)
    val offset = Animatable(0f)
    val modifier = Modifier.graphicsLayer {
        this.alpha = this@ShiftState.alpha.value
        translationX = offset.value.dp.toPx()
    }

    suspend fun move(alpha: Float, offset: Float, ms: Int) = coroutineScope {
        launch { this@ShiftState.alpha.animateTo(alpha, tween(ms, easing = Motion.Enter)) }
        launch { this@ShiftState.offset.animateTo(offset, tween(ms, easing = Motion.Enter)) }
    }

    suspend fun settle() {
        if (alpha.value != 1f || offset.value != 0f) move(1f, 0f, Motion.CONTENT_OUT_MS)
    }
}

/**
 * Le chiffre écrit accompagne l'aiguille quand on change de [day], sans la dépasser ; il est écrit
 * d'un coup dans tous les autres cas (ajout, Sobre, premier chargement avec [day] nul).
 */
@Composable
fun countedAlongDay(day: String?, value: Float): Float {
    val level = LocalMotionLevel.current
    val shown = remember { Animatable(value) }
    var settledDay by remember { mutableStateOf(day) }
    val counts = level.decorative && settledDay != null && day != settledDay
    LaunchedEffect(day, value, level) {
        if (counts) shown.animateTo(value, tween(Motion.WEIGH_MS, easing = Motion.Enter)) else shown.snapTo(value)
        settledDay = day
    }
    return if (counts) shown.value else value
}

private const val SHIFT_DP = 34f
private const val SHIFT_OUT_MS = 130
private const val SHIFT_IN_MS = 300
/** Deux changements de jour plus rapprochés que cela : on feuillette, chaque date s'écrit tout de suite. */
private const val QUICK_MS = 450L

package com.kalos.app.feature.workout.active

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kalos.app.R
import com.kalos.app.core.ui.component.FitText
import com.kalos.app.core.ui.component.InstrumentLabel
import com.kalos.app.core.ui.component.KalosTextButton
import com.kalos.app.core.ui.motion.LocalMotionLevel
import com.kalos.app.core.ui.motion.Motion
import com.kalos.app.core.ui.motion.MotionLevel
import com.kalos.app.core.ui.motion.RollingDigits
import com.kalos.app.core.ui.theme.KalosTheme
import com.kalos.app.feature.workout.formatClock
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Bandeau de repos. Pendant : un cadran gradué qui se vide et le temps restant. À son terme
 * ([completions] augmente) : les graduations se rallument d'un balayage et le bandeau annonce la
 * suite ([next]) avant de partir. Un repos passé à la main s'en va sans cérémonie.
 */
@Composable
internal fun RestBand(
    isResting: Boolean,
    secsLeft: Int,
    totalSecs: Int,
    completions: Int,
    next: String?,
    onSkip: () -> Unit,
    onEnded: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val level = LocalMotionLevel.current
    // Fins de repos déjà jouées : rien à rejouer après une rotation.
    var played by rememberSaveable { mutableIntStateOf(completions) }
    var atStart by remember { mutableIntStateOf(completions) }
    var holding by remember { mutableStateOf(false) }
    val sweep = remember { Animatable(0f) }

    LaunchedEffect(isResting) { if (isResting) atStart = completions }
    LaunchedEffect(completions) {
        val ended = completions > played
        played = completions
        if (!ended) return@LaunchedEffect
        holding = true
        onEnded()
        sweep.snapTo(0f)
        if (level.decorative) sweep.animateTo(1f, tween(SWEEP_MS, easing = Motion.Transition)) else sweep.snapTo(1f)
        delay(READY_MS)
        holding = false
    }

    AnimatedVisibility(
        visible = isResting || holding || completions > played,
        modifier = modifier,
        enter = when (level) {
            MotionLevel.FULL -> fadeIn() + expandVertically()
            MotionLevel.REDUCED -> fadeIn(tween(Motion.CONTENT_OUT_MS))
            MotionLevel.NONE -> EnterTransition.None
        },
        exit = when (level) {
            MotionLevel.FULL -> fadeOut(tween(LEAVE_MS)) + shrinkVertically(tween(LEAVE_MS))
            MotionLevel.REDUCED -> fadeOut(tween(Motion.CONTENT_OUT_MS))
            MotionLevel.NONE -> ExitTransition.None
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp)
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!isResting && completions > atStart) RestReady(next, front = { if (completions > played) 0f else sweep.value })
            else RestCountdown(secsLeft, maxOf(totalSecs, secsLeft), onSkip, Modifier.weight(1f))
        }
    }
}

/** Pas de liveRegion : TalkBack ne lit le temps que si l'on se pose dessus, jamais chaque seconde. */
@Composable
private fun RestCountdown(secsLeft: Int, totalSecs: Int, onSkip: () -> Unit, modifier: Modifier) {
    val spoken = stringResource(R.string.training_rest_spoken, secsLeft / 60, secsLeft % 60)
    Row(
        modifier.clearAndSetSemantics { contentDescription = spoken },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        RestDial(remaining = if (totalSecs > 0) secsLeft / totalSecs.toFloat() else 0f)
        Column {
            InstrumentLabel(stringResource(R.string.training_rest))
            RollingDigits(formatClock(secsLeft), style = KalosTheme.type.metricLarge)
        }
    }
    KalosTextButton(onClick = onSkip) {
        Text(stringResource(R.string.training_skip_rest), style = KalosTheme.type.action, textAlign = TextAlign.Center)
    }
}

@Composable
private fun RestReady(next: String?, front: () -> Float) {
    val done = stringResource(R.string.moment_rest_done)
    Row(
        Modifier.clearAndSetSemantics { contentDescription = listOfNotNull(done, next).joinToString(", ") },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        RestDial(remaining = 0f, front = front)
        Column {
            if (next != null) InstrumentLabel(done)
            FitText(next ?: done, style = KalosTheme.type.metricLarge)
        }
    }
}

/**
 * Cadran de 40 graduations : celles qui restent sont à l'accent, les écoulées s'éteignent. [front]
 * (0 à 1) les rallume dans l'ordre ; celles que le balayage traverse s'allongent un instant.
 */
@Composable
private fun RestDial(remaining: Float, front: (() -> Float)? = null) {
    val on = MaterialTheme.colorScheme.primary
    val off = MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.size(44.dp)) {
        val n = 40
        val outer = size.minDimension / 2
        // Le balayage dépasse le dernier cran : à l'arrivée, tous ont repris leur longueur.
        val wave = front?.invoke()?.times(1f + WAVE)
        val lit = (remaining.coerceIn(0f, 1f) * n).toInt()
        for (i in 0 until n) {
            val at = i / n.toFloat()
            val swell = if (wave == null) 0f else (1f - abs(wave - at) / WAVE).coerceAtLeast(0f)
            val a = Math.toRadians(-90.0 + 360.0 * i / n)
            val inner = outer - ((if (i % 5 == 0) 7 else 4) + 4 * swell).dp.toPx()
            val dir = Offset(cos(a).toFloat(), sin(a).toFloat())
            val isOn = if (wave == null) i < lit else at <= wave && wave > 0f
            drawLine(if (isOn) on else off, center + dir * inner, center + dir * outer, (1.5f + swell).dp.toPx(), StrokeCap.Round)
        }
    }
}

private const val WAVE = 0.12f
private const val SWEEP_MS = 560
private const val READY_MS = 1_200L
private const val LEAVE_MS = 180

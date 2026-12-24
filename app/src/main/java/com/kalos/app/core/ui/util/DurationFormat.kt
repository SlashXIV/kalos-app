package com.kalos.app.core.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.kalos.app.R

/**
 * Lightweight `mm:ss` ↔ seconds helpers for duration-tracked sets (cardio, holds).
 *
 * Accepted input forms for [parseDurationToSecs]:
 * - "" → 0
 * - "30"     → 30 seconds
 * - "1:30"   → 90 seconds
 * - "12:05"  → 725 seconds
 * - "1:2"    → 62 seconds (single-digit seconds tolerated on input)
 * - "0:90"   → 90 seconds (what typing 90 shows, see [toDurationInput])
 *
 * Invalid forms return null so callers can decide whether to keep the previous value
 * or treat it as 0.
 */
fun parseDurationToSecs(input: String): Int? {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return 0
    if (!trimmed.contains(":")) return trimmed.toIntOrNull()?.takeIf { it >= 0 }
    val parts = trimmed.split(":")
    if (parts.size != 2) return null
    val m = parts[0].toIntOrNull()?.takeIf { it >= 0 } ?: return null
    val s = parts[1].toIntOrNull()?.takeIf { it in 0..99 } ?: return null
    return m * 60 + s
}

/**
 * Saisie d'une durée sur un pavé sans « : » : les deux derniers chiffres sont les secondes, comme sur
 * un minuteur. « 130 » → « 1:30 », « 45 » → « 0:45 ».
 */
fun String.toDurationInput(): String {
    val digits = filter { it.isDigit() }.trimStart('0').take(5)
    if (digits.isEmpty()) return ""
    return digits.padStart(3, '0').let { it.dropLast(2) + ":" + it.takeLast(2) }
}

/** 0 → "", 30 → "0:30", 90 → "1:30", 725 → "12:05". */
fun formatSecsAsDuration(secs: Int): String {
    if (secs <= 0) return ""
    val m = secs / 60
    val s = secs % 60
    return "%d:%02d".format(m, s)
}

/**
 * Human-friendly "time since" label for in-progress workout drafts.
 * "à l'instant" / "il y a 12 min" / "il y a 19 h" / "il y a 2 j".
 *
 * Beyond one hour we intentionally drop the minutes: "il y a 19h35" reads like a
 * clock time (started AT 19:35) rather than a duration — the coarser unit is clearer.
 */
@Composable
fun formatElapsedSince(startedAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    val minutes = ((nowMillis - startedAtMillis) / 60_000).coerceAtLeast(0)
    return when {
        minutes < 1 -> stringResource(R.string.elapsed_now)
        minutes < 60 -> stringResource(R.string.elapsed_minutes, minutes)
        minutes < 24 * 60 -> stringResource(R.string.elapsed_hours, minutes / 60)
        else -> stringResource(R.string.elapsed_days, minutes / (24 * 60))
    }
}

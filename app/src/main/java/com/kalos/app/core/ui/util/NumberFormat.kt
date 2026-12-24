package com.kalos.app.core.ui.util

import java.text.NumberFormat
import java.util.Locale

/**
 * Locale-aware integer formatting with grouping: 23673 → "23 673" in French.
 * Deliberately delegates the separator choice to [NumberFormat] — no assumption
 * about the exact grouping character (narrow NBSP vs space vs dot).
 *
 * Note: [NumberFormat] is not thread-safe; this helper is intended for
 * composition-time formatting on the main thread only.
 */
fun formatGroupedInt(value: Number): String =
    NumberFormat.getIntegerInstance(Locale.FRENCH).format(value)

/** Poids ou charge à lire, au centième, sans zéro final : 100 → « 100 », 82.5 → « 82,5 », 61.25 → « 61,25 ». */
fun formatKg(kg: Float): String =
    "%.2f".format(Locale.FRENCH, kg).trimEnd('0').trimEnd(',')

/** Valeur à corriger dans un champ : jamais arrondie, sinon la rouvrir la change. 60.0 → « 60 ». */
fun Float.toDecimalInput(): String =
    toBigDecimal().stripTrailingZeros().toPlainString().replace('.', ',')

/** Saisie décimale tolérant la virgule du clavier français : « 82,5 » → 82.5, null si invalide. */
fun String.parseDecimal(): Float? = trim().replace(',', '.').toFloatOrNull()

/** Quantité facultative (charge, macros) : vide = 0, null si illisible ou négative. */
fun String.parseAmountInput(): Float? = if (isBlank()) 0f else parseDecimal()?.takeIf { it >= 0f }

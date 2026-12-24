package com.kalos.app.core.ui.util

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import com.kalos.app.R
import com.kalos.app.core.domain.model.Food

/** Quantité lue par TalkBack avec son unité accordée : « 1 gramme », « 82 grammes » (singulier sous 2). */
@Composable
fun gramsSpoken(grams: Int): String = pluralStringResource(R.plurals.grams_spoken, grams, formatGroupedInt(grams))

/** Unité des quantités d'un aliment. shortcut: 1 ml compte pour 1 g (9 % d'écart pour l'huile), densités par aliment si besoin. */
@get:StringRes
val Food.unitRes: Int get() = if (servingUnit == "ml") R.string.unit_ml else R.string.unit_g

@Composable
fun amountSpoken(food: Food, amount: Int): String =
    if (food.servingUnit == "ml") pluralStringResource(R.plurals.millilitres_spoken, amount, formatGroupedInt(amount))
    else gramsSpoken(amount)

/** « 0 kilocalorie », « 1 958 kilocalories ». */
@Composable
fun kcalSpoken(kcal: Int): String = pluralStringResource(R.plurals.me_kcal_spoken, kcal, formatGroupedInt(kcal))

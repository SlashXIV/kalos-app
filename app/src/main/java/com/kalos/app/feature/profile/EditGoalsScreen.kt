package com.kalos.app.feature.profile

import com.kalos.app.R
import com.kalos.app.core.ui.component.KalosButton
import com.kalos.app.core.ui.component.KalosCard
import com.kalos.app.core.ui.component.KalosIconButton
import com.kalos.app.core.ui.component.KalosNumberField
import com.kalos.app.core.ui.component.SaveFailedDialog
import com.kalos.app.core.ui.component.ScreenHeader
import com.kalos.app.core.ui.component.SectionLabel
import com.kalos.app.core.ui.component.Swatch
import com.kalos.app.core.ui.component.rememberGuardedBack
import com.kalos.app.core.ui.theme.KalosTheme
import com.kalos.app.core.ui.util.formatGroupedInt
import com.kalos.app.core.ui.util.gramsSpoken
import com.kalos.app.core.ui.util.kcalSpoken
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import kotlinx.coroutines.flow.*
import kotlin.math.roundToInt

@Composable
fun EditGoalsScreen(
    navController: NavController,
    viewModel: EditGoalsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val back = rememberGuardedBack(viewModel.hasChanges(state)) { navController.popBackStack() }
    if (state.saveFailed) SaveFailedDialog(onDismiss = viewModel::onSaveFailedShown)
    LaunchedEffect(state.savedSuccessfully) {
        if (state.savedSuccessfully) navController.popBackStack()
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ScreenHeader(
                title = stringResource(R.string.me_profile_goals),
                small = true,
                navigation = {
                    KalosIconButton(onClick = back) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            ) {
                KalosIconButton(onClick = viewModel::save, enabled = !state.isSaving && state.isValid) {
                    Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.action_save))
                }
            }

            if (state.hasProfile) {
                KalosButton(
                    stringResource(R.string.me_goals_auto),
                    onClick = viewModel::autoCalculate,
                    ghost = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Détail affiché après le calcul automatique (valeurs du ViewModel, aucun calcul ici
            // hormis la part des glucides, déjà dérivée ainsi auparavant).
            if (state.showBreakdown) {
                val kcal = stringResource(R.string.kcal_label)
                KalosCard {
                    SectionLabel(stringResource(R.string.me_goals_breakdown))
                    BreakdownRow(stringResource(R.string.me_goals_bmr), formatGroupedInt(state.bmr.roundToInt()), kcal)
                    BreakdownRow(stringResource(R.string.me_goals_activity, state.activityLabel), formatGroupedInt(state.tdee.roundToInt()), kcal)
                    val deltaStr = if (state.goalDelta >= 0) "+${formatGroupedInt(state.goalDelta)}" else formatGroupedInt(state.goalDelta)
                    BreakdownRow(stringResource(R.string.me_goals_adjust, state.goalLabel), deltaStr, kcal)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    BreakdownRow(stringResource(R.string.me_goals_computed), formatGroupedInt(state.bTargetKcal), kcal, strong = true)

                    SectionLabel(stringResource(R.string.me_goals_macros_auto), Modifier.padding(top = 6.dp))
                    val wKg = state.bWeightKg.toInt()
                    val nutrients = KalosTheme.nutrients
                    MacroBreakdownRow(
                        label = stringResource(R.string.nutrition_protein),
                        formula = stringResource(R.string.me_goals_formula_per_kg, "%.1f".format(state.bProteinPerKg), wKg),
                        grams = state.bProteinG,
                        kcal = state.bProteinG * 4,
                        color = nutrients.protein,
                    )
                    MacroBreakdownRow(
                        label = stringResource(R.string.nutrition_fat),
                        formula = stringResource(R.string.me_goals_formula_per_kg, "%.1f".format(state.bFatPerKg), wKg),
                        grams = state.bFatG,
                        kcal = state.bFatG * 9,
                        color = nutrients.fat,
                    )
                    val carbsKcal = state.bTargetKcal - state.bProteinG * 4 - state.bFatG * 9
                    MacroBreakdownRow(
                        label = stringResource(R.string.nutrition_carbs),
                        formula = stringResource(R.string.me_goals_formula_rest, formatGroupedInt(carbsKcal)),
                        grams = state.bCarbsG,
                        kcal = carbsKcal,
                        color = nutrients.carbs,
                    )
                    Text(
                        stringResource(R.string.me_goals_adjust_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            SectionLabel(stringResource(R.string.me_goals_daily_kcal), Modifier.padding(top = 8.dp))
            GoalField(stringResource(R.string.me_goals_kcal_field), state.kcal, viewModel::onKcalChange)

            SectionLabel(stringResource(R.string.me_goals_macros), Modifier.padding(top = 8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GoalField(stringResource(R.string.me_goals_protein_field), state.protein, viewModel::onProteinChange, Modifier.weight(1f))
                GoalField(stringResource(R.string.me_goals_carbs_field), state.carbs, viewModel::onCarbsChange, Modifier.weight(1f))
            }
            GoalField(stringResource(R.string.me_goals_fat_field), state.fat, viewModel::onFatChange)

            Text(
                stringResource(R.string.me_goals_equivalences),
                style = KalosTheme.type.metricSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            )

            state.excessMacroKcal?.let { total ->
                Text(
                    stringResource(R.string.me_goals_excess, formatGroupedInt(total), formatGroupedInt(state.kcal.toInt())),
                    style = MaterialTheme.typography.bodyMedium,
                    color = KalosTheme.nutrients.overTarget,
                )
            }

            KalosButton(
                stringResource(if (state.isSaving) R.string.action_saving else R.string.action_save),
                onClick = viewModel::save,
                enabled = !state.isSaving && state.isValid,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun MacroBreakdownRow(label: String, formula: String, grams: Int, kcal: Int, color: Color) {
    val sentence = stringResource(R.string.meal_item_spoken, label, gramsSpoken(grams), kcalSpoken(kcal)) + ", " + formula
    Row(
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = sentence },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Swatch(color)
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text(formula, style = KalosTheme.type.metricSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            stringResource(R.string.me_goals_macro_value, formatGroupedInt(grams), formatGroupedInt(kcal)),
            style = KalosTheme.type.metricSmall,
        )
    }
}

@Composable
private fun BreakdownRow(label: String, value: String, unit: String, strong: Boolean = false) {
    val sentence = stringResource(R.string.me_value_spoken, label, value, stringResource(R.string.unit_kcal_spoken))
    Row(
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = sentence },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            label,
            style = if (strong) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = if (strong) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text("$value $unit", style = if (strong) KalosTheme.type.metric else KalosTheme.type.metricSmall)
    }
}

@Composable
private fun GoalField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    KalosNumberField(
        value = value, onValueChange = onChange, label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}

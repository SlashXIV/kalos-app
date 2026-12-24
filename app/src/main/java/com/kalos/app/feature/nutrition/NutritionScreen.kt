package com.kalos.app.feature.nutrition

import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.semantics.heading
import com.kalos.app.R
import com.kalos.app.core.domain.model.Food
import com.kalos.app.core.domain.model.KcalZone
import com.kalos.app.core.domain.model.MealEntry
import com.kalos.app.core.domain.model.MealItem
import com.kalos.app.core.domain.model.MealType
import com.kalos.app.core.domain.model.NutritionGoal
import com.kalos.app.core.ui.component.DialogAction
import com.kalos.app.core.ui.component.FitText
import com.kalos.app.core.ui.component.GraduatedDial
import com.kalos.app.core.ui.component.InstrumentLabel
import com.kalos.app.core.ui.component.KalosButton
import com.kalos.app.core.ui.component.KalosCard
import com.kalos.app.core.ui.component.KalosDialog
import com.kalos.app.core.ui.component.KalosIconButton
import com.kalos.app.core.ui.component.KalosNumberField
import com.kalos.app.core.ui.component.MeasureRow
import com.kalos.app.core.ui.component.MeasureTicket
import com.kalos.app.core.ui.component.ScreenHeader
import com.kalos.app.core.ui.component.TicketLine
import com.kalos.app.core.ui.component.ValueChip
import com.kalos.app.core.ui.motion.InterruptibleMotion
import com.kalos.app.core.ui.motion.LocalMotionLevel
import com.kalos.app.core.ui.motion.Motion
import com.kalos.app.core.ui.motion.countedAlongDay
import com.kalos.app.core.ui.motion.rememberDayShift
import com.kalos.app.core.ui.motion.rememberHaptics
import com.kalos.app.core.ui.theme.KalosTheme
import com.kalos.app.core.ui.util.amountSpoken
import com.kalos.app.core.ui.util.dayLabel
import com.kalos.app.core.ui.util.formatGroupedInt
import com.kalos.app.core.ui.util.kcalSpoken
import com.kalos.app.core.ui.util.unitRes
import com.kalos.app.navigation.Screen
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion

@Composable
fun NutritionScreen(
    navController: NavController,
    initialDate: String? = null,
    viewModel: NutritionViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val todayWorkout by viewModel.todayWorkout.collectAsStateWithLifecycle()
    val templates by viewModel.mealTemplates.collectAsStateWithLifecycle()
    val needsProfile by viewModel.needsProfile.collectAsStateWithLifecycle()

    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val haptics = rememberHaptics()
    fun snack(text: String) { scope.launch { snackbarHostState.showSnackbar(text) } }

    fun removeItem(item: MealItem) {
        viewModel.deleteItem(item.id)
        scope.launch {
            // Une seule ligne à la fois : la suivante remplace la précédente au lieu d'attendre son tour.
            snackbarHostState.currentSnackbarData?.dismiss()
            val answer = snackbarHostState.showSnackbar(
                message = resources.getString(R.string.meal_item_removed, item.food.name, item.amountG.roundToInt(), resources.getString(item.food.unitRes)),
                actionLabel = resources.getString(R.string.action_cancel),
                duration = SnackbarDuration.Long,
            )
            if (answer == SnackbarResult.ActionPerformed) viewModel.restoreItem(item)
        }
    }

    var applyForMeal by remember { mutableStateOf<MealType?>(null) }
    var saveForMeal by remember { mutableStateOf<MealType?>(null) }

    applyForMeal?.let { mealType ->
        KalosDialog(
            title = stringResource(R.string.favorite_apply_title),
            onDismiss = { applyForMeal = null },
            dismiss = DialogAction(stringResource(R.string.action_close)) { applyForMeal = null },
        ) {
            if (templates.isEmpty()) {
                Text(stringResource(R.string.favorite_apply_empty))
            } else {
                Column {
                    templates.forEach { t ->
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text(t.name) },
                            supportingContent = {
                                Text(
                                    pluralStringResource(
                                        R.plurals.favorite_summary, t.items.size, t.items.size,
                                        formatGroupedInt(t.totalKcal.roundToInt()),
                                    ),
                                    style = KalosTheme.type.metricSmall,
                                )
                            },
                            modifier = Modifier.clickable {
                                viewModel.applyTemplate(mealType, t.id)
                                applyForMeal = null
                                snack(resources.getString(R.string.favorite_added, t.name))
                            },
                        )
                    }
                }
            }
        }
    }

    saveForMeal?.let { mealType ->
        var name by remember { mutableStateOf("") }
        KalosDialog(
            title = stringResource(R.string.favorite_save_title),
            onDismiss = { saveForMeal = null },
            confirm = DialogAction(stringResource(R.string.action_save), enabled = name.isNotBlank()) {
                viewModel.saveMealAsFavorite(mealType, name)
                saveForMeal = null
                snack(resources.getString(R.string.favorite_saved))
            },
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.favorite_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    // Ce qui est écrit suit le sens du temps ; le cadran et les règles, eux, vont d'un jour à l'autre.
    val shift = rememberDayShift(state.date, ready = !state.isLoading, content = state)
    val written = shift.content
    val date = remember(written.date) { LocalDate.parse(written.date) }
    val title = dayLabel(date, "EEE d MMM")
    val eyebrow = remember(date) { date.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH)) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { paddingValues ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = paddingValues.calculateTopPadding(),
                bottom = paddingValues.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                ScreenHeader(
                    title = title,
                    eyebrow = eyebrow,
                    titleModifier = shift.modifier,
                    navigation = if (initialDate != null) ({
                        KalosIconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                        }
                    }) else null,
                ) {
                    KalosIconButton(onClick = viewModel::goToPreviousDay) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = stringResource(R.string.day_previous))
                    }
                    if (!state.isToday) {
                        KalosIconButton(onClick = viewModel::goToNextDay) {
                            Icon(Icons.Filled.ChevronRight, contentDescription = stringResource(R.string.day_next))
                        }
                    }
                    if (initialDate == null) {
                        KalosIconButton(onClick = { navController.navigate(Screen.NutritionHistory.route) }) {
                            Icon(Icons.Filled.BarChart, contentDescription = stringResource(R.string.action_history))
                        }
                    }
                    var menuExpanded by remember { mutableStateOf(false) }
                    KalosIconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.action_more))
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                        if (!state.isToday) DropdownMenuItem(
                            text = { Text(stringResource(R.string.day_back_to_today)) },
                            onClick = { menuExpanded = false; viewModel.goToToday() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.summary_copy)) },
                            leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                clipboardManager.setText(AnnotatedString(buildDailySummary(state)))
                                snack(resources.getString(R.string.summary_copied))
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.favorites_manage)) },
                            leadingIcon = { Icon(Icons.Filled.Star, contentDescription = null) },
                            onClick = { menuExpanded = false; navController.navigate(Screen.MealTemplates.route) },
                        )
                    }
                }
            }

            item(key = "summary") { DaySummary(state, onGoalReached = viewModel::claimGoalMoment) }

            if (needsProfile && written.isToday) item(key = "profile") {
                KalosCard {
                    Text(stringResource(R.string.today_no_profile, formatGroupedInt(state.goal.kcal)), style = MaterialTheme.typography.bodyMedium)
                    KalosButton(
                        stringResource(R.string.today_fill_profile),
                        onClick = { navController.navigate(Screen.EditProfile.route) },
                        ghost = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item(key = "hydration") {
                HydrationCard(
                    waterMl = state.waterMl,
                    waterGoalMl = state.waterGoalMl,
                    isGoalEditable = state.isToday,
                    onAdd = { haptics.tick(); viewModel.addWater(it) },
                    onSetGoal = viewModel::setWaterGoal,
                )
            }

            MealType.entries.forEach { mealType ->
                item(key = mealType.name) {
                    val entry = written.meals.firstOrNull { it.mealType == mealType }
                    val hasItems = entry?.items?.isNotEmpty() == true
                    MealTicket(
                        mealType = mealType,
                        entry = entry,
                        isLoading = written.isLoading,
                        modifier = shift.modifier,
                        onAddFood = { navController.navigate(Screen.FoodSearch.route(mealType.name, written.date)) },
                        onRemoveItem = ::removeItem,
                        onApplyFavorite = { applyForMeal = mealType },
                        onSaveAsFavorite = if (hasItems) ({ saveForMeal = mealType }) else null,
                    )
                }
            }

            val workout = todayWorkout
            if (written.isToday && workout != null) item(key = "workout") {
                KalosCard(shift.modifier) {
                    InstrumentLabel(stringResource(R.string.today_workout))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(workout.template.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                pluralStringResource(
                                    R.plurals.workout_exercise_count, workout.template.exerciseCount,
                                    workout.template.exerciseCount, workout.template.estimatedDurationMin,
                                ),
                                style = KalosTheme.type.metricSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (workout.done) {
                            InstrumentLabel(stringResource(R.string.workout_done_today), color = KalosTheme.nutrients.goalReached)
                        } else {
                            KalosButton(
                                stringResource(R.string.workout_start_action),
                                onClick = { navController.navigate(Screen.ActiveWorkout.route(workout.template.id)) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Le cadran du jour et les trois règles des macros, avec deux moments : l'aiguille pèse l'ajout
 * (de l'ancienne valeur à la nouvelle au retour sur l'écran), et l'objectif atteint allume les
 * graduations, une fois par jour. Un toucher fige l'état final.
 */
@Composable
private fun DaySummary(state: NutritionUiState, onGoalReached: (String) -> Boolean) {
    val goal = state.goal.kcal
    val kcal = state.totalKcal.roundToInt()
    val zone = state.goal.zoneOf(state.totalKcal)
    /** Jour dont les chiffres sont connus : nul tant que la base n'a pas répondu. */
    val day = state.date.takeUnless { state.isLoading }
    val nutrients = KalosTheme.nutrients
    val haptics = rememberHaptics()
    val level = LocalMotionLevel.current

    // Valeur montrée avant de quitter l'écran (ajout depuis la recherche) : gardée tant
    // qu'Aujourd'hui est dans la pile, pour que l'aiguille reparte de là au retour.
    var lastShown by rememberSaveable(state.date) { mutableFloatStateOf(Float.NaN) }
    val from = remember(state.date) { lastShown.takeUnless { it.isNaN() } ?: state.totalKcal }
    LaunchedEffect(state.totalKcal, state.isLoading) {
        if (state.isLoading) return@LaunchedEffect
        if (!lastShown.isNaN() && state.totalKcal > lastShown) haptics.tick()
        lastShown = state.totalKcal
    }

    val lit = remember { Animatable(0f) }
    var announceGoal by remember { mutableStateOf(false) }
    var litDay by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(zone, state.isLoading, state.date, level) {
        when {
            state.isLoading -> Unit
            zone != KcalZone.IN -> lit.snapTo(0f)
            state.isToday && onGoalReached(state.date) -> {
                announceGoal = true
                haptics.confirm()
                if (level.decorative) {
                    lit.snapTo(0f)
                    lit.animateTo(0f, tween(Motion.WEIGH_MS))  // l'aiguille se pose d'abord, à la vitesse réglée dans Android
                    lit.animateTo(1f, tween(GOAL_SWEEP_MS, easing = Motion.Enter))
                } else lit.snapTo(1f)
            }
            else -> {
                // On arrive d'un autre jour : le vert attend l'aiguille.
                if (level.decorative && litDay != null && litDay != day) { lit.snapTo(0f); lit.animateTo(0f, tween(Motion.WEIGH_MS)) }
                lit.snapTo(1f)
            }
        }
        if (!state.isLoading) litDay = day
    }

    InterruptibleMotion(resetKey = state.date to state.totalKcal) {
        KalosCard(contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 18.dp, bottom = 16.dp)) {
            GraduatedDial(
                value = state.totalKcal,
                goal = goal.toFloat(),
                from = from,
                litProgress = lit.value,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                val sentence = stringResource(R.string.kcal_dial_sentence, formatGroupedInt(kcal), formatGroupedInt(goal), remainingKcal(goal - kcal))
                val goalReached = stringResource(R.string.moment_goal_reached)
                val shown = countedAlongDay(day, state.totalKcal)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clearAndSetSemantics {
                        // Le statut n'est lu d'office qu'une fois, quand l'objectif du jour est atteint.
                        if (announceGoal) {
                            liveRegion = LiveRegionMode.Polite
                            contentDescription = "$sentence. $goalReached"
                        } else contentDescription = sentence
                    },
                ) {
                    InstrumentLabel(stringResource(R.string.kcal_label))
                    FitText(formatGroupedInt(shown.roundToInt()), style = KalosTheme.type.metricHuge)
                    Text(
                        stringResource(R.string.kcal_of, formatGroupedInt(goal)),
                        style = KalosTheme.type.metricSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        remainingKcal(goal - shown.roundToInt()),
                        style = MaterialTheme.typography.labelLarge,
                        color = when (state.goal.zoneOf(shown)) {
                            KcalZone.OVER -> nutrients.overTarget
                            KcalZone.IN -> nutrients.goalReached
                            KcalZone.BELOW -> MaterialTheme.colorScheme.onSurface
                        },
                    )
                }
            }
            val grams = stringResource(R.string.unit_grams_spoken)
            val g = stringResource(R.string.unit_g)
            listOf(
                Triple(R.string.nutrition_protein, state.totalProtein to state.goal.proteinG, nutrients.protein),
                Triple(R.string.nutrition_carbs, state.totalCarbs to state.goal.carbsG, nutrients.carbs),
                Triple(R.string.nutrition_fat, state.totalFat to state.goal.fatG, nutrients.fat),
            ).forEach { (label, values, color) ->
                val shown = countedAlongDay(day, values.first)
                MeasureRow(
                    label = stringResource(label),
                    value = values.first,
                    goal = values.second.toFloat(),
                    valueText = formatGroupedInt(shown.roundToInt()),
                    written = shown,
                    goalText = formatGroupedInt(values.second),
                    unit = g,
                    spokenUnit = grams,
                    color = color,
                )
            }
        }
    }
}

private const val GOAL_SWEEP_MS = 700

@Composable
private fun remainingKcal(rest: Int): String =
    if (rest >= 0) stringResource(R.string.kcal_remaining, formatGroupedInt(rest))
    else stringResource(R.string.kcal_over, formatGroupedInt(abs(rest)))

@Composable
private fun MealTicket(
    mealType: MealType,
    entry: MealEntry?,
    isLoading: Boolean,
    onAddFood: () -> Unit,
    onRemoveItem: (MealItem) -> Unit,
    onApplyFavorite: () -> Unit,
    onSaveAsFavorite: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    MeasureTicket(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(mealType.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).semantics { heading() })
            if (entry != null && entry.items.isNotEmpty()) {
                Text(
                    "${formatGroupedInt(entry.totalKcal.roundToInt())} ${stringResource(R.string.kcal_label)}",
                    style = KalosTheme.type.metricSmall,
                )
            }
            var menuExpanded by remember { mutableStateOf(false) }
            KalosIconButton(onClick = { menuExpanded = true }) {
                Icon(
                    Icons.Filled.MoreVert,
                    contentDescription = stringResource(R.string.meal_options, mealType.label),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.favorite_apply_title)) },
                    leadingIcon = { Icon(Icons.Filled.Star, contentDescription = null) },
                    onClick = { menuExpanded = false; onApplyFavorite() },
                )
                if (onSaveAsFavorite != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.favorite_save_title)) },
                        leadingIcon = { Icon(Icons.Filled.BookmarkAdd, contentDescription = null) },
                        onClick = { menuExpanded = false; onSaveAsFavorite() },
                    )
                }
            }
        }
        val lines = remember(entry?.items) { entry?.items?.let(::consolidate).orEmpty() }
        if (lines.isNotEmpty()) {
            lines.forEach { item ->
                val amount = formatGroupedInt(item.totalAmountG.roundToInt())
                val kcal = formatGroupedInt(item.totalKcal.roundToInt())
                TicketLine(
                    name = item.food.name,
                    amount = "$amount ${stringResource(item.food.unitRes)}",
                    value = kcal,
                    spoken = stringResource(R.string.meal_item_spoken, item.food.name, amountSpoken(item.food, item.totalAmountG.roundToInt()), kcalSpoken(item.totalKcal.roundToInt())),
                ) {
                    KalosIconButton(onClick = { onRemoveItem(item.last) }) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = stringResource(R.string.meal_item_remove, item.food.name),
                            // Discret, pas rouge : une croix par ligne dominerait le journal.
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        } else if (!isLoading) {
            Text(
                stringResource(R.string.meal_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val addLabel = stringResource(R.string.meal_add_food, mealType.label)
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClick = onAddFood)
                .clearAndSetSemantics {
                    contentDescription = addLabel
                    role = Role.Button
                    onClick { onAddFood(); true }
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Text(
                stringResource(R.string.nutrition_add_food),
                style = KalosTheme.type.action,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

// ─── Eau ──────────────────────────────────────────────────────────────────────

@Composable
private fun HydrationCard(
    waterMl: Int,
    waterGoalMl: Int,
    isGoalEditable: Boolean,
    onAdd: (Int) -> Unit,
    onSetGoal: (Int) -> Unit,
) {
    var showGoalDialog by remember { mutableStateOf(false) }
    var showCustomDialog by remember { mutableStateOf(false) }
    val litres = { ml: Int -> "%.2f".format(Locale.FRENCH, ml / 1000f).trimEnd('0').trimEnd(',').ifEmpty { "0" } }

    KalosCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                MeasureRow(
                    label = stringResource(R.string.water_title),
                    value = waterMl.toFloat(),
                    goal = waterGoalMl.toFloat(),
                    valueText = litres(waterMl),
                    goalText = litres(waterGoalMl),
                    unit = stringResource(R.string.unit_l),
                    spokenUnit = stringResource(R.string.unit_litres_spoken),
                    color = KalosTheme.nutrients.water,
                    // Boire plus que l'objectif n'est pas un dépassement à signaler.
                    overLimit = Float.MAX_VALUE,
                )
            }
            if (isGoalEditable) {
                KalosIconButton(onClick = { showGoalDialog = true }) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = stringResource(R.string.water_goal_edit),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(250, 500, 750).forEach { ml ->
                ValueChip(
                    text = stringResource(R.string.water_quick_add, ml),
                    onClick = { onAdd(ml) },
                    contentDescription = pluralStringResource(R.plurals.water_quick_add_spoken, ml, ml),
                    modifier = Modifier.weight(1f),
                )
            }
            ValueChip(
                text = stringResource(R.string.water_other),
                onClick = { showCustomDialog = true },
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (showGoalDialog) {
        WaterAmountDialog(
            title = stringResource(R.string.water_goal_dialog),
            initialValue = waterGoalMl.toString(),
            allowed = NutritionGoal.MIN_WATER_GOAL_ML..10_000,
            onConfirm = { onSetGoal(it); showGoalDialog = false },
            onDismiss = { showGoalDialog = false },
        )
    }

    if (showCustomDialog) {
        WaterAmountDialog(
            title = stringResource(R.string.water_custom_dialog),
            initialValue = "",
            hint = stringResource(R.string.water_custom_hint),
            allowed = -5_000..5_000,
            onConfirm = { onAdd(it); showCustomDialog = false },
            onDismiss = { showCustomDialog = false },
        )
    }
}

@Composable
private fun WaterAmountDialog(
    title: String,
    initialValue: String,
    hint: String? = null,
    allowed: IntRange,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by remember { mutableStateOf(initialValue) }
    val amount = value.trim().toIntOrNull()?.takeIf { it in allowed && it != 0 }
    val isError = value.isNotBlank() && amount == null
    KalosDialog(
        title = title,
        onDismiss = onDismiss,
        confirm = DialogAction(stringResource(R.string.action_validate), enabled = amount != null) { amount?.let(onConfirm) },
    ) {
        KalosNumberField(
            value = value,
            onValueChange = { value = it },
            suffix = { Text(stringResource(R.string.unit_ml)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = isError,
            supportingText = if (isError) ({ Text(stringResource(R.string.water_range, allowed.first, allowed.last)) }) else null,
            // Le titre de la fenêtre nomme le champ, sinon TalkBack dit seulement « champ de saisie ».
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = title },
        )
        if (hint != null) {
            Text(hint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// texte-technique : résumé copié dans le presse-papiers, au format texte brut.
private fun buildDailySummary(state: NutritionUiState): String {
    val sb = StringBuilder()

    sb.appendLine("Date : ${state.date}")
    sb.appendLine()

    sb.appendLine("Calories : ${state.totalKcal.roundToInt()} / ${state.goal.kcal} kcal")
    sb.appendLine("Restant : ${(state.goal.kcal - state.totalKcal).roundToInt()} kcal")
    sb.appendLine()

    sb.appendLine("Protéines : ${state.totalProtein.roundToInt()} / ${state.goal.proteinG} g")
    sb.appendLine("Restant : ${(state.goal.proteinG - state.totalProtein).roundToInt()} g")
    sb.appendLine()

    sb.appendLine("Glucides : ${state.totalCarbs.roundToInt()} / ${state.goal.carbsG} g")
    sb.appendLine("Restant : ${(state.goal.carbsG - state.totalCarbs).roundToInt()} g")
    sb.appendLine()

    sb.appendLine("Lipides : ${state.totalFat.roundToInt()} / ${state.goal.fatG} g")
    sb.appendLine("Restant : ${(state.goal.fatG - state.totalFat).roundToInt()} g")
    sb.appendLine()

    sb.append("Hydratation : ${state.waterMl} / ${state.waterGoalMl} ml")
    if (state.isWaterGoalReached) {
        sb.appendLine("  ✓ Objectif atteint")
    } else {
        sb.appendLine()
        sb.appendLine("Restant : ${state.waterGoalMl - state.waterMl} ml")
    }

    val nonEmpty = state.meals.filter { it.items.isNotEmpty() }
    if (nonEmpty.isNotEmpty()) {
        nonEmpty.forEach { meal ->
            sb.appendLine()
            sb.appendLine("${meal.mealType.label} :")
            consolidate(meal.items).forEach { item ->
                sb.appendLine("- ${item.food.name} — ${item.totalAmountG.roundToInt()} ${if (item.food.servingUnit == "ml") "ml" else "g"} — ${item.totalKcal.roundToInt()} kcal")
            }
        }
    }

    return sb.toString().trimEnd()
}

private data class ConsolidatedItem(
    val food: Food,
    val totalAmountG: Float,
    val totalKcal: Float,
    /** La dernière portion ajoutée : la croix n'en retire qu'une. */
    val last: MealItem,
)

private fun consolidate(items: List<MealItem>): List<ConsolidatedItem> =
    items.groupBy { it.food.id }.values.map { group ->
        val first = group.first()
        ConsolidatedItem(
            food = first.food,
            totalAmountG = group.sumOf { it.amountG.toDouble() }.toFloat(),
            totalKcal = group.sumOf { it.kcal.toDouble() }.toFloat(),
            last = group.maxBy { it.id },
        )
    }

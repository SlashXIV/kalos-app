package com.kalos.app.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kalos.app.R
import com.kalos.app.core.domain.model.ExerciseTrackingMode
import com.kalos.app.core.domain.model.WorkoutSet
import com.kalos.app.core.ui.util.formatSecsAsDuration
import com.kalos.app.core.ui.util.parseDurationToSecs
import com.kalos.app.core.ui.util.parseAmountInput
import com.kalos.app.core.ui.util.toDecimalInput
import com.kalos.app.core.ui.util.toDurationInput

/**
 * Shared edit-set dialog used from both the post-workout summary and the
 * history detail screen. Lets the user correct reps / weight / duration on a
 * completed set; persistence is delegated to the caller via [onConfirm].
 *
 * Inputs rendered are driven by [trackingMode]:
 * - REPS_WEIGHT      → reps + weight (current default behaviour for musculation).
 * - DURATION         → duration (mm:ss) only.
 * - DURATION_WEIGHT  → weight + duration.
 *
 * Behavior:
 * - reps field is digit-only.
 * - all fields select their content on focus ([KalosNumberField]).
 * - weight accepts both `.` and `,` decimal separators (French keyboard).
 * - duration is typed as digits, the last two being the seconds.
 * - an unreadable value cannot be confirmed.
 */
@Composable
fun EditWorkoutSetDialog(
    set: WorkoutSet,
    trackingMode: ExerciseTrackingMode,
    onDismiss: () -> Unit,
    onConfirm: (reps: Int, weightKg: Float, durationSecs: Int) -> Unit,
) {
    var repsValue by remember { mutableStateOf(set.reps.toString()) }
    var weightValue by remember { mutableStateOf(if (set.weightKg > 0f) set.weightKg.toDecimalInput() else "") }
    var durationValue by remember { mutableStateOf(formatSecsAsDuration(set.durationSecs)) }

    val showReps = trackingMode == ExerciseTrackingMode.REPS_WEIGHT
    val showWeight = trackingMode == ExerciseTrackingMode.REPS_WEIGHT ||
        trackingMode == ExerciseTrackingMode.DURATION_WEIGHT
    val showDuration = trackingMode == ExerciseTrackingMode.DURATION ||
        trackingMode == ExerciseTrackingMode.DURATION_WEIGHT
    val reps = if (showReps) repsValue.toIntOrNull() else 0
    val weight = if (showWeight) weightValue.parseAmountInput() else 0f
    val durationSecs = if (showDuration) parseDurationToSecs(durationValue) else 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.training_set_number, set.setNumber)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (showReps) {
                    KalosNumberField(
                        value = repsValue,
                        onValueChange = { repsValue = it.filter(Char::isDigit) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.training_reps_label)) },
                    )
                }
                if (showWeight) {
                    KalosNumberField(
                        value = weightValue,
                        onValueChange = { weightValue = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.training_weight_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = weight == null,
                    )
                }
                if (showDuration) {
                    KalosNumberField(
                        value = durationValue,
                        onValueChange = { durationValue = it.toDurationInput() },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.training_duration_label)) },
                        placeholder = { Text("0:30") },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = reps != null && weight != null && durationSecs != null,
                onClick = { onConfirm(reps ?: 0, weight ?: 0f, durationSecs ?: 0) },
            ) { Text(stringResource(R.string.training_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

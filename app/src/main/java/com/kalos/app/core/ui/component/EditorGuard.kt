package com.kalos.app.core.ui.component

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.kalos.app.R

/**
 * Retour d'un éditeur, par la flèche comme par le geste : part tout de suite si rien n'a changé,
 * demande sinon. Rend l'action à donner à la flèche.
 */
@Composable
fun rememberGuardedBack(hasChanges: Boolean, leave: () -> Unit): () -> Unit {
    var asking by rememberSaveable { mutableStateOf(false) }
    val back = { if (hasChanges) asking = true else leave() }
    BackHandler(enabled = hasChanges, onBack = back)
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text(stringResource(R.string.editor_discard_title)) },
            text = { Text(stringResource(R.string.editor_discard_body)) },
            confirmButton = { TextButton(onClick = { asking = false }) { Text(stringResource(R.string.editor_discard_stay)) } },
            dismissButton = {
                TextButton(onClick = { asking = false; leave() }) {
                    Text(stringResource(R.string.editor_discard_leave), color = MaterialTheme.colorScheme.error)
                }
            },
        )
    }
    return back
}

/** L'enregistrement a échoué (téléphone plein, par exemple) : la saisie est encore à l'écran. */
@Composable
fun SaveFailedDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.editor_save_failed_title)) },
        text = { Text(stringResource(R.string.editor_save_failed_body)) },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
    )
}

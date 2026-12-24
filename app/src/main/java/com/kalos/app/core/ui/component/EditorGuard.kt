package com.kalos.app.core.ui.component

import androidx.activity.compose.BackHandler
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
        KalosDialog(
            title = stringResource(R.string.editor_discard_title),
            message = stringResource(R.string.editor_discard_body),
            onDismiss = { asking = false },
            confirm = DialogAction(stringResource(R.string.editor_discard_stay)) { asking = false },
            dismiss = DialogAction(stringResource(R.string.editor_discard_leave), danger = true) { asking = false; leave() },
        )
    }
    return back
}

/** L'enregistrement a échoué (téléphone plein, par exemple) : la saisie est encore à l'écran. */
@Composable
fun SaveFailedDialog(onDismiss: () -> Unit) {
    KalosDialog(
        title = stringResource(R.string.editor_save_failed_title),
        message = stringResource(R.string.editor_save_failed_body),
        onDismiss = onDismiss,
        confirm = DialogAction(stringResource(R.string.action_close), onClick = onDismiss),
        dismiss = null,
    )
}

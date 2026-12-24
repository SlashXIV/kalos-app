package com.kalos.app.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kalos.app.R
import com.kalos.app.core.ui.theme.KalosShape

/** Bouton d'un dialogue. [danger] : l'action efface ou abandonne quelque chose. */
class DialogAction(val label: String, val danger: Boolean = false, val enabled: Boolean = true, val onClick: () -> Unit)

/**
 * Dialogue de Kalos : titre d'affiche souligné d'une graduation, contenu défilant, boutons côte à
 * côte ou l'un sous l'autre quand la place manque. Par défaut, le second bouton est « Annuler ».
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KalosDialog(
    title: String,
    onDismiss: () -> Unit,
    confirm: DialogAction? = null,
    dismiss: DialogAction? = DialogAction(stringResource(R.string.action_cancel), onClick = onDismiss),
    content: @Composable ColumnScope.() -> Unit,
) {
    // Marges prises en main : clavier ouvert, le dialogue rétrécit au lieu de passer dessous avec ses boutons.
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(decorFitsSystemWindows = false)) {
        val colors = MaterialTheme.colorScheme
        Column(
            Modifier
                .safeDrawingPadding()
                .fillMaxWidth()
                .background(colors.surfaceContainer, KalosShape.sheet)
                .border(1.dp, colors.outlineVariant, KalosShape.sheet)
                .semantics { paneTitle = title }
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
                Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                Graduation(colors.outline, Modifier.fillMaxWidth().height(6.dp))
                ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                    Column(
                        Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = content,
                    )
                }
                if (confirm != null || dismiss != null) FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    dismiss?.let { KalosButton(it.label, it.onClick, Modifier.weight(1f), it.enabled, ghost = true, danger = it.danger) }
                    confirm?.let { KalosButton(it.label, it.onClick, Modifier.weight(1f), it.enabled, danger = it.danger) }
                }
            }
        }
    }
}

/** Dialogue d'une seule phrase : confirmation ou information. */
@Composable
fun KalosDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    confirm: DialogAction? = null,
    dismiss: DialogAction? = DialogAction(stringResource(R.string.action_cancel), onClick = onDismiss),
) = KalosDialog(title, onDismiss, confirm, dismiss) { Text(message) }

package com.kalos.app.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import com.kalos.app.core.ui.motion.rememberHaptics
import com.kalos.app.core.ui.theme.KalosTheme
import com.kalos.app.navigation.BottomNavItem

private val RULER_WIDTH = 34.dp

/** Barre des quatre onglets : l'onglet actif est souligné d'une graduation, qui glisse de l'un à l'autre. */
@Composable
fun KalosBottomNavBar(
    items: List<BottomNavItem>,
    currentDestination: NavDestination?,
    onItemClick: (BottomNavItem) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = rememberHaptics()
    Column(Modifier.fillMaxWidth().background(colors.surfaceContainer)) {
        HorizontalDivider(color = colors.outlineVariant)
        val current = items.indexOfFirst { item -> currentDestination?.hierarchy?.any { it.route == item.screen.route } == true }
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp).selectableGroup()) {
            items.forEachIndexed { i, item ->
                val selected = i == current
                val tint = if (selected) colors.onSurface else colors.onSurfaceVariant
                Column(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .selectable(selected = selected, role = Role.Tab) {
                            if (!selected) haptics.tick()
                            onItemClick(item)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                ) {
                    Icon(item.icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                    FitText(stringResource(item.label).uppercase(), style = KalosTheme.type.label, color = tint)
                }
            }
        }
        BoxWithConstraints(Modifier.navigationBarsPadding().padding(start = 4.dp, end = 4.dp, bottom = 5.dp)) {
            val item = maxWidth / items.size
            TabRuler(current, item * current + (item - RULER_WIDTH) / 2, RULER_WIDTH, Modifier.fillMaxWidth().height(5.dp), spacing = 7.dp)
        }
    }
}

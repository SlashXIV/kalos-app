package com.kalos.app.core.ui.component

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.kalos.app.R

/** Kalos peut-il afficher des notifications, et comment le demander au moment où elles servent. */
class NotificationAccess internal constructor(val allowed: Boolean, val request: () -> Unit)

@Composable
fun rememberNotificationAccess(): NotificationAccess {
    val context = LocalContext.current
    fun read() = NotificationManagerCompat.from(context).areNotificationsEnabled()
    var allowed by remember { mutableStateOf(read()) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = read() }
    // Relu au retour des réglages du téléphone.
    LifecycleResumeEffect(Unit) {
        allowed = read()
        onPauseOrDispose { }
    }
    return NotificationAccess(allowed) {
        if (!allowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

/** Dit qu'aucun rappel ne s'affichera, avec le chemin pour y remédier. */
@Composable
fun NotificationsBlockedCard() {
    val context = LocalContext.current
    KalosCard {
        Text(stringResource(R.string.me_notif_blocked), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        KalosButton(stringResource(R.string.me_notif_blocked_action), onClick = { context.startActivity(notificationSettings(context)) }, ghost = true)
    }
}

private fun notificationSettings(context: Context) =
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

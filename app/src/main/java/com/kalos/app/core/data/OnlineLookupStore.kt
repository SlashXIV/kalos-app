package com.kalos.app.core.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Réglage « Chercher en ligne les produits scannés » : la seule requête réseau de l'app. */
@Singleton
class OnlineLookupStore @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("kalos_online", Context.MODE_PRIVATE)

    private val _enabled = MutableStateFlow(prefs.getBoolean(KEY, true))
    val enabled: StateFlow<Boolean> = _enabled

    fun setEnabled(value: Boolean) {
        prefs.edit().putBoolean(KEY, value).apply()
        _enabled.value = value
    }

    private companion object { const val KEY = "off_lookup" }
}

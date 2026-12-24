package com.kalos.app.core.ui.util

import androidx.lifecycle.SavedStateHandle
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

/**
 * La saisie d'un éditeur : sait si elle a changé depuis l'ouverture, et survit à la fermeture de
 * l'app par Android (appel, appareil photo, manque de mémoire).
 *
 * [content] ne garde de l'état que ce que la personne a saisi, pour la comparaison.
 */
class EditorDraft<S : Any>(
    private val handle: SavedStateHandle,
    private val serializer: KSerializer<S>,
    private val content: (S) -> Any,
) {
    private var original: Any? = null

    /** À appeler une fois l'état chargé : rend la saisie interrompue s'il y en a une, sinon [loaded]. */
    fun start(loaded: S): S {
        original = content(loaded)
        return handle.get<String>(KEY)?.let { runCatching { json.decodeFromString(serializer, it) }.getOrNull() } ?: loaded
    }

    fun save(state: S) { handle[KEY] = json.encodeToString(serializer, state) }

    /** Faux tant que [start] n'a pas été appelé : rien à perdre pendant le chargement. */
    fun hasChanges(state: S): Boolean = original.let { it != null && content(state) != it }

    private companion object {
        const val KEY = "editor_draft"
        val json = Json { ignoreUnknownKeys = true }
    }
}

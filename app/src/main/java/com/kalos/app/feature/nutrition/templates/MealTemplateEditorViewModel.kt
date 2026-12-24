package com.kalos.app.feature.nutrition.templates

import android.util.Log
import com.kalos.app.core.ui.util.EditorDraft
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kalos.app.core.domain.model.Food
import com.kalos.app.core.domain.repository.FoodRepository
import com.kalos.app.core.domain.repository.MealTemplateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Serializable
data class EditorItem(val food: Food, val amountG: Float) {
    val kcal: Float get() = food.kcalForAmount(amountG)
}

@Serializable
data class MealTemplateEditorUiState(
    val id: Long = -1L,
    val name: String = "",
    val items: List<EditorItem> = emptyList(),
    @Transient val isLoading: Boolean = true,
    @Transient val saved: Boolean = false,
    @Transient val saveFailed: Boolean = false,
) {
    val isNew: Boolean get() = id <= 0L
    val canSave: Boolean get() = name.isNotBlank() && items.isNotEmpty()
    val totalKcal: Float get() = items.sumOf { it.kcal.toDouble() }.toFloat()
}

@HiltViewModel
class MealTemplateEditorViewModel @Inject constructor(
    private val repository: MealTemplateRepository,
    private val foodRepository: FoodRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val initialId: Long = savedStateHandle["templateId"] ?: -1L

    private val _state = MutableStateFlow(MealTemplateEditorUiState(id = initialId))
    val state: StateFlow<MealTemplateEditorUiState> = _state.asStateFlow()

    private val draft = EditorDraft(savedStateHandle, MealTemplateEditorUiState.serializer()) { s ->
        listOf(s.name, s.items.map { it.food.id to it.amountG })
    }

    fun hasChanges(state: MealTemplateEditorUiState) = draft.hasChanges(state)

    init {
        viewModelScope.launch {
            if (initialId > 0L) repository.getTemplate(initialId)?.let { template ->
                _state.update { s -> s.copy(name = template.name, items = template.items.map { EditorItem(it.food, it.amountG) }) }
            }
            _state.update { draft.start(it).copy(isLoading = false) }
            _state.collect(draft::save)
        }
    }

    fun onNameChange(value: String) {
        _state.update { it.copy(name = value) }
    }

    fun onAmountChange(index: Int, grams: Float) {
        _state.update { s ->
            s.copy(items = s.items.mapIndexed { i, item -> if (i == index) item.copy(amountG = grams) else item })
        }
    }

    fun removeItem(index: Int) {
        _state.update { s -> s.copy(items = s.items.filterIndexed { i, _ -> i != index }) }
    }

    fun addFood(foodId: Long) {
        viewModelScope.launch {
            val food = foodRepository.getById(foodId) ?: return@launch
            _state.update { s ->
                // Already present → leave it (user adjusts grams inline) rather than duplicate.
                if (s.items.any { it.food.id == foodId }) s
                else {
                    val defaultG = food.defaultServingG.takeIf { it > 0f } ?: 100f
                    s.copy(items = s.items + EditorItem(food, defaultG))
                }
            }
        }
    }

    fun save() {
        val s = _state.value
        if (!s.canSave) return
        val idArg = if (s.id > 0L) s.id else 0L
        viewModelScope.launch {
            runCatching { repository.saveTemplate(idArg, s.name.trim(), s.items.map { it.food.id to it.amountG }) }
                .onSuccess { newId -> _state.update { it.copy(id = newId, saved = true) } }
                .onFailure { e ->
                    Log.w("Kalos", "Favourite meal not saved", e)
                    _state.update { it.copy(saveFailed = true) }
                }
        }
    }

    fun onSaveFailedShown() = _state.update { it.copy(saveFailed = false) }
}

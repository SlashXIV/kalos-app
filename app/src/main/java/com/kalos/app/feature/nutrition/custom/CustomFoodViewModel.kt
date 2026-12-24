package com.kalos.app.feature.nutrition.custom

import androidx.lifecycle.SavedStateHandle
import com.kalos.app.core.ui.util.EditorDraft
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kalos.app.core.data.remote.ScannedFoodHolder
import com.kalos.app.core.domain.model.Food
import com.kalos.app.core.domain.repository.FoodRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.kalos.app.core.ui.util.parseAmountInput
import com.kalos.app.core.ui.util.toDecimalInput
import com.kalos.app.R
import androidx.annotation.StringRes
import android.util.Log

@Serializable
data class CustomFoodState(
    val editingFoodId: Long = 0,
    val name: String = "",
    val brand: String = "",
    val category: String = "Divers",
    val kcal: String = "",
    val protein: String = "",
    val carbs: String = "",
    val fat: String = "",
    val fiber: String = "0",
    val serving: String = "100",
    val unit: String = "g",
    val containsPork: Boolean = false,
    val containsAlcohol: Boolean = false,
    val isVegetarian: Boolean = false,
    val isVegan: Boolean = false,
    val isFavorite: Boolean = false,
    val lastUsedAt: Long = 0L,
    val barcode: String? = null,
    val isEditing: Boolean = false,
    @Transient val isSaving: Boolean = false,
    @Transient val savedSuccessfully: Boolean = false,
    @Transient val deletedSuccessfully: Boolean = false,
    @Transient val duplicateFood: Food? = null,
    /** Vrai après un enregistrement refusé : les champs vides obligatoires se signalent aussi. */
    val showMissing: Boolean = false,
    @Transient @StringRes val errorMessage: Int? = null,
) {
    val isNameMissing: Boolean get() = name.isBlank()
    val isKcalMissing: Boolean get() = kcal.isBlank() || kcal.parseAmountInput() == null
    val isValid: Boolean get() = !isNameMissing && !isKcalMissing &&
        listOf(protein, carbs, fat, fiber, serving).all { it.parseAmountInput() != null }
}

/** Valeur d'un produit scanné : 0 veut dire « inconnue » autant que « zéro », le champ reste à remplir. */
private fun Float.orBlank(): String = if (this > 0f) toDecimalInput() else ""

@HiltViewModel
class CustomFoodViewModel @Inject constructor(
    private val foodRepository: FoodRepository,
    private val scannedFoodHolder: ScannedFoodHolder,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val _state = MutableStateFlow(CustomFoodState())
    val state: StateFlow<CustomFoodState> = _state

    private val draft = EditorDraft(savedStateHandle, CustomFoodState.serializer()) {
        listOf(it.name, it.brand, it.kcal, it.protein, it.carbs, it.fat, it.fiber, it.serving,
            it.containsPork, it.containsAlcohol, it.isVegetarian, it.isVegan)
    }

    fun hasChanges(state: CustomFoodState) = draft.hasChanges(state)

    init {
        // Lu une seule fois : recharger la fiche à chaque rotation effaçait la saisie.
        val foodId = savedStateHandle.get<Long>("foodId") ?: -1L
        viewModelScope.launch {
            if (foodId > 0) foodRepository.getById(foodId)?.let { food ->
                _state.update {
                    it.copy(
                        editingFoodId = food.id,
                        name = food.name, brand = food.brand, category = food.category,
                        kcal = food.kcalPer100g.toDecimalInput(), protein = food.proteinPer100g.toDecimalInput(),
                        carbs = food.carbsPer100g.toDecimalInput(), fat = food.fatPer100g.toDecimalInput(),
                        fiber = food.fiberPer100g.toDecimalInput(), serving = food.defaultServingG.toDecimalInput(),
                        unit = food.servingUnit,
                        containsPork = "pork" in food.tags,
                        containsAlcohol = "alcohol" in food.tags,
                        isVegetarian = "vegetarian" in food.tags,
                        isVegan = "vegan" in food.tags,
                        isFavorite = food.isFavorite,
                        lastUsedAt = food.lastUsedAt,
                        barcode = food.barcode,
                        isEditing = true,
                    )
                }
            }
            prefillFromScan(savedStateHandle.get<String>("barcode").orEmpty())
            _state.update(draft::start)
            _state.collect(draft::save)
        }
    }

    /**
     * Pre-fills the form when creating a food from a scan. If OpenFoodFacts resolved the
     * product (handed off via [ScannedFoodHolder]), macros are pre-filled for review;
     * otherwise only the barcode is set (unknown product → full manual entry).
     */
    private fun prefillFromScan(barcode: String) {
        if (barcode.isBlank()) return
        val resolved = scannedFoodHolder.pending?.takeIf { it.barcode == barcode }
        scannedFoodHolder.pending = null  // one-shot: consume immediately
        _state.update { s ->
            when {
                s.barcode != null -> s  // already initialized
                resolved != null -> s.copy(
                    barcode = barcode,
                    name = resolved.name,
                    brand = resolved.brand,
                    kcal = resolved.kcalPer100g.orBlank(),
                    protein = resolved.proteinPer100g.orBlank(),
                    carbs = resolved.carbsPer100g.orBlank(),
                    fat = resolved.fatPer100g.orBlank(),
                    fiber = resolved.fiberPer100g.orBlank(),
                    serving = resolved.defaultServingG.toDecimalInput(),
                )
                else -> s.copy(barcode = barcode)
            }
        }
    }

    fun onNameChange(v: String) = _state.update { it.copy(name = v) }
    fun onBrandChange(v: String) = _state.update { it.copy(brand = v) }
    fun onKcalChange(v: String) = _state.update { it.copy(kcal = v) }
    fun onProteinChange(v: String) = _state.update { it.copy(protein = v) }
    fun onCarbsChange(v: String) = _state.update { it.copy(carbs = v) }
    fun onFatChange(v: String) = _state.update { it.copy(fat = v) }
    fun onFiberChange(v: String) = _state.update { it.copy(fiber = v) }
    fun onServingChange(v: String) = _state.update { it.copy(serving = v) }
    fun onContainsPorkChange(v: Boolean) = _state.update { it.copy(containsPork = v) }
    fun onContainsAlcoholChange(v: Boolean) = _state.update { it.copy(containsAlcohol = v) }
    fun onIsVegetarianChange(v: Boolean) = _state.update {
        it.copy(isVegetarian = v, isVegan = if (!v) false else it.isVegan)
    }
    fun onIsVeganChange(v: Boolean) = _state.update {
        it.copy(isVegan = v, isVegetarian = if (v) true else it.isVegetarian)
    }

    fun save() {
        val s = _state.value
        if (!s.isValid) {
            _state.update { it.copy(showMissing = true, errorMessage = R.string.error_food_incomplete) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null) }
            // Duplicate check on create only
            if (!s.isEditing) {
                val duplicate = runCatching { foodRepository.findDuplicate(s.name.trim()) }
                    .getOrElse { e ->
                        Log.w("Kalos", "Operation failed", e)
                        _state.update { it.copy(isSaving = false, errorMessage = R.string.error_food_duplicate_check) }
                        return@launch
                    }
                if (duplicate != null) {
                    _state.update { it.copy(isSaving = false, duplicateFood = duplicate) }
                    return@launch
                }
            }
            doSave()
        }
    }

    fun onConfirmSaveAnyway() {
        _state.update { it.copy(duplicateFood = null, errorMessage = null) }
        viewModelScope.launch { doSave() }
    }

    fun onDismissDuplicate() = _state.update { it.copy(duplicateFood = null, isSaving = false) }

    fun onErrorShown() = _state.update { it.copy(errorMessage = null) }

    fun delete() {
        val foodId = _state.value.editingFoodId
        if (foodId <= 0) return
        viewModelScope.launch {
            runCatching { foodRepository.archiveOrDelete(foodId) }
                .onSuccess { _state.update { it.copy(deletedSuccessfully = true) } }
                .onFailure { e ->
                    Log.w("Kalos", "Operation failed", e)
                    _state.update { it.copy(errorMessage = R.string.error_food_delete) }
                }
        }
    }

    private suspend fun doSave() {
        val s = _state.value
        val tags = buildList {
            if (s.containsPork) add("pork")
            if (s.containsAlcohol) add("alcohol")
            if (s.isVegetarian) add("vegetarian")
            if (s.isVegan) add("vegan")
        }
        runCatching {
            foodRepository.save(
                Food(
                    id = s.editingFoodId,
                    name = s.name.trim(), brand = s.brand.trim(), category = s.category,
                    kcalPer100g = s.kcal.parseAmountInput() ?: 0f,
                    proteinPer100g = s.protein.parseAmountInput() ?: 0f,
                    carbsPer100g = s.carbs.parseAmountInput() ?: 0f,
                    fatPer100g = s.fat.parseAmountInput() ?: 0f,
                    fiberPer100g = s.fiber.parseAmountInput() ?: 0f,
                    defaultServingG = s.serving.parseAmountInput()?.takeIf { it > 0f } ?: 100f,
                    servingUnit = s.unit,
                    isCustom = true,
                    isFavorite = s.isFavorite,
                    lastUsedAt = s.lastUsedAt,
                    tags = tags,
                    barcode = s.barcode,
                )
            )
        }
            .onSuccess { _state.update { it.copy(isSaving = false, savedSuccessfully = true) } }
            .onFailure { e ->
                Log.w("Kalos", "Operation failed", e)
                _state.update { it.copy(isSaving = false, errorMessage = R.string.error_food_save) }
            }
    }
}


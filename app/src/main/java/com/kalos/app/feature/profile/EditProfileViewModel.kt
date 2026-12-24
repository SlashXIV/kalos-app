package com.kalos.app.feature.profile

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import com.kalos.app.core.ui.util.EditorDraft
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kalos.app.core.domain.model.*
import com.kalos.app.core.domain.repository.UserRepository
import com.kalos.app.core.domain.usecase.CalculateMacroGoalsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.kalos.app.core.ui.util.parseDecimal
import com.kalos.app.core.ui.util.toDecimalInput

@Serializable
data class EditProfileState(
    val name: String = "",
    val age: String = "25",
    val sex: Sex = Sex.MALE,
    val heightCm: String = "175",
    val weightKg: String = "75",
    val targetWeightKg: String = "70",
    val activityLevel: ActivityLevel = ActivityLevel.MODERATE,
    val goal: FitnessGoal = FitnessGoal.MAINTAIN,
    @Transient val isSaving: Boolean = false,
    @Transient val savedSuccessfully: Boolean = false,
    @Transient val saveFailed: Boolean = false,
    /** L'objectif de forme change alors que les macros sont réglées à la main : on demande. */
    @Transient val askRecalculate: Boolean = false,
) {
    val isAgeValid: Boolean get() = age.toIntOrNull() in AGE_RANGE
    val isHeightValid: Boolean get() = heightCm.isIn(HEIGHT_RANGE)
    val isWeightValid: Boolean get() = weightKg.isIn(WEIGHT_RANGE)
    val isTargetWeightValid: Boolean get() = targetWeightKg.isIn(WEIGHT_RANGE)
    val isValid: Boolean get() = isAgeValid && isHeightValid && isWeightValid && isTargetWeightValid

    private fun String.isIn(range: IntRange) = parseDecimal()?.let { it >= range.first && it <= range.last } == true

    companion object {
        val AGE_RANGE = 10..120
        val HEIGHT_RANGE = 100..250
        val WEIGHT_RANGE = 30..300
    }
}

@HiltViewModel
class EditProfileViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val userRepository: UserRepository,
    private val calculateMacroGoals: CalculateMacroGoalsUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(EditProfileState())
    val state: StateFlow<EditProfileState> = _state

    private var originalFitnessGoal: FitnessGoal? = null
    private val draft = EditorDraft(savedStateHandle, EditProfileState.serializer()) {
        listOf(it.name, it.age, it.sex, it.heightCm, it.weightKg, it.targetWeightKg, it.activityLevel, it.goal)
    }

    fun hasChanges(state: EditProfileState) = draft.hasChanges(state)

    init {
        viewModelScope.launch {
            userRepository.getProfile()?.let { p ->
                originalFitnessGoal = p.goal
                _state.update {
                    it.copy(
                        name = p.name, age = p.age.toString(), sex = p.sex,
                        heightCm = p.heightCm.toDecimalInput(), weightKg = p.weightKg.toDecimalInput(),
                        targetWeightKg = p.targetWeightKg.toDecimalInput(),
                        activityLevel = p.activityLevel, goal = p.goal,
                    )
                }
            }
            _state.update(draft::start)
            _state.collect(draft::save)
        }
    }

    fun onNameChange(v: String) = _state.update { it.copy(name = v) }
    fun onAgeChange(v: String) = _state.update { it.copy(age = v) }
    fun onSexChange(v: Sex) = _state.update { it.copy(sex = v) }
    fun onHeightChange(v: String) = _state.update { it.copy(heightCm = v) }
    fun onWeightChange(v: String) = _state.update { it.copy(weightKg = v) }
    fun onTargetWeightChange(v: String) = _state.update { it.copy(targetWeightKg = v) }
    fun onActivityChange(v: ActivityLevel) = _state.update { it.copy(activityLevel = v) }
    fun onGoalChange(v: FitnessGoal) = _state.update { it.copy(goal = v) }

    fun save() {
        val s = _state.value
        if (!s.isValid) return
        viewModelScope.launch {
            val hasCustomGoal = userRepository.getGoal()?.isCustom == true
            if (hasCustomGoal && s.goal != originalFitnessGoal) _state.update { it.copy(askRecalculate = true) }
            else save(recalculateGoal = !hasCustomGoal)
        }
    }

    fun onRecalculateAnswer(recalculate: Boolean) {
        _state.update { it.copy(askRecalculate = false) }
        viewModelScope.launch { save(recalculateGoal = recalculate) }
    }

    fun onSaveFailedShown() = _state.update { it.copy(saveFailed = false) }

    fun onDismissRecalculate() = _state.update { it.copy(askRecalculate = false) }

    private suspend fun save(recalculateGoal: Boolean) {
        val s = _state.value
        val profile = UserProfile(
            name = s.name.trim(), age = s.age.toIntOrNull() ?: return,
            sex = s.sex, heightCm = s.heightCm.parseDecimal() ?: return,
            weightKg = s.weightKg.parseDecimal() ?: return,
            targetWeightKg = s.targetWeightKg.parseDecimal() ?: return,
            activityLevel = s.activityLevel, goal = s.goal,
            onboardingCompleted = true,
        )
        _state.update { it.copy(isSaving = true) }
        runCatching {
            userRepository.saveProfile(profile)
            if (recalculateGoal) userRepository.saveGoal(calculateMacroGoals(profile))
        }
            .onSuccess { _state.update { it.copy(isSaving = false, savedSuccessfully = true) } }
            .onFailure { e ->
                Log.w("Kalos", "Profile not saved", e)
                _state.update { it.copy(isSaving = false, saveFailed = true) }
            }
    }
}

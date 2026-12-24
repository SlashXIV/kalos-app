package com.kalos.app.feature.profile

import androidx.lifecycle.SavedStateHandle
import com.kalos.app.FakeUsers
import com.kalos.app.MainRule
import com.kalos.app.core.domain.model.FitnessGoal
import com.kalos.app.core.domain.model.NutritionGoal
import com.kalos.app.core.domain.model.UserProfile
import com.kalos.app.core.domain.usecase.CalculateBmrUseCase
import com.kalos.app.core.domain.usecase.CalculateMacroGoalsUseCase
import com.kalos.app.core.domain.usecase.CalculateTdeeUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Le profil n'invente rien et ne remplace pas des objectifs réglés à la main sans demander. */
class ProfileAndGoalsTest {

    @get:Rule val rule = MainRule()
    private val bmr = CalculateBmrUseCase()
    private val tdee = CalculateTdeeUseCase(bmr)
    private val macros = CalculateMacroGoalsUseCase(tdee)
    private val profile = UserProfile(name = "Essai", age = 31, heightCm = 178.5f, weightKg = 82.5f, targetWeightKg = 78.5f, onboardingCompleted = true)
    private val manual = NutritionGoal(2300, 180, 220, 75, isCustom = true)

    private fun editProfile(users: FakeUsers) = rule.keep(EditProfileViewModel(SavedStateHandle(), users, macros))
    private fun editGoals(users: FakeUsers) = rule.keep(EditGoalsViewModel(SavedStateHandle(), users, macros, tdee, bmr))

    @Test
    fun emptyOrAbsurdFieldsAreNotSaved() {
        val users = FakeUsers(profile, macros(profile))
        listOf<(EditProfileViewModel) -> Unit>(
            { it.onAgeChange("") }, { it.onAgeChange("250") }, { it.onHeightChange("1,78") }, { it.onWeightChange("") }, { it.onTargetWeightChange("8") },
        ).forEach { edit ->
            val vm = editProfile(users)
            assertTrue("témoin : le profil relu est valide", vm.state.value.isValid)
            edit(vm)
            assertFalse(vm.state.value.isValid)
            vm.save()
        }

        assertEquals(emptyList<UserProfile>(), users.savedProfiles)
        assertEquals(macros(profile), users.goalFlow.value)
    }

    @Test
    fun calculatedGoalsFollowTheProfile() {
        val users = FakeUsers(profile, macros(profile))
        editProfile(users).run { onWeightChange("75"); save() }

        assertEquals(macros(users.profile!!), users.goalFlow.value)
    }

    @Test
    fun manualGoalsAreKeptOrReplacedAsAnswered() {
        fun after(answer: Boolean): NutritionGoal? {
            val users = FakeUsers(profile, manual)
            val vm = editProfile(users)
            vm.onGoalChange(FitnessGoal.LOSE_SLOW)
            vm.save()
            assertTrue("la question est posée", vm.state.value.askRecalculate)
            assertEquals("rien n'est écrit avant la réponse", emptyList<UserProfile>(), users.savedProfiles)
            vm.onRecalculateAnswer(answer)
            assertEquals(FitnessGoal.LOSE_SLOW, users.profile?.goal)
            return users.goalFlow.value
        }

        assertEquals(manual, after(false))
        assertEquals(macros(profile.copy(goal = FitnessGoal.LOSE_SLOW)), after(true))
    }

    @Test
    fun manualGoalsAreNotQuestionedWhenOnlyTheWeightChanges() {
        val users = FakeUsers(profile, manual)
        val vm = editProfile(users)
        vm.onWeightChange("81")
        vm.save()

        assertTrue(vm.state.value.savedSuccessfully)
        assertEquals(manual, users.goalFlow.value)
    }

    @Test
    fun onlyAValueChangedByHandMakesTheGoalsManual() {
        val users = FakeUsers(profile, macros(profile))
        editGoals(users).run { autoCalculate(); save() }
        assertFalse("calculés tels quels", users.goalFlow.value!!.isCustom)

        editGoals(users).run { onProteinChange("200"); save() }
        assertTrue(users.goalFlow.value!!.isCustom)
    }

    @Test
    fun macrosAboveTheCalorieTargetAreFlagged() {
        val vm = editGoals(FakeUsers(profile, NutritionGoal(1464, 240, 0, 107)))
        assertEquals("240 × 4 + 107 × 9", 1923, vm.state.value.excessMacroKcal)
        vm.onKcalChange("1900")

        assertEquals("l'arrondi habituel ne prévient pas", null, vm.state.value.excessMacroKcal)
    }
}

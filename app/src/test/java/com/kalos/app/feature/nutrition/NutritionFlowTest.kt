package com.kalos.app.feature.nutrition

import androidx.lifecycle.SavedStateHandle
import com.kalos.app.FakeContext
import com.kalos.app.FakeFoods
import com.kalos.app.FakeMealTemplates
import com.kalos.app.FakeMeals
import com.kalos.app.FakePrograms
import com.kalos.app.FakeUsers
import com.kalos.app.FakeWater
import com.kalos.app.FakeWorkouts
import com.kalos.app.MainRule
import com.kalos.app.core.data.DietaryPreferencesStore
import com.kalos.app.core.data.MomentsStore
import com.kalos.app.core.data.OnlineLookupStore
import com.kalos.app.core.data.remote.OpenFoodFactsDataSource
import com.kalos.app.core.data.remote.ScannedFoodHolder
import com.kalos.app.core.data.remote.decodeOffFood
import com.kalos.app.core.domain.model.DietaryFilter
import com.kalos.app.core.domain.model.Food
import com.kalos.app.core.domain.model.KcalZone
import com.kalos.app.core.domain.model.MealEntry
import com.kalos.app.core.domain.model.MealItem
import com.kalos.app.core.domain.model.MealType
import com.kalos.app.core.domain.model.NutritionGoal
import com.kalos.app.feature.nutrition.custom.CustomFoodViewModel
import com.kalos.app.feature.nutrition.search.FoodSearchViewModel
import com.kalos.app.food
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.util.TimeZone

/** Journal, recherche et aliment perso : repositories simulés, ViewModels et flux réels. */
class NutritionFlowTest {

    @get:Rule val rule = MainRule()
    private val today = LocalDate.now()
    private val preferences = DietaryPreferencesStore(FakeContext())

    private fun search(meals: FakeMeals = FakeMeals(), foods: FakeFoods = FakeFoods(), online: Boolean = false) = rule.keep(FoodSearchViewModel(
        SavedStateHandle(), foods, meals, FakeUsers(), OpenFoodFactsDataSource(OnlineLookupStore(FakeContext()).also { it.setEnabled(online) }), ScannedFoodHolder(), preferences,
    ))

    private fun day(meals: FakeMeals = FakeMeals(), date: String? = null) = rule.keep(NutritionViewModel(
        SavedStateHandle(mapOf("date" to date)), meals, FakeUsers(goal = NutritionGoal()), FakeWater(), FakeMealTemplates(),
        FakePrograms(), FakeWorkouts(), MomentsStore(FakeContext()),
    ))

    private fun customFood(foods: FakeFoods = FakeFoods(), holder: ScannedFoodHolder = ScannedFoodHolder(), handle: SavedStateHandle = SavedStateHandle()) =
        rule.keep(CustomFoodViewModel(foods, holder, handle))

    // ── Quantités ────────────────────────────────────────────────────────────

    @Test
    fun fiveMillilitresCountAsFiveNotAsFiveServings() {
        val meals = FakeMeals()
        val vm = search(meals)
        vm.selectFood(food("Huile d'olive", serving = 10f, unit = "ml", kcal = 884f))
        assertEquals("portion proposée", "10", vm.state.value.amountG)
        vm.onAmountChange("5")
        vm.addToMeal("LUNCH", today.toString())

        assertEquals(5f, meals.added.single().amountG)
        assertEquals(44.2f, meals.added.single().kcal, 0.01f)
    }

    @Test
    fun aMealWithoutADateIsNeverStored() {
        val meals = FakeMeals()
        val vm = search(meals)
        vm.selectFood(food("Barre"))
        vm.addToMeal("BREAKFAST", "")

        assertEquals(emptyList<String>(), meals.entryDates)
        assertTrue("l'échec est dit", vm.state.value.errorMessage != null)
    }

    // ── Recherche ────────────────────────────────────────────────────────────

    @Test
    fun aLetterTypedThenErasedDoesNotLoadForever() {
        val vm = search(foods = FakeFoods(food("Riz")))
        vm.onQueryChange("riz")
        rule.advance(400)
        vm.onQueryChange("riza")
        rule.advance(100)
        vm.onQueryChange("riz")
        rule.advance(1_000)

        assertFalse(vm.state.value.isLoading)
        assertEquals(listOf("Riz"), vm.state.value.results.map { it.name })
    }

    @Test
    fun recentFoodsFollowTheDietaryFilters() {
        val foods = object : FakeFoods() {
            override fun getRecent(): Flow<List<Food>> = flowOf(listOf(food("Jambon blanc", "Viandes"), food("Riz")))
        }
        preferences.setFilter(DietaryFilter.NO_PORK, true)

        assertEquals(listOf("Riz"), search(foods = foods).state.value.recent?.map { it.name })
    }

    @Test
    fun withTheOnlineLookupOffAnUnknownProductOpensABlankForm() {
        val vm = search(online = false)
        vm.onBarcodeScanned("3017620422003")
        repeat(50) { if (vm.state.value.createBarcode == null) Thread.sleep(20) }  // la recherche passe par Dispatchers.IO

        assertEquals("3017620422003", vm.state.value.createBarcode)
        assertEquals("ni erreur réseau, ni attente", null to false, vm.state.value.let { it.errorMessage to it.isResolvingBarcode })
    }

    // ── Jour affiché ─────────────────────────────────────────────────────────

    /**
     * La date locale change par le fuseau (UTC-12 puis UTC+14 : 26 h d'écart, donc toujours un autre jour), et
     * l'horloge des délais n'avance que de quelques secondes, comme un téléphone endormi toute la nuit.
     */
    private fun afterANight(vm: () -> NutritionViewModel, check: (vm: NutritionViewModel, evening: LocalDate, morning: LocalDate) -> Unit) {
        val zone = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Etc/GMT+12"))
            val opened = vm()
            val (screen, _) = rule.collect(opened.uiState)
            rule.advance(1_000)
            val evening = LocalDate.now()
            screen.cancel()                 // app en arrière-plan
            rule.advance(6_000)
            TimeZone.setDefault(TimeZone.getTimeZone("Etc/GMT-14"))
            rule.collect(opened.uiState)    // retour dans l'app
            rule.advance(1_000)
            check(opened, evening, LocalDate.now())
        } finally {
            TimeZone.setDefault(zone)
        }
    }

    @Test
    fun theJournalFollowsTheDayWhenComingBackInTheMorning() =
        afterANight({ day() }) { vm, _, morning -> assertEquals(morning.toString(), vm.uiState.value.date) }

    @Test
    fun anotherDayBeingReadStaysOnScreen() =
        afterANight({ day().also { it.goToPreviousDay() } }) { vm, evening, _ ->
            assertEquals(evening.minusDays(1).toString(), vm.uiState.value.date)
        }

    @Test
    fun theDayOpenedFromTheHistoryIsReadOnce() {
        val vm = day(date = "2026-12-20")
        rule.collect(vm.uiState)
        assertEquals("2026-12-20", vm.uiState.value.date)
        vm.goToPreviousDay()

        assertEquals("2026-12-19", vm.uiState.value.date)
    }

    @Test
    fun noStateMixesTodayWithYesterdaysMeals() {
        val yesterday = today.minusDays(1).toString()
        val meals = object : FakeMeals() {
            // Comme Room : la réponse arrive un peu après la demande.
            override fun getMealsForDate(date: String): Flow<List<MealEntry>> = flow {
                delay(20)
                emit(if (date != yesterday) emptyList() else listOf(MealEntry(date = date, mealType = MealType.LUNCH, items = listOf(
                    MealItem(mealEntryId = 1, food = food("Riz"), amountG = 1f, kcal = 2000f, proteinG = 0f, carbsG = 0f, fatG = 0f)))))
            }
        }
        val vm = day(meals)
        val (_, states) = rule.collect(vm.uiState)
        vm.goToPreviousDay()
        rule.advance(1_000)
        assertEquals("témoin : hier est dans la cible", KcalZone.IN, vm.uiState.value.run { goal.zoneOf(totalKcal) })
        states.clear()
        vm.goToNextDay()
        rule.advance(1_000)

        // Condition exacte de DaySummary pour jouer « objectif atteint ».
        assertEquals(emptyList<NutritionUiState>(),
            states.filter { !it.isLoading && it.isToday && it.goal.zoneOf(it.totalKcal) == KcalZone.IN })
    }

    // ── Aliment perso ────────────────────────────────────────────────────────

    @Test
    fun aFoodWithoutNameOrCaloriesIsRefused() {
        val foods = FakeFoods()
        val vm = customFood(foods)
        vm.save()
        vm.onNameChange("Compote")
        vm.save()
        vm.onKcalChange("6,,8")
        vm.save()

        assertEquals(emptyList<Food>(), foods.saved)
        assertTrue(vm.state.value.showMissing)
    }

    @Test
    fun waterIsSavedWithZeroCaloriesAndEmptyMacros() {
        val foods = FakeFoods()
        customFood(foods).run { onNameChange("Eau"); onKcalChange("0"); save() }

        assertEquals("Eau" to 0f, foods.saved.single().let { it.name to it.kcalPer100g })
    }

    @Test
    fun aScannedProductWithoutValuesLeavesThemBlank() {
        val holder = ScannedFoodHolder()
        holder.pending = decodeOffFood("""{"status":1,"product":{"product_name":"Biscuit","nutriments":{}}}""", "3017620422003")
        val vm = customFood(holder = holder, handle = SavedStateHandle(mapOf("barcode" to "3017620422003")))

        assertEquals("Biscuit" to "", vm.state.value.let { it.name to it.kcal })
        assertFalse(vm.state.value.isValid)
    }
}

package com.kalos.app.feature.insights

import com.kalos.app.FakeMeals
import com.kalos.app.FakePrograms
import com.kalos.app.FakeUsers
import com.kalos.app.FakeWorkouts
import com.kalos.app.MainRule
import com.kalos.app.core.domain.model.DailyTotals
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class FirstLaunchTest {

    @get:Rule val rule = MainRule()

    @Test
    fun withoutASavedGoalTheReviewUsesTheOneShownElsewhere() {
        val days = (0L..2L).map { DailyTotals(LocalDate.now().minusDays(it).toString(), 2000f, 150f, 200f, 67f) }
        val vm = rule.keep(InsightsViewModel(FakeMeals(days), FakeUsers(goal = null), FakeWorkouts(), FakePrograms()))
        rule.collect(vm.uiState)
        rule.advance(1_000)

        assertEquals(3 to 3, vm.uiState.value.nutrition.let { it.daysOnKcalTarget to it.daysWithData })
    }
}

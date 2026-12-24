package com.kalos.app.feature.workout.active

import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kalos.app.navigation.Screen
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Sortir du récapitulatif ramène à l'onglet d'où la séance a été lancée, jamais à la séance finie. */
@RunWith(AndroidJUnit4::class)
class WorkoutSummaryNavigationTest {

    private fun routeAfterClosingTheSummary(startedFrom: String): String? {
        var route: String? = null
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val nav = NavHostController(ApplicationProvider.getApplicationContext())
            nav.navigatorProvider.addNavigator(ComposeNavigator())
            nav.graph = nav.createGraph(startDestination = Screen.Nutrition.route) {
                listOf(Screen.Nutrition, Screen.Workout, Screen.ActiveWorkout, Screen.WorkoutSummary).forEach { composable(it.route) { } }
            }
            if (startedFrom != Screen.Nutrition.route) nav.navigate(startedFrom)
            nav.navigate(Screen.ActiveWorkout.route(1))
            nav.openWorkoutSummary(7)
            assertEquals(Screen.WorkoutSummary.route, nav.currentDestination?.route)
            nav.popBackStack()
            route = nav.currentDestination?.route
        }
        return route
    }

    @Test
    fun fromToday() = assertEquals(Screen.Nutrition.route, routeAfterClosingTheSummary(Screen.Nutrition.route))

    @Test
    fun fromTraining() = assertEquals(Screen.Workout.route, routeAfterClosingTheSummary(Screen.Workout.route))
}

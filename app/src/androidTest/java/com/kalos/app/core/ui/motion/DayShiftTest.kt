package com.kalos.app.core.ui.motion

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.roundToInt

@RunWith(AndroidJUnit4::class)
class DayShiftTest {

    @get:Rule val rule = createComposeRule()

    private var day by mutableStateOf("2026-12-24")
    private var ready by mutableStateOf(true)
    private var kcal by mutableStateOf(1000f)

    private fun show(level: MotionLevel) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(LocalMotionLevel provides level) {
                Column {
                    val shift = rememberDayShift(day, ready, content = "écrit $day")
                    Text(shift.content, shift.modifier)
                    Text("${countedAlongDay(day.takeIf { ready }, kcal).roundToInt()} kcal")
                }
            }
        }
        rule.mainClock.advanceTimeBy(1_000)
    }

    private fun sees(text: String) = rule.onNodeWithText(text).assertIsDisplayed()

    private fun go(to: String, value: Float) { day = to; kcal = value }

    @Test
    fun theOldDayStaysWrittenWhileItFades() {
        show(MotionLevel.FULL)
        go("2026-12-23", 2000f)

        rule.mainClock.advanceTimeBy(80)
        sees("écrit 2026-12-24")

        rule.mainClock.advanceTimeBy(1_000)
        sees("écrit 2026-12-23")
        sees("2000 kcal")
    }

    @Test
    fun flippingQuicklyWritesTheLastDayAtOnce() {
        show(MotionLevel.FULL)
        go("2026-12-23", 2000f)
        rule.mainClock.advanceTimeBy(64)
        go("2026-12-22", 1500f)

        rule.mainClock.advanceTimeBy(64)
        sees("écrit 2026-12-22")
        rule.mainClock.advanceTimeBy(1_000)
        sees("1500 kcal")
    }

    /** Le jour ouvert depuis l'historique arrive après un premier état vide : rien ne glisse ni ne compte. */
    @Test
    fun theFirstLoadIsNotADayChange() {
        ready = false
        show(MotionLevel.FULL)
        ready = true
        go("2026-12-20", 1800f)

        rule.mainClock.advanceTimeBy(32)
        sees("écrit 2026-12-20")
        sees("1800 kcal")
    }

    @Test
    fun withoutAnimationsTheNewDayIsThereAtOnce() {
        show(MotionLevel.NONE)
        go("2026-12-23", 2000f)

        rule.mainClock.advanceTimeBy(32)
        sees("écrit 2026-12-23")
        sees("2000 kcal")
    }
}

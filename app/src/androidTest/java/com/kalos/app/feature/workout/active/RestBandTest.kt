package com.kalos.app.feature.workout.active

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kalos.app.R
import com.kalos.app.core.ui.motion.LocalMotionLevel
import com.kalos.app.core.ui.motion.MotionLevel
import com.kalos.app.core.ui.theme.KalosTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RestBandTest {

    @get:Rule val rule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val countdown = context.getString(R.string.training_rest_spoken, 0, 5)
    private val ready = context.getString(R.string.moment_rest_done) + ", Série 3"

    private var resting by mutableStateOf(true)
    private var completions by mutableIntStateOf(0)
    private var ended = 0

    private fun show(level: MotionLevel) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            KalosTheme(darkTheme = false) {
                CompositionLocalProvider(LocalMotionLevel provides level) {
                    RestBand(resting, 5, 60, completions, next = "Série 3", onSkip = {}, onEnded = { ended++ })
                }
            }
        }
        rule.mainClock.advanceTimeBy(1_000)
        rule.onNodeWithContentDescription(countdown).assertIsDisplayed()
    }

    private fun readyShown() = rule.onNodeWithContentDescription(ready).assertIsDisplayed()

    @Test
    fun aFinishedRestAnnouncesTheNextSetThenLeaves() {
        show(MotionLevel.FULL)
        resting = false; completions = 1

        rule.mainClock.advanceTimeBy(200)
        readyShown()
        rule.mainClock.advanceTimeBy(3_000)
        rule.onNodeWithContentDescription(ready).assertDoesNotExist()
        assertEquals(1, ended)
    }

    @Test
    fun withoutAnimationsTheAnnouncementStaysLongEnoughToRead() {
        show(MotionLevel.NONE)
        resting = false; completions = 1

        rule.mainClock.advanceTimeBy(1_000)
        readyShown()
        rule.mainClock.advanceTimeBy(1_000)
        rule.onNodeWithContentDescription(ready).assertDoesNotExist()
    }

    @Test
    fun aSkippedRestLeavesWithoutAnnouncement() {
        show(MotionLevel.FULL)
        resting = false

        rule.mainClock.advanceTimeBy(60)
        rule.onNodeWithContentDescription(ready).assertDoesNotExist()
        rule.mainClock.advanceTimeBy(1_000)
        rule.onNodeWithContentDescription(countdown).assertDoesNotExist()
        assertEquals(0, ended)
    }

    /** Une série validée pendant l'annonce relance un repos : le décompte reprend la place aussitôt. */
    @Test
    fun aNewRestReplacesTheAnnouncement() {
        show(MotionLevel.FULL)
        resting = false; completions = 1
        rule.mainClock.advanceTimeBy(300)
        resting = true

        rule.mainClock.advanceTimeBy(3_000)
        rule.onNodeWithContentDescription(countdown).assertIsDisplayed()
    }
}

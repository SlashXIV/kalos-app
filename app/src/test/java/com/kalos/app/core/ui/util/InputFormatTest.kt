package com.kalos.app.core.ui.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InputFormatTest {
    @Test
    fun reopeningAValueNeverChangesIt() {
        listOf(61.25f, 82.5f, 60f, 100f, 0.125f, 0f, 1.1f).forEach { assertEquals(it, it.toDecimalInput().parseDecimal()) }
        assertEquals(listOf("61,25", "60"), listOf(61.25f, 60f).map { it.toDecimalInput() })
    }

    @Test
    fun readWeightsMatchTypedOnes() {
        assertEquals(listOf("61,25", "82,5", "100", "0"), listOf(61.25f, 82.5f, 100f, 0f).map(::formatKg))
        assertEquals("un écart calculé reste lisible", "1,1", formatKg(61.3f - 60.2f))
    }

    @Test
    fun durationIsTypedLikeOnATimer() {
        val typed = listOf("", "5", "45", "130", "1:305", "00", "abc").map { it.toDurationInput() }
        assertEquals(listOf("", "0:05", "0:45", "1:30", "13:05", "", ""), typed)
        assertEquals("90 tapé reste 90 secondes", 90, parseDurationToSecs("90".toDurationInput()))
        assertEquals("un brouillon d'avant la 4.4.2", 30, parseDurationToSecs("30"))
    }

    @Test
    fun setWeightMayBeEmptyButNotUnreadable() {
        assertEquals(0f, "".parseWeightInput())
        assertNull("82,,5".parseWeightInput())
        assertNull("-5".parseWeightInput())
    }
}

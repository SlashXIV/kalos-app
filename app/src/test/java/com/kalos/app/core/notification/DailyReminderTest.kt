package com.kalos.app.core.notification

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime

class DailyReminderTest {
    private val paris = ZoneId.of("Europe/Paris")
    private fun at(day: Int, h: Int, m: Int = 0, s: Int = 0, ms: Int = 0, month: Int = 12) =
        ZonedDateTime.of(2026, month, day, h, m, s, ms * 1_000_000, paris)

    @Test
    fun waitsForTheNextPassageOfTheHour() {
        assertEquals("avant l'heure, le jour même", Duration.ofMinutes(90).toMillis(), millisUntilHour(8, at(24, 6, 30)))
        assertEquals("après l'heure, le lendemain", Duration.ofHours(23).toMillis(), millisUntilHour(8, at(24, 9)))
    }

    @Test
    fun aReminderSentOnTimeIsNotSentTwice() {
        // Arrondie à la minute, l'attente de 7 h 59 min 30 s valait 0 : envoi trop tôt, puis à 8 h.
        assertEquals(30_000, millisUntilHour(8, at(24, 7, 59, 30)))
        assertEquals("lancé à 8 h pile, le worker vise le lendemain", Duration.ofHours(24).toMillis(), millisUntilHour(8, at(24, 8)))
    }

    @Test
    fun theHourHoldsWhenTheClocksChange() {
        // Passage à l'heure d'hiver dans la nuit du 24 au 25 octobre 2026 : 25 heures jusqu'au lendemain 8 h.
        assertEquals(Duration.ofHours(25).toMillis(), millisUntilHour(8, at(24, 8, month = 10)))
    }
}

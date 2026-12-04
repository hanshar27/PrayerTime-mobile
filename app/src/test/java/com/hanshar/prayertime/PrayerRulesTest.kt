package com.hanshar.prayertime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class PrayerRulesTest {
    private fun at(time: String) = LocalDateTime.of(
        LocalDate.of(2026, 11, 24),
        LocalTime.parse(time),
    )

    @Test
    fun prayerStatusMatchesGoldenBoundaryCases() {
        assertEquals(PrayerStatus.LATE, PrayerRules.prayerStatus(at("04:01"), at("04:40:00")))
        assertEquals(PrayerStatus.ON_TIME, PrayerRules.prayerStatus(at("11:40"), at("11:44")))
        assertEquals(PrayerStatus.ON_TIME, PrayerRules.prayerStatus(at("15:03"), at("15:17")))
        assertEquals(PrayerStatus.ON_TIME, PrayerRules.prayerStatus(at("17:58"), at("18:28:00")))
        assertEquals(PrayerStatus.LATE, PrayerRules.prayerStatus(at("17:58"), at("18:28:30")))
        assertEquals(PrayerStatus.ON_TIME, PrayerRules.prayerStatus(at("19:08"), at("19:15")))
    }

    @Test
    fun missedThresholdIsStrictlyGreaterThanThirtyMinutes() {
        assertFalse(PrayerRules.isMissed(at("17:58"), at("18:28:00")))
        assertTrue(PrayerRules.isMissed(at("17:58"), at("18:28:01")))
    }

    @Test
    fun donationWindowIncludesSubuhAndExcludesSyuruk() {
        assertTrue(PrayerRules.isWithinDonationWindow(at("04:01"), at("05:15"), at("04:40")))
        assertFalse(PrayerRules.isWithinDonationWindow(at("04:01"), at("05:15"), at("05:15")))
    }

    @Test
    fun tilawahAndRollingConsistencyMatchGoldenValues() {
        assertEquals(75.3, PrayerRules.khatamPercent(455), 0.05)
        assertEquals(176, PrayerRules.surahAyahCount(4))
        assertEquals(77..105, PrayerRules.surahPageRange(4))
        val today = LocalDate.of(2026, 11, 24)
        val eightDays = (17..24).map { LocalDate.of(2026, 11, it) }.toSet()
        assertEquals(100.0, PrayerRules.rollingDayConsistency(eightDays, today, 7), 0.01)
        assertEquals(26.7, PrayerRules.rollingDayConsistency(eightDays, today, 30), 0.05)
        assertEquals(28.6, PrayerRules.weeklyDayConsistency(setOf(today, today.minusDays(1)), today), 0.05)
    }

    @Test
    fun ayyamaulBidhExtendsWeeklyFastEligibility() {
        val monday = LocalDate.of(2026, 11, 23)
        assertTrue(PrayerRules.sunnahFastEligible(monday))
        assertTrue(PrayerRules.sunnahFastEligible(monday.plusDays(1)))
        assertTrue(PrayerRules.sunnahFastEligible(monday.plusDays(2)))
        assertTrue(PrayerRules.sunnahFastEligible(monday.plusDays(3)))
        assertEquals(LocalDate.of(2026, 11, 25), PrayerRules.nextEligibleFast(LocalDate.of(2026, 11, 24)))
    }
}

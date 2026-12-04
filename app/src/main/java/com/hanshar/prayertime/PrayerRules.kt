package com.hanshar.prayertime

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

enum class PrayerStatus { ON_TIME, LATE, MISSED }

data class HijriDate(val year: Int, val month: Int, val day: Int)

object PrayerRules {
    const val ON_TIME_LIMIT_MINUTES = 30L
    const val TOTAL_QURAN_PAGES = 604
    val obligatoryPrayers = listOf("Subuh", "Dzuhur", "Ashar", "Maghrib", "Isya")
    val allPrayerTimes = listOf("Imsak", "Subuh", "Syuruk", "Dzuhur", "Ashar", "Maghrib", "Isya")
    private val surahAyahCounts = intArrayOf(
        7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99, 128,
        111, 110, 98, 135, 112, 78, 118, 64, 77, 227, 93, 88, 69, 60, 34, 30,
        73, 54, 45, 83, 182, 88, 75, 85, 54, 53, 89, 59, 37, 35, 38, 29, 18,
        45, 60, 49, 62, 55, 78, 96, 29, 22, 24, 13, 14, 11, 11, 18, 12, 12,
        30, 52, 52, 44, 28, 28, 20, 56, 40, 31, 50, 40, 46, 42, 29, 19, 36,
        25, 22, 17, 19, 26, 30, 20, 15, 21, 11, 8, 8, 19, 5, 8, 8, 11, 11,
        8, 3, 9, 5, 4, 7, 3, 6, 3, 5, 4, 5, 6,
    )
    private val surahStartPages = intArrayOf(
        1, 2, 50, 77, 106, 128, 151, 177, 187, 208, 221, 235, 249, 255, 262,
        267, 282, 293, 305, 312, 322, 332, 342, 350, 359, 367, 377, 385, 396,
        404, 411, 415, 418, 428, 434, 440, 446, 453, 458, 467, 477, 483, 489,
        496, 499, 502, 507, 511, 515, 518, 520, 523, 526, 528, 531, 534, 537,
        542, 545, 549, 551, 553, 554, 556, 558, 560, 562, 564, 566, 568, 570,
        572, 574, 575, 577, 578, 580, 582, 583, 585, 586, 587, 587, 589, 590,
        591, 591, 592, 593, 594, 595, 595, 596, 596, 597, 597, 598, 598, 599,
        599, 600, 600, 601, 601, 601, 602, 602, 602, 603, 603, 603, 604, 604,
        604,
    )

    fun prayerStatus(scheduled: LocalDateTime, completed: LocalDateTime): PrayerStatus =
        if (!completed.isAfter(scheduled.plusMinutes(ON_TIME_LIMIT_MINUTES))) {
            PrayerStatus.ON_TIME
        } else {
            PrayerStatus.LATE
        }

    fun isMissed(scheduled: LocalDateTime, now: LocalDateTime): Boolean =
        now.isAfter(scheduled.plusMinutes(ON_TIME_LIMIT_MINUTES))

    fun isWithinDonationWindow(
        subuh: LocalDateTime,
        syuruk: LocalDateTime,
        recordedAt: LocalDateTime,
    ): Boolean = !recordedAt.isBefore(subuh) && recordedAt.isBefore(syuruk)

    fun khatamPercent(highestPage: Int): Double =
        (highestPage.coerceAtLeast(0).coerceAtMost(TOTAL_QURAN_PAGES) * 100.0 / TOTAL_QURAN_PAGES)

    fun surahPageRange(number: Int): IntRange? {
        val index = number - 1
        if (index !in surahStartPages.indices) return null
        val start = surahStartPages[index]
        val end = if (index + 1 < surahStartPages.size) surahStartPages[index + 1] - 1 else TOTAL_QURAN_PAGES
        return start..end.coerceAtLeast(start).coerceAtMost(TOTAL_QURAN_PAGES)
    }

    fun surahAyahCount(number: Int): Int? =
        surahAyahCounts.getOrNull(number - 1)

    fun weeklyDayConsistency(recordedDates: Set<LocalDate>, today: LocalDate): Double {
        val first = today.minusDays(6)
        val count = recordedDates.count { it in first..today }
        return count * 100.0 / 7.0
    }

    fun rollingDayConsistency(recordedDates: Set<LocalDate>, today: LocalDate, days: Long): Double {
        require(days > 0)
        val first = today.minusDays(days - 1)
        return recordedDates.count { it in first..today } * 100.0 / days
    }

    fun sunnahFastEligible(date: LocalDate): Boolean =
        date.dayOfWeek.value == 1 || date.dayOfWeek.value == 4 ||
            hijriDate(date).day in 13..15

    fun nextEligibleFast(after: LocalDate): LocalDate =
        (1L..8L).map(after::plusDays).first(PrayerRules::sunnahFastEligible)

    fun perfectPrayerDay(statuses: Map<String, PrayerStatus?>): Boolean =
        obligatoryPrayers.all { statuses[it] == PrayerStatus.ON_TIME }

    fun hijriDate(gregorian: LocalDate, adjustDays: Int = 0): HijriDate {
        val julianDay = gregorian.plusDays(adjustDays.toLong()).toEpochDay() + 2_440_588L
        val l0 = julianDay - 1948440L + 10632L
        val n = (l0 - 1) / 10631L
        val l1 = l0 - 10631L * n + 354L
        val j = ((10985L - l1) / 5316L) * ((50L * l1) / 17719L) +
                (l1 / 5670L) * ((43L * l1) / 15238L)
        val l2 = l1 - ((30L - j) / 15L) * ((17719L * j) / 50L) -
                (j / 16L) * ((15238L * j) / 43L) + 29L
        val month = (24L * l2) / 709L
        val day = l2 - (709L * month) / 24L
        val year = 30L * n + j - 30L
        return HijriDate(year = year.toInt(), month = month.toInt(), day = day.toInt())
    }
    fun minutesBetween(start: LocalDateTime, end: LocalDateTime): Long =
        Duration.between(start, end).toMinutes()
}

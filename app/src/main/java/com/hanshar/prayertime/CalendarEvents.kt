package com.hanshar.prayertime

import android.content.Context
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.io.IOException
import java.time.DateTimeException
import java.time.LocalDate
import java.time.YearMonth

@Serializable
private data class NagerHoliday(
    val date: String? = null,
    val name: String? = null,
    @SerialName("localName") val localName: String? = null,
)

@Serializable
private data class HariliburHoliday(
    @SerialName("holiday_date") val date: String? = null,
    @SerialName("holiday_name") val name: String? = null,
    @SerialName("is_national_holiday") val national: Boolean? = null,
)

private interface NagerApi {
    @GET("PublicHolidays/{year}/ID")
    suspend fun holidays(@Path("year") year: Int): List<NagerHoliday>
}

private interface HariliburApi {
    @GET("api")
    suspend fun holidays(@Query("year") year: Int): List<HariliburHoliday>
}

data class CalendarEventLoad(
    val events: List<CalendarEvent>,
    val lastSyncEpochMillis: Long?,
    val error: String? = null,
)

class CalendarEventRepository(context: Context) {
    private val dao = PrayerDatabase.get(context).prayerDao()
    private val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
    private val contentType = "application/json".toMediaType()
    private val nager = Retrofit.Builder()
        .baseUrl("https://date.nager.at/api/v3/")
        .addConverterFactory(json.asConverterFactory(contentType))
        .build()
        .create(NagerApi::class.java)
    private val harilibur = Retrofit.Builder()
        .baseUrl("https://api-harilibur.vercel.app/")
        .addConverterFactory(json.asConverterFactory(contentType))
        .build()
        .create(HariliburApi::class.java)

    suspend fun loadYear(year: Int, force: Boolean = false, hijriAdjustDays: Int = 0): CalendarEventLoad {
        val first = LocalDate.of(year, 1, 1)
        val last = LocalDate.of(year, 12, 31)
        val cached = dao.calendarEvents(first.toString(), last.toString())
        val sync = dao.cachedCalendarYear(year)
        if (!force && cached.isNotEmpty() && sync != null &&
            System.currentTimeMillis() - sync.syncedAtEpochMillis < 6 * 60 * 60 * 1000L
        ) {
            return CalendarEventLoad(cached, sync.syncedAtEpochMillis)
        }

        dao.deleteGeneratedEvents(first.toString(), last.toString())
    dao.putCalendarEvents(generatedEvents(first, last, hijriAdjustDays))

        val fetched = fetchNationalEvents(year)
        if (fetched.events != null) {
            dao.deleteNationalEvents(first.toString(), last.toString())
            dao.putCalendarEvents(fetched.events)
        } else if (cached.none { it.category == "National Holiday" }) {
            dao.putCalendarEvents(baselineNationalEvents(year))
        }
        val syncedAt = if (fetched.events != null) System.currentTimeMillis() else sync?.syncedAtEpochMillis
        if (syncedAt != null) dao.putCalendarYear(CachedCalendarYear(year, syncedAt))
        val events = dao.calendarEvents(first.toString(), last.toString())
        return CalendarEventLoad(events, syncedAt, fetched.error)
    }

    private data class NationalFetch(val events: List<CalendarEvent>?, val error: String?)

    private suspend fun fetchNationalEvents(year: Int): NationalFetch {
        var firstError: String? = null
        try {
            val events = nager.holidays(year).mapNotNull { item ->
                val date = item.date ?: return@mapNotNull null
                val name = item.localName ?: item.name ?: return@mapNotNull null
                validDate(date, year)?.let {
                    CalendarEvent(it.toString(), name, "National Holiday", item.name ?: name, 2, "#EF4444", "api:nager")
                }
            }
            if (events.isNotEmpty()) return NationalFetch(events, null)
        } catch (error: IOException) {
            firstError = error.message
        } catch (error: HttpException) {
            firstError = "HTTP ${error.code()}"
        } catch (error: SerializationException) {
            firstError = error.message
        } catch (error: DateTimeException) {
            firstError = error.message
        }
        try {
            val events = harilibur.holidays(year).mapNotNull { item ->
                val date = item.date ?: return@mapNotNull null
                val name = item.name ?: return@mapNotNull null
                validDate(date, year)?.let {
                    CalendarEvent(it.toString(), name, "National Holiday", name, 2, "#EF4444", "api:harilibur")
                }
            }
            if (events.isNotEmpty()) return NationalFetch(events, null)
        } catch (error: IOException) {
            return NationalFetch(null, listOfNotNull(firstError, error.message).joinToString("; "))
        } catch (error: HttpException) {
            return NationalFetch(null, listOfNotNull(firstError, "HTTP ${error.code()}").joinToString("; "))
        } catch (error: SerializationException) {
            return NationalFetch(null, listOfNotNull(firstError, error.message).joinToString("; "))
        } catch (error: DateTimeException) {
            return NationalFetch(null, listOfNotNull(firstError, error.message).joinToString("; "))
        }
        return NationalFetch(null, firstError)
    }

    private fun generatedEvents(start: LocalDate, end: LocalDate, hijriAdjustDays: Int): List<CalendarEvent> {
        val result = mutableListOf<CalendarEvent>()
        var date = start
        while (!date.isAfter(end)) {
            val hijri = PrayerRules.hijriDate(gregorian = date, adjustDays = hijriAdjustDays)
            when {
                hijri.month == 1 && hijri.day == 1 -> result += event(date, "Tahun Baru Islam", "Islamic Holiday", "1 Muharram - Islamic New Year", 1, "#22C55E")
                hijri.month == 1 && hijri.day == 9 -> result += event(date, "Puasa Tasu'a", "Sunnah Fast", "9 Muharram - Puasa sunnah Tasu'a", 3, "#C77DFF")
                hijri.month == 1 && hijri.day == 10 -> result += event(date, "Puasa Asyura", "Sunnah Fast", "10 Muharram - Puasa sunnah Asyura", 3, "#C77DFF")
                hijri.month == 3 && hijri.day == 12 -> result += event(date, "Maulid Nabi Muhammad SAW", "Islamic Holiday", "12 Rabiul Awal - Maulid Nabi", 1, "#22C55E")
                hijri.month == 7 && hijri.day == 27 -> result += event(date, "Isra Mikraj", "Islamic Holiday", "27 Rajab - Isra Mikraj", 1, "#22C55E")
                hijri.month == 8 && hijri.day == 15 -> result += event(date, "Nisfu Sya'ban", "Islamic Holiday", "15 Sya'ban", 1, "#22C55E")
                hijri.month == 9 && hijri.day == 1 -> result += event(date, "Awal Ramadhan", "Islamic Holiday", "1 Ramadhan - Awal puasa Ramadhan", 1, "#22C55E")
                hijri.month == 10 && hijri.day == 1 -> result += event(date, "Idul Fitri", "Islamic Holiday", "1 Syawal - Hari Raya Idul Fitri", 1, "#22C55E")
                hijri.month == 12 && hijri.day == 9 -> result += event(date, "Puasa Arafah", "Sunnah Fast", "9 Dzulhijjah - Puasa Arafah", 3, "#C77DFF")
                hijri.month == 12 && hijri.day == 10 -> result += event(date, "Idul Adha", "Islamic Holiday", "10 Dzulhijjah - Hari Raya Idul Adha", 1, "#22C55E")
                hijri.month == 10 && hijri.day in 2..7 -> result += event(date, "Puasa Syawal", "Sunnah Fast", "${hijri.day} Syawal - Puasa 6 hari Syawal", 3, "#C77DFF")
                hijri.day in 13..15 -> result += event(date, "Puasa Ayyamul Bidh", "Sunnah Fast", "${hijri.day} hari bulan Hijriyah - Puasa Ayyamul Bidh", 3, "#C77DFF")
            }
            when (date.dayOfWeek.value) {
                1 -> result += event(date, "Puasa Senin", "Sunnah Fast", "Puasa sunnah hari Senin", 3, "#C77DFF")
                4 -> result += event(date, "Puasa Kamis", "Sunnah Fast", "Puasa sunnah hari Kamis", 3, "#C77DFF")
            }
            date = date.plusDays(1)
        }
        return result.distinctBy { Triple(it.eventDate, it.eventName, it.category) }
    }

    private fun event(
        date: LocalDate,
        name: String,
        category: String,
        description: String,
        priority: Int,
        color: String,
    ) = CalendarEvent(date.toString(), name, category, description, priority, color, "generated")

    private fun baselineNationalEvents(year: Int): List<CalendarEvent> {
        val fixed = listOf(
            Triple(1, 1, "Tahun Baru Masehi"),
            Triple(5, 1, "Hari Buruh Internasional"),
            Triple(6, 1, "Hari Lahir Pancasila"),
            Triple(8, 17, "Hari Kemerdekaan Republik Indonesia"),
            Triple(12, 25, "Hari Raya Natal"),
        )
        return fixed.map { (month, day, name) ->
            val date = LocalDate.of(year, month, day)
            CalendarEvent(date.toString(), name, "National Holiday", name, 2, "#EF4444", "generated:baseline")
        }
    }

    private fun validDate(rawDate: String, year: Int): LocalDate? =
        try {
            LocalDate.parse(rawDate).takeIf { it.year == year }
        } catch (_: DateTimeException) {
            null
        }
}

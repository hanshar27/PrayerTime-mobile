package com.hanshar.prayertime

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.SerializationException
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Path
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.IOException
import java.time.LocalDate
import java.time.DateTimeException
import java.time.YearMonth

@Serializable
data class PrayerSchedule(
    val imsak: String,
    val subuh: String,
    val syuruk: String,
    val dzuhur: String,
    val ashar: String,
    val maghrib: String,
    val isya: String,
) {
    fun asMap(): Map<String, String> = mapOf(
        "Imsak" to imsak,
        "Subuh" to subuh,
        "Syuruk" to syuruk,
        "Dzuhur" to dzuhur,
        "Ashar" to ashar,
        "Maghrib" to maghrib,
        "Isya" to isya,
    )
}

@Serializable
data class CityDto(
    @SerialName("id") val rawId: JsonPrimitive,
    @SerialName("lokasi") val name: String,
    @SerialName("daerah") val province: String? = null,
) {
    val id: String get() = rawId.content
}

@Serializable
data class CityResponse(val data: List<CityDto>)

@Serializable
data class MonthResponse(val data: MonthData)

@Serializable
data class MonthData(
    val lokasi: String? = null,
    val jadwal: List<DayScheduleDto>,
)

@Serializable
data class DayScheduleDto(
    val date: String,
    val imsak: String,
    val subuh: String,
    @SerialName("terbit") val syuruk: String,
    @SerialName("dzuhur") val dzuhur: String,
    val ashar: String,
    val maghrib: String,
    val isya: String,
)

interface MyQuranApi {
    @GET("kota/semua")
    suspend fun cities(): CityResponse

    @GET("jadwal/{cityId}/{year}/{month}")
    suspend fun month(
        @Path("cityId") cityId: String,
        @Path("year") year: Int,
        @Path("month") month: Int,
    ): MonthResponse
}

@Entity(tableName = "schedule_months", primaryKeys = ["cityId", "monthKey"])
data class CachedMonth(
    val cityId: String,
    val monthKey: String,
    val schedulesJson: String,
    val syncedAtEpochMillis: Long,
)

@Entity(tableName = "prayer_records", primaryKeys = ["date", "prayer"])
data class PrayerRecord(
    val date: String,
    val prayer: String,
    val scheduledAt: String,
    val completedAt: String?,
    val status: String?,
    val mosque: Boolean = false,
)

@Entity(tableName = "donation_records")
data class DonationRecord(
    @PrimaryKey val date: String,
    val recordedAt: String,
    val valid: Boolean,
)

@Entity(tableName = "fast_records")
data class FastRecord(
    @PrimaryKey val date: String,
    val fastType: String,
    val completed: Boolean,
)

@Entity(tableName = "recitation_records")
data class RecitationRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val surahNumber: Int,
    val ayah: Int,
    val page: Int,
)

@Entity(tableName = "calendar_events", primaryKeys = ["eventDate", "eventName", "category"])
data class CalendarEvent(
    val eventDate: String,
    val eventName: String,
    val category: String,
    val description: String,
    val priority: Int,
    val color: String,
    val source: String,
)

@Entity(tableName = "calendar_year_sync")
data class CachedCalendarYear(
    @PrimaryKey val year: Int,
    val syncedAtEpochMillis: Long,
)
@Entity(tableName = "sunnah_prayer_records", primaryKeys = ["date", "prayer"])
data class SunnahPrayerRecord(
    val date: String,
    val prayer: String,
    val completedAt: String,
)

@Dao
interface PrayerDao {
    @Query("SELECT * FROM schedule_months WHERE cityId = :cityId AND monthKey = :monthKey")
    suspend fun cachedMonth(cityId: String, monthKey: String): CachedMonth?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putMonth(month: CachedMonth)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putPrayer(record: PrayerRecord)

    @Query("SELECT * FROM prayer_records WHERE date = :date")
    suspend fun prayersOn(date: String): List<PrayerRecord>

    @Query("SELECT * FROM prayer_records WHERE date BETWEEN :from AND :to")
    suspend fun prayersBetween(from: String, to: String): List<PrayerRecord>

    @Query("SELECT * FROM prayer_records")
    suspend fun allPrayers(): List<PrayerRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putDonation(record: DonationRecord)

    @Query("SELECT * FROM donation_records WHERE date = :date")
    suspend fun donationOn(date: String): DonationRecord?

    @Query("SELECT * FROM donation_records ORDER BY date DESC LIMIT 12")
    suspend fun recentDonations(): List<DonationRecord>

    @Query("SELECT * FROM donation_records WHERE date BETWEEN :from AND :to AND valid = 1")
    suspend fun validDonations(from: String, to: String): List<DonationRecord>

    @Query("SELECT date FROM donation_records WHERE valid = 1")
    suspend fun allValidDonationDates(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putFast(record: FastRecord)

    @Query("SELECT * FROM fast_records WHERE date = :date")
    suspend fun fastOn(date: String): FastRecord?

    @Query("SELECT * FROM fast_records WHERE completed = 1 AND date <= :to ORDER BY date")
    suspend fun completedFasts(to: String): List<FastRecord>

    @Query("SELECT * FROM fast_records WHERE completed = 1 ORDER BY date DESC LIMIT 12")
    suspend fun recentFasts(): List<FastRecord>

    @Insert
    suspend fun putRecitation(record: RecitationRecord)

    @Query("SELECT MAX(page) FROM recitation_records")
    suspend fun highestPage(): Int?

    @Query("SELECT DISTINCT date FROM recitation_records WHERE date BETWEEN :from AND :to")
    suspend fun recitationDates(from: String, to: String): List<String>

    @Query("SELECT DISTINCT date FROM recitation_records")
    suspend fun allRecitationDates(): List<String>

    @Query("SELECT * FROM recitation_records WHERE date = :date ORDER BY id DESC LIMIT 1")
    suspend fun latestRecitation(date: String): RecitationRecord?
    @Query("SELECT * FROM recitation_records WHERE date = :date ORDER BY id")
    suspend fun recitationsOn(date: String): List<RecitationRecord>

    @Query("SELECT * FROM recitation_records ORDER BY date DESC, id DESC LIMIT 12")
    suspend fun recentRecitations(): List<RecitationRecord>

    @Query("SELECT COUNT(*) FROM recitation_records")
    suspend fun recitationCount(): Int

    @Query("SELECT * FROM calendar_events WHERE eventDate BETWEEN :from AND :to ORDER BY eventDate, priority")
    suspend fun calendarEvents(from: String, to: String): List<CalendarEvent>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putCalendarEvents(events: List<CalendarEvent>)

    @Query("DELETE FROM calendar_events WHERE eventDate BETWEEN :from AND :to AND source = 'generated'")
    suspend fun deleteGeneratedEvents(from: String, to: String)

    @Query("DELETE FROM calendar_events WHERE eventDate BETWEEN :from AND :to AND category = 'National Holiday'")
    suspend fun deleteNationalEvents(from: String, to: String)

    @Query("SELECT * FROM calendar_year_sync WHERE year = :year")
    suspend fun cachedCalendarYear(year: Int): CachedCalendarYear?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putCalendarYear(year: CachedCalendarYear)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSunnahPrayer(record: SunnahPrayerRecord)

    @Query("SELECT * FROM sunnah_prayer_records WHERE date = :date")
    suspend fun sunnahPrayersOn(date: String): List<SunnahPrayerRecord>
}

@Database(
    entities = [
        CachedMonth::class,
        PrayerRecord::class,
        DonationRecord::class,
        FastRecord::class,
        RecitationRecord::class,
        CalendarEvent::class,
        CachedCalendarYear::class,
        SunnahPrayerRecord::class
    ],
    version = 3,
    exportSchema = false,
)
abstract class PrayerDatabase : RoomDatabase() {
    abstract fun prayerDao(): PrayerDao

    companion object {
        @Volatile private var instance: PrayerDatabase? = null
        fun get(context: Context): PrayerDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                PrayerDatabase::class.java,
                "hanshar-prayer.db",
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { instance = it }
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS calendar_events (eventDate TEXT NOT NULL, eventName TEXT NOT NULL, category TEXT NOT NULL, description TEXT NOT NULL, priority INTEGER NOT NULL, color TEXT NOT NULL, source TEXT NOT NULL, PRIMARY KEY(eventDate, eventName, category))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS calendar_year_sync (year INTEGER NOT NULL PRIMARY KEY, syncedAtEpochMillis INTEGER NOT NULL)",
                )
            }
        }
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS sunnah_prayer_records (date TEXT NOT NULL, prayer TEXT NOT NULL, completedAt TEXT NOT NULL, PRIMARY KEY(date, prayer))",
                )
            }
        }
    }
}

data class MonthLoad(
    val schedules: Map<LocalDate, PrayerSchedule>,
    val online: Boolean,
    val syncedAtEpochMillis: Long?,
    val error: String? = null,
)

class PrayerRepository(context: Context) {
    private val dao = PrayerDatabase.get(context).prayerDao()
    private val json = Json { ignoreUnknownKeys = true }
    private val api: MyQuranApi = Retrofit.Builder()
        .baseUrl("https://api.myquran.com/v1/sholat/")
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(MyQuranApi::class.java)

    suspend fun searchCities(query: String): List<CityDto> {
        val cities = api.cities().data
        val term = query.trim().lowercase()
        if (term.isEmpty()) return emptyList()
        return cities.filter {
            it.name.lowercase().contains(term) || it.province.orEmpty().lowercase().contains(term)
        }
    }
    suspend fun allCities(): List<CityDto> = api.cities().data

    suspend fun loadMonth(cityId: String, month: YearMonth, force: Boolean = false): MonthLoad {
        val key = month.toString()
        if (!force) {
            dao.cachedMonth(cityId, key)?.let { cached ->
                return MonthLoad(decode(cached.schedulesJson), false, cached.syncedAtEpochMillis)
            }
        }
        try {
            val result = api.month(cityId, month.year, month.monthValue)
            require(result.data.jadwal.all { day ->
                listOf(day.imsak, day.subuh, day.syuruk, day.dzuhur, day.ashar, day.maghrib, day.isya)
                    .all { it.matches(Regex("""(?:[01]\d|2[0-3]):[0-5]\d""")) }
            }) { "The schedule response contains an invalid prayer time." }
            val schedules = result.data.jadwal.associate { dto ->
                LocalDate.parse(dto.date) to PrayerSchedule(
                    dto.imsak, dto.subuh, dto.syuruk, dto.dzuhur,
                    dto.ashar, dto.maghrib, dto.isya,
                )
            }
            require(schedules.size == month.lengthOfMonth() &&
                schedules.keys.all { YearMonth.from(it) == month }) {
                "The schedule response is incomplete or contains dates outside the requested month."
            }
            val syncedAt = System.currentTimeMillis()
            dao.putMonth(CachedMonth(cityId, key, json.encodeToString(schedules.mapKeys { it.key.toString() }), syncedAt))
            return MonthLoad(schedules, true, syncedAt)
        } catch (error: IOException) {
            return offlineMonth(cityId, key, error.message)
        } catch (error: HttpException) {
            return offlineMonth(cityId, key, "HTTP ${error.code()}")
        } catch (error: SerializationException) {
            return offlineMonth(cityId, key, error.message)
        } catch (error: DateTimeException) {
            return offlineMonth(cityId, key, error.message)
        } catch (error: IllegalArgumentException) {
            return offlineMonth(cityId, key, error.message)
        }
    }

    private suspend fun offlineMonth(cityId: String, key: String, message: String?): MonthLoad {
        val cached = dao.cachedMonth(cityId, key)
        return if (cached == null) {
            MonthLoad(emptyMap(), false, null, message ?: "No cached schedule.")
        } else {
            MonthLoad(decode(cached.schedulesJson), false, cached.syncedAtEpochMillis, message)
        }
    }

    private fun decode(serialized: String): Map<LocalDate, PrayerSchedule> =
        json.decodeFromString<Map<String, PrayerSchedule>>(serialized).mapKeys { LocalDate.parse(it.key) }

    suspend fun prayerRecords(date: LocalDate): List<PrayerRecord> =
        dao.prayersOn(date.toString())

    suspend fun allPrayerRecords(): List<PrayerRecord> = dao.allPrayers()
    suspend fun allValidDonationDates(): Set<LocalDate> =
        dao.allValidDonationDates().map(LocalDate::parse).toSet()
    suspend fun recentDonations(): List<DonationRecord> = dao.recentDonations()
    suspend fun recentFasts(): List<FastRecord> = dao.recentFasts()
    suspend fun recentRecitations(): List<RecitationRecord> = dao.recentRecitations()
    suspend fun recitationCount(): Int = dao.recitationCount()
    suspend fun allRecitationDates(): Set<LocalDate> =
        dao.allRecitationDates().map(LocalDate::parse).toSet()
    suspend fun putPrayer(record: PrayerRecord) = dao.putPrayer(record)
    suspend fun sunnahPrayersOn(date: LocalDate): List<SunnahPrayerRecord> =
        dao.sunnahPrayersOn(date.toString())
    suspend fun putSunnahPrayer(record: SunnahPrayerRecord) = dao.putSunnahPrayer(record)
    suspend fun putDonation(record: DonationRecord) = dao.putDonation(record)
    suspend fun putFast(record: FastRecord) = dao.putFast(record)
    suspend fun putRecitation(record: RecitationRecord) = dao.putRecitation(record)
    suspend fun latestRecitation(date: LocalDate) = dao.latestRecitation(date.toString())
    suspend fun recitationsOn(date: LocalDate) = dao.recitationsOn(date.toString())
    suspend fun highestPage(): Int = dao.highestPage() ?: 0
    suspend fun recitationDates(from: LocalDate, to: LocalDate): Set<LocalDate> =
        dao.recitationDates(from.toString(), to.toString()).map(LocalDate::parse).toSet()
    suspend fun validDonationDates(from: LocalDate, to: LocalDate): Set<LocalDate> =
        dao.validDonations(from.toString(), to.toString()).map { LocalDate.parse(it.date) }.toSet()
    suspend fun completedFastDates(to: LocalDate): Set<LocalDate> =
        dao.completedFasts(to.toString()).map { LocalDate.parse(it.date) }.toSet()
    suspend fun donation(date: LocalDate) = dao.donationOn(date.toString())
    suspend fun fast(date: LocalDate) = dao.fastOn(date.toString())
    suspend fun prayerRecords(from: LocalDate, to: LocalDate) =
        dao.prayersBetween(from.toString(), to.toString())
}

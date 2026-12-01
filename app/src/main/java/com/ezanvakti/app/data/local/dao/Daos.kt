package com.ezanvakti.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ezanvakti.app.data.local.entity.PrayerTimeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PrayerDao {
    @Query("SELECT * FROM prayer_times WHERE date = :date LIMIT 1")
    suspend fun getPrayerTimesForDate(date: String): PrayerTimeEntity?

    @Query("SELECT * FROM prayer_times ORDER BY date ASC")
    fun getAllPrayerTimes(): Flow<List<PrayerTimeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrayerTimes(prayerTimes: List<PrayerTimeEntity>)

    @Query("DELETE FROM prayer_times WHERE city != :cityId")
    suspend fun deletePrayerTimesNotMatchingCity(cityId: String)

    @Query("DELETE FROM prayer_times WHERE date < :date")
    suspend fun deleteOldPrayerTimes(date: String)

    // Location Metadata
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCities(cities: List<com.ezanvakti.app.data.local.entity.CityEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDistricts(districts: List<com.ezanvakti.app.data.local.entity.DistrictEntity>)

    @Query("SELECT * FROM location_cities WHERE countryId = :countryId")
    suspend fun getCitiesForCountry(countryId: String): List<com.ezanvakti.app.data.local.entity.CityEntity>

    @Query("SELECT * FROM location_districts WHERE cityId = :cityId")
    suspend fun getDistrictsForCity(cityId: String): List<com.ezanvakti.app.data.local.entity.DistrictEntity>

    @Query("SELECT COUNT(*) FROM location_cities")
    suspend fun getCityCount(): Int

    @Query("SELECT COUNT(*) FROM location_districts")
    suspend fun getDistrictCount(): Int

    @Query("SELECT * FROM location_districts WHERE name LIKE '%' || :name || '%'")
    suspend fun findDistrictsByName(name: String): List<com.ezanvakti.app.data.local.entity.DistrictEntity>
}

@Dao
interface QuranDao {
    @Query("SELECT * FROM suras")
    fun getAllSuras(): Flow<List<com.ezanvakti.app.data.local.entity.SuraEntity>>

    @Query("SELECT * FROM verses WHERE suraId = :suraId ORDER BY verseNumber ASC")
    fun getVersesForSura(suraId: Int): Flow<List<com.ezanvakti.app.data.local.entity.VerseEntity>>

    @Query("SELECT * FROM verses WHERE suraId = :suraId ORDER BY verseNumber ASC")
    suspend fun getVersesForSuraList(suraId: Int): List<com.ezanvakti.app.data.local.entity.VerseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSuras(suras: List<com.ezanvakti.app.data.local.entity.SuraEntity>)

    @Query("SELECT * FROM verses WHERE juz = :juzId ORDER BY suraId ASC, verseNumber ASC")
    fun getVersesForJuz(juzId: Int): Flow<List<com.ezanvakti.app.data.local.entity.VerseEntity>>

    @Query("SELECT * FROM verses WHERE juz = :juzId ORDER BY suraId ASC, verseNumber ASC")
    suspend fun getVersesForJuzList(juzId: Int): List<com.ezanvakti.app.data.local.entity.VerseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVerses(verses: List<com.ezanvakti.app.data.local.entity.VerseEntity>)

    @Query("UPDATE verses SET localAudioPath = :path WHERE suraId = :suraId AND verseNumber = :verseNumber")
    suspend fun updateVerseLocalPath(suraId: Int, verseNumber: Int, path: String?)

    @Query("UPDATE verses SET localAudioUri = :uri WHERE suraId = :suraId AND verseNumber = :verseNumber")
    suspend fun updateVerseLocalUri(suraId: Int, verseNumber: Int, uri: String)

    @Query("SELECT * FROM verses WHERE suraId = :suraId AND verseNumber = :verseNumber LIMIT 1")
    suspend fun getVerseBySurahAndNumber(suraId: Int, verseNumber: Int): com.ezanvakti.app.data.local.entity.VerseEntity?

    @Query("UPDATE verses SET localAudioPath = NULL, localAudioUri = NULL")
    suspend fun clearLocalPaths()

    @Query("SELECT COUNT(*) FROM verses WHERE localAudioPath LIKE '%' || :reciterId || '%' OR localAudioUri LIKE '%' || :reciterId || '%'")
    fun getDownloadedVerseCount(reciterId: String): Flow<Int>

    @Query("DELETE FROM verses WHERE suraId = :suraId")
    suspend fun deleteVersesForSura(suraId: Int)

    @Query("DELETE FROM verses WHERE juz = :juzId")
    suspend fun deleteVersesForJuz(juzId: Int)
}

package com.ezanvakti.app.data.local.dao

import androidx.room.*
import com.ezanvakti.app.data.local.entity.VerseTimingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VerseTimingDao {
    @Query("SELECT * FROM verse_timings WHERE suraId = :suraId AND reciterId = :reciterId ORDER BY verseNumber, wordIndex")
    fun getTimingsForSura(suraId: Int, reciterId: String): Flow<List<VerseTimingEntity>>

    @Query("SELECT COUNT(*) FROM verse_timings WHERE suraId = :suraId AND reciterId = :reciterId")
    suspend fun getTimingCount(suraId: Int, reciterId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTimings(timings: List<VerseTimingEntity>)

    @Query("DELETE FROM verse_timings WHERE suraId = :suraId AND reciterId = :reciterId")
    suspend fun deleteTimingsForSura(suraId: Int, reciterId: String)

    @Query("DELETE FROM verse_timings WHERE reciterId = :reciterId")
    suspend fun deleteTimingsForReciter(reciterId: String)

    @Query("SELECT COUNT(DISTINCT suraId) FROM verse_timings WHERE reciterId = :reciterId")
    fun getDownloadedSuraTimingCount(reciterId: String): Flow<Int>

    @Query("""
        SELECT vt.* FROM verse_timings vt 
        INNER JOIN verses v ON vt.suraId = v.suraId AND vt.verseNumber = v.verseNumber 
        WHERE v.juz = :juzId AND vt.reciterId = :reciterId 
        ORDER BY vt.suraId, vt.verseNumber, vt.wordIndex
    """)
    fun getTimingsForJuz(juzId: Int, reciterId: String): Flow<List<VerseTimingEntity>>
}

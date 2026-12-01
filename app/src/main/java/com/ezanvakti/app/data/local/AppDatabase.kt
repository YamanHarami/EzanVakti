package com.ezanvakti.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.ezanvakti.app.data.local.dao.PrayerDao
import com.ezanvakti.app.data.local.dao.QuranDao
import com.ezanvakti.app.data.local.dao.ZikirDao
import com.ezanvakti.app.data.local.entity.PrayerTimeEntity
import com.ezanvakti.app.data.local.entity.SuraEntity
import com.ezanvakti.app.data.local.entity.VerseEntity

@Database(
    entities = [
        com.ezanvakti.app.data.local.entity.PrayerTimeEntity::class,
        com.ezanvakti.app.data.local.entity.SuraEntity::class,
        com.ezanvakti.app.data.local.entity.VerseEntity::class,
        com.ezanvakti.app.data.local.entity.CityEntity::class,
        com.ezanvakti.app.data.local.entity.DistrictEntity::class,
        com.ezanvakti.app.data.local.entity.BookEntity::class,
        com.ezanvakti.app.data.local.entity.ZikirEntity::class,
        com.ezanvakti.app.data.local.entity.VerseTimingEntity::class,
        com.ezanvakti.app.data.local.entity.DuaEntity::class
    ],
    version = 21,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun prayerDao(): PrayerDao
    abstract fun quranDao(): QuranDao
    abstract fun libraryDao(): com.ezanvakti.app.data.local.dao.LibraryDao
    abstract fun zikirDao(): ZikirDao
    abstract fun verseTimingDao(): com.ezanvakti.app.data.local.dao.VerseTimingDao
    abstract fun duaDao(): com.ezanvakti.app.data.local.dao.DuaDao
}

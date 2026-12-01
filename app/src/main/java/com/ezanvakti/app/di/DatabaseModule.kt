package com.ezanvakti.app.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ezanvakti.app.data.local.AppDatabase
import com.ezanvakti.app.data.local.dao.PrayerDao
import com.ezanvakti.app.data.local.dao.QuranDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private val MIGRATION_20_21 = object : Migration(20, 21) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Remove duplicate verses before adding unique index on (suraId, verseNumber)
            db.execSQL(
                """
                DELETE FROM verses WHERE id NOT IN (
                    SELECT MAX(id) FROM verses GROUP BY suraId, verseNumber
                )
                """.trimIndent()
            )
            db.execSQL("DROP INDEX IF EXISTS `index_verses_suraId_verseNumber`")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_verses_suraId_verseNumber` ON `verses` (`suraId`, `verseNumber`)")
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "ezan_vakti.db"
        )
            .addMigrations(MIGRATION_20_21)
            .fallbackToDestructiveMigrationFrom(
                1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19
            )
            .fallbackToDestructiveMigrationOnDowngrade()
            .build()
    }

    @Provides
    fun providePrayerDao(database: AppDatabase): PrayerDao = database.prayerDao()

    @Provides
    fun provideQuranDao(database: AppDatabase): QuranDao = database.quranDao()

    @Provides
    fun provideLibraryDao(database: AppDatabase): com.ezanvakti.app.data.local.dao.LibraryDao = database.libraryDao()

    @Provides
    fun provideZikirDao(database: AppDatabase) = database.zikirDao()

    @Provides
    fun provideVerseTimingDao(database: AppDatabase) = database.verseTimingDao()

    @Provides
    fun provideDuaDao(database: AppDatabase) = database.duaDao()
}

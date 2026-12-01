package com.ezanvakti.app.di

import com.ezanvakti.app.data.repository.PrayerRepositoryImpl
import com.ezanvakti.app.domain.repository.PrayerRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindPrayerRepository(
        prayerRepositoryImpl: PrayerRepositoryImpl
    ): PrayerRepository

    @Binds
    @Singleton
    abstract fun bindQuranRepository(
        quranRepositoryImpl: com.ezanvakti.app.domain.repository.QuranRepositoryImpl
    ): com.ezanvakti.app.domain.repository.QuranRepository

    @Binds
    @Singleton
    abstract fun bindLibraryRepository(impl: com.ezanvakti.app.data.repository.LibraryRepositoryImpl): com.ezanvakti.app.domain.repository.LibraryRepository

    @Binds
    @Singleton
    abstract fun bindZikirRepository(impl: com.ezanvakti.app.data.repository.ZikirRepositoryImpl): com.ezanvakti.app.domain.repository.ZikirRepository

    @Binds
    @Singleton
    abstract fun bindDuaRepository(impl: com.ezanvakti.app.data.repository.DuaRepositoryImpl): com.ezanvakti.app.domain.repository.DuaRepository
}

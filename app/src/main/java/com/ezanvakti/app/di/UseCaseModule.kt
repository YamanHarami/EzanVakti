package com.ezanvakti.app.di

import com.ezanvakti.app.domain.repository.PrayerRepository
import com.ezanvakti.app.domain.usecase.GetPrayerTimerUseCase
import com.ezanvakti.app.domain.usecase.SyncPrayerTimesUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object UseCaseModule {

    @Provides
    @Singleton
    fun provideSyncPrayerTimesUseCase(repository: PrayerRepository): SyncPrayerTimesUseCase {
        return SyncPrayerTimesUseCase(repository)
    }

    @Provides
    @Singleton
    fun provideGetPrayerTimerUseCase(): GetPrayerTimerUseCase {
        return GetPrayerTimerUseCase()
    }
}

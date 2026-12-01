package com.ezanvakti.app.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ezanvakti.app.domain.repository.QuranRepository
import com.ezanvakti.app.util.PreferencesManager
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first

class QuranSyncWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface QuranSyncWorkerEntryPoint {
        fun quranRepository(): QuranRepository
        fun preferencesManager(): PreferencesManager
    }

    override suspend fun doWork(): Result {
        Log.d("QuranSyncWorker", "Starting proactive metadata sync...")
        
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            QuranSyncWorkerEntryPoint::class.java
        )
        
        val repository = entryPoint.quranRepository()
        val prefs = entryPoint.preferencesManager()
        
        return try {
            val reciterId = prefs.selectedReciterId.first()
            repository.syncAllMetadata(reciterId)
            Log.d("QuranSyncWorker", "Proactive metadata sync completed successfully.")
            Result.success()
        } catch (e: Exception) {
            Log.e("QuranSyncWorker", "Proactive sync failed", e)
            Result.retry()
        }
    }
}

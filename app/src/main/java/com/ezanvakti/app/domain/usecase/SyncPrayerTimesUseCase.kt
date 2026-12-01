package com.ezanvakti.app.domain.usecase

import com.ezanvakti.app.domain.repository.PrayerRepository
import kotlinx.coroutines.delay
import javax.inject.Inject

class SyncPrayerTimesUseCase @Inject constructor(
    private val repository: PrayerRepository
) {
    suspend operator fun invoke(
        cityId: String,
        onLog: (String) -> Unit
    ): Result<Unit> {
        var attempt = 1
        var lastError = ""

        while (attempt <= 3) {
            try {
                onLog("⏳ Senkronizasyon denemesi $attempt/3...")
                repository.fetchMonthlyPrayerTimes(cityId)
                onLog("✨ Senkronizasyon başarıyla tamamlandı!")
                return Result.success(Unit)
            } catch (e: Exception) {
                lastError = e.message ?: "Bilinmeyen hata"
                onLog("⚠️ Deneme $attempt başarısız: $lastError")
                if (attempt < 3) {
                    onLog("🔁 2 saniye sonra tekrar denenecek...")
                    delay(2000)
                }
                attempt++
            }
        }
        return Result.failure(Exception(lastError))
    }
}

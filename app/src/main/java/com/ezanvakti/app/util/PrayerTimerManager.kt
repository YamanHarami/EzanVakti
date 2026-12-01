package com.ezanvakti.app.util

import com.ezanvakti.app.data.local.entity.PrayerTimeEntity
import com.ezanvakti.app.domain.usecase.GetPrayerTimerUseCase
import com.ezanvakti.app.domain.usecase.TimerResult
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrayerTimerManager @Inject constructor(
    private val getPrayerTimerUseCase: GetPrayerTimerUseCase
) {
    private val _timerResult = MutableStateFlow(TimerResult("", "", true))
    val timerResult: StateFlow<TimerResult> = _timerResult.asStateFlow()

    private val _todayTimes = MutableStateFlow<PrayerTimeEntity?>(null)
    val todayTimes: StateFlow<PrayerTimeEntity?> = _todayTimes.asStateFlow()

    private var timerJob: Job? = null

    fun startTimer(scope: CoroutineScope, allPrayerTimesFlow: Flow<List<PrayerTimeEntity>>) {
        timerJob?.cancel()
        timerJob = scope.launch {
            val dateFormatter = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")
            allPrayerTimesFlow.collectLatest { allTimes ->
                while (isActive) {
                    val todayDate = java.time.LocalDate.now()
                    val todayStr = todayDate.format(dateFormatter)
                    val tomorrowStr = todayDate.plusDays(1).format(dateFormatter)
                    val todayEntity = allTimes.find { it.date == todayStr }
                    val tomorrowEntity = allTimes.find { it.date == tomorrowStr }
                    _todayTimes.value = todayEntity
                    _timerResult.value = getPrayerTimerUseCase(todayEntity, tomorrowEntity)
                    delay(1000)
                }
            }
        }
    }

    fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }
}

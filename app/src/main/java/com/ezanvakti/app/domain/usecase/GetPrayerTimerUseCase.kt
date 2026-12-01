package com.ezanvakti.app.domain.usecase

import com.ezanvakti.app.data.local.entity.PrayerTimeEntity
import com.ezanvakti.app.util.AppConstants
import java.time.Duration
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

data class TimerResult(
    val nextPrayerName: String,
    val timeToNextPrayer: String,
    val isDaytime: Boolean
)

class GetPrayerTimerUseCase @Inject constructor() {
    
    private val formatter = DateTimeFormatter.ofPattern("HH:mm")

    operator fun invoke(times: PrayerTimeEntity?, tomorrowTimes: PrayerTimeEntity? = null): TimerResult {
        if (times == null) return TimerResult("", "", true)
        
        val now = java.time.LocalDateTime.now()
        val today = now.toLocalDate()
        
        val prayerTimes = listOf(
            AppConstants.PrayerNames.IMSAK to LocalTime.parse(times.imsak, formatter),
            AppConstants.PrayerNames.GUNES to LocalTime.parse(times.gunes, formatter),
            AppConstants.PrayerNames.OGLE to LocalTime.parse(times.ogle, formatter),
            AppConstants.PrayerNames.IKINDI to LocalTime.parse(times.ikindi, formatter),
            AppConstants.PrayerNames.AKSAM to LocalTime.parse(times.aksam, formatter),
            AppConstants.PrayerNames.YATSI to LocalTime.parse(times.yatsi, formatter)
        )

        val upcomingToday = prayerTimes.find { java.time.LocalDateTime.of(today, it.second).isAfter(now) }
        val nextName: String
        val targetDateTime: java.time.LocalDateTime
        if (upcomingToday != null) {
            nextName = upcomingToday.first
            targetDateTime = java.time.LocalDateTime.of(today, upcomingToday.second)
        } else {
            nextName = AppConstants.PrayerNames.IMSAK
            val nextImsak = LocalTime.parse(tomorrowTimes?.imsak ?: times.imsak, formatter)
            targetDateTime = java.time.LocalDateTime.of(today.plusDays(1), nextImsak)
        }

        val remaining = Duration.between(now, targetDateTime).let { if (it.isNegative) Duration.ZERO else it }

        val hours = remaining.toHours()
        val minutes = remaining.toMinutes() % 60
        val seconds = remaining.seconds % 60
        
        val sunrise = LocalTime.parse(times.gunes, formatter)
        val sunset = LocalTime.parse(times.aksam, formatter)
        val localNow = now.toLocalTime()
        val isDaytime = localNow.isAfter(sunrise) && localNow.isBefore(sunset)

        return TimerResult(
            nextPrayerName = nextName,
            timeToNextPrayer = String.format("%02d:%02d:%02d", hours, minutes, seconds),
            isDaytime = isDaytime
        )
    }
}

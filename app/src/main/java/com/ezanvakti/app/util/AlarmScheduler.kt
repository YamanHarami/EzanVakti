package com.ezanvakti.app.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ezanvakti.app.receiver.PrayerAlarmReceiver
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun schedulePrayerAlarms(
        prayerName: String,
        timeString: String,
        dateString: String,
        showOnTime: Boolean,
        showReminder: Boolean,
        reminderMinutes: Int
    ) {
        val formatter = DateTimeFormatter.ofPattern("HH:mm")
        val prayerTime = LocalTime.parse(timeString, formatter)
        val prayerDate = LocalDate.parse(dateString, DateTimeFormatter.ofPattern("yyyy-MM-dd"))
        
        val prayerDateTime = LocalDateTime.of(prayerDate, prayerTime)
        
        // 1. Vaktinde Alarm (On-time)
        if (showOnTime) {
            val triggerAt = prayerDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            if (triggerAt > System.currentTimeMillis()) {
                setAlarm(prayerName, triggerAt, isReminder = false, date = prayerDate)
            }
        } else {
            cancelAlarm(prayerName, isReminder = false, date = prayerDate)
        }

        // 2. Vakitten Önce Alarm (Reminder)
        if (showReminder) {
            val triggerAt = prayerDateTime.minusMinutes(reminderMinutes.toLong())
                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            
            if (triggerAt > System.currentTimeMillis()) {
                setAlarm(prayerName, triggerAt, isReminder = true, date = prayerDate)
            }
        } else {
            cancelAlarm(prayerName, isReminder = true, date = prayerDate)
        }
    }

    private fun setAlarm(prayerName: String, triggerAtMillis: Long, isReminder: Boolean, date: LocalDate) {
        val dateStr = date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra(AppConstants.Extras.PRAYER_NAME, prayerName)
            putExtra(AppConstants.Extras.IS_REMINDER, isReminder)
            putExtra("extra_alarm_date", dateStr)
        }

        // Unique Request Code including year mod to avoid Dec 31 / Jan 1 collision on leap years
        val requestCode = ((date.year % 10) * 100000) + (date.dayOfYear * 100) + getPrayerIndex(prayerName) + (if (isReminder) 50 else 0)

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Status bar'daki saat ikonuna tıklandığında uygulamayı açması için intent
        val showIntent = Intent(context, com.ezanvakti.app.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val showPendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showPendingIntent)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                }
            } else {
                alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
            }
        } catch (e: Exception) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun cancelAlarm(prayerName: String, isReminder: Boolean, date: LocalDate) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java)
        val requestCode = ((date.year % 10) * 100000) + (date.dayOfYear * 100) + getPrayerIndex(prayerName) + (if (isReminder) 50 else 0)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun getPrayerIndex(prayerName: String): Int {
        return when (prayerName) {
            AppConstants.PrayerNames.IMSAK -> 1
            AppConstants.PrayerNames.GUNES -> 2
            AppConstants.PrayerNames.OGLE -> 3
            AppConstants.PrayerNames.IKINDI -> 4
            AppConstants.PrayerNames.AKSAM -> 5
            AppConstants.PrayerNames.YATSI -> 6
            else -> 0
        }
    }
}

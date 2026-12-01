package com.ezanvakti.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.ezanvakti.app.MainActivity
import com.ezanvakti.app.R
import com.ezanvakti.app.domain.repository.PrayerRepository
import com.ezanvakti.app.util.AppConstants
import com.ezanvakti.app.util.PreferencesManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import com.ezanvakti.app.util.LocaleHelper

@AndroidEntryPoint
class PrayerTimesWidget : AppWidgetProvider() {

    @Inject
    lateinit var repository: PrayerRepository

    @Inject
    lateinit var preferencesManager: PreferencesManager

    private val job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.Main + job)

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        // Refresh all widgets if a sync broadcast is received
        if (intent.action == AppWidgetManager.ACTION_APPWIDGET_UPDATE) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val thisWidget = ComponentName(context, PrayerTimesWidget::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
            onUpdate(context, appWidgetManager, appWidgetIds)
        }
    }

    private fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        scope.launch {
            val appLanguage = preferencesManager.appLanguage.first()
            val localizedContext = LocaleHelper.wrapContext(context, appLanguage)
            val remoteViews = RemoteViews(context.packageName, R.layout.widget_prayer_times)
            
            // 1. Fetch Preferences
            val city = preferencesManager.selectedCityName.first() ?: localizedContext.getString(R.string.city_label)
            val province = preferencesManager.selectedProvinceName.first() ?: localizedContext.getString(R.string.country_label)
            
            remoteViews.setTextViewText(R.id.tv_widget_location_province, province.uppercase())
            remoteViews.setTextViewText(R.id.tv_widget_location_district, city)
            
            // Set localized labels explicitly to ensure they match app language
            remoteViews.setTextViewText(R.id.tv_widget_imsak_label, localizedContext.getString(R.string.imsak))
            remoteViews.setTextViewText(R.id.tv_widget_gunes_label, localizedContext.getString(R.string.gunes))
            remoteViews.setTextViewText(R.id.tv_widget_ogle_label, localizedContext.getString(R.string.ogle))
            remoteViews.setTextViewText(R.id.tv_widget_ikindi_label, localizedContext.getString(R.string.ikindi_short))
            remoteViews.setTextViewText(R.id.tv_widget_aksam_label, localizedContext.getString(R.string.aksam))
            remoteViews.setTextViewText(R.id.tv_widget_yatsi_label, localizedContext.getString(R.string.yatsi))

            // 2. Fetch Prayer Times
            val prayerTimes = repository.getPrayerTimes().first()
            val today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
            val todayTimes = prayerTimes.find { it.date == today }

            todayTimes?.let { times ->
                // Map of Prayer Name to View IDs
                val prayerViews = listOf(
                    Triple(times.imsak, R.id.ll_widget_imsak, listOf(R.id.tv_widget_imsak_label, R.id.tv_widget_imsak_time)),
                    Triple(times.gunes, R.id.ll_widget_gunes, listOf(R.id.tv_widget_gunes_label, R.id.tv_widget_gunes_time)),
                    Triple(times.ogle, R.id.ll_widget_ogle, listOf(R.id.tv_widget_ogle_label, R.id.tv_widget_ogle_time)),
                    Triple(times.ikindi, R.id.ll_widget_ikindi, listOf(R.id.tv_widget_ikindi_label, R.id.tv_widget_ikindi_time)),
                    Triple(times.aksam, R.id.ll_widget_aksam, listOf(R.id.tv_widget_aksam_label, R.id.tv_widget_aksam_time)),
                    Triple(times.yatsi, R.id.ll_widget_yatsi, listOf(R.id.tv_widget_yatsi_label, R.id.tv_widget_yatsi_time))
                )

                // 3. Find Next Prayer
                val now = LocalDateTime.now()
                val formatter = DateTimeFormatter.ofPattern("HH:mm")
                var nextIndex = 0
                for (i in prayerViews.indices) {
                    val pTime = LocalTime.parse(prayerViews[i].first, formatter)
                    val pDateTime = LocalDateTime.of(now.toLocalDate(), pTime)
                    if (now.isBefore(pDateTime)) {
                        nextIndex = i
                        break
                    }
                }

                // 4. Update UI with Highlighting
                prayerViews.forEachIndexed { index, triple ->
                    val (time, containerId, textIds) = triple
                    remoteViews.setTextViewText(textIds[1], time)
                    
                    if (index == nextIndex) {
                        // Highlight approaching prayer
                        remoteViews.setInt(containerId, "setBackgroundResource", R.drawable.bg_widget_active_glow)
                        textIds.forEach { viewId -> 
                            remoteViews.setTextColor(viewId, android.graphics.Color.parseColor("#FFFFFF")) 
                        }
                    } else {
                        // Standard state
                        remoteViews.setInt(containerId, "setBackgroundResource", R.drawable.bg_widget_3d)
                        remoteViews.setTextColor(textIds[0], android.graphics.Color.parseColor("#8E9199"))
                        remoteViews.setTextColor(textIds[1], android.graphics.Color.parseColor("#E2E2E6"))
                    }
                }

                // Countdown logic (use tomorrow's Imsak if past today's Yatsi)
                val tomorrowStr = LocalDate.now().plusDays(1).format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                val tomorrowTimes = prayerTimes.find { it.date == tomorrowStr }
                val targetStr = if (now.isAfter(LocalDateTime.of(now.toLocalDate(), LocalTime.parse(times.yatsi, formatter))) && tomorrowTimes != null) {
                    tomorrowTimes.imsak
                } else {
                    prayerViews[nextIndex].first
                }
                val target = LocalTime.parse(targetStr, formatter)
                var targetDateTime = LocalDateTime.of(now.toLocalDate(), target)
                if (!now.isBefore(targetDateTime)) targetDateTime = targetDateTime.plusDays(1)
                
                val diff = Duration.between(now, targetDateTime)
                val countdown = String.format("%02d:%02d", diff.toHours(), diff.toMinutes() % 60)
                remoteViews.setTextViewText(R.id.tv_widget_countdown, countdown)
            }

            // 4. Click Intent on entire widget root
            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            remoteViews.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            remoteViews.setOnClickPendingIntent(R.id.tv_widget_countdown, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, remoteViews)
        }
    }
}

package com.ezanvakti.app.service

import android.app.*
import android.content.Intent
import android.os.IBinder
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.ezanvakti.app.MainActivity
import com.ezanvakti.app.R
import com.ezanvakti.app.domain.repository.PrayerRepository
import com.ezanvakti.app.util.PreferencesManager
import com.ezanvakti.app.util.AppConstants
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import com.google.android.gms.location.*
import android.location.Geocoder
import java.util.Locale
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

@AndroidEntryPoint
class PrayerNotificationService : Service() {

    @Inject
    lateinit var repository: PrayerRepository

    @Inject
    lateinit var preferencesManager: PreferencesManager

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var updateJob: Job? = null
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var locationCallback: LocationCallback? = null
    private var lastDistrictId: String? = null

    companion object {
        const val NOTIFICATION_ID = 2001
        const val CHANNEL_ID = "sticky_prayer_channel"
        private const val UPDATE_INTERVAL = 60000L // 1 minute
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundSafely(getPlaceholderNotification())
        startUpdateLoop()
        startPrayerFlowObservation()
        checkAndStartLocationUpdates()
        return START_STICKY
    }

    private fun startForegroundSafely(notification: Notification) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val hasFine = ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val hasCoarse = ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val fgsType = if (hasFine || hasCoarse) {
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or
                        android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            } else {
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            }
            try {
                startForeground(NOTIFICATION_ID, notification, fgsType)
            } catch (_: SecurityException) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            }
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun checkAndStartLocationUpdates() {
        serviceScope.launch {
            val isAutoEnabled = preferencesManager.notificationSettings.first()[AppConstants.PrefKeys.AUTO_LOCATION] ?: false
            if (isAutoEnabled) {
                // Her yeni başlatmada duraklatmayı kaldır ki "takılma" olmasın
                preferencesManager.updateNotification(AppConstants.PrefKeys.AUTO_LOCATION_PAUSED, false)
                startLocationUpdates()
            } else {
                stopLocationUpdates()
            }
        }
    }

    private fun startLocationUpdates() {
        if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return
        }

        // 1. Fetch Last Known Location Immediately
        fetchLastLocation()

        // 2. Continuous Updates (Every 15 minutes, no distance filter for initial logic)
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 900000) // 15 minutes
            .build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.lastLocation?.let { location ->
                    handleLocationUpdate(location.latitude, location.longitude)
                }
            }
        }

        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback!!, mainLooper)
    }

    private fun fetchLastLocation() {
        if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return

        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            location?.let {
                handleLocationUpdate(it.latitude, it.longitude)
            }
        }
    }

    private fun stopLocationUpdates() {
        locationCallback?.let { fusedLocationClient.removeLocationUpdates(it) }
        locationCallback = null
    }

    private var lastLat: Double? = null
    private var lastLon: Double? = null

    private fun handleLocationUpdate(lat: Double, lon: Double) {
        serviceScope.launch {
            try {
                // 1. Duraklatma kontrolü
                val settings = preferencesManager.notificationSettings.first()
                if (settings[AppConstants.PrefKeys.AUTO_LOCATION_PAUSED] == true) return@launch

                // 2. Fiziksel Adres Çözümleme
                val geocoder = android.location.Geocoder(this@PrayerNotificationService, java.util.Locale.getDefault())
                val addresses = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    try { geocoder.getFromLocation(lat, lon, 3) } catch(e: Exception) { null }
                }
                
                if (addresses.isNullOrEmpty()) return@launch

                val primaryAddress = addresses.firstOrNull() ?: return@launch
                val country = primaryAddress.countryName ?: "Türkiye"
                val city = primaryAddress.adminArea ?: primaryAddress.locality ?: ""
                val district = primaryAddress.subAdminArea ?: primaryAddress.subLocality ?: ""

                // 3. Veritabanı Hiyerarşisinde Eşleştirme (Artık lokal ağırlıklı)
                val districtMatch = repository.resolveLocationHierarchically(country, city, district)
                
                if (districtMatch != null) {
                    val currentId = preferencesManager.selectedCityId.first()
                    
                    // Mesafe Kontrolü
                    val results = FloatArray(1)
                    var isSignificantMovement = true
                    lastLat?.let { lLat ->
                        lastLon?.let { lLon ->
                            android.location.Location.distanceBetween(lLat, lLon, lat, lon, results)
                            isSignificantMovement = results[0] >= 500
                        }
                    }

                    // KRİTİK: Eğer şehir değişmişse VE/VEYA mesafe filtresi aşılmışsa güncelle.
                    // Bu mantık manuel seçim sonrası "takılmayı" önler.
                    if (districtMatch.id != currentId || isSignificantMovement) {
                        
                        val subAdmin = primaryAddress.subAdminArea
                        val subLoc = primaryAddress.subLocality
                        val displayDistrict = if (subAdmin != null && subLoc != null && subAdmin != subLoc) {
                            "$subAdmin ($subLoc)"
                        } else {
                            subAdmin ?: subLoc ?: districtMatch.name
                        }
                        
                        val displayProvince = primaryAddress.adminArea ?: primaryAddress.locality ?: "Türkiye"

                        // UI Güncellemesini Diyanet ID değişiminden bağımsız olarak her anlamlı adımda yap.
                        preferencesManager.updateCity(districtMatch.id, displayDistrict, displayProvince)

                        if (districtMatch.id != currentId) {
                            repository.syncPrayerTimes(districtMatch.id)
                            lastDistrictId = districtMatch.id
                        }
                        
                        // Başarılı işlem sonrası son konumu güncelle
                        lastLat = lat
                        lastLon = lon
                        updateNotification()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun getPlaceholderNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.waiting_for_sync))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }

    private fun startUpdateLoop() {
        updateJob?.cancel()
        updateJob = serviceScope.launch {
            while (isActive) {
                updateNotification()
                delay(UPDATE_INTERVAL)
            }
        }
    }

    private var prayerFlowJob: Job? = null
    private fun startPrayerFlowObservation() {
        prayerFlowJob?.cancel()
        prayerFlowJob = serviceScope.launch {
            repository.getPrayerTimes().collect {
                // Her veritabanı değişiminde (sync sonrası dahil) anında güncelle
                updateNotification()
            }
        }
    }

    private suspend fun updateNotification() {
        val notification = createNotification()
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.notify(NOTIFICATION_ID, notification)
        
        // Sync Home Screen Widget
        val widgetIntent = Intent(this, com.ezanvakti.app.widget.PrayerTimesWidget::class.java).apply {
            action = android.appwidget.AppWidgetManager.ACTION_APPWIDGET_UPDATE
        }
        sendBroadcast(widgetIntent)
    }

    private suspend fun createNotification(): Notification {
        val currentLang = preferencesManager.appLanguage.first()
        val localizedContext = com.ezanvakti.app.util.LocaleHelper.wrapContext(this, currentLang)
        val remoteViews = RemoteViews(packageName, R.layout.notification_prayer_sticky)
        
        // Fetch current data
        val city = preferencesManager.selectedCityName.first() ?: localizedContext.getString(R.string.city_label)
        val province = preferencesManager.selectedProvinceName.first() ?: localizedContext.getString(R.string.country_label)
        val prayerTimes = repository.getPrayerTimes().first()
        val today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
        val todayTimes = prayerTimes.find { it.date == today }

        remoteViews.setTextViewText(R.id.tv_location, "$province / $city")
        
        // Localize Labels
        remoteViews.setTextViewText(R.id.tv_imsak_label, localizedContext.getString(R.string.imsak))
        remoteViews.setTextViewText(R.id.tv_gunes_label, localizedContext.getString(R.string.gunes))
        remoteViews.setTextViewText(R.id.tv_ogle_label, localizedContext.getString(R.string.ogle))
        remoteViews.setTextViewText(R.id.tv_ikindi_label, localizedContext.getString(R.string.ikindi_short))
        remoteViews.setTextViewText(R.id.tv_aksam_label, localizedContext.getString(R.string.aksam))
        remoteViews.setTextViewText(R.id.tv_yatsi_label, localizedContext.getString(R.string.yatsi))

        todayTimes?.let { times ->
            // Set times
            remoteViews.setTextViewText(R.id.tv_imsak_time, times.imsak)
            remoteViews.setTextViewText(R.id.tv_gunes_time, times.gunes)
            remoteViews.setTextViewText(R.id.tv_ogle_time, times.ogle)
            remoteViews.setTextViewText(R.id.tv_ikindi_time, times.ikindi)
            remoteViews.setTextViewText(R.id.tv_aksam_time, times.aksam)
            remoteViews.setTextViewText(R.id.tv_yatsi_time, times.yatsi)

            // Setup countdown and active highlighting
            val now = LocalDateTime.now()
            val formatter = DateTimeFormatter.ofPattern("HH:mm")
            
            val timesList = listOf(
                AppConstants.PrayerNames.IMSAK to times.imsak,
                AppConstants.PrayerNames.GUNES to times.gunes,
                AppConstants.PrayerNames.OGLE to times.ogle,
                AppConstants.PrayerNames.IKINDI to times.ikindi,
                AppConstants.PrayerNames.AKSAM to times.aksam,
                AppConstants.PrayerNames.YATSI to times.yatsi
            )

            var nextPrayerName = AppConstants.PrayerNames.IMSAK
            var nextPrayerTime = times.imsak
            var currentPrayerName = AppConstants.PrayerNames.YATSI

            for (i in timesList.indices) {
                val prayerTime = LocalTime.parse(timesList[i].second, formatter)
                val prayerDateTime = LocalDateTime.of(now.toLocalDate(), prayerTime)
                
                if (now.isBefore(prayerDateTime)) {
                    nextPrayerName = timesList[i].first
                    nextPrayerTime = timesList[i].second
                    currentPrayerName = if (i > 0) timesList[i-1].first else AppConstants.PrayerNames.YATSI
                    break
                }
            }

            // Calculate Remaining (use tomorrow's actual Imsak if past today's Yatsi)
            val tomorrowStr = now.toLocalDate().plusDays(1).format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
            val tomorrowTimes = prayerTimes.find { it.date == tomorrowStr }
            val targetTimeStr = if (now.isAfter(LocalDateTime.of(now.toLocalDate(), LocalTime.parse(times.yatsi, formatter))) && tomorrowTimes != null) {
                tomorrowTimes.imsak
            } else {
                nextPrayerTime
            }
            val target = LocalTime.parse(targetTimeStr, formatter)
            var targetDateTime = LocalDateTime.of(now.toLocalDate(), target)
            if (!now.isBefore(targetDateTime)) {
                targetDateTime = targetDateTime.plusDays(1)
            }
            
            val duration = Duration.between(now, targetDateTime)
            val hours = duration.toHours()
            val minutes = duration.toMinutes() % 60
            
            val localizedPrayerName = when(nextPrayerName) {
                AppConstants.PrayerNames.IMSAK -> localizedContext.getString(R.string.imsak)
                AppConstants.PrayerNames.GUNES -> localizedContext.getString(R.string.gunes)
                AppConstants.PrayerNames.OGLE -> localizedContext.getString(R.string.ogle)
                AppConstants.PrayerNames.IKINDI -> localizedContext.getString(R.string.ikindi)
                AppConstants.PrayerNames.AKSAM -> localizedContext.getString(R.string.aksam)
                AppConstants.PrayerNames.YATSI -> localizedContext.getString(R.string.yatsi)
                else -> nextPrayerName
            }
            
            val countdownText = String.format("%s: %02d.%02d", localizedPrayerName, hours, minutes)
            remoteViews.setTextViewText(R.id.tv_countdown_value, countdownText)

            // Highlight current prayer (Simple version: reset all, then highlight one)
            resetHighlights(remoteViews)
            highlightPrayer(currentPrayerName, remoteViews)
        }

        val mainIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, mainIntent, 
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification) // Using the proper notification vector icon
            .setCustomContentView(remoteViews)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun resetHighlights(remoteViews: RemoteViews) {
        val normalColor = android.graphics.Color.parseColor("#E2E2E6")
        remoteViews.setTextColor(R.id.tv_imsak_time, normalColor)
        remoteViews.setTextColor(R.id.tv_gunes_time, normalColor)
        remoteViews.setTextColor(R.id.tv_ogle_time, normalColor)
        remoteViews.setTextColor(R.id.tv_ikindi_time, normalColor)
        remoteViews.setTextColor(R.id.tv_aksam_time, normalColor)
        remoteViews.setTextColor(R.id.tv_yatsi_time, normalColor)
    }

    private fun highlightPrayer(name: String, remoteViews: RemoteViews) {
        val activeColor = android.graphics.Color.parseColor("#4CAF50")
        val viewId = when(name) {
            AppConstants.PrayerNames.IMSAK -> R.id.tv_imsak_time
            AppConstants.PrayerNames.GUNES -> R.id.tv_gunes_time
            AppConstants.PrayerNames.OGLE -> R.id.tv_ogle_time
            AppConstants.PrayerNames.IKINDI -> R.id.tv_ikindi_time
            AppConstants.PrayerNames.AKSAM -> R.id.tv_aksam_time
            AppConstants.PrayerNames.YATSI -> R.id.tv_yatsi_time
            else -> null
        }
        viewId?.let { remoteViews.setTextColor(it, activeColor) }
    }

    private fun createNotificationChannel() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.app_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.nav_prayer_times)
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopLocationUpdates()
        updateJob?.cancel()
        serviceScope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

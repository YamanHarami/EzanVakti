package com.ezanvakti.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.ezanvakti.app.MainActivity
import com.ezanvakti.app.R
import com.ezanvakti.app.util.AppConstants
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PrayerAudioService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private val NOTIFICATION_ID = 1001
    private var startTimestampMs: Long = 0L
    private var hardwareButtonReceiver: BroadcastReceiver? = null

    companion object {
        private val _isRinging = MutableStateFlow(false)
        val isRinging: StateFlow<Boolean> = _isRinging.asStateFlow()

        private val _ringingTitle = MutableStateFlow("")
        val ringingTitle: StateFlow<String> = _ringingTitle.asStateFlow()

        private val _ringingMessage = MutableStateFlow("")
        val ringingMessage: StateFlow<String> = _ringingMessage.asStateFlow()

        fun stopAlarm(context: Context) {
            _isRinging.value = false
            val stopIntent = Intent(context, PrayerAudioService::class.java).apply {
                action = AppConstants.Actions.PRAYER_AUDIO_STOP
            }
            try {
                context.startService(stopIntent)
            } catch (_: Exception) {
                context.stopService(Intent(context, PrayerAudioService::class.java))
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Do NOT restart audio if service is recreated by system with a null intent
        if (intent == null) {
            stopAudioAndService()
            return START_NOT_STICKY
        }

        val action = intent.action ?: AppConstants.Actions.PRAYER_AUDIO_START

        if (action == AppConstants.Actions.PRAYER_AUDIO_STOP) {
            stopAudioAndService()
            return START_NOT_STICKY
        }

        val prayerName = intent.getStringExtra(AppConstants.Extras.PRAYER_NAME) ?: AppConstants.PrayerNames.IMSAK
        val soundType = intent.getStringExtra(AppConstants.Extras.SOUND_TYPE) ?: AppConstants.SoundIds.SYSTEM
        val isReminder = intent.getBooleanExtra(AppConstants.Extras.IS_REMINDER, false)
        val appLang = intent.getStringExtra("extra_app_lang") ?: AppConstants.Language.SYSTEM

        val isDe = com.ezanvakti.app.util.LanguageUtils.isGerman(appLang)
        val localizedContext = com.ezanvakti.app.util.LocaleHelper.wrapContext(this, com.ezanvakti.app.util.LanguageUtils.resolveLanguage(appLang))
        val localizedPrayer = localizedContext.getString(com.ezanvakti.app.util.LanguageUtils.getPrayerNameResId(prayerName))
        val title = if (isReminder) {
            if (isDe) "$localizedPrayer nähert sich" else "$localizedPrayer Vakti Yaklaşıyor"
        } else {
            if (isDe) "Gebetszeit: $localizedPrayer" else "$localizedPrayer Vakti"
        }
        val message = if (isReminder) {
            if (isDe) "Es verbleibt wenig Zeit bis zum Gebet." else "Namaz vaktine az kaldı."
        } else {
            if (isDe) "Die Zeit für $localizedPrayer ist eingetreten." else "$localizedPrayer vakti girdi. Namazınızı eda etmeyi unutmayın."
        }

        startTimestampMs = System.currentTimeMillis()
        _ringingTitle.value = title
        _ringingMessage.value = message
        _isRinging.value = true

        startForegroundServiceAndNotification(title, message, isDe)
        registerHardwareSilenceReceiver()
        playAudio(soundType, isReminder)

        return START_NOT_STICKY
    }

    private fun registerHardwareSilenceReceiver() {
        unregisterHardwareSilenceReceiver()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                // Ignore spurious broadcasts emitted right when the alarm starts waking the screen
                if (System.currentTimeMillis() - startTimestampMs < 1200L) return
                when (intent?.action) {
                    "android.media.VOLUME_CHANGED_ACTION",
                    Intent.ACTION_SCREEN_OFF -> stopAudioAndService()
                }
            }
        }
        hardwareButtonReceiver = receiver
        val filter = IntentFilter().apply {
            addAction("android.media.VOLUME_CHANGED_ACTION")
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(receiver, filter)
        }
    }

    private fun unregisterHardwareSilenceReceiver() {
        hardwareButtonReceiver?.let {
            try {
                unregisterReceiver(it)
            } catch (_: Exception) {
            }
        }
        hardwareButtonReceiver = null
    }

    private fun startForegroundServiceAndNotification(title: String, message: String, isDe: Boolean = false) {
        val channelId = "prayer_ringing_channel"
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Ezan Okunuyor",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Namaz vakti çalarken gösterilen aktif bildirim"
                setSound(null, null) // Sesi MediaPlayer çalacağı için burada sessiz
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, PrayerAudioService::class.java).apply {
            action = AppConstants.Actions.PRAYER_AUDIO_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopLabel = if (isDe) "Stummschalten" else "Sustur"

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(false)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent)
            .setDeleteIntent(stopPendingIntent)
            .setFullScreenIntent(openAppPendingIntent, true)
            .addAction(android.R.drawable.ic_media_pause, stopLabel, stopPendingIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun playAudio(soundType: String, isReminder: Boolean) {
        try {
            releasePlayerOnly() // Varolan oynatıcıyı temizle (_isRinging durumunu bozmadan)

            val audioUri = when {
                isReminder -> android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
                else -> {
                    val resId = resources.getIdentifier(soundType, "raw", packageName)
                    if (resId != 0) {
                        android.net.Uri.parse("android.resource://$packageName/$resId")
                    } else {
                        android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM)
                    }
                }
            }

            mediaPlayer = MediaPlayer().apply {
                setDataSource(this@PrayerAudioService, audioUri)
                val audioAttributes = android.media.AudioAttributes.Builder()
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                    .build()
                setAudioAttributes(audioAttributes)
                isLooping = false
                
                setOnCompletionListener {
                    stopAudioAndService()
                }

                setOnErrorListener { mp, what, extra ->
                    android.util.Log.e("PrayerAudioService", "MediaPlayer error: $what, $extra. Falling back to system alarm.")
                    fallbackToSystemAlarm()
                    true // Erro handled
                }
                
                prepare()
                start()
            }
        } catch (e: Exception) {
            android.util.Log.e("PrayerAudioService", "Failed to play $soundType: ${e.message}. Falling back.")
            fallbackToSystemAlarm()
        }
    }

    private fun fallbackToSystemAlarm() {
        try {
            releasePlayerOnly()
            val systemUri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM)
            mediaPlayer = MediaPlayer().apply {
                setDataSource(this@PrayerAudioService, systemUri)
                val audioAttributes = android.media.AudioAttributes.Builder()
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                    .build()
                setAudioAttributes(audioAttributes)
                isLooping = false
                setOnCompletionListener { stopAudioAndService() }
                prepare()
                start()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            stopAudioAndService()
        }
    }

    private fun releasePlayerOnly() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
                it.release()
            }
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    private fun stopAudio() {
        _isRinging.value = false
        releasePlayerOnly()
    }

    private fun stopAudioAndService() {
        unregisterHardwareSilenceReceiver()
        stopAudio()
        stopForeground(STOP_FOREGROUND_REMOVE)
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(NOTIFICATION_ID)
        stopSelf()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        stopAudioAndService()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        unregisterHardwareSilenceReceiver()
        stopAudio()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
}

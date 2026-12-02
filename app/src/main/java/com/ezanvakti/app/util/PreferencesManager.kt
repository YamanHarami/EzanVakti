package com.ezanvakti.app.util

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "settings")

@Singleton
class PreferencesManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val CITY_ID = stringPreferencesKey(AppConstants.PrefKeys.CITY_ID)
    private val CITY_NAME = stringPreferencesKey(AppConstants.PrefKeys.CITY_NAME)
    private val PROVINCE_NAME = stringPreferencesKey(AppConstants.PrefKeys.PROVINCE_NAME)
    private val DISTRICT_LAT = androidx.datastore.preferences.core.doublePreferencesKey(AppConstants.PrefKeys.DISTRICT_LAT)
    private val DISTRICT_LON = androidx.datastore.preferences.core.doublePreferencesKey(AppConstants.PrefKeys.DISTRICT_LON)
    private val DISTRICT_GMT_OFFSET = stringPreferencesKey(AppConstants.PrefKeys.DISTRICT_GMT_OFFSET)
    private val THEME_MODE = stringPreferencesKey(AppConstants.PrefKeys.THEME_MODE)
    private val SELECTED_RECITER = stringPreferencesKey(AppConstants.PrefKeys.SELECTED_RECITER)
    private val REMINDER_MINUTES = androidx.datastore.preferences.core.intPreferencesKey(AppConstants.PrefKeys.REMINDER_MINUTES)
    private val SELECTED_ALARM_SOUND = stringPreferencesKey(AppConstants.PrefKeys.SELECTED_ALARM_SOUND)
    private val STORAGE_TREE_URI = stringPreferencesKey(AppConstants.PrefKeys.STORAGE_TREE_URI)
    private val QURAN_ARABIC_FONT_SIZE = androidx.datastore.preferences.core.intPreferencesKey(AppConstants.PrefKeys.QURAN_ARABIC_FONT_SIZE)
    private val QURAN_TRANSLATION_FONT_SIZE = androidx.datastore.preferences.core.intPreferencesKey(AppConstants.PrefKeys.QURAN_TRANSLATION_FONT_SIZE)
    private val QURAN_TRANSCRIPTION_FONT_SIZE = androidx.datastore.preferences.core.intPreferencesKey(AppConstants.PrefKeys.QURAN_TRANSCRIPTION_FONT_SIZE)
    private val APP_LANGUAGE = stringPreferencesKey(AppConstants.PrefKeys.APP_LANGUAGE)



    // Notification Keys (Vaktinde)
    private val NOTIFY_IMSAK = booleanPreferencesKey("notify_imsak")
    private val NOTIFY_GUNES = booleanPreferencesKey("notify_gunes")
    private val NOTIFY_OGLE = booleanPreferencesKey("notify_ogle")
    private val NOTIFY_IKINDI = booleanPreferencesKey("notify_ikindi")
    private val NOTIFY_AKSAM = booleanPreferencesKey("notify_aksam")
    private val NOTIFY_YATSI = booleanPreferencesKey("notify_yatsi")

    // Notification Keys (Vakitten Önce)
    private val REMIND_IMSAK = booleanPreferencesKey("remind_imsak")
    private val REMIND_GUNES = booleanPreferencesKey("remind_gunes")
    private val REMIND_OGLE = booleanPreferencesKey("remind_ogle")
    private val REMIND_IKINDI = booleanPreferencesKey("remind_ikindi")
    private val REMIND_AKSAM = booleanPreferencesKey("remind_aksam")
    private val REMIND_YATSI = booleanPreferencesKey("remind_yatsi")

    private val STICKY_NOTIFICATION = booleanPreferencesKey("sticky_notification")
    private val AUTO_LOCATION = booleanPreferencesKey("auto_location")
    private val AUTO_LOCATION_PAUSED = booleanPreferencesKey("auto_location_paused")

    @Volatile
    private var cachedDistrictCoords: Pair<Double, Double>? = null

    val selectedCityId: Flow<String?> = context.dataStore.data.map { it[CITY_ID] }
    val selectedCityName: Flow<String?> = context.dataStore.data.map { it[CITY_NAME] }
    val selectedProvinceName: Flow<String?> = context.dataStore.data.map { it[PROVINCE_NAME] }
    val selectedDistrictCoordinates: Flow<Pair<Double, Double>?> = context.dataStore.data.map { prefs ->
        val lat = prefs[DISTRICT_LAT]
        val lon = prefs[DISTRICT_LON]
        val pair = if (lat != null && lon != null && !(lat == 0.0 && lon == 0.0)) lat to lon else null
        cachedDistrictCoords = pair
        pair
    }
    val selectedDistrictGmtOffset: Flow<String?> = context.dataStore.data.map { it[DISTRICT_GMT_OFFSET] }

    fun getCachedDistrictCoordinates(): Pair<Double, Double>? = cachedDistrictCoords

    val themeMode: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[THEME_MODE] ?: AppConstants.Theme.SYSTEM
    }

    val reminderMinutes: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[REMINDER_MINUTES] ?: 45
    }

    val selectedReciterId: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[SELECTED_RECITER] ?: AppConstants.ReciterIds.ALAFASY
    }

    val selectedAlarmSound: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[SELECTED_ALARM_SOUND] ?: AppConstants.SoundIds.SYSTEM
    }

    val storageTreeUri: Flow<String?> = context.dataStore.data.map { it[STORAGE_TREE_URI] }

    val quranFontSizeArabic: Flow<Int> = context.dataStore.data.map { it[QURAN_ARABIC_FONT_SIZE] ?: 24 }
    val quranFontSizeTranslation: Flow<Int> = context.dataStore.data.map { it[QURAN_TRANSLATION_FONT_SIZE] ?: 14 }
    val quranFontSizeTranscription: Flow<Int> = context.dataStore.data.map { it[QURAN_TRANSCRIPTION_FONT_SIZE] ?: 14 }

    val appLanguage: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[APP_LANGUAGE] ?: AppConstants.Language.SYSTEM
    }

    // Notification States
    val notificationSettings: Flow<Map<String, Boolean>> = context.dataStore.data.map { prefs ->
        mapOf(
            AppConstants.PrayerNames.IMSAK to (prefs[NOTIFY_IMSAK] ?: true),
            AppConstants.PrayerNames.GUNES to (prefs[NOTIFY_GUNES] ?: false),
            AppConstants.PrayerNames.OGLE to (prefs[NOTIFY_OGLE] ?: true),
            AppConstants.PrayerNames.IKINDI to (prefs[NOTIFY_IKINDI] ?: true),
            AppConstants.PrayerNames.AKSAM to (prefs[NOTIFY_AKSAM] ?: true),
            AppConstants.PrayerNames.YATSI to (prefs[NOTIFY_YATSI] ?: true),
            // Reminders
            "${AppConstants.PrayerNames.IMSAK}${AppConstants.PrayerNames.REMINDER_SUFFIX}" to (prefs[REMIND_IMSAK] ?: false),
            "${AppConstants.PrayerNames.GUNES}${AppConstants.PrayerNames.REMINDER_SUFFIX}" to (prefs[REMIND_GUNES] ?: false),
            "${AppConstants.PrayerNames.OGLE}${AppConstants.PrayerNames.REMINDER_SUFFIX}" to (prefs[REMIND_OGLE] ?: false),
            "${AppConstants.PrayerNames.IKINDI}${AppConstants.PrayerNames.REMINDER_SUFFIX}" to (prefs[REMIND_IKINDI] ?: false),
            "${AppConstants.PrayerNames.AKSAM}${AppConstants.PrayerNames.REMINDER_SUFFIX}" to (prefs[REMIND_AKSAM] ?: false),
            "${AppConstants.PrayerNames.YATSI}${AppConstants.PrayerNames.REMINDER_SUFFIX}" to (prefs[REMIND_YATSI] ?: false),
            // Extras
            AppConstants.PrefKeys.STICKY_NOTIFICATION to (prefs[STICKY_NOTIFICATION] ?: false),
            AppConstants.PrefKeys.AUTO_LOCATION to (prefs[AUTO_LOCATION] ?: false),
            AppConstants.PrefKeys.AUTO_LOCATION_PAUSED to (prefs[AUTO_LOCATION_PAUSED] ?: false)
        )
    }

    suspend fun updateCity(
        id: String,
        districtName: String,
        provinceName: String,
        latitude: Double? = null,
        longitude: Double? = null,
        gmtOffset: String? = null
    ) {
        context.dataStore.edit { preferences ->
            val previousId = preferences[CITY_ID]
            preferences[CITY_ID] = id
            preferences[CITY_NAME] = districtName
            preferences[PROVINCE_NAME] = provinceName
            preferences[AUTO_LOCATION_PAUSED] = false
            if (latitude != null && longitude != null && !(latitude == 0.0 && longitude == 0.0)) {
                preferences[DISTRICT_LAT] = latitude
                preferences[DISTRICT_LON] = longitude
                cachedDistrictCoords = latitude to longitude
                if (!gmtOffset.isNullOrBlank()) {
                    preferences[DISTRICT_GMT_OFFSET] = gmtOffset
                }
            } else if (previousId != id) {
                preferences.remove(DISTRICT_LAT)
                preferences.remove(DISTRICT_LON)
                preferences.remove(DISTRICT_GMT_OFFSET)
                cachedDistrictCoords = null
            }
        }
    }

    suspend fun updateDistrictCoordinates(lat: Double, lon: Double, gmtOffset: String? = null) {
        if (lat == 0.0 && lon == 0.0) return
        cachedDistrictCoords = lat to lon
        context.dataStore.edit { preferences ->
            preferences[DISTRICT_LAT] = lat
            preferences[DISTRICT_LON] = lon
            if (!gmtOffset.isNullOrBlank()) {
                preferences[DISTRICT_GMT_OFFSET] = gmtOffset
            }
        }
    }

    suspend fun updateNotification(prayerName: String, enabled: Boolean) {
        val key = when (prayerName) {
            AppConstants.PrayerNames.IMSAK -> NOTIFY_IMSAK
            AppConstants.PrayerNames.GUNES -> NOTIFY_GUNES
            AppConstants.PrayerNames.OGLE -> NOTIFY_OGLE
            AppConstants.PrayerNames.IKINDI -> NOTIFY_IKINDI
            AppConstants.PrayerNames.AKSAM -> NOTIFY_AKSAM
            AppConstants.PrayerNames.YATSI -> NOTIFY_YATSI
            
            "${AppConstants.PrayerNames.IMSAK}${AppConstants.PrayerNames.REMINDER_SUFFIX}" -> REMIND_IMSAK
            "${AppConstants.PrayerNames.GUNES}${AppConstants.PrayerNames.REMINDER_SUFFIX}" -> REMIND_GUNES
            "${AppConstants.PrayerNames.OGLE}${AppConstants.PrayerNames.REMINDER_SUFFIX}" -> REMIND_OGLE
            "${AppConstants.PrayerNames.IKINDI}${AppConstants.PrayerNames.REMINDER_SUFFIX}" -> REMIND_IKINDI
            "${AppConstants.PrayerNames.AKSAM}${AppConstants.PrayerNames.REMINDER_SUFFIX}" -> REMIND_AKSAM
            "${AppConstants.PrayerNames.YATSI}${AppConstants.PrayerNames.REMINDER_SUFFIX}" -> REMIND_YATSI
            
            AppConstants.PrefKeys.STICKY_NOTIFICATION -> STICKY_NOTIFICATION
            AppConstants.PrefKeys.AUTO_LOCATION -> AUTO_LOCATION
            AppConstants.PrefKeys.AUTO_LOCATION_PAUSED -> AUTO_LOCATION_PAUSED
            else -> return
        }
        context.dataStore.edit { it[key] = enabled }
    }

    suspend fun updateReminderMinutes(minutes: Int) {
        context.dataStore.edit { preferences ->
            preferences[REMINDER_MINUTES] = minutes
        }
    }

    suspend fun updateThemeMode(mode: String) {
        context.dataStore.edit { preferences ->
            preferences[THEME_MODE] = mode
        }
    }

    suspend fun updateReciterId(id: String) {
        context.dataStore.edit { preferences ->
            preferences[SELECTED_RECITER] = id
        }
    }

    suspend fun updateAlarmSound(sound: String) {
        context.dataStore.edit { preferences ->
            preferences[SELECTED_ALARM_SOUND] = sound
        }
    }

    suspend fun updateStorageTreeUri(uri: String?) {
        context.dataStore.edit { preferences ->
            if (uri == null) preferences.remove(STORAGE_TREE_URI)
            else preferences[STORAGE_TREE_URI] = uri
        }
    }

    suspend fun updateQuranFontSize(key: String, size: Int) {
        val prefKey = when (key) {
            AppConstants.PrefKeys.QURAN_ARABIC_FONT_SIZE -> QURAN_ARABIC_FONT_SIZE
            AppConstants.PrefKeys.QURAN_TRANSLATION_FONT_SIZE -> QURAN_TRANSLATION_FONT_SIZE
            AppConstants.PrefKeys.QURAN_TRANSCRIPTION_FONT_SIZE -> QURAN_TRANSCRIPTION_FONT_SIZE
            else -> return
        }
        context.dataStore.edit { it[prefKey] = size }
    }

    suspend fun updateAppLanguage(lang: String) {
        context.dataStore.edit { it[APP_LANGUAGE] = lang }
    }


    fun getContext(): Context = context
}

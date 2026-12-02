package com.ezanvakti.app.util

object AppConstants {

    object PrefKeys {
        const val CITY_ID = "city_id"
        const val CITY_NAME = "city_name"
        const val PROVINCE_NAME = "province_name"
        const val DISTRICT_LAT = "district_lat"
        const val DISTRICT_LON = "district_lon"
        const val DISTRICT_GMT_OFFSET = "district_gmt_offset"
        const val THEME_MODE = "theme_mode"
        const val SELECTED_RECITER = "selected_reciter"
        const val REMINDER_MINUTES = "reminder_minutes"
        const val SELECTED_ALARM_SOUND = "selected_alarm_sound"
        const val STORAGE_TREE_URI = "storage_tree_uri"
        
        // Settings Toggles
        const val STICKY_NOTIFICATION = "Sticky"
        const val AUTO_LOCATION = "AutoLocation"
        const val AUTO_LOCATION_PAUSED = "AutoLocationPaused"
        
        // Quran Font Sizes
        const val QURAN_ARABIC_FONT_SIZE = "quran_arabic_font_size"
        const val QURAN_TRANSLATION_FONT_SIZE = "quran_translation_font_size"
        const val QURAN_TRANSCRIPTION_FONT_SIZE = "quran_transcription_font_size"
        const val APP_LANGUAGE = "app_language"
    }

    object Language {
        const val TURKISH = "tr"
        const val GERMAN = "de"
        const val SYSTEM = "system"
    }

    object PrayerNames {
        const val IMSAK = "İmsak"
        const val GUNES = "Güneş"
        const val OGLE = "Öğle"
        const val IKINDI = "İkindi"
        const val AKSAM = "Akşam"
        const val YATSI = "Yatsı"
        
        fun all() = listOf(IMSAK, GUNES, OGLE, IKINDI, AKSAM, YATSI)
        
        // Reminder suffix
        const val REMINDER_SUFFIX = "Reminder"
    }

    object ReciterIds {
        const val ABDULBASIT = "ar.abdulbasitmurattal"
        const val MINSHAWI = "ar.minshawi"
        const val ALAFASY = "ar.alafasy"
        const val SUDAIS = "ar.abdurrahmaansudais"
        const val SHAATREE = "ar.shaatree"
        const val MAHER = "ar.mahermuaiqly"
    }

    object SoundIds {
        const val SYSTEM = "system"
        const val BEEP = "beep"
        const val MAKKAH = "makkah"
        const val SABA = "abdulkadir_sehitoglu_saba"
        const val RAST = "abdulkadir_sehitoglu_rast"
        const val HICAZ = "abdulkadir_sehitoglu_hicaz"
        const val SEGAH = "abdulkadir_sehitoglu_segah"
        const val USSAK = "abdulkadir_sehitoglu_ussak"
    }

    object Theme {
        const val SYSTEM = "system"
        const val LIGHT = "light"
        const val DARK = "dark"
    }

    object Extras {
        const val PRAYER_NAME = "extra_prayer_name"
        const val IS_REMINDER = "is_reminder"
        const val SOUND_TYPE = "extra_sound_type"
    }

    object Actions {
        const val PRAYER_AUDIO_START = "com.ezanvakti.app.action.START_AUDIO"
        const val PRAYER_AUDIO_STOP = "com.ezanvakti.app.action.STOP_AUDIO"
    }

    object QuranMetadata {
        const val EDITION_ARABIC = "quran-uthmani"
        const val EDITION_TURKISH = "tr.diyanet"
        const val EDITION_TRANSLITERATION = "tr.transliteration"
        const val MECCAN_API_KEY = "Meccan"
    }
}

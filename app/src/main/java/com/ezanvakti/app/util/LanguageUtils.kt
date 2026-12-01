package com.ezanvakti.app.util

import com.ezanvakti.app.R
import java.util.Locale

object LanguageUtils {

    fun resolveLanguage(appLanguage: String): String {
        return when (appLanguage) {
            AppConstants.Language.GERMAN -> AppConstants.Language.GERMAN
            AppConstants.Language.TURKISH -> AppConstants.Language.TURKISH
            else -> {
                val sysLang = Locale.getDefault().language.lowercase(Locale.ROOT)
                if (sysLang.startsWith("de")) AppConstants.Language.GERMAN else AppConstants.Language.TURKISH
            }
        }
    }

    fun isGerman(appLanguage: String): Boolean {
        return resolveLanguage(appLanguage) == AppConstants.Language.GERMAN
    }

    fun getPrayerNameResId(prayerName: String): Int {
        return when (prayerName) {
            AppConstants.PrayerNames.IMSAK -> R.string.imsak
            AppConstants.PrayerNames.GUNES -> R.string.gunes
            AppConstants.PrayerNames.OGLE -> R.string.ogle
            AppConstants.PrayerNames.IKINDI -> R.string.ikindi
            AppConstants.PrayerNames.AKSAM -> R.string.aksam
            AppConstants.PrayerNames.YATSI -> R.string.yatsi
            else -> R.string.app_name // Fallback
        }
    }
}

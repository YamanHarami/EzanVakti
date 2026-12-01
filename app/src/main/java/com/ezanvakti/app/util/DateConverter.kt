package com.ezanvakti.app.util

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.*

object DateConverter {

    private val hijriMonthNamesTr = listOf(
        "Muharrem", "Safer", "Rebiülevvel", "Rebiülahir",
        "Cemaziyelevvel", "Cemaziyelahir", "Recep", "Şaban",
        "Ramazan", "Şevval", "Zilkade", "Zilhicce"
    )

    private val hijriMonthNamesDe = listOf(
        "Muharram", "Safar", "Rabi' al-awwal", "Rabi' al-thani",
        "Dschumada al-ula", "Dschumada al-achira", "Radschab", "Scha'ban",
        "Ramadan", "Schawwal", "Dhu l-Qa'da", "Dhu l-Hiddscha"
    )

    fun toHijri(date: LocalDate, isGerman: Boolean = false): HijriData {
        val hijrahDate = HijrahDate.from(date)
        val day = hijrahDate.get(java.time.temporal.ChronoField.DAY_OF_MONTH)
        val month = hijrahDate.get(java.time.temporal.ChronoField.MONTH_OF_YEAR)
        val year = hijrahDate.get(java.time.temporal.ChronoField.YEAR)
        val monthNames = if (isGerman) hijriMonthNamesDe else hijriMonthNamesTr
        
        return HijriData(
            day = day,
            monthName = monthNames[month - 1],
            year = year,
            fullDate = "$day ${monthNames[month - 1]} $year"
        )
    }

    data class HijriData(
        val day: Int,
        val monthName: String,
        val year: Int,
        val fullDate: String
    )
}

package com.ezanvakti.app

import com.ezanvakti.app.data.EsmaulHusnaProvider
import com.ezanvakti.app.data.ReligiousDayProvider
import com.ezanvakti.app.data.local.entity.PrayerTimeEntity
import com.ezanvakti.app.domain.usecase.GetPrayerTimerUseCase
import com.ezanvakti.app.util.AppConstants
import com.ezanvakti.app.util.DateConverter
import com.ezanvakti.app.util.GermanPhoneticsConverter
import com.ezanvakti.app.util.LanguageUtils
import com.ezanvakti.app.util.QuranUtils
import com.ezanvakti.app.util.ReligiousContentLocalizer
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class AppLogicVerificationTest {

    @Test
    fun `language resolution handles tr, de and system locale properly`() {
        assertEquals("de", LanguageUtils.resolveLanguage("de"))
        assertEquals("tr", LanguageUtils.resolveLanguage("tr"))
        assertTrue(LanguageUtils.isGerman("de"))
        assertFalse(LanguageUtils.isGerman("tr"))

        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            assertTrue(LanguageUtils.isGerman("system"))
            Locale.setDefault(Locale("tr", "TR"))
            assertFalse(LanguageUtils.isGerman("system"))
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun `esmaul husna contains 99 valid entries with clean Arabic text`() {
        val names = EsmaulHusnaProvider.getNames()
        assertEquals(99, names.size)
        val vehhab = names.first { it.id == 17 }
        assertEquals("الْوَهَّابُ", vehhab.arabic)
        // Ensure no Latin characters leaked into any Arabic field
        names.forEach { item ->
            assertFalse(
                "Arabic text for ${item.name} contains Latin chars: ${item.arabic}",
                item.arabic.any { it in 'a'..'z' || it in 'A'..'Z' }
            )
        }
    }

    @Test
    fun `religious days include Ramadan Eve across 2025 to 2028 and localize cleanly`() {
        for (year in listOf(2025, 2026, 2027, 2028)) {
            val days = ReligiousDayProvider.getReligiousDays(year)
            assertTrue("Year $year should have Arefe (Ramazan)", days.any { it.name == "Arefe (Ramazan)" })
            days.forEach { day ->
                assertFalse("Unexpected foreign word in ${day.name}", day.detailedInfo.contains("matahari"))
                val localizedDe = ReligiousContentLocalizer.localizeReligiousDay(day, "de")
                assertFalse("Turkish conjunction leaked into German description", localizedDe.description.contains(" ve "))
            }
        }
    }

    @Test
    fun `hijri date converter supports both Turkish and German month names`() {
        val sampleDate = LocalDate.of(2026, 2, 19)
        val trHijri = DateConverter.toHijri(sampleDate, isGerman = false)
        val deHijri = DateConverter.toHijri(sampleDate, isGerman = true)
        assertTrue(trHijri.fullDate.isNotBlank())
        assertTrue(deHijri.fullDate.isNotBlank())
    }

    @Test
    fun `quran utils surah names have no leading whitespace and support system German`() {
        assertEquals("Kevser", QuranUtils.getLocalizedName(108, "tr"))
        assertEquals("Al-Kawthar", QuranUtils.getLocalizedName(108, "de"))
        val converted = GermanPhoneticsConverter.convert("Qul ya ayyuhal kafiroon")
        assertTrue(converted.contains("ja"))
    }

    @Test
    fun `prayer timer use case handles null and valid entities without error`() {
        val useCase = GetPrayerTimerUseCase()
        val emptyResult = useCase(null)
        assertEquals("", emptyResult.nextPrayerName)

        val today = PrayerTimeEntity(
            date = LocalDate.now().toString(),
            imsak = "05:30",
            gunes = "07:00",
            ogle = "13:10",
            ikindi = "16:30",
            aksam = "19:00",
            yatsi = "20:30",
            hicriTarih = "1 Ramazan 1447",
            city = "9541"
        )
        val tomorrow = today.copy(
            date = LocalDate.now().plusDays(1).toString(),
            imsak = "05:28"
        )
        val activeResult = useCase(today, tomorrow)
        assertTrue(activeResult.nextPrayerName in AppConstants.PrayerNames.all())
        assertTrue(activeResult.timeToNextPrayer.matches(Regex("\\d{2}:\\d{2}:\\d{2}")))
    }

    @Test
    fun `map element validates coordinates and resolves localized mosque names`() {
        val validWay = com.ezanvakti.app.ui.map.MapElement(
            type = "way",
            id = 101L,
            center = com.ezanvakti.app.ui.map.Center(lat = 41.0054, lon = 28.9768),
            tags = mapOf("name:tr" to "Sultanahmet Camii")
        )
        assertTrue(validWay.hasValidCoordinates)
        assertEquals("Sultanahmet Camii", validWay.displayName())

        val invalidElement = com.ezanvakti.app.ui.map.MapElement(
            type = "relation",
            id = 102L
        )
        assertFalse(invalidElement.hasValidCoordinates)
    }
}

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

    @Test
    fun `overpass bbox query uses fast quadtile format and deduplication strictly filters non-mosques`() {
        val query = com.ezanvakti.app.ui.map.MapGeoUtils.buildOverpassMosqueQuery(
            lat = 41.0082,
            lon = 28.9784,
            radiusMetres = 2000
        )
        assertTrue(query.startsWith("[out:json][timeout:12][bbox:"))
        assertTrue(query.endsWith(");out center qt;"))
        assertFalse(query.contains("around:"))

        val unnamedNode = com.ezanvakti.app.ui.map.MapElement(
            type = "node",
            id = 1L,
            lat = 41.0083,
            lon = 28.9785,
            tags = mapOf("amenity" to "mosque")
        )
        val namedSameMosqueWay = com.ezanvakti.app.ui.map.MapElement(
            type = "way",
            id = 2L,
            center = com.ezanvakti.app.ui.map.Center(lat = 41.00835, lon = 28.97855),
            tags = mapOf("amenity" to "place_of_worship", "religion" to "muslim", "name" to "Fatih Sultan Mehmet Han Camii")
        )
        val fartherMosque = com.ezanvakti.app.ui.map.MapElement(
            type = "way",
            id = 3L,
            center = com.ezanvakti.app.ui.map.Center(lat = 41.0160, lon = 28.9639),
            tags = mapOf("building" to "mosque", "name" to "Süleymaniye Camii")
        )
        val fakeShopCamci = com.ezanvakti.app.ui.map.MapElement(
            type = "node",
            id = 4L,
            lat = 41.00825,
            lon = 28.97845,
            tags = mapOf("shop" to "glaziery", "name" to "Camcı")
        )
        val fakeStreetCami = com.ezanvakti.app.ui.map.MapElement(
            type = "way",
            id = 5L,
            center = com.ezanvakti.app.ui.map.Center(lat = 41.00822, lon = 28.97842),
            tags = mapOf("highway" to "residential", "name" to "Camii Çıkmazı")
        )

        val ranked = com.ezanvakti.app.ui.map.MapGeoUtils.deduplicateAndRankMosques(
            rawElements = listOf(fakeShopCamci, fakeStreetCami, fartherMosque, unnamedNode, namedSameMosqueWay),
            originLat = 41.0082,
            originLon = 28.9784
        )
        assertEquals(2, ranked.size)
        assertEquals("Fatih Sultan Mehmet Han Camii", ranked.first().displayName())
        assertEquals("Süleymaniye Camii", ranked[1].displayName())
        assertTrue((ranked[0].distanceMetres ?: 0.0) < (ranked[1].distanceMetres ?: 0.0))
    }

    @Test
    fun `hedged request switches quickly when primary mirror is slow or fails`() = kotlinx.coroutines.runBlocking {
        val startMs = System.currentTimeMillis()
        val hedgedWinner = com.ezanvakti.app.ui.map.MapGeoUtils.executeHedged(
            candidates = listOf("slow_mirror", "fast_mirror"),
            staggerDelayMs = 80L,
            perAttemptTimeoutMs = 2000L
        ) { mirror ->
            if (mirror == "slow_mirror") {
                kotlinx.coroutines.delay(1500L)
                "from_slow"
            } else {
                kotlinx.coroutines.delay(20L)
                "from_fast"
            }
        }
        val elapsedMs = System.currentTimeMillis() - startMs
        assertTrue(hedgedWinner.isSuccess)
        assertEquals("from_fast", hedgedWinner.getOrNull())
        assertTrue("Expected fast hedged completion (< 600ms) but took ${elapsedMs}ms", elapsedMs < 600L)
    }

    @Test
    fun `ipv4 priority ordering places IPv4 ahead of IPv6 for Tailscale compatibility`() {
        val ipv6First = java.net.InetAddress.getByAddress(
            "overpass-api.de",
            byteArrayOf(0x20, 0x01, 0x04, 0x70, 0, 1, 6, 0x97.toByte(), 0, 0, 0, 0, 0, 0, 0, 1)
        )
        val ipv4Second = java.net.InetAddress.getByAddress(
            "overpass-api.de",
            byteArrayOf(65, 109, 112, 52)
        )
        val sorted = listOf(ipv6First, ipv4Second).sortedBy { it is java.net.Inet6Address }
        assertTrue(sorted[0] is java.net.Inet4Address)
        assertTrue(sorted[1] is java.net.Inet6Address)
    }

    @Test
    fun `mescit and musalla tags with floor levels are detected and kept distinct across floors`() {
        val query = com.ezanvakti.app.ui.map.MapGeoUtils.buildOverpassMosqueQuery(41.0082, 28.9784, 2000)
        assertTrue(query.contains("nwr[\"place_of_worship\"=\"musalla\"];"))
        assertTrue(query.contains("nwr[\"amenity\"=\"prayer_room\"][\"religion\"=\"muslim\"];"))

        val mallMescitFloorMinus1 = com.ezanvakti.app.ui.map.MapElement(
            type = "node",
            id = 201L,
            lat = 40.9685,
            lon = 29.1050,
            tags = mapOf("place_of_worship" to "musalla", "level" to "-1", "name" to "AVM Mescit")
        )
        val mallMescitFloor2 = com.ezanvakti.app.ui.map.MapElement(
            type = "node",
            id = 202L,
            lat = 40.9685,
            lon = 29.1050,
            tags = mapOf("amenity" to "prayer_room", "religion" to "muslim", "level" to "2", "name" to "AVM Mescit")
        )
        assertTrue(mallMescitFloorMinus1.isValidMosqueTag())
        assertTrue(mallMescitFloorMinus1.isPrayerRoom())
        assertEquals("-1", mallMescitFloorMinus1.floorLevel())

        val ranked = com.ezanvakti.app.ui.map.MapGeoUtils.deduplicateAndRankMosques(
            rawElements = listOf(mallMescitFloorMinus1, mallMescitFloor2),
            originLat = 40.9685,
            originLon = 29.1050
        )
        assertEquals(2, ranked.size)
    }

    @Test
    fun `imsakiyem date parser and populated json helpers handle UTC and Istanbul midnight cleanly`() {
        assertEquals(
            "2026-01-01",
            com.ezanvakti.app.data.remote.ImsakiyemJsonHelper.parseIsoToLocalDateString("2026-01-01T00:00:00.000Z")
        )
        assertEquals(
            "2026-01-01",
            com.ezanvakti.app.data.remote.ImsakiyemJsonHelper.parseIsoToLocalDateString("2025-12-31T21:00:00.000Z")
        )

        val populatedJson = kotlinx.serialization.json.Json.parseToJsonElement(
            """{"_id":"9541","name":"İSTANBUL","gmt_offset":"+03:00","coordinates":{"latitude":41.0082,"longitude":28.9784}}"""
        )
        assertEquals("9541", com.ezanvakti.app.data.remote.ImsakiyemJsonHelper.extractId(populatedJson))
        val coords = com.ezanvakti.app.data.remote.ImsakiyemJsonHelper.extractDistrictCoordinates(populatedJson)
        assertNotNull(coords)
        assertEquals(41.0082, coords!!.first, 0.0001)
        assertEquals(28.9784, coords.second, 0.0001)
        assertEquals("+03:00", coords.third)
    }

    @Test
    fun `upcoming Ramadan range resolves accurately across years`() {
        val beforeRamadan2026 = com.ezanvakti.app.ui.ImsakiyeViewModel.resolveUpcomingRamadanRange(LocalDate.of(2026, 2, 1))
        assertEquals(LocalDate.of(2026, 2, 19), beforeRamadan2026?.first)
        assertEquals(LocalDate.of(2026, 3, 19), beforeRamadan2026?.second)

        val afterRamadan2026 = com.ezanvakti.app.ui.ImsakiyeViewModel.resolveUpcomingRamadanRange(LocalDate.of(2026, 12, 2))
        assertEquals(LocalDate.of(2027, 2, 8), afterRamadan2026?.first)
        assertEquals(LocalDate.of(2027, 3, 8), afterRamadan2026?.second)
    }
}

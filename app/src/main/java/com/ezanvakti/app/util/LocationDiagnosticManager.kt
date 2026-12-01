package com.ezanvakti.app.util

import com.ezanvakti.app.domain.repository.PrayerRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocationDiagnosticManager @Inject constructor(
    private val repository: PrayerRepository,
    private val locationMatchHelper: LocationMatchHelper
) {

    suspend fun runDiagnostic(
        onLog: (String) -> Unit,
        onCountrySelected: suspend (String, String) -> Unit,
        onCitySelected: suspend (String, String) -> Unit,
        onDistrictSelected: suspend (String, String) -> Unit,
        onCitiesFlow: () -> kotlinx.coroutines.flow.Flow<List<com.ezanvakti.app.data.remote.CityDto>>,
        onDistrictsFlow: () -> kotlinx.coroutines.flow.Flow<List<com.ezanvakti.app.data.remote.DistrictDto>>
    ) {
        try {
            onLog("🔍 Mevcut konum alınıyor...")
            val (country, city, district) = locationMatchHelper.resolveCurrentLocation()

            if (country == null) {
                onLog("❌ Konum veya Adres alınamadı.")
                return
            }

            onLog("🌍 Ülke listesi eşleştiriliyor...")
            val countriesList = repository.getCountries()
            val matchedCountry = countriesList.find { it.name.contains(country, ignoreCase = true) } 
                ?: countriesList.find { it.id == "2" }

            if (matchedCountry != null) {
                onLog("✅ Ülke seçimine tıklandı: ${matchedCountry.name}")
                onCountrySelected(matchedCountry.id, matchedCountry.name)
                // Şehirlerin yüklenmesini bekle
                onCitiesFlow().first { it.isNotEmpty() }
            }

            onLog("🏙️ Şehir listesi taranıyor...")
            val currentCities = onCitiesFlow().first()
            val matchedCity = currentCities.find {
                val n = locationMatchHelper.normalizeForComparison(it.name)
                val c = locationMatchHelper.normalizeForComparison(city ?: "")
                n == c || n.contains(c) || c.contains(n)
            }

            if (matchedCity != null) {
                onLog("✅ Şehir seçimine tıklandı: ${matchedCity.name}")
                onCitySelected(matchedCity.id, matchedCity.name)
                // İlçelerin yüklenmesini bekle
                onDistrictsFlow().first { it.isNotEmpty() }
            }

            onLog("🌍 Kesin hiyerarşi (Diyanet ID) kontrol ediliyor...")
            val match = locationMatchHelper.matchLocation(country, city ?: "", district ?: "")

            if (match != null) {
                onLog("✅ İlçe seçimine tıklandı: ${match.name} (ID: ${match.id})")
                onDistrictSelected(match.id, match.name)
                onLog("✅ İşlem Başarılı! Vakitler indiriliyor...")
            } else {
                onLog("⚠️ Eşleşme bulunamadı.")
            }
        } catch (e: Exception) {
            onLog("💥 Hata: ${e.message}")
        }
    }
}

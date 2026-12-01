package com.ezanvakti.app.data.repository

import com.ezanvakti.app.data.local.dao.PrayerDao
import com.ezanvakti.app.data.local.entity.PrayerTimeEntity
import com.ezanvakti.app.data.remote.ApiService
import com.ezanvakti.app.data.remote.CountryDto
import com.ezanvakti.app.data.remote.CityDto
import com.ezanvakti.app.data.remote.DistrictDto
import com.ezanvakti.app.data.remote.PrayerTimeDto
import com.ezanvakti.app.domain.repository.PrayerRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class PrayerRepositoryImpl @Inject constructor(
    private val apiService: ApiService,
    private val prayerDao: PrayerDao
) : PrayerRepository {

    override fun getPrayerTimes(): Flow<List<PrayerTimeEntity>> {
        return prayerDao.getAllPrayerTimes()
    }

    override suspend fun fetchMonthlyPrayerTimes(cityId: String) {
        try {
            val cleanId = cityId.trim().filter { it.isDigit() }
            if (cleanId.isEmpty()) return
            val response = apiService.getMonthlyPrayerTimes(cleanId)
            val entities = response.map { dto ->
                val isoDate = dto.dateIso8601 ?: ""
                val formattedDate = if (isoDate.length >= 10) isoDate.take(10) else ""
                
                PrayerTimeEntity(
                    date = formattedDate, // Primary Key: YYYY-MM-DD
                    imsak = dto.imsak,
                    gunes = dto.gunes,
                    ogle = dto.ogle,
                    ikindi = dto.ikindi,
                    aksam = dto.aksam,
                    yatsi = dto.yatsi,
                    hicriTarih = dto.hicriDate,
                    city = cleanId
                )
            }.filter { it.date.isNotEmpty() }
            if (entities.isNotEmpty()) {
                prayerDao.deletePrayerTimesNotMatchingCity(cleanId)
                val cutoff = java.time.LocalDate.now().minusDays(2).format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                prayerDao.deleteOldPrayerTimes(cutoff)
                prayerDao.insertPrayerTimes(entities)
            }
        } catch (e: Exception) {
            throw e // Let ViewModel handle this
        }
    }

    override suspend fun getPrayerTimesForDate(date: String): PrayerTimeEntity? {
        return prayerDao.getPrayerTimesForDate(date)
    }

    override suspend fun syncPrayerTimes(cityId: String) {
        fetchMonthlyPrayerTimes(cityId)
    }

    override suspend fun getCountries(): List<CountryDto> {
        return try { apiService.getCountries() } catch (e: Exception) { emptyList() }
    }

    override suspend fun getCities(countryId: String): List<CityDto> {
        return try { apiService.getCities(countryId) } catch (e: Exception) { emptyList() }
    }

    override suspend fun getDistricts(cityId: String): List<DistrictDto> {
        return try { apiService.getDistricts(cityId) } catch (e: Exception) { emptyList() }
    }

    override suspend fun resolveLocationHierarchically(
        countryName: String,
        provinceName: String,
        districtName: String
    ): DistrictDto? {
        return try {
            val normCountry = normalizeForComparison(countryName)
            val isTurkey = normCountry.contains("turk") || normCountry == "tr" || countryName.uppercase().contains("TURKİYE")
            
            // Step 1: Resolve Country (Default to Turkey ID 2)
            val countryId = if (isTurkey) "2" else {
                val countries = getCountries() // Fallback to network only if not Turkey
                countries.find { normalizeForComparison(it.name) == normCountry || normCountry.contains(normalizeForComparison(it.name)) }?.id ?: "2"
            }

            // Step 2: Resolve City from Local DB first
            val normProvince = normalizeForComparison(provinceName)
            val cachedCities = prayerDao.getCitiesForCountry(countryId)
            val cityList = if (cachedCities.isEmpty()) getCities(countryId) else cachedCities.map { CityDto(it.name, it.name, it.id) }
            
            val targetCity = cityList.find { normalizeForComparison(it.name) == normProvince || normProvince.contains(normalizeForComparison(it.name)) }
                ?: return null

            // Step 3: Resolve District from Local DB
            val dbDistricts = prayerDao.getDistrictsForCity(targetCity.id)
            val districtEntities = if (dbDistricts.isEmpty()) {
                val dto = try { apiService.getDistricts(targetCity.id) } catch(e: Exception) { emptyList() }
                val ent = dto.map { com.ezanvakti.app.data.local.entity.DistrictEntity(it.id, it.name, targetCity.id) }
                prayerDao.insertDistricts(ent)
                ent
            } else dbDistricts

            val normDistrict = normalizeForComparison(districtName)
            
            // 3.1: Try exact or partial match in the district list - MUST BE A REAL NUMBER
            val match = districtEntities.find { dist ->
                val distNorm = normalizeForComparison(dist.name)
                (normDistrict == distNorm || distNorm.contains(normDistrict) || normDistrict.contains(distNorm)) &&
                dist.id.toIntOrNull() != null
            }

            if (match != null) {
                return DistrictDto(match.name, match.name, match.id)
            }

            // 3.2: Special Fallback for ISTANBUL (539) - Use correctly matched District ID (9541)
            if (targetCity.id == "539") {
                return DistrictDto("İSTANBUL", "İSTANBUL", "9541")
            }

            // 3.3: DIRECT CENTER FALLBACK - MUST BE A REAL NUMBER
            val directMatch = districtEntities.find { dist ->
                val n = normalizeForComparison(dist.name)
                (n == "istanbul" || n == "istanbulmerkez" || n == "merkez" || n == normProvince) &&
                dist.id.toIntOrNull() != null
            } ?: districtEntities.find { it.id.toIntOrNull() != null }

            if (directMatch != null) {
                return DistrictDto(directMatch.name, directMatch.name, directMatch.id)
            }
            
            // 4: ABSOLUTE FALLBACK - FIRST NUMERIC ENTRY
            districtEntities.firstOrNull { it.id.toIntOrNull() != null }?.let {
                DistrictDto(it.name, it.name, it.id)
            }
        } catch (e: Exception) {
            null
        }
    }

    override suspend fun preloadLocationMetadata() {
        try {
            // Check if already loaded (just checking city count is enough)
            if (prayerDao.getCityCount() > 0) return

            // Load Turkey (ID: 2) cities only - This is fast (1 request)
            val citiesDto = apiService.getCities("2")
            val cityEntities = citiesDto.map { 
                com.ezanvakti.app.data.local.entity.CityEntity(it.id, it.name, "2")
            }
            prayerDao.insertCities(cityEntities)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override suspend fun getCityCount(): Int = prayerDao.getCityCount()
    override suspend fun getDistrictCount(): Int = prayerDao.getDistrictCount()

    override suspend fun getCachedCities(): List<com.ezanvakti.app.data.local.entity.CityEntity> {
        return prayerDao.getCitiesForCountry("2")
    }

    override suspend fun getCachedDistricts(cityId: String): List<com.ezanvakti.app.data.local.entity.DistrictEntity> {
        return prayerDao.getDistrictsForCity(cityId)
    }

    private fun normalizeForComparison(text: String): String {
        return text.lowercase(java.util.Locale("tr", "TR"))
            .replace("ğ", "g")
            .replace("ü", "u")
            .replace("ş", "s")
            .replace("ș", "s") // S with comma below
            .replace("ı", "i")
            .replace("i̇", "i") // Dotted i
            .replace("ö", "o")
            .replace("ç", "c")
            .replace(Regex("[^a-z0-9]"), "") // Remove spaces, parentheses, etc.
            .trim()
    }
}

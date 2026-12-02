package com.ezanvakti.app.data.repository

import com.ezanvakti.app.data.local.dao.PrayerDao
import com.ezanvakti.app.data.local.entity.PrayerTimeEntity
import com.ezanvakti.app.data.remote.ApiService
import com.ezanvakti.app.data.remote.CityDto
import com.ezanvakti.app.data.remote.CountryDto
import com.ezanvakti.app.data.remote.DistrictDto
import com.ezanvakti.app.data.remote.ImsakiyemApiService
import com.ezanvakti.app.data.remote.ImsakiyemDistrictDto
import com.ezanvakti.app.data.remote.ImsakiyemJsonHelper
import com.ezanvakti.app.data.remote.ImsakiyemPrayerItemDto
import com.ezanvakti.app.data.remote.LocationSearchResult
import com.ezanvakti.app.domain.repository.PrayerRepository
import com.ezanvakti.app.util.PreferencesManager
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

class PrayerRepositoryImpl @Inject constructor(
    private val apiService: ApiService,
    private val imsakiyemApiService: ImsakiyemApiService,
    private val prayerDao: PrayerDao,
    private val preferencesManager: PreferencesManager
) : PrayerRepository {

    private val isoFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val stateNameCache = ConcurrentHashMap<String, String>()

    override fun getPrayerTimes(): Flow<List<PrayerTimeEntity>> {
        return prayerDao.getAllPrayerTimes()
    }

    override suspend fun fetchMonthlyPrayerTimes(cityId: String) {
        val cleanId = cityId.trim().filter { it.isDigit() }
        if (cleanId.isEmpty()) return

        val today = LocalDate.now()
        val todayStr = today.format(isoFormatter)
        val existingForCity = runCatching { prayerDao.getAllPrayerTimes().first() }
            .getOrDefault(emptyList())
            .filter { it.city == cleanId }
        val existingFutureCount = existingForCity.count { it.date >= todayStr }

        var primaryError: Exception? = null
        var secondaryError: Exception? = null

        // 1. Primary Server (emushaf.net — fast rolling 30-day Diyanet feed)
        val primaryEntities: List<PrayerTimeEntity> = try {
            val response = apiService.getMonthlyPrayerTimes(cleanId)
            response.mapNotNull { dto ->
                val isoDate = dto.dateIso8601 ?: ""
                val formattedDate = if (isoDate.length >= 10) isoDate.take(10) else ""
                if (formattedDate.isEmpty()) return@mapNotNull null
                PrayerTimeEntity(
                    date = formattedDate,
                    imsak = dto.imsak,
                    gunes = dto.gunes,
                    ogle = dto.ogle,
                    ikindi = dto.ikindi,
                    aksam = dto.aksam,
                    yatsi = dto.yatsi,
                    hicriTarih = dto.hicriDate,
                    city = cleanId
                )
            }
        } catch (e: Exception) {
            primaryError = e
            emptyList()
        }

        // 2. Secondary Server + Yearly Offline Feed (ezanvakti.imsakiyem.com)
        // Triggered automatically when primary fails OR when local DB has < 60 future days cached
        val needYearlyOrFallback = primaryEntities.isEmpty() || existingFutureCount < 60
        val secondaryEntities: List<PrayerTimeEntity> = if (needYearlyOrFallback) {
            try {
                val rangeStart = today.withDayOfMonth(1).format(isoFormatter)
                val rangeEnd = today.plusYears(1).format(isoFormatter)
                val rangeItems = runCatching {
                    imsakiyemApiService.getRangePrayerTimes(cleanId, rangeStart, rangeEnd).data.orEmpty()
                }.getOrDefault(emptyList())

                val rawItems = if (rangeItems.isNotEmpty()) {
                    rangeItems
                } else {
                    imsakiyemApiService.getYearlyPrayerTimes(cleanId).data.orEmpty()
                }

                // Extract & persist exact district coordinates from populated district_id if present
                rawItems.firstOrNull()?.districtInfo?.let { distElem ->
                    ImsakiyemJsonHelper.extractDistrictCoordinates(distElem)?.let { (lat, lon, gmt) ->
                        preferencesManager.updateDistrictCoordinates(lat, lon, gmt)
                    }
                }

                mapImsakiyemPrayerItems(rawItems, cleanId)
            } catch (e: Exception) {
                secondaryError = e
                emptyList()
            }
        } else {
            emptyList()
        }

        // 3. Ensure district coordinates are populated even when yearly sync was already cached
        runCatching {
            if (preferencesManager.selectedDistrictCoordinates.first() == null) {
                val details = imsakiyemApiService.getDistrictDetails(cleanId).data
                val lat = details?.coordinates?.latitude
                val lon = details?.coordinates?.longitude
                if (lat != null && lon != null && !(lat == 0.0 && lon == 0.0)) {
                    preferencesManager.updateDistrictCoordinates(lat, lon, details.gmtOffset)
                }
            }
        }

        // 4. Merge (yearly base + primary rolling 30d override) & persist
        val mergedByDate = LinkedHashMap<String, PrayerTimeEntity>()
        secondaryEntities.forEach { mergedByDate[it.date] = it }
        primaryEntities.forEach { mergedByDate[it.date] = it }
        val mergedList = mergedByDate.values.sortedBy { it.date }

        if (mergedList.isNotEmpty()) {
            prayerDao.deletePrayerTimesNotMatchingCity(cleanId)
            val cutoff = today.minusMonths(1).withDayOfMonth(1).format(isoFormatter)
            prayerDao.deleteOldPrayerTimes(cutoff)
            prayerDao.insertPrayerTimes(mergedList)
        } else if (existingFutureCount == 0) {
            throw (primaryError ?: secondaryError ?: IllegalStateException("Namaz vakitleri sunucularına ulaşılamadı"))
        }
    }

    override suspend fun fetchDateRangePrayerTimes(
        districtId: String,
        startDate: String,
        endDate: String
    ): Boolean {
        val cleanId = districtId.trim().filter { it.isDigit() }
        if (cleanId.isEmpty()) return false
        return try {
            val items = imsakiyemApiService.getRangePrayerTimes(cleanId, startDate, endDate).data.orEmpty()
            val entities = mapImsakiyemPrayerItems(items, cleanId)
            if (entities.isNotEmpty()) {
                prayerDao.insertPrayerTimes(entities)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun mapImsakiyemPrayerItems(
        items: List<ImsakiyemPrayerItemDto>,
        cleanCityId: String
    ): List<PrayerTimeEntity> {
        return items.mapNotNull { item ->
            val times = item.times ?: return@mapNotNull null
            val formattedDate = ImsakiyemJsonHelper.parseIsoToLocalDateString(item.date)
            if (formattedDate.isEmpty() || times.imsak.isBlank()) return@mapNotNull null
            val hijriStr = item.hijriDate?.fullDate?.takeIf { it.isNotBlank() }
                ?: listOfNotNull(
                    item.hijriDate?.day?.toString(),
                    item.hijriDate?.monthName,
                    item.hijriDate?.year?.toString()
                ).joinToString(" ")

            PrayerTimeEntity(
                date = formattedDate,
                imsak = times.imsak,
                gunes = times.gunes,
                ogle = times.ogle,
                ikindi = times.ikindi,
                aksam = times.aksam,
                yatsi = times.yatsi,
                hicriTarih = hijriStr,
                city = cleanCityId
            )
        }
    }

    override suspend fun getPrayerTimesForDate(date: String): PrayerTimeEntity? {
        return prayerDao.getPrayerTimesForDate(date)
    }

    override suspend fun syncPrayerTimes(districtId: String) {
        fetchMonthlyPrayerTimes(districtId)
    }

    override suspend fun getCountries(): List<CountryDto> {
        val primary = runCatching { apiService.getCountries() }.getOrDefault(emptyList())
        if (primary.isNotEmpty()) return primary
        return runCatching {
            imsakiyemApiService.getCountries().data.orEmpty().map {
                CountryDto(name = it.name, nameEn = it.nameEn ?: it.name, id = it.id)
            }
        }.getOrDefault(emptyList())
    }

    override suspend fun getCities(countryId: String): List<CityDto> {
        val primary = runCatching { apiService.getCities(countryId) }.getOrDefault(emptyList())
        if (primary.isNotEmpty()) {
            primary.forEach { stateNameCache[it.id] = it.name }
            return primary
        }
        return runCatching {
            imsakiyemApiService.getStates(countryId).data.orEmpty().map {
                stateNameCache[it.id] = it.name
                CityDto(name = it.name, nameEn = it.nameEn ?: it.name, id = it.id)
            }
        }.getOrDefault(emptyList())
    }

    override suspend fun getDistricts(cityId: String): List<DistrictDto> {
        val primary = runCatching { apiService.getDistricts(cityId) }.getOrDefault(emptyList())
        if (primary.isNotEmpty()) return primary
        return runCatching {
            imsakiyemApiService.getDistricts(cityId).data.orEmpty().map {
                DistrictDto(name = it.name, nameEn = it.nameEn ?: it.name, id = it.id)
            }
        }.getOrDefault(emptyList())
    }

    override suspend fun searchLocationsQuick(query: String): List<LocationSearchResult> = coroutineScope {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@coroutineScope emptyList()

        // Warm state cache with local cached Turkish cities
        val localCities = runCatching { prayerDao.getCitiesForCountry("2") }.getOrDefault(emptyList())
        localCities.forEach { stateNameCache.putIfAbsent(it.id, it.name) }

        val districtsDeferred = async {
            runCatching { imsakiyemApiService.searchDistricts(trimmed).data.orEmpty() }
                .getOrDefault(emptyList())
        }
        val statesDeferred = async {
            runCatching { imsakiyemApiService.searchStates(trimmed).data.orEmpty() }
                .getOrDefault(emptyList())
        }

        val matchedStates = statesDeferred.await()
        matchedStates.forEach { stateNameCache[it.id] = it.name }

        val stateDistricts = matchedStates.take(2).flatMap { state ->
            runCatching { imsakiyemApiService.getDistricts(state.id).data.orEmpty() }
                .getOrDefault(emptyList())
        }

        val combinedRemote: List<ImsakiyemDistrictDto> = (districtsDeferred.await() + stateDistricts)
            .distinctBy { it.id }

        if (combinedRemote.isNotEmpty()) {
            val normQuery = normalizeForComparison(trimmed)
            val resolved = combinedRemote.take(24).map { dist ->
                val sId = dist.stateIdString()
                val provinceName = dist.stateNameString()
                    ?: sId?.let { id ->
                        stateNameCache[id] ?: runCatching {
                            imsakiyemApiService.getStateDetails(id).data?.name?.also { stateNameCache[id] = it }
                        }.getOrNull()
                    }
                    ?: dist.name

                LocationSearchResult(
                    districtId = dist.id,
                    districtName = dist.name,
                    provinceName = provinceName,
                    countryName = dist.countryNameString() ?: "",
                    latitude = dist.coordinates?.latitude,
                    longitude = dist.coordinates?.longitude,
                    gmtOffset = dist.gmtOffset
                )
            }

            return@coroutineScope resolved.sortedWith(
                compareByDescending<LocationSearchResult> { normalizeForComparison(it.districtName).startsWith(normQuery) }
                    .thenByDescending { normalizeForComparison(it.provinceName).startsWith(normQuery) }
                    .thenBy { it.provinceName }
                    .thenBy { it.districtName }
            ).take(20)
        }

        // Offline fallback using local Room location tables
        val offlineDistricts = runCatching { prayerDao.findDistrictsByName(trimmed) }.getOrDefault(emptyList())
        offlineDistricts.take(15).map { d ->
            LocationSearchResult(
                districtId = d.id,
                districtName = d.name,
                provinceName = stateNameCache[d.cityId] ?: d.name
            )
        }
    }

    override suspend fun resolveLocationHierarchically(
        countryName: String,
        provinceName: String,
        districtName: String
    ): DistrictDto? {
        return try {
            val normCountry = normalizeForComparison(countryName)
            val isTurkey = normCountry.contains("turk") || normCountry == "tr" || countryName.uppercase().contains("TURKİYE")

            val countryId = if (isTurkey) "2" else {
                val countries = getCountries()
                countries.find { normalizeForComparison(it.name) == normCountry || normCountry.contains(normalizeForComparison(it.name)) }?.id ?: "2"
            }

            val normProvince = normalizeForComparison(provinceName)
            val cachedCities = prayerDao.getCitiesForCountry(countryId)
            val cityList = if (cachedCities.isEmpty()) getCities(countryId) else cachedCities.map { CityDto(it.name, it.name, it.id) }

            val targetCity = cityList.find { normalizeForComparison(it.name) == normProvince || normProvince.contains(normalizeForComparison(it.name)) }
                ?: return null

            val dbDistricts = prayerDao.getDistrictsForCity(targetCity.id)
            val districtEntities = if (dbDistricts.isEmpty()) {
                val dto = getDistricts(targetCity.id)
                val ent = dto.map { com.ezanvakti.app.data.local.entity.DistrictEntity(it.id, it.name, targetCity.id) }
                if (ent.isNotEmpty()) {
                    prayerDao.insertDistricts(ent)
                }
                ent
            } else dbDistricts

            val normDistrict = normalizeForComparison(districtName)

            val match = districtEntities.find { dist ->
                val distNorm = normalizeForComparison(dist.name)
                (normDistrict == distNorm || distNorm.contains(normDistrict) || normDistrict.contains(distNorm)) &&
                    dist.id.toIntOrNull() != null
            }

            if (match != null) {
                return DistrictDto(match.name, match.name, match.id)
            }

            if (targetCity.id == "539") {
                return DistrictDto("İSTANBUL", "İSTANBUL", "9541")
            }

            val directMatch = districtEntities.find { dist ->
                val n = normalizeForComparison(dist.name)
                (n == "istanbul" || n == "istanbulmerkez" || n == "merkez" || n == normProvince) &&
                    dist.id.toIntOrNull() != null
            } ?: districtEntities.find { it.id.toIntOrNull() != null }

            if (directMatch != null) {
                return DistrictDto(directMatch.name, directMatch.name, directMatch.id)
            }

            districtEntities.firstOrNull { it.id.toIntOrNull() != null }?.let {
                DistrictDto(it.name, it.name, it.id)
            }
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun preloadLocationMetadata() {
        try {
            if (prayerDao.getCityCount() > 0) return
            val citiesDto = getCities("2")
            val cityEntities = citiesDto.map {
                com.ezanvakti.app.data.local.entity.CityEntity(it.id, it.name, "2")
            }
            if (cityEntities.isNotEmpty()) {
                prayerDao.insertCities(cityEntities)
            }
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
        return text.lowercase(Locale("tr", "TR"))
            .replace("ğ", "g")
            .replace("ü", "u")
            .replace("ş", "s")
            .replace("ș", "s")
            .replace("ı", "i")
            .replace("i̇", "i")
            .replace("ö", "o")
            .replace("ç", "c")
            .replace(Regex("[^a-z0-9]"), "")
            .trim()
    }
}

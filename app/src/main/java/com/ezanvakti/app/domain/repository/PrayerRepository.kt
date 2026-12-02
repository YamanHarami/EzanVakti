package com.ezanvakti.app.domain.repository

import com.ezanvakti.app.data.local.entity.PrayerTimeEntity
import com.ezanvakti.app.data.remote.CityDto
import com.ezanvakti.app.data.remote.CountryDto
import com.ezanvakti.app.data.remote.DistrictDto
import com.ezanvakti.app.data.remote.LocationSearchResult
import kotlinx.coroutines.flow.Flow

interface PrayerRepository {
    fun getPrayerTimes(): Flow<List<PrayerTimeEntity>>
    suspend fun fetchMonthlyPrayerTimes(cityId: String)
    suspend fun fetchDateRangePrayerTimes(districtId: String, startDate: String, endDate: String): Boolean
    suspend fun getPrayerTimesForDate(date: String): PrayerTimeEntity?

    suspend fun getCountries(): List<CountryDto>
    suspend fun getCities(countryId: String): List<CityDto>
    suspend fun getDistricts(cityId: String): List<DistrictDto>
    suspend fun searchLocationsQuick(query: String): List<LocationSearchResult>
    suspend fun resolveLocationHierarchically(
        countryName: String,
        provinceName: String,
        districtName: String
    ): DistrictDto?
    suspend fun syncPrayerTimes(districtId: String)
    suspend fun preloadLocationMetadata()
    suspend fun getCityCount(): Int
    suspend fun getDistrictCount(): Int
    suspend fun getCachedCities(): List<com.ezanvakti.app.data.local.entity.CityEntity>
    suspend fun getCachedDistricts(cityId: String): List<com.ezanvakti.app.data.local.entity.DistrictEntity>
}

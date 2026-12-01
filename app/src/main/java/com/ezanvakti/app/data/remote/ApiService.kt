package com.ezanvakti.app.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    @GET("ulkeler")
    suspend fun getCountries(): List<CountryDto>

    @GET("sehirler/{ulkeId}")
    suspend fun getCities(
        @Path("ulkeId") ulkeId: String
    ): List<CityDto>

    @GET("ilceler/{sehirId}")
    suspend fun getDistricts(
        @Path("sehirId") sehirId: String
    ): List<DistrictDto>

    @GET("vakitler/{ilceId}")
    suspend fun getMonthlyPrayerTimes(
        @Path("ilceId") ilceId: String
    ): List<PrayerTimeDto>
}

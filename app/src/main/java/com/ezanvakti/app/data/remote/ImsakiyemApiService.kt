package com.ezanvakti.app.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface ImsakiyemApiService {

    @GET("api/locations/countries")
    suspend fun getCountries(): ImsakiyemEnvelope<List<ImsakiyemCountryDto>>

    @GET("api/locations/states")
    suspend fun getStates(
        @Query("countryId") countryId: String
    ): ImsakiyemEnvelope<List<ImsakiyemStateDto>>

    @GET("api/locations/states/{stateId}")
    suspend fun getStateDetails(
        @Path("stateId") stateId: String
    ): ImsakiyemEnvelope<ImsakiyemStateDto>

    @GET("api/locations/districts")
    suspend fun getDistricts(
        @Query("stateId") stateId: String
    ): ImsakiyemEnvelope<List<ImsakiyemDistrictDto>>

    @GET("api/locations/districts/{districtId}")
    suspend fun getDistrictDetails(
        @Path("districtId") districtId: String
    ): ImsakiyemEnvelope<ImsakiyemDistrictDto>

    @GET("api/locations/search/districts")
    suspend fun searchDistricts(
        @Query("q") query: String
    ): ImsakiyemEnvelope<List<ImsakiyemDistrictDto>>

    @GET("api/locations/search/states")
    suspend fun searchStates(
        @Query("q") query: String
    ): ImsakiyemEnvelope<List<ImsakiyemStateDto>>

    @GET("api/prayer-times/{districtId}/yearly")
    suspend fun getYearlyPrayerTimes(
        @Path("districtId") districtId: String
    ): ImsakiyemEnvelope<List<ImsakiyemPrayerItemDto>>

    @GET("api/prayer-times/{districtId}/range")
    suspend fun getRangePrayerTimes(
        @Path("districtId") districtId: String,
        @Query("startDate") startDate: String,
        @Query("endDate") endDate: String
    ): ImsakiyemEnvelope<List<ImsakiyemPrayerItemDto>>
}

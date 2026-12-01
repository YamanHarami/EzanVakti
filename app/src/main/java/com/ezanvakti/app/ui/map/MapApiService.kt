package com.ezanvakti.app.ui.map

import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query
import retrofit2.http.Url

interface MapApiService {
    @GET("https://nominatim.openstreetmap.org/reverse?format=json")
    suspend fun reverseGeocode(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Header("User-Agent") userAgent: String = "EzanVakti-Android-App"
    ): NominatimResponse

    @GET
    suspend fun getNearbyMosques(
        @Url endpointUrl: String = "https://overpass-api.de/api/interpreter",
        @Query("data") data: String,
        @Header("User-Agent") userAgent: String = "EzanVakti-Android-App"
    ): OverpassResponse

    @GET
    suspend fun getRoute(
        @Url url: String,
        @Header("User-Agent") userAgent: String = "EzanVakti-Android-App",
        @Query("overview") overview: String = "full",
        @Query("geometries") geometries: String = "geojson"
    ): RouteResponse
}

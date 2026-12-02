package com.ezanvakti.app.ui.map

import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.Url

interface MapApiService {
    companion object {
        const val OSM_USER_AGENT = "EzanVakti/1.3 (https://github.com/YamanHarami/EzanVakti)"
    }

    @GET("https://nominatim.openstreetmap.org/reverse?format=json")
    suspend fun reverseGeocode(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Header("User-Agent") userAgent: String = OSM_USER_AGENT
    ): NominatimResponse

    @FormUrlEncoded
    @POST
    suspend fun getNearbyMosques(
        @Url endpointUrl: String = "https://overpass.private.coffee/api/interpreter",
        @Field("data") data: String,
        @Header("User-Agent") userAgent: String = OSM_USER_AGENT
    ): OverpassResponse

    @GET("https://nominatim.openstreetmap.org/search")
    suspend fun searchNominatimMosques(
        @Query("q") query: String = "[mosque]",
        @Query("format") format: String = "jsonv2",
        @Query("viewbox") viewbox: String,
        @Query("bounded") bounded: Int = 1,
        @Query("limit") limit: Int = 40,
        @Header("User-Agent") userAgent: String = OSM_USER_AGENT
    ): List<NominatimSearchItem>

    @GET
    suspend fun getRoute(
        @Url url: String,
        @Header("User-Agent") userAgent: String = OSM_USER_AGENT,
        @Query("overview") overview: String = "full",
        @Query("geometries") geometries: String = "geojson"
    ): RouteResponse
}

package com.ezanvakti.app.ui.map

import kotlinx.serialization.Serializable

@Serializable
data class NominatimResponse(
    val address: Address? = null,
    val display_name: String? = null
)

@Serializable
data class Address(
    val city: String? = null,
    val town: String? = null,
    val village: String? = null,
    val suburb: String? = null,
    val county: String? = null,
    val country: String? = null,
    val country_code: String? = null
) {
    fun getCityName(): String? = city ?: town ?: village ?: county
    fun getDistrictName(): String? = suburb ?: village ?: town
}

@Serializable
data class OverpassResponse(
    val elements: List<MapElement> = emptyList()
)

@Serializable
data class MapElement(
    val type: String,
    val id: Long,
    val lat: Double? = null,
    val lon: Double? = null,
    val center: Center? = null,
    val tags: Map<String, String>? = null,
    val distanceMetres: Double? = null
) {
    val latitude: Double get() = lat ?: center?.lat ?: 0.0
    val longitude: Double get() = lon ?: center?.lon ?: 0.0
    val hasValidCoordinates: Boolean get() = (lat != null || center != null) && !(latitude == 0.0 && longitude == 0.0)

    fun displayName(): String? {
        return tags?.get("name")
            ?: tags?.get("name:tr")
            ?: tags?.get("official_name")
            ?: tags?.get("alt_name")
    }

    fun formatDistance(): String {
        val dist = distanceMetres ?: return ""
        return if (dist < 1000) {
            "${dist.toInt()}m"
        } else {
            String.format("%.1fkm", dist / 1000.0)
        }
    }
}

@Serializable
data class Center(
    val lat: Double,
    val lon: Double
)

// OSRM Routing Models
@Serializable
data class RouteResponse(
    val routes: List<OSRMRoute> = emptyList()
)

@Serializable
data class OSRMRoute(
    val geometry: RouteGeometry? = null,
    val distance: Double = 0.0,
    val duration: Double = 0.0
)

@Serializable
data class RouteGeometry(
    val coordinates: List<List<Double>> = emptyList(), // [[lon, lat], ...]
    val type: String = ""
)

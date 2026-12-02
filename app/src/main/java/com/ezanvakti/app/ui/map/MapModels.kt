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
    val elements: List<MapElement> = emptyList(),
    val remark: String? = null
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

    fun isValidMosqueTag(): Boolean {
        val t = tags ?: return false
        if (t.containsKey("highway") || t.containsKey("shop") || t.containsKey("craft") || t.containsKey("office")) {
            return false
        }
        val religion = t["religion"]
        val isAmenityMosque = t["amenity"] == "mosque"
        val isBuildingMosque = t["building"] == "mosque"
        val isMuslimWorship = t["amenity"] == "place_of_worship" && religion == "muslim"
        val isMusalla = t["place_of_worship"] == "musalla" && (religion == null || religion == "muslim")
        val isMuslimPrayerRoom = t["amenity"] == "prayer_room" && religion == "muslim"
        return isAmenityMosque || isBuildingMosque || isMuslimWorship || isMusalla || isMuslimPrayerRoom
    }

    fun isPrayerRoom(): Boolean {
        val t = tags ?: return false
        if (t["place_of_worship"] == "musalla" || t["amenity"] == "prayer_room" || t["indoor"] == "room") {
            return true
        }
        val n = displayName()?.lowercase(java.util.Locale("tr", "TR")) ?: return false
        return n.contains("mescit") || n.contains("mescid") || n.contains("musalla")
    }

    fun floorLevel(): String? {
        return tags?.get("level")?.trim()?.takeIf { it.isNotEmpty() }
            ?: tags?.get("addr:floor")?.trim()?.takeIf { it.isNotEmpty() }
    }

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

// Nominatim Category Search Fallback Item (strictly verified against place_of_worship / mosque)
@Serializable
data class NominatimSearchItem(
    val place_id: Long? = null,
    val osm_id: Long? = null,
    val osm_type: String? = null,
    val lat: String? = null,
    val lon: String? = null,
    val category: String? = null,
    val type: String? = null,
    val name: String? = null,
    val display_name: String? = null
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

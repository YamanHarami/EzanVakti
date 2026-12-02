package com.ezanvakti.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Serializable
data class ImsakiyemEnvelope<T>(
    val success: Boolean = false,
    val code: Int? = null,
    val message: String? = null,
    val data: T? = null
)

@Serializable
data class ImsakiyemCountryDto(
    @SerialName("_id") val id: String,
    val name: String,
    @SerialName("name_en") val nameEn: String? = null,
    val timezone: String? = null
)

@Serializable
data class ImsakiyemStateDto(
    @SerialName("_id") val id: String,
    val name: String,
    @SerialName("name_en") val nameEn: String? = null,
    @SerialName("country_id") val countryId: JsonElement? = null,
    val timezone: String? = null
) {
    fun countryIdString(): String? = ImsakiyemJsonHelper.extractId(countryId)
}

@Serializable
data class ImsakiyemCoordinatesDto(
    val latitude: Double? = null,
    val longitude: Double? = null
)

@Serializable
data class ImsakiyemDistrictDto(
    @SerialName("_id") val id: String,
    val name: String,
    @SerialName("name_en") val nameEn: String? = null,
    @SerialName("state_id") val stateId: JsonElement? = null,
    @SerialName("country_id") val countryId: JsonElement? = null,
    val coordinates: ImsakiyemCoordinatesDto? = null,
    val timezone: String? = null,
    @SerialName("gmt_offset") val gmtOffset: String? = null
) {
    fun stateIdString(): String? = ImsakiyemJsonHelper.extractId(stateId)
    fun stateNameString(): String? = ImsakiyemJsonHelper.extractName(stateId)
    fun countryNameString(): String? = ImsakiyemJsonHelper.extractName(countryId)
}

@Serializable
data class ImsakiyemHijriDateDto(
    val day: Int? = null,
    val month: Int? = null,
    @SerialName("month_name") val monthName: String? = null,
    @SerialName("month_name_en") val monthNameEn: String? = null,
    val year: Int? = null,
    @SerialName("full_date") val fullDate: String? = null
)

@Serializable
data class ImsakiyemTimesDto(
    val imsak: String = "",
    val gunes: String = "",
    val ogle: String = "",
    val ikindi: String = "",
    val aksam: String = "",
    val yatsi: String = ""
)

@Serializable
data class ImsakiyemPrayerItemDto(
    @SerialName("district_id") val districtInfo: JsonElement? = null,
    val date: String = "",
    @SerialName("hijri_date") val hijriDate: ImsakiyemHijriDateDto? = null,
    val times: ImsakiyemTimesDto? = null
)

data class LocationSearchResult(
    val districtId: String,
    val districtName: String,
    val provinceName: String,
    val countryName: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val gmtOffset: String? = null
)

object ImsakiyemJsonHelper {
    private val isoFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val istanbulZone: ZoneId = ZoneId.of("Europe/Istanbul")

    fun extractId(element: JsonElement?): String? {
        return when (element) {
            is JsonPrimitive -> element.contentOrNull
            is JsonObject -> element["_id"]?.jsonPrimitive?.contentOrNull
            else -> null
        }
    }

    fun extractName(element: JsonElement?): String? {
        return (element as? JsonObject)?.get("name")?.jsonPrimitive?.contentOrNull
    }

    fun extractDistrictCoordinates(element: JsonElement?): Triple<Double, Double, String?>? {
        val obj = element as? JsonObject ?: return null
        val coords = obj["coordinates"] as? JsonObject ?: return null
        val lat = coords["latitude"]?.jsonPrimitive?.doubleOrNull ?: return null
        val lon = coords["longitude"]?.jsonPrimitive?.doubleOrNull ?: return null
        if (lat == 0.0 && lon == 0.0) return null
        val gmt = obj["gmt_offset"]?.jsonPrimitive?.contentOrNull
        return Triple(lat, lon, gmt)
    }

    /**
     * Safely parses ISO-8601 timestamps from imsakiyem API into YYYY-MM-DD without day-shift bugs.
     * Handles both '2026-01-01T00:00:00.000Z' and Istanbul-midnight '2025-12-31T21:00:00.000Z'.
     */
    fun parseIsoToLocalDateString(rawDate: String): String {
        val trimmed = rawDate.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.length == 10 && trimmed[4] == '-' && trimmed[7] == '-') {
            return trimmed
        }
        return try {
            val instant = Instant.parse(trimmed)
            instant.atZone(istanbulZone).toLocalDate().format(isoFormatter)
        } catch (_: Exception) {
            if (trimmed.length >= 10) trimmed.take(10) else ""
        }
    }
}

package com.ezanvakti.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CountryDto(
    @SerialName("UlkeAdi") val name: String,
    @SerialName("UlkeAdiEn") val nameEn: String,
    @SerialName("UlkeID") val id: String
)

@Serializable
data class CityDto(
    @SerialName("SehirAdi") val name: String,
    @SerialName("SehirAdiEn") val nameEn: String,
    @SerialName("SehirID") val id: String
)

@Serializable
data class DistrictDto(
    @SerialName("IlceAdi") val name: String,
    @SerialName("IlceAdiEn") val nameEn: String,
    @SerialName("IlceID") val id: String
)

@Serializable
data class PrayerTimeDto(
    @SerialName("Imsak") val imsak: String,
    @SerialName("Gunes") val gunes: String,
    @SerialName("Ogle") val ogle: String,
    @SerialName("Ikindi") val ikindi: String,
    @SerialName("Aksam") val aksam: String,
    @SerialName("Yatsi") val yatsi: String,
    @SerialName("MiladiTarihUzun") val dateFull: String,
    @SerialName("MiladiTarihUzunIso8601") val dateIso8601: String?,
    @SerialName("HicriTarihUzun") val hicriDate: String
)

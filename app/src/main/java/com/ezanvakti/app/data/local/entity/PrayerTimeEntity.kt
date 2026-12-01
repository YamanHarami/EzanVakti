package com.ezanvakti.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "prayer_times")
data class PrayerTimeEntity(
    @PrimaryKey val date: String, // Format: YYYY-MM-DD
    val imsak: String,
    val gunes: String,
    val ogle: String,
    val ikindi: String,
    val aksam: String,
    val yatsi: String,
    val hicriTarih: String,
    val city: String,
    val country: String = "Türkiye"
)

@Entity(tableName = "location_cities")
data class CityEntity(
    @PrimaryKey val id: String,
    val name: String,
    val countryId: String
)

@Entity(tableName = "location_districts")
data class DistrictEntity(
    @PrimaryKey val id: String,
    val name: String,
    val cityId: String
)

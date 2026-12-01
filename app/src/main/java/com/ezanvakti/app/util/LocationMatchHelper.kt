package com.ezanvakti.app.util

import android.content.Context
import android.location.Geocoder
import com.ezanvakti.app.data.remote.DistrictDto
import com.ezanvakti.app.domain.repository.PrayerRepository
import com.google.android.gms.location.LocationServices
import com.google.android.gms.tasks.Tasks
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocationMatchHelper @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: PrayerRepository
) {

    suspend fun resolveLocation(lat: Double, lon: Double): Triple<String?, String?, String?> = withContext(Dispatchers.IO) {
        try {
            val geocoder = Geocoder(context, Locale("tr", "TR"))
            val addresses = geocoder.getFromLocation(lat, lon, 1)
            val primary = addresses?.firstOrNull() ?: return@withContext Triple(null, null, null)
            
            val country = primary.countryName ?: "Türkiye"
            val city = primary.adminArea ?: primary.locality ?: ""
            val subAdmin = primary.subAdminArea
            val subLoc = primary.subLocality
            val district = if (subAdmin != null && subLoc != null && subAdmin != subLoc) {
                "$subAdmin ($subLoc)"
            } else {
                subAdmin ?: subLoc ?: ""
            }
            Triple(country, city, district)
        } catch (e: Exception) {
            Triple(null, null, null)
        }
    }

    suspend fun resolveCurrentLocation(): Triple<String?, String?, String?> = withContext(Dispatchers.IO) {
        try {
            val locationProvider = LocationServices.getFusedLocationProviderClient(context)
            val location = Tasks.await(locationProvider.lastLocation)
            
            if (location == null) return@withContext Triple(null, null, null)
            resolveLocation(location.latitude, location.longitude)
        } catch (e: Exception) {
            Triple(null, null, null)
        }
    }

    suspend fun matchLocation(country: String, city: String, district: String): DistrictDto? {
        return repository.resolveLocationHierarchically(country, city, district)
    }

    fun normalizeForComparison(text: String): String {
        return text.lowercase(Locale("tr", "TR"))
            .replace("ğ", "g")
            .replace("ü", "u")
            .replace("ş", "s")
            .replace("ș", "s")
            .replace("ı", "i")
            .replace("i̇", "i")
            .replace("ö", "o")
            .replace("ç", "c")
            .replace(" ", "")
            .trim()
    }
}

package com.ezanvakti.app.ui.map

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.osmdroid.util.GeoPoint
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

@Serializable
data class CachedMosqueData(
    val originLat: Double,
    val originLon: Double,
    val userLat: Double,
    val userLon: Double,
    val mosques: List<MapElement>,
    val savedAtEpochMs: Long
)

data class MapSessionSnapshot(
    val selectedMosqueId: Long? = null,
    val routePoints: List<GeoPoint> = emptyList(),
    val lastTargetLat: Double? = null,
    val lastTargetLon: Double? = null,
    val travelMode: String = "walking",
    val mapCenterLat: Double? = null,
    val mapCenterLon: Double? = null,
    val mapZoom: Double? = null,
    val lastLocationVerifiedEpochMs: Long = 0L
)

@Singleton
class MosqueCacheManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val CACHE_TTL_MS = 7L * 24 * 60 * 60 * 1000L // 7 days
        const val REUSE_RADIUS_METRES = 250.0
        const val SKIP_GPS_RECHECK_MS = 120_000L // 2 minutes
        private const val LEGACY_CACHE_FILE_NAME = "nearby_mosques_cache_v1.json"
        private const val CACHE_FILE_NAME = "nearby_mosques_cache_v2.json"
    }

    private val lock = Any()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private var diskLoaded = false
    private var cachedData: CachedMosqueData? = null
    private var lastKnownLocation: Pair<Double, Double>? = null
    private var sessionSnapshot = MapSessionSnapshot()

    fun getCachedMosqueData(nowMs: Long = System.currentTimeMillis()): CachedMosqueData? = synchronized(lock) {
        ensureDiskLoadedLocked(nowMs)
        val current = cachedData ?: return null
        if (abs(nowMs - current.savedAtEpochMs) > CACHE_TTL_MS) {
            cachedData = null
            return null
        }
        return current
    }

    fun getLastKnownLocation(nowMs: Long = System.currentTimeMillis()): Pair<Double, Double>? = synchronized(lock) {
        ensureDiskLoadedLocked(nowMs)
        return lastKnownLocation
    }

    fun updateLastKnownLocation(lat: Double, lon: Double, nowMs: Long = System.currentTimeMillis()) {
        synchronized(lock) {
            ensureDiskLoadedLocked(nowMs)
            lastKnownLocation = lat to lon
            cachedData = cachedData?.copy(userLat = lat, userLon = lon)
            sessionSnapshot = sessionSnapshot.copy(lastLocationVerifiedEpochMs = nowMs)
        }
    }

    suspend fun saveMosqueSearch(
        originLat: Double,
        originLon: Double,
        userLat: Double,
        userLon: Double,
        mosques: List<MapElement>,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val snapshotToWrite: CachedMosqueData? = synchronized(lock) {
            diskLoaded = true
            lastKnownLocation = userLat to userLon
            sessionSnapshot = sessionSnapshot.copy(lastLocationVerifiedEpochMs = nowMs)
            if (mosques.isNotEmpty()) {
                val entry = CachedMosqueData(
                    originLat = originLat,
                    originLon = originLon,
                    userLat = userLat,
                    userLon = userLon,
                    mosques = mosques,
                    savedAtEpochMs = nowMs
                )
                cachedData = entry
                entry
            } else {
                null
            }
        }

        if (snapshotToWrite != null) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(context.cacheDir, CACHE_FILE_NAME)
                    file.writeText(json.encodeToString(snapshotToWrite))
                }
            }
        }
    }

    fun getSessionSnapshot(): MapSessionSnapshot = synchronized(lock) {
        sessionSnapshot
    }

    fun updateSessionSnapshot(transform: (MapSessionSnapshot) -> MapSessionSnapshot) {
        synchronized(lock) {
            sessionSnapshot = transform(sessionSnapshot)
        }
    }

    fun isSessionLocationRecent(nowMs: Long = System.currentTimeMillis()): Boolean = synchronized(lock) {
        val lastCheck = sessionSnapshot.lastLocationVerifiedEpochMs
        lastCheck > 0L && abs(nowMs - lastCheck) < SKIP_GPS_RECHECK_MS
    }

    private fun ensureDiskLoadedLocked(nowMs: Long) {
        if (diskLoaded) return
        diskLoaded = true
        runCatching {
            val legacyFile = File(context.cacheDir, LEGACY_CACHE_FILE_NAME)
            if (legacyFile.exists()) {
                legacyFile.delete()
            }
            val file = File(context.cacheDir, CACHE_FILE_NAME)
            if (file.exists()) {
                val parsed = json.decodeFromString<CachedMosqueData>(file.readText())
                val validMosques = parsed.mosques.filter { it.isValidMosqueTag() }
                if (abs(nowMs - parsed.savedAtEpochMs) <= CACHE_TTL_MS && validMosques.isNotEmpty()) {
                    cachedData = parsed.copy(mosques = validMosques)
                    if (lastKnownLocation == null) {
                        lastKnownLocation = parsed.userLat to parsed.userLon
                    }
                } else {
                    file.delete()
                }
            }
        }
    }
}

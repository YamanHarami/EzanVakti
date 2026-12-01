package com.ezanvakti.app.ui.map

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezanvakti.app.util.LocationMatchHelper
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Tasks
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.osmdroid.util.GeoPoint
import java.util.Locale
import javax.inject.Inject

data class MapUiState(
    val selectedLat: Double? = null,
    val selectedLon: Double? = null,
    val selectedAddress: String? = null,
    val mosques: List<MapElement> = emptyList(),
    val selectedMosqueId: Long? = null,
    val isLoading: Boolean = false,
    val isSearchingMosques: Boolean = false,
    val isRouting: Boolean = false,
    val error: String? = null,
    val geocodedCountry: String? = null,
    val geocodedCity: String? = null,
    val geocodedDistrict: String? = null,
    val userLat: Double? = null,
    val userLon: Double? = null,
    val routePoints: List<GeoPoint> = emptyList(),
    val routeVersion: Int = 0,
    val travelMode: String = "walking" // "walking" or "driving"
)

@HiltViewModel
class MapViewModel @Inject constructor(
    private val apiService: MapApiService,
    private val locationMatchHelper: LocationMatchHelper,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapUiState())
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    private var isMosqueSearchEnabled = true
    private var mosqueSearchJob: Job? = null
    private var routeJob: Job? = null

    private val overpassMirrors = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://lz4.overpass-api.de/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter"
    )

    fun setMosqueSearchEnabled(enabled: Boolean) {
        isMosqueSearchEnabled = enabled
    }

    fun selectMosque(mosqueId: Long) {
        _uiState.update { it.copy(selectedMosqueId = mosqueId) }
    }

    fun onLocationSelected(lat: Double, lon: Double, triggerMosqueSearch: Boolean = isMosqueSearchEnabled) {
        _uiState.update { it.copy(selectedLat = lat, selectedLon = lon, isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                val result = locationMatchHelper.resolveLocation(lat, lon)
                val (country, city, district) = result

                _uiState.update {
                    it.copy(
                        selectedAddress = if (!city.isNullOrBlank()) "$city / ${district ?: ""}".trimEnd(' ', '/') else "Seçili Konum",
                        geocodedCountry = country,
                        geocodedCity = city,
                        geocodedDistrict = district,
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Adres bilgisi alınamadı: ${e.message}", isLoading = false) }
            }
        }
        if (triggerMosqueSearch) {
            fetchNearbyMosques(lat, lon)
        }
    }

    fun searchMosquesAt(lat: Double, lon: Double) {
        // If user never got GPS fix, treat searched center as fallback start point for routing
        if (_uiState.value.userLat == null || _uiState.value.userLon == null) {
            _uiState.update { it.copy(selectedLat = lat, selectedLon = lon) }
        }
        fetchNearbyMosques(lat, lon)
    }

    @SuppressLint("MissingPermission")
    fun findMe() {
        val hasFine = ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) {
            _uiState.update { it.copy(error = "Konum izni verilmedi. Lütfen konum iznini onaylayın.", isLoading = false) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val locationProvider = LocationServices.getFusedLocationProviderClient(context)

                // 1. Try quick cached location first so UI responds immediately if available
                val cachedLocation = withContext(Dispatchers.IO) {
                    try {
                        withTimeoutOrNull(2000L) { Tasks.await(locationProvider.lastLocation) }
                    } catch (_: Exception) {
                        null
                    }
                }

                if (cachedLocation != null) {
                    _uiState.update {
                        it.copy(
                            userLat = cachedLocation.latitude,
                            userLon = cachedLocation.longitude,
                            isLoading = false
                        )
                    }
                    onLocationSelected(cachedLocation.latitude, cachedLocation.longitude)
                }

                // 2. Request fresh live GPS fix (crucial when lastLocation is null or stale)
                val priority = if (hasFine) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY
                val freshLocation = withContext(Dispatchers.IO) {
                    val tokenSource = CancellationTokenSource()
                    try {
                        withTimeoutOrNull(10000L) {
                            Tasks.await(locationProvider.getCurrentLocation(priority, tokenSource.token))
                        }
                    } catch (_: Exception) {
                        tokenSource.cancel()
                        null
                    }
                }

                if (freshLocation != null) {
                    val movedSignificantly = cachedLocation == null ||
                        calculateDistance(cachedLocation.latitude, cachedLocation.longitude, freshLocation.latitude, freshLocation.longitude) > 75.0
                    _uiState.update {
                        it.copy(
                            userLat = freshLocation.latitude,
                            userLon = freshLocation.longitude,
                            isLoading = false
                        )
                    }
                    if (movedSignificantly) {
                        onLocationSelected(freshLocation.latitude, freshLocation.longitude)
                    }
                } else if (cachedLocation == null) {
                    _uiState.update {
                        it.copy(
                            error = "Konum alınamadı. Telefonunuzun GPS/Konum servisinin açık olduğundan emin olun.",
                            isLoading = false
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Konum hatası: ${e.message}", isLoading = false) }
            }
        }
    }

    private var lastTargetLat: Double? = null
    private var lastTargetLon: Double? = null

    fun setTravelMode(mode: String) {
        if (_uiState.value.travelMode != mode) {
            _uiState.update { it.copy(travelMode = mode) }
            lastTargetLat?.let { lat ->
                lastTargetLon?.let { lon ->
                    fetchRoute(lat, lon)
                }
            }
        }
    }

    fun fetchRoute(targetLat: Double, targetLon: Double) {
        val state = _uiState.value
        val startLat = state.userLat ?: state.selectedLat
        val startLon = state.userLon ?: state.selectedLon

        if (startLat == null || startLon == null) {
            _uiState.update {
                it.copy(error = "Başlangıç konumu bulunamadı. Sağ üstteki Konumumu Bul butonuna dokunun.")
            }
            return
        }

        lastTargetLat = targetLat
        lastTargetLon = targetLon
        val mode = state.travelMode

        routeJob?.cancel()
        routeJob = viewModelScope.launch {
            _uiState.update { it.copy(isRouting = true, error = null) }

            val coordPair = String.format(
                Locale.US,
                "%.6f,%.6f;%.6f,%.6f",
                startLon,
                startLat,
                targetLon,
                targetLat
            )

            // Primary: OpenStreetMap.de dedicated foot/car routers -> Fallback: Project OSRM global router
            val candidateUrls = if (mode == "walking") {
                listOf(
                    "https://routing.openstreetmap.de/routed-foot/route/v1/foot/$coordPair",
                    "https://router.project-osrm.org/route/v1/foot/$coordPair"
                )
            } else {
                listOf(
                    "https://routing.openstreetmap.de/routed-car/route/v1/car/$coordPair",
                    "https://router.project-osrm.org/route/v1/driving/$coordPair"
                )
            }

            var drawnPoints: List<GeoPoint>? = null
            var lastException: Exception? = null

            for (url in candidateUrls) {
                try {
                    val response = apiService.getRoute(url = url)
                    val coords = response.routes.firstOrNull()?.geometry?.coordinates
                    if (!coords.isNullOrEmpty()) {
                        drawnPoints = coords.mapNotNull { pair ->
                            if (pair.size >= 2) GeoPoint(pair[1], pair[0]) else null
                        }
                        if (drawnPoints.size >= 2) break
                    }
                } catch (e: Exception) {
                    lastException = e
                }
            }

            if (!drawnPoints.isNullOrEmpty()) {
                _uiState.update {
                    it.copy(
                        routePoints = drawnPoints,
                        routeVersion = it.routeVersion + 1,
                        isRouting = false,
                        error = null
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isRouting = false,
                        error = "Rota oluşturulamadı. Lütfen internet bağlantınızı kontrol edip tekrar deneyin.${lastException?.message?.let { m -> " ($m)" } ?: ""}"
                    )
                }
            }
        }
    }

    fun fetchNearbyMosques(lat: Double, lon: Double) {
        mosqueSearchJob?.cancel()
        mosqueSearchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearchingMosques = true, error = null) }

            // Try 3km radius first; if rural/suburban area returns 0 mosques, expand automatically to 6km
            val firstPass = queryMosquesWithFallbackMirrors(lat, lon, radiusMetres = 3000)
            val finalResult = if (firstPass.isSuccess && firstPass.getOrNull().isNullOrEmpty()) {
                queryMosquesWithFallbackMirrors(lat, lon, radiusMetres = 6000)
            } else {
                firstPass
            }

            finalResult.fold(
                onSuccess = { elements ->
                    val deduplicated = deduplicateMosques(elements, lat, lon)
                    _uiState.update {
                        it.copy(
                            mosques = deduplicated,
                            selectedMosqueId = deduplicated.firstOrNull()?.id,
                            isSearchingMosques = false,
                            error = if (deduplicated.isEmpty()) "Yakın çevrede (6 km) kayıtlı cami bulunamadı." else null
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSearchingMosques = false,
                            error = "Camiler yüklenemedi. Lütfen tekrar deneyin (${err.localizedMessage ?: "Sunucu yoğun"})."
                        )
                    }
                }
            )
        }
    }

    private suspend fun queryMosquesWithFallbackMirrors(
        lat: Double,
        lon: Double,
        radiusMetres: Int
    ): Result<List<MapElement>> {
        val coordStr = String.format(Locale.US, "%d,%.6f,%.6f", radiusMetres, lat, lon)
        // Unified 'nwr' covers node, way, AND relation (large mosque complexes) in half the query statements
        val query = "[out:json][timeout:25];(" +
            "nwr[\"amenity\"=\"mosque\"](around:$coordStr);" +
            "nwr[\"amenity\"=\"place_of_worship\"][\"religion\"=\"muslim\"](around:$coordStr);" +
            "nwr[\"building\"=\"mosque\"](around:$coordStr);" +
            ");out center;"

        var lastError: Exception? = null
        for (mirrorUrl in overpassMirrors) {
            try {
                val response = apiService.getNearbyMosques(endpointUrl = mirrorUrl, data = query)
                return Result.success(response.elements)
            } catch (e: Exception) {
                lastError = e
            }
        }
        return Result.failure(lastError ?: Exception("Overpass sunucularına ulaşılamadı"))
    }

    private fun deduplicateMosques(rawElements: List<MapElement>, originLat: Double, originLon: Double): List<MapElement> {
        val valid = rawElements
            .filter { it.hasValidCoordinates }
            .map { el ->
                el.copy(distanceMetres = calculateDistance(originLat, originLon, el.latitude, el.longitude))
            }
            // Prefer named entries first when deduplicating overlapping node + building way
            .sortedWith(
                compareByDescending<MapElement> { !it.displayName().isNullOrBlank() }
                    .thenBy { it.distanceMetres ?: Double.MAX_VALUE }
            )

        val unique = mutableListOf<MapElement>()
        for (candidate in valid) {
            val isDuplicate = unique.any { existing ->
                val closeBy = calculateDistance(existing.latitude, existing.longitude, candidate.latitude, candidate.longitude) < 30.0
                val sameName = !existing.displayName().isNullOrBlank() &&
                    existing.displayName().equals(candidate.displayName(), ignoreCase = true) &&
                    calculateDistance(existing.latitude, existing.longitude, candidate.latitude, candidate.longitude) < 100.0
                closeBy || sameName
            }
            if (!isDuplicate) {
                unique.add(candidate)
            }
        }

        return unique.sortedBy { it.distanceMetres ?: Double.MAX_VALUE }
    }

    private fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val results = FloatArray(1)
        android.location.Location.distanceBetween(lat1, lon1, lat2, lon2, results)
        return results[0].toDouble()
    }
}

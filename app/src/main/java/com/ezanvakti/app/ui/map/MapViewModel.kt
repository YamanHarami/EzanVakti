package com.ezanvakti.app.ui.map

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezanvakti.app.util.LocationMatchHelper
import com.ezanvakti.app.util.PreferencesManager
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Tasks
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.osmdroid.util.GeoPoint
import java.util.Locale
import java.util.concurrent.TimeoutException
import javax.inject.Inject
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object MapGeoUtils {
    const val MAX_DISPLAYED_MOSQUES = 40
    private const val EARTH_RADIUS_METRES = 6_371_000.0

    fun calculateDistanceMetres(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)
        val sinDLat = sin(dLat / 2.0)
        val sinDLon = sin(dLon / 2.0)
        val a = sinDLat * sinDLat + cos(rLat1) * cos(rLat2) * sinDLon * sinDLon
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return EARTH_RADIUS_METRES * c
    }

    fun buildBoundingBox(lat: Double, lon: Double, radiusMetres: Int): DoubleArray {
        val latDelta = radiusMetres / 111_320.0
        val cosLat = cos(Math.toRadians(lat)).coerceAtLeast(0.1)
        val lonDelta = radiusMetres / (111_320.0 * cosLat)

        val south = (lat - latDelta).coerceIn(-89.9, 89.9)
        val north = (lat + latDelta).coerceIn(-89.9, 89.9)
        val west = (lon - lonDelta).coerceIn(-180.0, 180.0)
        val east = (lon + lonDelta).coerceIn(-180.0, 180.0)
        return doubleArrayOf(south, west, north, east)
    }

    fun buildOverpassMosqueQuery(lat: Double, lon: Double, radiusMetres: Int): String {
        val (south, west, north, east) = buildBoundingBox(lat, lon, radiusMetres)
        val bbox = String.format(Locale.US, "%.5f,%.5f,%.5f,%.5f", south, west, north, east)
        // Global [bbox:...] + [timeout:12] + 'out center qt;' covers mosques and indoor/neighborhood mescits (musallas)
        return "[out:json][timeout:12][bbox:$bbox];(" +
            "nwr[\"amenity\"=\"place_of_worship\"][\"religion\"=\"muslim\"];" +
            "nwr[\"amenity\"=\"mosque\"];" +
            "nwr[\"building\"=\"mosque\"];" +
            "nwr[\"place_of_worship\"=\"musalla\"];" +
            "nwr[\"amenity\"=\"prayer_room\"][\"religion\"=\"muslim\"];" +
            ");out center qt;"
    }

    fun deduplicateAndRankMosques(
        rawElements: List<MapElement>,
        originLat: Double,
        originLon: Double,
        maxCount: Int = MAX_DISPLAYED_MOSQUES
    ): List<MapElement> {
        val valid = rawElements
            .filter { it.hasValidCoordinates && it.isValidMosqueTag() }
            .map { el ->
                el.copy(distanceMetres = calculateDistanceMetres(originLat, originLon, el.latitude, el.longitude))
            }
            .sortedWith(
                compareByDescending<MapElement> { !it.displayName().isNullOrBlank() }
                    .thenBy { it.distanceMetres ?: Double.MAX_VALUE }
            )

        val unique = mutableListOf<MapElement>()
        for (candidate in valid) {
            val isDuplicate = unique.any { existing ->
                val differentFloors = existing.floorLevel() != null &&
                    candidate.floorLevel() != null &&
                    existing.floorLevel() != candidate.floorLevel()
                if (differentFloors) return@any false

                val dist = calculateDistanceMetres(existing.latitude, existing.longitude, candidate.latitude, candidate.longitude)
                val closeBy = dist < 35.0
                val sameName = !existing.displayName().isNullOrBlank() &&
                    existing.displayName().equals(candidate.displayName(), ignoreCase = true) &&
                    dist < 100.0
                closeBy || sameName
            }
            if (!isDuplicate) {
                unique.add(candidate)
            }
        }

        return unique
            .sortedBy { it.distanceMetres ?: Double.MAX_VALUE }
            .take(maxCount)
    }

    fun recalculateDistances(mosques: List<MapElement>, userLat: Double, userLon: Double): List<MapElement> {
        return mosques
            .map { el ->
                el.copy(distanceMetres = calculateDistanceMetres(userLat, userLon, el.latitude, el.longitude))
            }
            .sortedBy { it.distanceMetres ?: Double.MAX_VALUE }
    }

    suspend fun <T> executeHedged(
        candidates: List<String>,
        staggerDelayMs: Long,
        perAttemptTimeoutMs: Long,
        request: suspend (String) -> T
    ): Result<T> = coroutineScope {
        if (candidates.isEmpty()) {
            return@coroutineScope Result.failure(IllegalArgumentException("Sunucu listesi boş"))
        }

        val outcomeChannel = Channel<Result<T>>(Channel.UNLIMITED)
        val earlyFailureSignal = Channel<Unit>(Channel.CONFLATED)
        val hedgeJob = Job(coroutineContext[Job])

        launch(hedgeJob) {
            for ((index, url) in candidates.withIndex()) {
                launch {
                    val result = try {
                        val response = withTimeout(perAttemptTimeoutMs) {
                            request(url)
                        }
                        Result.success(response)
                    } catch (c: CancellationException) {
                        if (!hedgeJob.isActive) throw c
                        Result.failure(TimeoutException("Sunucu zaman aşımı"))
                    } catch (e: Exception) {
                        Result.failure(e)
                    }

                    if (result.isFailure) {
                        earlyFailureSignal.trySend(Unit)
                    }
                    outcomeChannel.send(result)
                }

                if (index < candidates.lastIndex) {
                    withTimeoutOrNull(staggerDelayMs) {
                        earlyFailureSignal.receive()
                    }
                }
            }
        }

        var lastError: Throwable? = null
        repeat(candidates.size) {
            val res = outcomeChannel.receive()
            if (res.isSuccess) {
                hedgeJob.cancel()
                outcomeChannel.close()
                earlyFailureSignal.close()
                return@coroutineScope res
            } else {
                lastError = res.exceptionOrNull()
            }
        }

        hedgeJob.cancel()
        outcomeChannel.close()
        earlyFailureSignal.close()
        Result.failure(lastError ?: Exception("Sunuculara ulaşılamadı"))
    }
}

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
    val cameraMoveVersion: Int = 0,
    val travelMode: String = "walking" // "walking" or "driving"
)

@HiltViewModel
class MapViewModel @Inject constructor(
    private val apiService: MapApiService,
    private val locationMatchHelper: LocationMatchHelper,
    private val mosqueCacheManager: MosqueCacheManager,
    private val preferencesManager: PreferencesManager,
    savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private var isMosqueSearchEnabled: Boolean = savedStateHandle.get<String>("autoFind") == "true"
    private var mosqueSearchJob: Job? = null
    private var routeJob: Job? = null
    private var lastTargetLat: Double? = null
    private var lastTargetLon: Double? = null

    // Strictly distinct Overpass server operators (no alias collisions that trigger per-IP 429 bans)
    private val overpassMirrors = listOf(
        "https://overpass.private.coffee/api/interpreter",
        "https://overpass-api.de/api/interpreter",
        "https://maps.mail.ru/osm/tools/overpass/api/interpreter"
    )

    private val _uiState = MutableStateFlow(buildInitialState())
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    private fun buildInitialState(): MapUiState {
        if (!isMosqueSearchEnabled) {
            return MapUiState()
        }
        val cached = mosqueCacheManager.getCachedMosqueData()
        val session = mosqueCacheManager.getSessionSnapshot()
        lastTargetLat = session.lastTargetLat
        lastTargetLon = session.lastTargetLon

        if (cached != null && cached.mosques.isNotEmpty()) {
            val ranked = MapGeoUtils.recalculateDistances(cached.mosques, cached.userLat, cached.userLon)
            val validSelectedId = session.selectedMosqueId?.takeIf { id -> ranked.any { it.id == id } }
                ?: ranked.firstOrNull()?.id
            return MapUiState(
                mosques = ranked,
                selectedMosqueId = validSelectedId,
                userLat = cached.userLat,
                userLon = cached.userLon,
                selectedLat = cached.userLat,
                selectedLon = cached.userLon,
                routePoints = session.routePoints,
                travelMode = session.travelMode
            )
        }

        val lastLoc = mosqueCacheManager.getLastKnownLocation()
        return MapUiState(
            userLat = lastLoc?.first,
            userLon = lastLoc?.second,
            travelMode = session.travelMode
        )
    }

    fun getInitialCameraState(autoFind: Boolean): Triple<Double, Double, Double> {
        if (autoFind) {
            val session = mosqueCacheManager.getSessionSnapshot()
            if (session.mapCenterLat != null && session.mapCenterLon != null) {
                return Triple(session.mapCenterLat, session.mapCenterLon, session.mapZoom ?: 15.5)
            }
            val state = _uiState.value
            if (state.userLat != null && state.userLon != null) {
                return Triple(state.userLat, state.userLon, 15.5)
            }
        }
        val lastLoc = mosqueCacheManager.getLastKnownLocation()
            ?: preferencesManager.getCachedDistrictCoordinates()
        if (lastLoc != null) {
            return Triple(lastLoc.first, lastLoc.second, if (autoFind) 15.5 else 15.0)
        }
        return Triple(41.0082, 28.9784, 15.0)
    }

    fun saveMapViewport(lat: Double, lon: Double, zoom: Double) {
        if (isMosqueSearchEnabled) {
            mosqueCacheManager.updateSessionSnapshot {
                it.copy(mapCenterLat = lat, mapCenterLon = lon, mapZoom = zoom)
            }
        }
    }

    fun setMosqueSearchEnabled(enabled: Boolean) {
        isMosqueSearchEnabled = enabled
    }

    fun onScreenStarted(autoFind: Boolean) {
        isMosqueSearchEnabled = autoFind
        if (autoFind && _uiState.value.mosques.isNotEmpty() && mosqueCacheManager.isSessionLocationRecent()) {
            // Instant reopen: cached mosques & user location were verified < 2 minutes ago
            return
        }
        findMe(forceLocationRefresh = false)
    }

    fun selectMosque(mosqueId: Long) {
        _uiState.update { it.copy(selectedMosqueId = mosqueId) }
        mosqueCacheManager.updateSessionSnapshot { it.copy(selectedMosqueId = mosqueId) }
    }

    fun onLocationSelected(lat: Double, lon: Double, triggerMosqueSearch: Boolean = isMosqueSearchEnabled) {
        mosqueCacheManager.updateLastKnownLocation(lat, lon)

        if (isMosqueSearchEnabled) {
            // In mosque discovery mode, skip unnecessary reverse-Geocoder call
            _uiState.update { it.copy(selectedLat = lat, selectedLon = lon, isLoading = false, error = null) }
            if (triggerMosqueSearch) {
                fetchNearbyMosques(lat, lon, forceNetwork = true)
            }
            return
        }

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
    }

    fun searchMosquesAt(lat: Double, lon: Double) {
        if (_uiState.value.userLat == null || _uiState.value.userLon == null) {
            _uiState.update { it.copy(selectedLat = lat, selectedLon = lon) }
        }
        fetchNearbyMosques(lat, lon, forceNetwork = true)
    }

    @SuppressLint("MissingPermission")
    fun findMe(forceLocationRefresh: Boolean = true) {
        val hasFine = ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) {
            _uiState.update { it.copy(error = "Konum izni verilmedi. Lütfen konum iznini onaylayın.", isLoading = false) }
            return
        }

        viewModelScope.launch {
            val hadMosquesVisible = isMosqueSearchEnabled && _uiState.value.mosques.isNotEmpty()
            if (!hadMosquesVisible || forceLocationRefresh) {
                _uiState.update { it.copy(isLoading = true, error = null) }
            }

            try {
                val locationProvider = LocationServices.getFusedLocationProviderClient(context)
                val location = acquireFastLocation(locationProvider, hasFine, forceFresh = forceLocationRefresh)

                if (location != null) {
                    val lat = location.latitude
                    val lon = location.longitude
                    mosqueCacheManager.updateLastKnownLocation(lat, lon)

                    if (!isMosqueSearchEnabled) {
                        _uiState.update {
                            it.copy(
                                userLat = lat,
                                userLon = lon,
                                cameraMoveVersion = it.cameraMoveVersion + 1
                            )
                        }
                        onLocationSelected(lat, lon, triggerMosqueSearch = false)
                    } else {
                        val cached = mosqueCacheManager.getCachedMosqueData()
                        val withinCachedArea = cached != null &&
                            cached.mosques.isNotEmpty() &&
                            MapGeoUtils.calculateDistanceMetres(cached.originLat, cached.originLon, lat, lon) <= MosqueCacheManager.REUSE_RADIUS_METRES

                        if (withinCachedArea && cached != null) {
                            val updatedMosques = MapGeoUtils.recalculateDistances(cached.mosques, lat, lon)
                            _uiState.update {
                                it.copy(
                                    userLat = lat,
                                    userLon = lon,
                                    selectedLat = lat,
                                    selectedLon = lon,
                                    mosques = updatedMosques,
                                    selectedMosqueId = it.selectedMosqueId ?: updatedMosques.firstOrNull()?.id,
                                    cameraMoveVersion = if (forceLocationRefresh || !hadMosquesVisible) it.cameraMoveVersion + 1 else it.cameraMoveVersion,
                                    isLoading = false,
                                    error = null
                                )
                            }
                        } else {
                            _uiState.update {
                                it.copy(
                                    userLat = lat,
                                    userLon = lon,
                                    selectedLat = lat,
                                    selectedLon = lon,
                                    cameraMoveVersion = it.cameraMoveVersion + 1,
                                    isLoading = false,
                                    error = null
                                )
                            }
                            fetchNearbyMosques(lat, lon, forceNetwork = true)
                        }
                    }
                } else if (!hadMosquesVisible) {
                    _uiState.update {
                        it.copy(
                            error = "Konum alınamadı. Telefonunuzun GPS/Konum servisinin açık olduğundan emin olun.",
                            isLoading = false
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Konum hatası: ${e.message}", isLoading = false) }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun acquireFastLocation(
        locationProvider: FusedLocationProviderClient,
        hasFine: Boolean,
        forceFresh: Boolean
    ): Location? = withContext(Dispatchers.IO) {
        val lastKnown = try {
            withTimeoutOrNull(800L) { Tasks.await(locationProvider.lastLocation) }
        } catch (_: Exception) {
            null
        }

        if (!forceFresh && lastKnown != null) {
            val ageMs = (SystemClock.elapsedRealtimeNanos() - lastKnown.elapsedRealtimeNanos) / 1_000_000L
            if (ageMs in 0..300_000L && (!lastKnown.hasAccuracy() || lastKnown.accuracy <= 300f)) {
                return@withContext lastKnown
            }
        }

        // Race fast Wi-Fi/Cell fix (~200ms indoors) against GPS fix so indoor users never block 10s
        val fresh = coroutineScope {
            val resultChannel = Channel<Location?>(Channel.UNLIMITED)
            val tokenBalanced = CancellationTokenSource()
            val tokenFine = CancellationTokenSource()
            val raceJob = Job(coroutineContext[Job])
            val workerCount = if (hasFine) 2 else 1

            launch(raceJob) {
                val loc = try {
                    withTimeoutOrNull(5000L) {
                        Tasks.await(locationProvider.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, tokenBalanced.token))
                    }
                } catch (_: Exception) {
                    null
                }
                resultChannel.send(loc)
            }

            if (hasFine) {
                launch(raceJob) {
                    val loc = try {
                        withTimeoutOrNull(5500L) {
                            Tasks.await(locationProvider.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenFine.token))
                        }
                    } catch (_: Exception) {
                        null
                    }
                    resultChannel.send(loc)
                }
            }

            var winner: Location? = null
            repeat(workerCount) {
                val candidate = resultChannel.receive()
                if (candidate != null) {
                    winner = candidate
                    tokenBalanced.cancel()
                    tokenFine.cancel()
                    raceJob.cancel()
                    resultChannel.close()
                    return@coroutineScope winner
                }
            }

            tokenBalanced.cancel()
            tokenFine.cancel()
            raceJob.cancel()
            resultChannel.close()
            winner
        }

        fresh ?: lastKnown
    }

    fun setTravelMode(mode: String) {
        if (_uiState.value.travelMode != mode) {
            _uiState.update { it.copy(travelMode = mode) }
            mosqueCacheManager.updateSessionSnapshot { it.copy(travelMode = mode) }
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

            val routeResult = MapGeoUtils.executeHedged(
                candidates = candidateUrls,
                staggerDelayMs = 1500L,
                perAttemptTimeoutMs = 7500L
            ) { url ->
                val response = apiService.getRoute(url = url)
                val coords = response.routes.firstOrNull()?.geometry?.coordinates
                val points = coords?.mapNotNull { pair ->
                    if (pair.size >= 2) GeoPoint(pair[1], pair[0]) else null
                }
                if (points == null || points.size < 2) {
                    throw IllegalStateException("Geçerli rota noktası dönmedi")
                }
                points
            }

            routeResult.fold(
                onSuccess = { drawnPoints ->
                    mosqueCacheManager.updateSessionSnapshot {
                        it.copy(
                            routePoints = drawnPoints,
                            lastTargetLat = targetLat,
                            lastTargetLon = targetLon,
                            travelMode = mode
                        )
                    }
                    _uiState.update {
                        it.copy(
                            routePoints = drawnPoints,
                            routeVersion = it.routeVersion + 1,
                            isRouting = false,
                            error = null
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isRouting = false,
                            error = "Rota oluşturulamadı. Lütfen internet bağlantınızı kontrol edip tekrar deneyin.${err.message?.let { m -> " ($m)" } ?: ""}"
                        )
                    }
                }
            )
        }
    }

    fun fetchNearbyMosques(lat: Double, lon: Double, forceNetwork: Boolean = false) {
        if (!forceNetwork) {
            val cached = mosqueCacheManager.getCachedMosqueData()
            if (cached != null &&
                cached.mosques.isNotEmpty() &&
                MapGeoUtils.calculateDistanceMetres(cached.originLat, cached.originLon, lat, lon) <= MosqueCacheManager.REUSE_RADIUS_METRES
            ) {
                val ranked = MapGeoUtils.recalculateDistances(cached.mosques, lat, lon)
                _uiState.update {
                    it.copy(
                        mosques = ranked,
                        selectedMosqueId = it.selectedMosqueId?.takeIf { id -> ranked.any { m -> m.id == id } } ?: ranked.firstOrNull()?.id,
                        isSearchingMosques = false,
                        error = null
                    )
                }
                return
            }
        }

        mosqueSearchJob?.cancel()
        mosqueSearchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearchingMosques = true, error = null) }

            // Fast 2km bounding-box query first; automatically expand to 6km if rural area returns 0 mosques
            val firstPass = queryMosquesHedged(lat, lon, radiusMetres = 2000)
            val overpassResult = if (firstPass.isSuccess && firstPass.getOrNull().isNullOrEmpty()) {
                queryMosquesHedged(lat, lon, radiusMetres = 6000)
            } else {
                firstPass
            }

            // Secondary category-verified fallback: Nominatim [mosque] (never matches streets or shops)
            val finalResult = if (overpassResult.isFailure) {
                val nominatimFallback = queryNominatimCategoryFallback(lat, lon, radiusMetres = 2500)
                if (nominatimFallback.isSuccess) nominatimFallback else overpassResult
            } else {
                overpassResult
            }

            finalResult.fold(
                onSuccess = { elements ->
                    val uLat = _uiState.value.userLat ?: lat
                    val uLon = _uiState.value.userLon ?: lon
                    val deduplicated = MapGeoUtils.deduplicateAndRankMosques(elements, uLat, uLon)
                    val previousSelectedId = _uiState.value.selectedMosqueId
                    val stillContainsSelected = previousSelectedId != null && deduplicated.any { it.id == previousSelectedId }
                    val nextSelectedId = if (stillContainsSelected) previousSelectedId else deduplicated.firstOrNull()?.id

                    mosqueCacheManager.saveMosqueSearch(
                        originLat = lat,
                        originLon = lon,
                        userLat = uLat,
                        userLon = uLon,
                        mosques = deduplicated
                    )
                    mosqueCacheManager.updateSessionSnapshot { snap ->
                        if (stillContainsSelected) {
                            snap.copy(selectedMosqueId = nextSelectedId)
                        } else {
                            snap.copy(
                                selectedMosqueId = nextSelectedId,
                                routePoints = emptyList(),
                                lastTargetLat = null,
                                lastTargetLon = null
                            )
                        }
                    }

                    if (!stillContainsSelected) {
                        lastTargetLat = null
                        lastTargetLon = null
                    }

                    _uiState.update {
                        it.copy(
                            mosques = deduplicated,
                            selectedMosqueId = nextSelectedId,
                            routePoints = if (stillContainsSelected) it.routePoints else emptyList(),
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

    private suspend fun queryMosquesHedged(
        lat: Double,
        lon: Double,
        radiusMetres: Int
    ): Result<List<MapElement>> {
        val query = MapGeoUtils.buildOverpassMosqueQuery(lat, lon, radiusMetres)
        return MapGeoUtils.executeHedged(
            candidates = overpassMirrors,
            staggerDelayMs = 4000L,
            perAttemptTimeoutMs = 13000L
        ) { mirrorUrl ->
            val response = apiService.getNearbyMosques(endpointUrl = mirrorUrl, data = query)
            if (response.elements.isEmpty() && !response.remark.isNullOrBlank()) {
                throw java.io.IOException("Overpass sunucu yoğunluğu: ${response.remark}")
            }
            response.elements
        }
    }

    private suspend fun queryNominatimCategoryFallback(
        lat: Double,
        lon: Double,
        radiusMetres: Int
    ): Result<List<MapElement>> = runCatching {
        val (south, west, north, east) = MapGeoUtils.buildBoundingBox(lat, lon, radiusMetres)
        val viewbox = String.format(Locale.US, "%.5f,%.5f,%.5f,%.5f", west, north, east, south)
        val items = apiService.searchNominatimMosques(viewbox = viewbox)
        val verified = items.mapIndexedNotNull { idx, item ->
            val isVerifiedMosque =
                (item.category == "amenity" && (item.type == "place_of_worship" || item.type == "mosque")) ||
                    (item.category == "building" && item.type == "mosque")
            if (!isVerifiedMosque) return@mapIndexedNotNull null
            val iLat = item.lat?.toDoubleOrNull() ?: return@mapIndexedNotNull null
            val iLon = item.lon?.toDoubleOrNull() ?: return@mapIndexedNotNull null
            val tags = buildMap {
                put("amenity", "mosque")
                put("religion", "muslim")
                item.name?.takeIf { it.isNotBlank() }?.let { put("name", it) }
            }
            MapElement(
                type = item.osm_type ?: "node",
                id = item.osm_id ?: item.place_id ?: (900_000_000L + idx),
                lat = iLat,
                lon = iLon,
                tags = tags
            )
        }
        if (verified.isEmpty()) {
            throw IllegalStateException("Yedek sunucudan doğrulanmış cami kaydı alınamadı")
        }
        verified
    }
}

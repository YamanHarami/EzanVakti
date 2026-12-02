package com.ezanvakti.app.ui

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.GeomagneticField
import android.location.Location
import android.os.Vibrator
import android.os.VibrationEffect
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezanvakti.app.util.PreferencesManager
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.*

data class QiblaUiState(
    val compassDegree: Float = 0f,
    val qiblaDegree: Float = 0f,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val currentCity: String = "",
    val isLocationBased: Boolean = false,
    val isAligned: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class QiblaViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesManager: PreferencesManager
) : ViewModel(), SensorEventListener {

    private val _uiState = MutableStateFlow(QiblaUiState())
    val uiState = _uiState.asStateFlow()

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private val rotationMatrix = FloatArray(9)
    private val orientation = FloatArray(3)

    private var fusedLocationClient: FusedLocationProviderClient = 
        LocationServices.getFusedLocationProviderClient(context)

    private val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as android.os.VibratorManager
        vibratorManager.defaultVibrator
    } else {
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    private var declination = 0f
    private var smoothedCompass = 0f
    private val alpha = 0.15f // Smoothing factor

    // Kaaba Coordinates
    private val kaabaLat = 21.4225
    private val kaabaLon = 39.8262

    init {
        loadCityInfo()
        requestLocation()
    }

    private fun loadCityInfo() {
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(
                preferencesManager.selectedProvinceName,
                preferencesManager.selectedCityName,
                preferencesManager.selectedDistrictCoordinates
            ) { province, district, districtCoords ->
                val displayLabel = when {
                    !province.isNullOrBlank() && !district.isNullOrBlank() && !province.equals(district, ignoreCase = true) ->
                        "$province / $district"
                    !district.isNullOrBlank() -> district
                    !province.isNullOrBlank() -> province
                    else -> "İstanbul"
                }
                displayLabel to districtCoords
            }.collect { (cityLabel, districtCoords) ->
                _uiState.update { it.copy(currentCity = cityLabel) }
                if (!_uiState.value.isLocationBased) {
                    if (districtCoords != null) {
                        val (lat, lon) = districtCoords
                        val qiblaAngle = calculateQiblaDirection(lat, lon)
                        declination = GeomagneticField(lat.toFloat(), lon.toFloat(), 0f, System.currentTimeMillis()).declination
                        _uiState.update {
                            it.copy(
                                qiblaDegree = qiblaAngle.toFloat(),
                                latitude = lat,
                                longitude = lon,
                                isLocationBased = false
                            )
                        }
                    } else {
                        calculateQiblaFromCity(cityLabel)
                    }
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun requestLocation() {
        try {
            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener { location: Location? ->
                    location?.let {
                        updateQiblaFromLocation(it.latitude, it.longitude)
                    }
                }
        } catch (e: Exception) {
            _uiState.update { it.copy(error = "Konum alınamadı, şehir bazlı hesaplanıyor.") }
        }
    }

    private fun updateQiblaFromLocation(lat: Double, lon: Double) {
        val qiblaAngle = calculateQiblaDirection(lat, lon)
        
        // Calculate Declination (True North offset)
        val gField = GeomagneticField(lat.toFloat(), lon.toFloat(), 0f, System.currentTimeMillis())
        declination = gField.declination

        _uiState.update { it.copy(
            qiblaDegree = qiblaAngle.toFloat(), 
            latitude = lat,
            longitude = lon,
            isLocationBased = true 
        ) }
    }

    private fun calculateQiblaFromCity(cityName: String) {
        // Fallback coordinates for common cities if GPS is off
        val upper = cityName.uppercase(java.util.Locale("tr", "TR"))
        val coords = when {
            upper.contains("İSTANBUL") || upper.contains("ISTANBUL") -> Pair(41.0082, 28.9784)
            upper.contains("ANKARA") -> Pair(39.9334, 32.8597)
            upper.contains("İZMİR") || upper.contains("IZMIR") -> Pair(38.4237, 27.1428)
            upper.contains("BURSA") -> Pair(40.1815, 29.0610)
            upper.contains("ANTALYA") -> Pair(36.8969, 30.7133)
            upper.contains("ADANA") -> Pair(37.0000, 35.3213)
            upper.contains("KONYA") -> Pair(37.8746, 32.4932)
            upper.contains("GAZİANTEP") || upper.contains("GAZIANTEP") -> Pair(37.0662, 37.3833)
            upper.contains("KAYSERİ") || upper.contains("KAYSERI") -> Pair(38.7312, 35.4787)
            upper.contains("TRABZON") -> Pair(41.0027, 39.7168)
            upper.contains("DİYARBAKIR") || upper.contains("DIYARBAKIR") -> Pair(37.9144, 40.2306)
            upper.contains("ERZURUM") -> Pair(39.9055, 41.2658)
            upper.contains("SAMSUN") -> Pair(41.2867, 36.3300)
            upper.contains("BERLIN") -> Pair(52.5200, 13.4050)
            upper.contains("KÖLN") || upper.contains("KOLN") || upper.contains("COLOGNE") -> Pair(50.9375, 6.9603)
            upper.contains("MÜNCHEN") || upper.contains("MUNICH") -> Pair(48.1351, 11.5820)
            upper.contains("FRANKFURT") -> Pair(50.1109, 8.6821)
            upper.contains("HAMBURG") -> Pair(53.5511, 9.9937)
            upper.contains("STUTTGART") -> Pair(48.7758, 9.1829)
            else -> Pair(41.0082, 28.9784) // Default to Istanbul
        }
        val qiblaAngle = calculateQiblaDirection(coords.first, coords.second)
        declination = GeomagneticField(coords.first.toFloat(), coords.second.toFloat(), 0f, System.currentTimeMillis()).declination
        _uiState.update { it.copy(
            qiblaDegree = qiblaAngle.toFloat(), 
            latitude = coords.first,
            longitude = coords.second,
            isLocationBased = false 
        ) }
    }

    private fun calculateQiblaDirection(lat1: Double, lon1: Double): Double {
        val phi1 = Math.toRadians(lat1)
        val lambda1 = Math.toRadians(lon1)
        val phi2 = Math.toRadians(kaabaLat)
        val lambda2 = Math.toRadians(kaabaLon)

        val deltaLambda = lambda2 - lambda1

        val y = sin(deltaLambda)
        val x = cos(phi1) * tan(phi2) - sin(phi1) * cos(deltaLambda)

        val qiblaAngle = atan2(y, x)
        return (Math.toDegrees(qiblaAngle) + 360) % 360
    }

    fun startListening() {
        accelerometer?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        magnetometer?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }

    fun stopListening() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            System.arraycopy(event.values, 0, gravity, 0, event.values.size)
        } else if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
            System.arraycopy(event.values, 0, geomagnetic, 0, event.values.size)
        }

        if (SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
            SensorManager.getOrientation(rotationMatrix, orientation)
            val azimuthInRadians = orientation[0]
            var azimuthInDegrees = Math.toDegrees(azimuthInRadians.toDouble()).toFloat()
            
            // Apply Declination fix (Magnetic North to True North)
            azimuthInDegrees += declination
            
            val rawNormalized = (azimuthInDegrees + 360) % 360
            
            // Smoothing filter (Low-pass)
            if (smoothedCompass == 0f) {
                smoothedCompass = rawNormalized
            } else {
                val diff = rawNormalized - smoothedCompass
                val shortestDiff = ((diff + 180 + 360) % 360) - 180
                smoothedCompass = (smoothedCompass + alpha * shortestDiff + 360) % 360
            }

            val qibla = _uiState.value.qiblaDegree
            
            // Check alignment (within 3 degrees)
            val alignDiff = abs(smoothedCompass - qibla)
            val isAligned = alignDiff < 4 || alignDiff > 356
            
            if (isAligned && !_uiState.value.isAligned) {
                triggerVibration()
            }

            _uiState.update { it.copy(
                compassDegree = smoothedCompass,
                isAligned = isAligned
            ) }
        }
    }

    private fun triggerVibration() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            vibrator.vibrate(50)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}

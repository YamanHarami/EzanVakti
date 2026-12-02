package com.ezanvakti.app.ui

import android.content.Context
import android.content.Intent
import com.ezanvakti.app.service.PrayerNotificationService
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezanvakti.app.data.local.entity.PrayerTimeEntity
import com.ezanvakti.app.domain.repository.PrayerRepository
import com.ezanvakti.app.data.remote.CityDto
import com.ezanvakti.app.data.remote.CountryDto
import com.ezanvakti.app.data.remote.DistrictDto
import com.ezanvakti.app.data.remote.LocationSearchResult
import com.ezanvakti.app.util.*
import com.ezanvakti.app.domain.usecase.*
import com.ezanvakti.app.ui.util.UiEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import javax.inject.Inject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import com.ezanvakti.app.domain.repository.QuranRepository
import com.ezanvakti.app.util.AppServiceCoordinator
import com.ezanvakti.app.util.LocationDiagnosticManager
import com.ezanvakti.app.util.PrayerTimerManager

data class MainUiState(
    val selectedDistrictName: String? = null,
    val selectedProvinceName: String? = null,
    val prayerTimes: PrayerTimeEntity? = null,
    val nextPrayerName: String = "",
    val timeToNextPrayer: String = "",
    val isLoading: Boolean = false,
    val themeMode: String = AppConstants.Theme.SYSTEM,
    val isDaytime: Boolean = true,
    val selectedCountryName: String? = null,
    val tempSelectedCityName: String? = null,
    val notificationSettings: Map<String, Boolean> = emptyMap(),
    val selectedReciterId: String = AppConstants.ReciterIds.ALAFASY,
    val selectedAlarmSound: String = AppConstants.SoundIds.SYSTEM,
    val reminderMinutes: Int = 45,
    val isLoadingLocation: Boolean = false,
    val error: String? = null,
    val isDiagnosticRunning: Boolean = false,
    val diagnosticLogs: List<String> = emptyList(),
    val navigationEvent: String? = null,
    val quranFontSizeArabic: Int = 24,
    val quranFontSizeTranslation: Int = 14,
    val quranFontSizeTranscription: Int = 14,
    val downloadedVerseCount: Int = 0,
    val downloadedSuraTimingCount: Int = 0,
    val appLanguage: String = AppConstants.Language.SYSTEM,
    val quickSearchQuery: String = "",
    val quickSearchResults: List<LocationSearchResult> = emptyList(),
    val isSearchingQuickLocations: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MainViewModel @Inject constructor(
    private val repository: PrayerRepository,
    private val quranRepository: QuranRepository,
    private val preferencesManager: PreferencesManager,
    private val hapticHelper: HapticHelper,
    private val locationMatchHelper: LocationMatchHelper,
    private val alarmCoordinator: AlarmCoordinator,
    private val syncPrayerTimesUseCase: SyncPrayerTimesUseCase,
    private val getPrayerTimerUseCase: GetPrayerTimerUseCase,
    private val diagnosticManager: LocationDiagnosticManager,
    private val timerManager: PrayerTimerManager,
    private val serviceCoordinator: AppServiceCoordinator,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _countries = MutableStateFlow<List<CountryDto>>(emptyList())
    val countries: StateFlow<List<CountryDto>> = _countries.asStateFlow()

    private val _cities = MutableStateFlow<List<CityDto>>(emptyList())
    val cities: StateFlow<List<CityDto>> = _cities.asStateFlow()

    private val _districts = MutableStateFlow<List<DistrictDto>>(emptyList())
    val districts: StateFlow<List<DistrictDto>> = _districts.asStateFlow()

    private val _uiEvent = MutableSharedFlow<UiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    private var previewPlayer: android.media.MediaPlayer? = null
    private var previewJob: kotlinx.coroutines.Job? = null
    private var quickSearchJob: kotlinx.coroutines.Job? = null

    init {
        NotificationHelper(preferencesManager.getContext()).createNotificationChannel()
        observePreferences()
        observePrayerTimes()
        loadCountries()
        scanQuranFiles() 
        preloadLocationMetadata()
        
        // Start Timer via Manager (dynamically tracks midnight date rollover)
        timerManager.startTimer(viewModelScope, repository.getPrayerTimes())
        
        // Observe Timer Result & Today's Times
        viewModelScope.launch {
            timerManager.timerResult.collect { result ->
                _uiState.update { it.copy(
                    nextPrayerName = result.nextPrayerName,
                    timeToNextPrayer = result.timeToNextPrayer,
                    isDaytime = result.isDaytime
                )}
            }
        }
        viewModelScope.launch {
            timerManager.todayTimes.collect { todayEntity ->
                _uiState.update { it.copy(prayerTimes = todayEntity) }
            }
        }
    }


    private fun observePrayerTimes() {
        viewModelScope.launch {
            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
            repository.getPrayerTimes().collect { allTimes ->
                val today = LocalDate.now().format(formatter)
                val todayTimes = allTimes.find { it.date == today }
                
                _uiState.update { it.copy(prayerTimes = todayTimes) }

                alarmCoordinator.scheduleAlarms(
                    allTimes = allTimes,
                    notificationSettings = _uiState.value.notificationSettings,
                    reminderMinutes = _uiState.value.reminderMinutes
                )
            }
        }
    }

    fun onNotificationToggle(prayerName: String, enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.updateNotification(prayerName, enabled)
            hapticHelper.trigger()
            
            val allTimes = repository.getPrayerTimes().first()
            alarmCoordinator.scheduleAlarms(
                allTimes = allTimes,
                notificationSettings = preferencesManager.notificationSettings.first(),
                reminderMinutes = _uiState.value.reminderMinutes
            )
        }
    }

    fun runLocationDiagnostic() {
        viewModelScope.launch {
            _uiEvent.emit(UiEvent.Navigate("settings"))
            _uiState.update { it.copy(isDiagnosticRunning = true, diagnosticLogs = listOf("📍 Tanılama Başlatıldı...")) }
            
            diagnosticManager.runDiagnostic(
                onLog = { addLog(it) },
                onCountrySelected = { id, name -> onCountrySelected(id, name) },
                onCitySelected = { id, name -> onCitySelected(id, name) },
                onDistrictSelected = { id, name -> onDistrictSelected(id, name) },
                onCitiesFlow = { cities },
                onDistrictsFlow = { districts }
            )
            
            delay(2000)
            _uiState.update { it.copy(isDiagnosticRunning = false, diagnosticLogs = emptyList()) }
        }
    }

    private fun syncData(cityId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = syncPrayerTimesUseCase(cityId) { log -> addLog(log) }
            
            if (result.isFailure) {
                val errorMsg = result.exceptionOrNull()?.message ?: "Bilinmeyen bir hata oluştu"
                _uiState.update { it.copy(error = "Senkronizasyon hatası: $errorMsg") }
                _uiEvent.emit(UiEvent.ShowSnackbar("Vakitler güncellenemedi: $errorMsg"))
            }
            
            delay(3000)
            _uiState.update { it.copy(isLoading = false, isDiagnosticRunning = false, diagnosticLogs = emptyList()) }
        }
    }

    private fun addLog(message: String) {
        _uiState.update { it.copy(diagnosticLogs = it.diagnosticLogs + message) }
    }

    // --- Basit Delegasyonlar ve UI Tetikleyicileri ---

    fun onCountrySelected(countryId: String, countryName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(selectedCountryName = countryName, tempSelectedCityName = null) }
            val fetchedCities = repository.getCities(countryId)
            _cities.value = fetchedCities.sortedWith(
                compareByDescending<CityDto> { it.name.uppercase().contains("İSTANBUL") }.thenBy { it.name }
            )
            _districts.value = emptyList()
        }
    }

    fun onCitySelected(cityId: String, cityName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(tempSelectedCityName = cityName) }
            _districts.value = repository.getDistricts(cityId)
        }
    }

    fun onDistrictSelected(districtId: String, districtName: String) {
        viewModelScope.launch {
            preferencesManager.updateCity(districtId, districtName, _uiState.value.tempSelectedCityName ?: "")
        }
    }

    fun onQuickSearchQueryChanged(query: String) {
        _uiState.update {
            it.copy(
                quickSearchQuery = query,
                isSearchingQuickLocations = query.trim().length >= 2,
                quickSearchResults = if (query.trim().length < 2) emptyList() else it.quickSearchResults
            )
        }
        quickSearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) return

        quickSearchJob = viewModelScope.launch {
            delay(350)
            val results = repository.searchLocationsQuick(trimmed)
            _uiState.update {
                it.copy(
                    quickSearchResults = results,
                    isSearchingQuickLocations = false
                )
            }
        }
    }

    fun onQuickLocationSelected(result: LocationSearchResult) {
        quickSearchJob?.cancel()
        viewModelScope.launch {
            preferencesManager.updateNotification(AppConstants.PrefKeys.AUTO_LOCATION, false)
            _uiState.update {
                it.copy(
                    quickSearchQuery = "",
                    quickSearchResults = emptyList(),
                    isSearchingQuickLocations = false,
                    selectedCountryName = result.countryName.takeIf { c -> c.isNotBlank() } ?: it.selectedCountryName,
                    tempSelectedCityName = result.provinceName
                )
            }
            preferencesManager.updateCity(
                id = result.districtId,
                districtName = result.districtName,
                provinceName = result.provinceName,
                latitude = result.latitude,
                longitude = result.longitude,
                gmtOffset = result.gmtOffset
            )
            hapticHelper.trigger()
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            preferencesManager.notificationSettings.collect { settings ->
                _uiState.update { it.copy(notificationSettings = settings) }
                val isSticky = settings[AppConstants.PrefKeys.STICKY_NOTIFICATION] == true
                val isAuto = settings[AppConstants.PrefKeys.AUTO_LOCATION] == true
                if (isSticky || isAuto) serviceCoordinator.startNotificationService() 
                else serviceCoordinator.stopNotificationService()
            }
        }
        viewModelScope.launch {
            preferencesManager.selectedReciterId.collect { id -> 
                _uiState.update { it.copy(selectedReciterId = id) } 
            }
        }
        viewModelScope.launch {
            preferencesManager.selectedReciterId
                .flatMapLatest { id -> quranRepository.getDownloadedVerseCount(id) }
                .collect { count ->
                    _uiState.update { it.copy(downloadedVerseCount = count) }
                }
        }
        viewModelScope.launch {
            preferencesManager.selectedReciterId
                .flatMapLatest { id -> quranRepository.getDownloadedSuraTimingCount(id) }
                .collect { count ->
                    _uiState.update { it.copy(downloadedSuraTimingCount = count) }
                }
        }
        viewModelScope.launch {
            preferencesManager.appLanguage.collect { lang ->
                _uiState.update { it.copy(appLanguage = lang) }
            }
        }
        viewModelScope.launch {
            preferencesManager.selectedAlarmSound.collect { sound -> _uiState.update { it.copy(selectedAlarmSound = sound) } }
        }
        viewModelScope.launch {
            preferencesManager.themeMode.collect { mode -> _uiState.update { it.copy(themeMode = mode) } }
        }
        viewModelScope.launch {
            preferencesManager.reminderMinutes.collect { mins -> _uiState.update { it.copy(reminderMinutes = mins) } }
        }
        viewModelScope.launch {
            preferencesManager.quranFontSizeArabic.collect { size -> _uiState.update { it.copy(quranFontSizeArabic = size) } }
        }
        viewModelScope.launch {
            preferencesManager.quranFontSizeTranslation.collect { size -> _uiState.update { it.copy(quranFontSizeTranslation = size) } }
        }
        viewModelScope.launch {
            preferencesManager.quranFontSizeTranscription.collect { size -> _uiState.update { it.copy(quranFontSizeTranscription = size) } }
        }
        viewModelScope.launch {
            preferencesManager.selectedDistrictCoordinates.collect { /* keeps cachedDistrictCoords warm */ }
        }
        viewModelScope.launch {
            combine(
                preferencesManager.selectedCityId,
                preferencesManager.selectedCityName,
                preferencesManager.selectedProvinceName
            ) { id, district, province -> Triple(id, district, province) }
            .distinctUntilChanged().debounce(500).collect { (id, district, province) ->
                if (id != null && district != null) {
                    _uiState.update { it.copy(
                        selectedDistrictName = district, 
                        selectedProvinceName = province, 
                        tempSelectedCityName = province, // Sync dropdown label
                        isLoadingLocation = false
                    ) }
                    syncData(id)
                } else {
                    checkAndTriggerAutoLocation()
                }
            }
        }
    }

    private suspend fun checkAndTriggerAutoLocation() {
        val hasPermission = androidx.core.content.ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        
        if (hasPermission) {
            if (preferencesManager.notificationSettings.first()[AppConstants.PrefKeys.AUTO_LOCATION] != true) {
                preferencesManager.updateNotification(AppConstants.PrefKeys.AUTO_LOCATION, true)
            }
            _uiState.update { it.copy(isLoadingLocation = true) }
        } else {
            val noSelectionMsg = "Lütfen bir şehir seçin"
            _uiState.update { it.copy(error = noSelectionMsg) }
            _uiEvent.emit(UiEvent.ShowSnackbar(noSelectionMsg))
        }
    }


    fun onLocationFromMap(lat: Double, lon: Double, country: String?, city: String?, district: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingLocation = true) }
            
            // Switch off Auto Location when a manual selection is made from the map
            preferencesManager.updateNotification(AppConstants.PrefKeys.AUTO_LOCATION, false)
            
            val resolvedCountry = country?.takeIf { it.isNotBlank() } ?: "TÜRKİYE"
            
            val matched = locationMatchHelper.matchLocation(
                country = resolvedCountry,
                city = city ?: "",
                district = district ?: city ?: ""
            )

            if (matched != null) {
                // Update UI state so dropdowns reflect the map selection
                _uiState.update { it.copy(tempSelectedCityName = city ?: matched.name) }
                preferencesManager.updateCity(
                    id = matched.id,
                    districtName = district ?: matched.name,
                    provinceName = city ?: matched.name,
                    latitude = lat,
                    longitude = lon
                )
                _uiEvent.emit(UiEvent.ShowSnackbar("Haritadan Konum Seçildi: ${district ?: matched.name}"))
            } else {
                _uiEvent.emit(UiEvent.ShowSnackbar("Konum bulundu (${district ?: city}), ancak tam vakit eşleşmesi yapılamadı. Lütfen listeden manuel seçin."))
            }
            _uiState.update { it.copy(isLoadingLocation = false) }
        }
    }

    fun onThemeSelected(mode: String) = viewModelScope.launch { preferencesManager.updateThemeMode(mode) }
    
    fun onReciterSelected(reciterId: String) {
        viewModelScope.launch { preferencesManager.updateReciterId(reciterId) }
        playReciterPreview(reciterId)
    }
    
    fun onAlarmSoundSelected(sound: String) {
        viewModelScope.launch { preferencesManager.updateAlarmSound(sound) }
        playAlarmPreview(sound)
    }
    
    fun onReminderMinutesChanged(minutes: Int) = viewModelScope.launch { preferencesManager.updateReminderMinutes(minutes) }
    fun toggleStickyNotification() = viewModelScope.launch { 
        val newState = !(_uiState.value.notificationSettings[AppConstants.PrefKeys.STICKY_NOTIFICATION] ?: false)
        preferencesManager.updateNotification(AppConstants.PrefKeys.STICKY_NOTIFICATION, newState)
        hapticHelper.trigger()
    }
    fun toggleAutoLocation() = viewModelScope.launch {
        val newState = !(_uiState.value.notificationSettings[AppConstants.PrefKeys.AUTO_LOCATION] ?: false)
        preferencesManager.updateNotification(AppConstants.PrefKeys.AUTO_LOCATION, newState)
        hapticHelper.trigger()
    }
    fun onQuranFontSizeChanged(key: String, size: Int) = viewModelScope.launch {
        preferencesManager.updateQuranFontSize(key, size)
    }
    fun onLanguageChanged(lang: String) = viewModelScope.launch {
        preferencesManager.updateAppLanguage(lang)
    }
    fun downloadQuran() = viewModelScope.launch { quranRepository.downloadFullQuran(_uiState.value.selectedReciterId) }
    fun scanQuranFiles() = viewModelScope.launch { 
        _uiState.update { it.copy(isLoading = true) }
        quranRepository.scanLocalFiles()
        _uiState.update { it.copy(isLoading = false) }
    }
    fun clearQuranFiles() = viewModelScope.launch { quranRepository.clearLocalLinks() }
    private fun preloadLocationMetadata() = viewModelScope.launch { repository.preloadLocationMetadata() }
    private fun loadCountries() = viewModelScope.launch { _countries.value = repository.getCountries() }

    fun playAlarmPreview(soundType: String) {
        stopPreview()
        try {
            val audioUri = when (soundType) {
                AppConstants.SoundIds.SYSTEM -> android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM)
                else -> {
                    val resId = context.resources.getIdentifier(soundType, "raw", context.packageName)
                    if (resId != 0) {
                        android.net.Uri.parse("android.resource://${context.packageName}/$resId")
                    } else {
                        android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM)
                    }
                }
            }
            previewPlayer = android.media.MediaPlayer().apply {
                setDataSource(context, audioUri)
                val audioAttributes = android.media.AudioAttributes.Builder()
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                    .build()
                setAudioAttributes(audioAttributes)
                prepare()
                start()
            }
            previewJob = viewModelScope.launch {
                delay(5000)
                stopPreview()
            }
        } catch (e: Exception) {
            android.util.Log.e("Preview", "Error playing alarm preview", e)
        }
    }

    fun playReciterPreview(reciterId: String) {
        stopPreview()
        try {
            val bitrate = when (reciterId) {
                AppConstants.ReciterIds.ABDULBASIT,
                AppConstants.ReciterIds.SUDAIS -> "192"
                else -> "128"
            }
            val url = "https://cdn.islamic.network/quran/audio/$bitrate/$reciterId/1.mp3"
            previewPlayer = android.media.MediaPlayer().apply {
                setDataSource(url)
                val audioAttributes = android.media.AudioAttributes.Builder()
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .build()
                setAudioAttributes(audioAttributes)
                setOnPreparedListener { 
                    it.start()
                    previewJob = viewModelScope.launch {
                        delay(6000)
                        stopPreview()
                    }
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            android.util.Log.e("Preview", "Error playing reciter preview", e)
        }
    }

    fun stopPreview() {
        previewJob?.cancel()
        previewJob = null
        try {
            previewPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
                it.release()
            }
        } catch (e: Exception) {
            // ignore
        }
        previewPlayer = null
    }

    override fun onCleared() {
        stopPreview()
        super.onCleared()
    }
}

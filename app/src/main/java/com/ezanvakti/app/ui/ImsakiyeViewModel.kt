package com.ezanvakti.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezanvakti.app.data.local.entity.PrayerTimeEntity
import com.ezanvakti.app.domain.repository.PrayerRepository
import com.ezanvakti.app.util.PreferencesManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.IsoFields
import javax.inject.Inject

data class ImsakiyeUiState(
    val groupedPrayerTimes: Map<Int, List<PrayerTimeEntity>> = emptyMap(),
    val city: String = "",
    val district: String = "",
    val isLoading: Boolean = false,
    val today: String = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")),
    val appLanguage: String = "tr"
)

@HiltViewModel
class ImsakiyeViewModel @Inject constructor(
    private val repository: PrayerRepository,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ImsakiyeUiState())
    val uiState: StateFlow<ImsakiyeUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            
            combine(
                repository.getPrayerTimes(),
                preferencesManager.selectedCityName,
                preferencesManager.selectedProvinceName,
                preferencesManager.appLanguage
            ) { times, district, city, lang ->
                DataBundle(times, district, city, lang)
            }.collect { bundle ->
                // Sort by date before grouping to ensure chronological order in UI
                val todayStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                val sortedTimes = bundle.times.filter { it.date >= todayStr }.sortedBy { it.date }
                
                val grouped = sortedTimes.groupBy { 
                    try {
                        val date = LocalDate.parse(it.date)
                        date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
                    } catch (e: Exception) {
                        0 
                    }
                }.filterKeys { it != 0 }
                
                _uiState.update { it.copy(
                    groupedPrayerTimes = grouped,
                    district = bundle.district ?: "",
                    city = bundle.city ?: "",
                    appLanguage = bundle.lang,
                    isLoading = false
                ) }
            }
        }
    }

    private data class DataBundle(
        val times: List<PrayerTimeEntity>,
        val district: String?,
        val city: String?,
        val lang: String
    )
}

package com.ezanvakti.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezanvakti.app.data.ReligiousDayProvider
import com.ezanvakti.app.data.local.entity.PrayerTimeEntity
import com.ezanvakti.app.domain.repository.PrayerRepository
import com.ezanvakti.app.util.PreferencesManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.IsoFields
import javax.inject.Inject

data class ImsakiyeUiState(
    val weekSections: List<Pair<Int, List<PrayerTimeEntity>>> = emptyList(),
    val availableMonths: List<String> = emptyList(), // "YYYY-MM"
    val selectedFilter: String = YearMonth.now().toString(), // "YYYY-MM" or FILTER_RAMADAN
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

    companion object {
        const val FILTER_RAMADAN = "RAMADAN"

        fun resolveUpcomingRamadanRange(today: LocalDate = LocalDate.now()): Pair<LocalDate, LocalDate>? {
            for (year in ReligiousDayProvider.getAvailableYears()) {
                val days = ReligiousDayProvider.getReligiousDays(year)
                val start = days.find { it.name == "Ramazan Başlangıcı" }?.date
                val end = days.find { it.name == "Arefe (Ramazan)" }?.date
                if (start != null && end != null && !end.isBefore(today)) {
                    return start to end
                }
            }
            return null
        }
    }

    private val isoFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val _selectedFilter = MutableStateFlow(YearMonth.now().toString())
    private val _isFetchingRange = MutableStateFlow(false)
    private var currentCityId: String? = null

    private val _uiState = MutableStateFlow(ImsakiyeUiState())
    val uiState: StateFlow<ImsakiyeUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    fun selectFilter(filter: String) {
        if (_selectedFilter.value == filter) return
        _selectedFilter.value = filter

        if (filter == FILTER_RAMADAN) {
            val cityId = currentCityId ?: return
            val range = resolveUpcomingRamadanRange() ?: return
            val startStr = range.first.format(isoFormatter)
            val endStr = range.second.format(isoFormatter)
            viewModelScope.launch {
                val existing = repository.getPrayerTimes().first()
                val alreadyHasStart = existing.any { it.city == cityId && it.date == startStr }
                if (!alreadyHasStart) {
                    _isFetchingRange.value = true
                    repository.fetchDateRangePrayerTimes(cityId, startStr, endStr)
                    _isFetchingRange.value = false
                }
            }
        }
    }

    private fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val baseFlow = combine(
                repository.getPrayerTimes(),
                preferencesManager.selectedCityId,
                preferencesManager.selectedCityName,
                preferencesManager.selectedProvinceName,
                preferencesManager.appLanguage
            ) { times, cityId, district, city, lang ->
                DataBundle(times, cityId, district, city, lang)
            }

            combine(baseFlow, _selectedFilter, _isFetchingRange) { bundle, activeFilter, fetchingRange ->
                Triple(bundle, activeFilter, fetchingRange)
            }.collect { (bundle, activeFilter, fetchingRange) ->
                currentCityId = bundle.cityId
                val today = LocalDate.now()
                val todayStr = today.format(isoFormatter)
                val currentMonthStr = YearMonth.from(today).toString()

                val allSorted = bundle.times
                    .filter { it.date.length >= 10 }
                    .sortedBy { it.date }

                val months = (allSorted.map { it.date.take(7) }.filter { it >= currentMonthStr } + currentMonthStr)
                    .distinct()
                    .sorted()

                val effectiveFilter = if (activeFilter != FILTER_RAMADAN && activeFilter !in months) {
                    months.firstOrNull() ?: currentMonthStr
                } else {
                    activeFilter
                }

                val filteredTimes = if (effectiveFilter == FILTER_RAMADAN) {
                    val range = resolveUpcomingRamadanRange(today)
                    val rangeFiltered = if (range != null) {
                        val s = range.first.format(isoFormatter)
                        val e = range.second.format(isoFormatter)
                        allSorted.filter { it.date in s..e }
                    } else {
                        emptyList()
                    }
                    if (rangeFiltered.isNotEmpty()) {
                        rangeFiltered
                    } else {
                        allSorted.filter {
                            it.date >= todayStr && (
                                it.hicriTarih.contains("Ramazan", ignoreCase = true) ||
                                    it.hicriTarih.contains("Ramadan", ignoreCase = true)
                                )
                        }
                    }
                } else {
                    allSorted.filter { item ->
                        item.date.startsWith(effectiveFilter) &&
                            (effectiveFilter != currentMonthStr || item.date >= todayStr)
                    }
                }

                // Preserve chronological order across year boundaries (e.g. Dec week 52 -> Jan week 1)
                val groupedChronological = LinkedHashMap<Pair<Int, Int>, MutableList<PrayerTimeEntity>>()
                for (item in filteredTimes) {
                    try {
                        val d = LocalDate.parse(item.date)
                        val weekYear = d.get(IsoFields.WEEK_BASED_YEAR)
                        val weekNo = d.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
                        groupedChronological.getOrPut(weekYear to weekNo) { mutableListOf() }.add(item)
                    } catch (_: Exception) {
                        // skip malformed date
                    }
                }

                val sections = groupedChronological.entries.map { (key, list) ->
                    key.second to list.toList()
                }

                _uiState.update {
                    it.copy(
                        weekSections = sections,
                        availableMonths = months,
                        selectedFilter = effectiveFilter,
                        district = bundle.district ?: "",
                        city = bundle.city ?: "",
                        today = todayStr,
                        appLanguage = bundle.lang,
                        isLoading = fetchingRange
                    )
                }
            }
        }
    }

    private data class DataBundle(
        val times: List<PrayerTimeEntity>,
        val cityId: String?,
        val district: String?,
        val city: String?,
        val lang: String
    )
}

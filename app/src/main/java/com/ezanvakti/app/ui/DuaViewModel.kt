package com.ezanvakti.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezanvakti.app.data.local.entity.DuaEntity
import com.ezanvakti.app.domain.repository.DuaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DuaUiState(
    val dualar: List<DuaEntity> = emptyList(),
    val categories: List<String> = emptyList(),
    val selectedCategory: String? = null,
    val selectedDua: DuaEntity? = null,
    val isLoading: Boolean = false,
    val appLanguage: String = "tr"
)

@HiltViewModel
class DuaViewModel @Inject constructor(
    private val repository: DuaRepository,
    private val preferencesManager: com.ezanvakti.app.util.PreferencesManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(DuaUiState())
    val uiState: StateFlow<DuaUiState> = _uiState.asStateFlow()

    init {
        observeLanguage()
        preloadData()
        loadCategories()
        loadAllDualar()
    }

    private fun observeLanguage() {
        viewModelScope.launch {
            preferencesManager.appLanguage.collect { lang ->
                _uiState.update { it.copy(appLanguage = lang) }
            }
        }
    }

    private fun preloadData() {
        viewModelScope.launch {
            repository.preloadDualar()
        }
    }

    private var dualarJob: kotlinx.coroutines.Job? = null

    private fun loadCategories() {
        repository.getCategories()
            .onEach { categories ->
                _uiState.update { it.copy(categories = categories) }
            }.launchIn(viewModelScope)
    }

    fun loadAllDualar() {
        dualarJob?.cancel()
        _uiState.update { it.copy(isLoading = true, selectedCategory = null) }
        dualarJob = repository.getAllDualar()
            .onEach { dualar ->
                _uiState.update { it.copy(dualar = dualar, isLoading = false) }
            }.launchIn(viewModelScope)
    }

    fun selectCategory(category: String) {
        dualarJob?.cancel()
        _uiState.update { it.copy(isLoading = true, selectedCategory = category) }
        dualarJob = repository.getDualarByCategory(category)
            .onEach { dualar ->
                _uiState.update { it.copy(dualar = dualar, isLoading = false) }
            }.launchIn(viewModelScope)
    }

    fun loadDuaDetail(id: Int) {
        viewModelScope.launch {
            val dua = repository.getDuaById(id)
            _uiState.update { it.copy(selectedDua = dua) }
        }
    }

    fun toggleFavorite(dua: DuaEntity) {
        viewModelScope.launch {
            repository.updateDua(dua.copy(isFavorite = !dua.isFavorite))
        }
    }
}

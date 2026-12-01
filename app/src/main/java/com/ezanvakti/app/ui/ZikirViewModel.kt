package com.ezanvakti.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezanvakti.app.data.local.entity.ZikirEntity
import com.ezanvakti.app.domain.repository.ZikirRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ZikirUiState(
    val zikirs: List<ZikirEntity> = emptyList(),
    val selectedZikir: ZikirEntity? = null,
    val isLoading: Boolean = false
)

@HiltViewModel
class ZikirViewModel @Inject constructor(
    private val repository: ZikirRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ZikirUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadZikirs()
    }

    private fun loadZikirs() {
        viewModelScope.launch {
            repository.initializePredefinedZikirs()
            repository.getAllZikirs().collect { zikirs ->
                _uiState.update { it.copy(zikirs = zikirs) }
            }
        }
    }

    fun selectZikir(zikir: ZikirEntity) {
        _uiState.update { it.copy(selectedZikir = zikir) }
    }

    fun incrementCount() {
        val currentZikir = _uiState.value.selectedZikir ?: return
        val safeTarget = currentZikir.targetCount.coerceAtLeast(1)
        val rawNext = currentZikir.currentCount + 1
        val newCount = if (rawNext > safeTarget) 1 else rawNext
        val newTotal = currentZikir.totalCount + 1
        
        _uiState.update { state ->
            state.selectedZikir?.let { z ->
                state.copy(selectedZikir = z.copy(currentCount = newCount, totalCount = newTotal))
            } ?: state
        }

        viewModelScope.launch {
            repository.updateCount(currentZikir.id, newCount)
            repository.incrementTotalCount(currentZikir.id, 1)
        }
    }

    fun resetCount() {
        val currentZikir = _uiState.value.selectedZikir ?: return
        _uiState.update { state ->
            state.selectedZikir?.let { z ->
                state.copy(selectedZikir = z.copy(currentCount = 0))
            } ?: state
        }
        viewModelScope.launch {
            repository.updateCount(currentZikir.id, 0)
        }
    }
    
    fun deleteZikir(zikir: ZikirEntity) {
        viewModelScope.launch {
            repository.deleteZikir(zikir)
            if (_uiState.value.selectedZikir?.id == zikir.id) {
                _uiState.update { it.copy(selectedZikir = null) }
            }
        }
    }

    fun addZikir(
        name: String, 
        target: Int,
        pronunciation: String = "",
        meaning: String = "",
        arabic: String = ""
    ) {
        viewModelScope.launch {
            repository.insertZikir(
                ZikirEntity(
                    name = name, 
                    targetCount = target,
                    pronunciation = pronunciation,
                    meaning = meaning,
                    arabic = arabic
                )
            )
        }
    }
}

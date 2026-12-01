package com.ezanvakti.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezanvakti.app.data.local.entity.BookEntity
import com.ezanvakti.app.domain.repository.LibraryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LibraryUiState(
    val books: List<BookEntity> = emptyList(),
    val categories: List<String> = emptyList(),
    val isLoading: Boolean = false,
    val isDownloading: Set<String> = emptySet(),
    val error: String? = null
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val repository: LibraryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LibraryUiState())
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.syncBooks()
            observeBooks()
        }
    }

    private fun observeBooks() {
        viewModelScope.launch {
            repository.getBooks().collect { books ->
                _uiState.update { state ->
                    state.copy(
                        books = books,
                        categories = books.map { it.category }.distinct(),
                        isLoading = false
                    )
                }
            }
        }
    }

    fun downloadBook(bookId: String) {
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isDownloading = it.isDownloading + bookId, error = null) }
                repository.downloadBook(bookId)
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Bağlantı hatası: Kitap indirilemedi. Lütfen internetinizi kontrol edin.") }
            } finally {
                _uiState.update { it.copy(isDownloading = it.isDownloading - bookId) }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun deleteBook(bookId: String) {
        viewModelScope.launch {
            repository.deleteBook(bookId)
        }
    }
}

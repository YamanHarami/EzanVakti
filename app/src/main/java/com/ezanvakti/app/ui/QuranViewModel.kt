package com.ezanvakti.app.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import android.content.ComponentName
import com.ezanvakti.app.service.QuranMediaService
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.ezanvakti.app.data.local.entity.SuraEntity
import com.ezanvakti.app.data.local.entity.VerseEntity
import com.ezanvakti.app.domain.repository.QuranRepository
import com.ezanvakti.app.util.PreferencesManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import com.ezanvakti.app.ui.util.UiEvent
import javax.inject.Inject

data class QuranUiState(
    val surahs: List<SuraEntity> = emptyList(),
    val currentVerses: List<VerseEntity> = emptyList(),
    val currentSurah: SuraEntity? = null,
    val currentVerseIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    val selectedReciterId: String? = null,
    val isJuzTab: Boolean = false,
    val currentJuzId: Int? = null,
    val juzList: List<Int> = (1..30).toList(),
    val fontSizeArabic: Int = 24,
    val fontSizeTranslation: Int = 14,
    val fontSizeTranscription: Int = 14,
    val playbackProgressMs: Long = 0L,
    val verseTimings: Map<String, List<com.ezanvakti.app.data.local.entity.VerseTimingEntity>> = emptyMap(),
    val appLanguage: String = "tr"
)

@HiltViewModel
class QuranViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: QuranRepository,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private var mediaController: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private val _uiState = MutableStateFlow(QuranUiState())
    val uiState: StateFlow<QuranUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<UiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    private var progressJob: Job? = null

    init {
        loadSurahs()
        initializeController(context)
        observePreferences()
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (true) {
                mediaController?.let { controller ->
                    if (controller.isPlaying) {
                        _uiState.update { it.copy(playbackProgressMs = controller.currentPosition) }
                    }
                }
                delay(100) // Poll every 100ms for smooth highlighting
            }
        }
    }

    private var timingJob: Job? = null
    private fun observeVerseTimings(suraId: Int, reciterId: String) {
        timingJob?.cancel()
        timingJob = viewModelScope.launch {
            launch { 
                try {
                    repository.fetchVerseTimings(suraId, reciterId)
                } catch (e: Exception) {
                    Log.e("QuranDebug", "Error fetching timings", e)
                }
            }
            
            repository.getVerseTimings(suraId, reciterId)
                .sample(500) // Don't overwhelm the UI with too many updates during sync
                .collect { timings ->
                    val timingMap = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                        timings.groupBy { "${it.suraId}_${it.verseNumber}" }
                    }
                    _uiState.update { it.copy(verseTimings = timingMap) }
                }
        }
    }

    private fun observeJuzTimings(juzId: Int, reciterId: String) {
        timingJob?.cancel()
        timingJob = viewModelScope.launch {
            repository.getVerseTimingsByJuz(juzId, reciterId)
                .sample(500) // Crucial for Juz performance
                .collect { timings ->
                    val timingMap = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                        timings.groupBy { "${it.suraId}_${it.verseNumber}" }
                    }
                    _uiState.update { it.copy(verseTimings = timingMap) }
                }
        }
    }

    private fun initializeController(context: Context) {
        val sessionToken = SessionToken(context, ComponentName(context, QuranMediaService::class.java))
        controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture?.addListener({
            try {
                mediaController = controllerFuture?.get()
                setupControllerListener()
            } catch (e: Exception) {
                Log.e("QuranDebug", "MediaController initialization failed", e)
            }
        }, MoreExecutors.directExecutor())
    }

    private fun setupControllerListener() {
        startProgressPolling()
        mediaController?.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _uiState.update { it.copy(isPlaying = isPlaying) }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                // Use the controller's current index directly for the most robust verse tracking
                val index = mediaController?.currentMediaItemIndex ?: -1
                if (index != -1) {
                    _uiState.update { it.copy(currentVerseIndex = index, playbackProgressMs = 0L) }
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                val errorMsg = "Oynatma hatası: ${error.message}"
                _uiState.update { it.copy(error = errorMsg, isPlaying = false) }
                viewModelScope.launch { _uiEvent.emit(UiEvent.ShowSnackbar(errorMsg)) }
            }
        })
    }

    private var lastReciterId: String? = null

    private fun observePreferences() {
        viewModelScope.launch {
            preferencesManager.selectedReciterId.collect { id ->
                val changed = lastReciterId != null && lastReciterId != id
                lastReciterId = id
                _uiState.update { it.copy(selectedReciterId = id) }
                
                // If reciter changed while we are in a Surah/Juz, refresh the audio
                if (changed) {
                    val state = _uiState.value
                    state.currentSurah?.let { observeVerseTimings(it.id, id) }
                    when {
                        state.currentSurah != null -> loadSurahDetail(state.currentSurah, preserveIndex = true, forceRefresh = true)
                        state.currentJuzId != null -> loadJuzDetail(state.currentJuzId, preserveIndex = true, forceRefresh = true)
                    }
                }
            }
        }
        viewModelScope.launch {
            preferencesManager.quranFontSizeArabic.collect { size -> _uiState.update { it.copy(fontSizeArabic = size) } }
        }
        viewModelScope.launch {
            preferencesManager.quranFontSizeTranslation.collect { size -> _uiState.update { it.copy(fontSizeTranslation = size) } }
        }
        viewModelScope.launch {
            preferencesManager.quranFontSizeTranscription.collect { size -> _uiState.update { it.copy(fontSizeTranscription = size) } }
        }
        var lastLang: String? = null
        viewModelScope.launch {
            preferencesManager.appLanguage.collect { lang ->
                val langChanged = lastLang != null && lastLang != lang
                lastLang = lang
                _uiState.update { it.copy(appLanguage = lang) }
                if (langChanged) {
                    val state = _uiState.value
                    when {
                        state.currentSurah != null -> loadSurahDetail(state.currentSurah, preserveIndex = true, forceRefresh = true)
                        state.currentJuzId != null -> loadJuzDetail(state.currentJuzId, preserveIndex = true, forceRefresh = true)
                    }
                }
            }
        }
    }

    private var surahDetailJob: Job? = null
    private var juzDetailJob: Job? = null

    private fun loadSurahs() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                repository.getSuras().collect { suras ->
                    if (suras.isEmpty()) {
                        repository.fetchSuras()
                    } else {
                        _uiState.update { it.copy(surahs = suras, isLoading = false) }
                    }
                }
            } catch (e: Exception) {
                val msg = "Surah listesi yüklenemedi: ${e.message}"
                _uiState.update { it.copy(error = msg, isLoading = false) }
                _uiEvent.emit(UiEvent.ShowSnackbar(msg))
            }
        }
    }

    fun loadSurahDetail(sura: SuraEntity, preserveIndex: Boolean = false, forceRefresh: Boolean = false) {
        surahDetailJob?.cancel()
        surahDetailJob = viewModelScope.launch {
            val oldIndex = _uiState.value.currentVerseIndex
            // DO NOT clear currentVerses to keep screen content during sync
            _uiState.update { it.copy(
                isLoading = true, 
                currentSurah = sura, 
                currentJuzId = null,
                currentVerseIndex = if (preserveIndex) oldIndex else -1 
            ) }
            val reciterId = preferencesManager.selectedReciterId.first()
            observeVerseTimings(sura.id, reciterId)
            
            // 1. Observe DB continuously (Offline-First)
            val dbJob = launch {
                repository.getVerses(sura.id).collect { verses ->
                    if (verses.isNotEmpty()) {
                        _uiState.update { it.copy(currentVerses = verses, isLoading = false) }
                        
                        // Prepare ExoPlayer with verses
                        val reciterName = com.ezanvakti.app.util.QuranConstants.getReciterName(reciterId)
                        val mediaItems = verses.mapIndexed { index, verse ->
                            val localFile = com.ezanvakti.app.util.QuranAudioStorageHelper.getVerseFile(reciterId, verse.suraId, verse.verseNumber, context)
                            val uri = if (verse.localAudioUri != null && verse.localAudioUri.contains(reciterId)) {
                                android.net.Uri.parse(verse.localAudioUri)
                            } else if (localFile.exists() && localFile.length() > 0L) {
                                android.net.Uri.fromFile(localFile)
                            } else if (com.ezanvakti.app.util.QuranAudioStorageHelper.fileExists(verse.localAudioPath) && verse.localAudioPath?.contains(reciterId) == true) {
                                android.net.Uri.fromFile(java.io.File(verse.localAudioPath))
                            } else {
                                android.net.Uri.parse(verse.audioUrl ?: "")
                            }

                            val metadata = androidx.media3.common.MediaMetadata.Builder()
                                .setTitle("${sura.name} Ayet ${verse.verseNumber}")
                                .setArtist(reciterName)
                                .build()

                            MediaItem.Builder()
                                .setUri(uri)
                                .setMediaId(index.toString())
                                .setMediaMetadata(metadata)
                                .build()
                        }
                        
                        // Only update player if items changed or URLs changed to avoid restart
                        val controller = mediaController
                        var urlsChanged = false
                        if (controller != null && controller.mediaItemCount == mediaItems.size && mediaItems.isNotEmpty()) {
                            val currentFirstUri = controller.getMediaItemAt(0).localConfiguration?.uri
                            val newFirstUri = mediaItems[0].localConfiguration?.uri
                            if (currentFirstUri != newFirstUri) {
                                urlsChanged = true
                            }
                        }
                        
                        if (controller != null && (controller.mediaItemCount != mediaItems.size || forceRefresh || urlsChanged)) {
                            val currentIndex = controller.currentMediaItemIndex
                            val wasPlaying = controller.isPlaying
                            
                            controller.stop()
                            controller.clearMediaItems()
                            controller.setMediaItems(mediaItems)
                            controller.prepare()
                            
                            if (preserveIndex && currentIndex != -1) {
                                controller.seekTo(currentIndex, 0L)
                                if (wasPlaying) controller.play()
                            }
                        }
                    }
                }
            }

            // 2. Fetch from background if online
            try {
                repository.fetchSurahDetail(sura.id, reciterId)
            } catch (e: Exception) {
                Log.e("QuranDebug", "Background fetch failed for sura ${sura.id}", e)
                // If DB is still empty after fetch failure, show error
                if (_uiState.value.currentVerses.isEmpty()) {
                    val msg = "Veri bulunamadı. Lütfen internetinizi kontrol edin."
                    _uiState.update { it.copy(error = msg, isLoading = false) }
                    _uiEvent.emit(UiEvent.ShowSnackbar(msg))
                }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun playPause() {
        val controller = mediaController ?: return
        if (uiState.value.currentVerses.isEmpty()) return
        
        if (controller.isPlaying) {
            controller.pause()
        } else {
            controller.play()
        }
    }

    fun seekToVerse(index: Int) {
        val controller = mediaController ?: return
        if (index in uiState.value.currentVerses.indices) {
            controller.seekTo(index, 0L)
            if (!controller.isPlaying) controller.play()
        }
    }

    fun setJuzTab(isJuz: Boolean) {
        _uiState.update { it.copy(isJuzTab = isJuz) }
    }

    fun loadJuzDetail(juzId: Int, preserveIndex: Boolean = false, forceRefresh: Boolean = false) {
        juzDetailJob?.cancel()
        juzDetailJob = viewModelScope.launch {
            val oldIndex = _uiState.value.currentVerseIndex
            _uiState.update { it.copy(
                isLoading = true, 
                currentSurah = null, 
                currentJuzId = juzId, 
                currentVerseIndex = if (preserveIndex) oldIndex else -1 
            ) }
            val reciterId = preferencesManager.selectedReciterId.first()
            observeJuzTimings(juzId, reciterId)
            
            // 1. Observe DB continuously
            val dbJob = launch {
                repository.getVersesByJuz(juzId).collect { verses ->
                    if (verses.isNotEmpty()) {
                        _uiState.update { it.copy(currentVerses = verses, isLoading = false) }
                        
                        val reciterName = com.ezanvakti.app.util.QuranConstants.getReciterName(reciterId)
                        val mediaItems = verses.mapIndexed { index, verse ->
                            val localFile = com.ezanvakti.app.util.QuranAudioStorageHelper.getVerseFile(reciterId, verse.suraId, verse.verseNumber, context)
                            val uri = if (verse.localAudioUri != null && verse.localAudioUri.contains(reciterId)) {
                                android.net.Uri.parse(verse.localAudioUri)
                            } else if (localFile.exists() && localFile.length() > 0L) {
                                android.net.Uri.fromFile(localFile)
                            } else if (com.ezanvakti.app.util.QuranAudioStorageHelper.fileExists(verse.localAudioPath) && verse.localAudioPath?.contains(reciterId) == true) {
                                android.net.Uri.fromFile(java.io.File(verse.localAudioPath))
                            } else {
                                android.net.Uri.parse(verse.audioUrl ?: "")
                            }

                            val suraName = _uiState.value.surahs.find { it.id == verse.suraId }?.name ?: "Sure"
                            val metadata = androidx.media3.common.MediaMetadata.Builder()
                                .setTitle("$suraName Ayet ${verse.verseNumber}")
                                .setArtist(reciterName)
                                .build()

                            MediaItem.Builder()
                                .setUri(uri)
                                .setMediaId(index.toString())
                                .setMediaMetadata(metadata)
                                .build()
                        }
                        val controller = mediaController
                        var urlsChanged = false
                        if (controller != null && controller.mediaItemCount == mediaItems.size && mediaItems.isNotEmpty()) {
                            val currentFirstUri = controller.getMediaItemAt(0).localConfiguration?.uri
                            val newFirstUri = mediaItems[0].localConfiguration?.uri
                            if (currentFirstUri != newFirstUri) {
                                urlsChanged = true
                            }
                        }
                        
                        if (controller != null && (controller.mediaItemCount != mediaItems.size || forceRefresh || urlsChanged)) {
                            val currentIndex = controller.currentMediaItemIndex
                            val wasPlaying = controller.isPlaying
                            
                            controller.stop()
                            controller.clearMediaItems()
                            controller.setMediaItems(mediaItems)
                            controller.prepare()
                            
                            if (preserveIndex && currentIndex != -1) {
                                controller.seekTo(currentIndex, 0L)
                                if (wasPlaying) controller.play()
                            }
                        }
                    }
                }
            }

            // 2. Fetch in background
            try {
                repository.fetchJuzDetail(juzId, reciterId)
            } catch (e: Exception) {
                Log.e("QuranDebug", "Network fetch failed for juz $juzId", e)
                if (_uiState.value.currentVerses.isEmpty()) {
                    _uiState.update { it.copy(error = "Veri bulunamadı.", isLoading = false) }
                }
            } finally {
               _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        controllerFuture?.let {
            MediaController.releaseFuture(it)
        }
        mediaController = null
    }
}

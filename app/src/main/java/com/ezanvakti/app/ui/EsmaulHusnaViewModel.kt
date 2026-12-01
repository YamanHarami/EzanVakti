package com.ezanvakti.app.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.ezanvakti.app.data.EsmaulHusnaName
import com.ezanvakti.app.data.EsmaulHusnaProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import com.ezanvakti.app.util.PreferencesManager
import com.ezanvakti.app.util.ReligiousContentLocalizer
import javax.inject.Inject
import androidx.lifecycle.viewModelScope

data class EsmaulHusnaUiState(
    val names: List<EsmaulHusnaName> = emptyList(),
    val currentPlayingIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class EsmaulHusnaViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val player = ExoPlayer.Builder(context)
        .setAudioAttributes(
            androidx.media3.common.AudioAttributes.Builder()
                .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MUSIC)
                .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                .build(),
            true
        )
        .setHandleAudioBecomingNoisy(true)
        .build()
    private val _uiState = MutableStateFlow(EsmaulHusnaUiState())
    val uiState = _uiState.asStateFlow()

    init {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _uiState.update { it.copy(isPlaying = isPlaying) }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val index = mediaItem?.mediaId?.toIntOrNull() ?: -1
                _uiState.update { it.copy(currentPlayingIndex = index) }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                val failingItem = player.currentMediaItem
                val failingUri = failingItem?.localConfiguration?.uri
                val errorMsg = "Ses hatası: ${error.message}"
                Log.e("EsmaDebug", "ExoPlayer Error: $errorMsg, URI: $failingUri", error)
                _uiState.update { it.copy(error = errorMsg, isPlaying = false) }
            }
        })
        
        observeLanguage()
        Log.d("EsmaDebug", "ViewModel initialized, preparing playlist...")
        preparePlaylist()
    }

    private fun observeLanguage() {
        viewModelScope.launch {
            preferencesManager.appLanguage.collect { lang ->
                val localizedNames = EsmaulHusnaProvider.getNames().map { 
                    ReligiousContentLocalizer.localizeEsma(it, lang) 
                }
                _uiState.update { it.copy(names = localizedNames) }
                preparePlaylist() // Re-prepare with localized metadata
            }
        }
    }

    private fun preparePlaylist() {
        val mediaItems = uiState.value.names.mapIndexed { index, name ->
            // Senkronizasyon düzeltmesi: 
            // 1. isim (Allah) için özel dosya, diğerleri için 1 kaydırılmış (01=Er-Rahman) koleksiyon
            val url = if (index == 0) {
                "https://archive.org/download/asmaulhusna99namesofallah/001.mp3"
            } else {
                "https://archive.org/download/audio99allahnames/${String.format("%02d", index)}.mp3"
            }
            Log.d("EsmaDebug", "Adding media item: $index -> $url")
            MediaItem.Builder()
                .setUri(url)
                .setMediaId(index.toString())
                .setMediaMetadata(
                    androidx.media3.common.MediaMetadata.Builder()
                        .setTitle(name.name)
                        .setSubtitle(name.meaning)
                        .build()
                )
                .build()
        }
        player.setMediaItems(mediaItems)
        player.prepare()
    }

    fun togglePlayPause() {
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED) {
                player.seekTo(0, 0)
            }
            player.play()
        }
    }

    fun playName(index: Int) {
        if (index in uiState.value.names.indices) {
            player.seekTo(index, 0)
            player.play()
        }
    }

    override fun onCleared() {
        super.onCleared()
        player.release()
    }
}

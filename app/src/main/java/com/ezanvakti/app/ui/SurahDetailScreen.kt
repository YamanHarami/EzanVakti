package com.ezanvakti.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.ezanvakti.app.R
import com.ezanvakti.app.data.local.entity.VerseEntity
import com.ezanvakti.app.util.QuranUtils
import com.ezanvakti.app.util.QuranConstants

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahDetailScreen(
    viewModel: QuranViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()

    // Determine if we are showing the Bismillah header
    val showBismillahHeader = if (state.isJuzTab) {
        val firstVerse = state.currentVerses.firstOrNull()
        firstVerse != null && firstVerse.verseNumber == 1 && firstVerse.suraId != 9
    } else {
        state.currentSurah?.id != 9
    }

    // Smooth Auto-scroll to current verse
    LaunchedEffect(state.currentVerseIndex) {
        if (state.currentVerseIndex >= 0 && state.isPlaying) {
            val baseIndex = if (showBismillahHeader) 1 else 0
            val targetIndex = state.currentVerseIndex + baseIndex
            
            // Centering logic: shift item down by half the viewport height, adjusted slightly for item height
            val viewportHeight = listState.layoutInfo.viewportSize.height
            val centerOffset = if (viewportHeight > 0) -(viewportHeight / 2) + 250 else -400
            
            // Always scroll to keep it centered
            listState.animateScrollToItem(index = targetIndex, scrollOffset = centerOffset)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        val currentJuzId = state.currentJuzId
                        val currentSurah = state.currentSurah
                        Text(
                            text = if (currentJuzId != null) stringResource(R.string.juz_format, currentJuzId)
                                   else currentSurah?.let { QuranUtils.getLocalizedName(it.id, state.appLanguage) } ?: stringResource(R.string.surah_detail),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = state.currentSurah?.nameArabic ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        state.selectedReciterId?.let { id ->
                            Text(
                                text = stringResource(R.string.reciter, QuranConstants.getReciterName(id)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.playPause() }) {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = stringResource(R.string.play_pause),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.playPause() },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            ) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = stringResource(R.string.play_pause)
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            if (state.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    if (showBismillahHeader) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                    fontSize = 26.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    itemsIndexed(
                        items = state.currentVerses,
                        key = { _, verse -> verse.id } // Performance optimization
                    ) { index, verse ->
                        val isCurrent = index == state.currentVerseIndex
                        
                        AyahRow(
                            verse = verse,
                            isHighlighted = isCurrent,
                            fontSizeArabic = state.fontSizeArabic,
                            fontSizeTranslation = state.fontSizeTranslation,
                            fontSizeTranscription = state.fontSizeTranscription,
                            playbackProgressMs = if (isCurrent) state.playbackProgressMs else -1L,
                            timings = state.verseTimings["${verse.suraId}_${verse.verseNumber}"] ?: emptyList(),
                            onClick = { viewModel.seekToVerse(index) }
                        )

                        if (index < state.currentVerses.size - 1) {
                            HorizontalDivider(
                                modifier = Modifier
                                    .padding(vertical = 12.dp)
                                    .padding(horizontal = 8.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AyahRow(
    verse: VerseEntity,
    isHighlighted: Boolean,
    fontSizeArabic: Int,
    fontSizeTranslation: Int,
    fontSizeTranscription: Int,
    playbackProgressMs: Long,
    timings: List<com.ezanvakti.app.data.local.entity.VerseTimingEntity>,
    onClick: () -> Unit
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (isHighlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) 
                      else Color.Transparent,
        label = "bg_anim"
    )
    val highlightColor = Color(0xFFFFD700) // Premium Gold

    // Find active word index based on timing (Robust detection)
    val activeWordIndex = if (isHighlighted && playbackProgressMs >= 0 && timings.isNotEmpty()) {
        val progress = playbackProgressMs.toFloat()
        val found = timings.find { progress >= it.startTime && progress <= it.endTime }?.wordIndex 
            ?: timings.findLast { progress >= it.endTime }?.wordIndex 
            ?: -1
            
        found
    } else -1

    // Animated Font Sizes
    val animatedArabicSize by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isHighlighted) fontSizeArabic * 1.15f else fontSizeArabic.toFloat(),
        label = "arabic_size_anim"
    )
    val animatedTranslationSize by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isHighlighted) fontSizeTranslation * 1.1f else fontSizeTranslation.toFloat(),
        label = "translation_size_anim"
    )
    val animatedTranscriptionSize by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isHighlighted) fontSizeTranscription * 1.1f else fontSizeTranscription.toFloat(),
        label = "transcription_size_anim"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = "${verse.verseNumber}. ",
                style = MaterialTheme.typography.labelSmall,
                color = if (isHighlighted) highlightColor else MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                text = buildHighlightedText(verse.text, activeWordIndex, highlightColor, isHighlighted),
                fontSize = animatedArabicSize.sp,
                fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Right,
                lineHeight = (animatedArabicSize * 1.6f).sp,
                modifier = Modifier.weight(1f),
                color = if (isHighlighted && activeWordIndex == -1) highlightColor else MaterialTheme.colorScheme.onSurface
            )
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Text(
            text = buildHighlightedText(QuranUtils.formatTranscription(verse.transcription), activeWordIndex, highlightColor, isHighlighted),
            fontSize = animatedTranscriptionSize.sp,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
            ),
            color = if (isHighlighted && activeWordIndex != -1) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFFF57C00),
            textAlign = TextAlign.Left,
            lineHeight = (animatedTranscriptionSize * 1.4f).sp,
            modifier = Modifier.fillMaxWidth().padding(end = 24.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = verse.translation,
            fontSize = animatedTranslationSize.sp,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isHighlighted) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Left,
            lineHeight = (animatedTranslationSize * 1.5f).sp,
            modifier = Modifier.fillMaxWidth().padding(end = 24.dp)
        )
    }
}

@Composable
fun buildHighlightedText(
    text: String,
    activeIndex: Int,
    highlightColor: Color,
    isVerseHighlighted: Boolean
): androidx.compose.ui.text.AnnotatedString {
    // List of common Arabic Tajweed/Stop signs that should not be counted as words
    val stopSigns = setOf(
        "ج", "صلے", "قلے", "لا", "ط", "م", "ۛ", "ۚ", "ۖ", "ۗ", "ۘ", "ۙ", "ۜ", "۞", "۩"
    )

    val words = text.trim().split(Regex("\\s+"))
    return androidx.compose.ui.text.buildAnnotatedString {
        var wordCounter = 0
        words.forEachIndexed { index, word ->
            // Clean the word for checking (remove common diacritics that might be attached to stop signs)
            val cleanWord = word.trim()
            
            // Check if this "word" is actually a Tajweed/Stop sign
            val isStopSign = stopSigns.contains(cleanWord) || 
                            (cleanWord.length == 1 && cleanWord[0].code in 0x06D6..0x06ED)

            if (!isStopSign) {
                wordCounter++
            }

            val isWordActive = isVerseHighlighted && activeIndex == wordCounter && !isStopSign
            
            if (isWordActive) {
                withStyle(style = androidx.compose.ui.text.SpanStyle(
                    color = highlightColor, 
                    fontWeight = FontWeight.ExtraBold
                )) {
                    append(word)
                }
            } else {
                append(word)
            }
            
            if (index < words.size - 1) append(" ")
        }
    }
}

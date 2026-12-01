package com.ezanvakti.app.data.remote

import kotlinx.serialization.Serializable

@Serializable
data class QuranResponse<T>(
    val code: Int,
    val status: String,
    val data: T
)

@Serializable
data class SurahDto(
    val number: Int,
    val name: String,
    val englishName: String,
    val englishNameTranslation: String,
    val numberOfAyahs: Int,
    val revelationType: String
)

@Serializable
data class SurahShortDto(
    val number: Int,
    val name: String,
    val englishName: String
)

@Serializable
data class SurahDetailDto(
    val number: Int,
    val name: String,
    val englishName: String,
    val ayahs: List<AyahDto>,
    val edition: EditionDto
)

@Serializable
data class EditionDto(
    val identifier: String,
    val language: String,
    val name: String,
    val englishName: String,
    val format: String,
    val type: String
)

@Serializable
data class AyahDto(
    val number: Int,
    val audio: String? = null,
    val text: String,
    val numberInSurah: Int,
    val juz: Int,
    val surah: SurahShortDto? = null
)

@Serializable
data class JuzDetailDto(
    val number: Int,
    val ayahs: List<AyahDto>
)

@Serializable
data class ChapterRecitationResponse(
    val audio_file: AudioFileDto
)

@Serializable
data class AudioFileDto(
    val id: Int? = null,
    val chapter_id: Int? = null,
    val audio_url: String? = null,
    val timestamps: List<VerseTimingDto>? = null
)

@Serializable
data class VerseTimingDto(
    val verse_key: String,
    val timestamp_from: Float? = null,
    val timestamp_to: Float? = null,
    val duration: Float? = null,
    val segments: kotlinx.serialization.json.JsonArray? = null
)

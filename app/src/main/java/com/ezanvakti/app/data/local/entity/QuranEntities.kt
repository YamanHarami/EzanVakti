package com.ezanvakti.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "suras")
data class SuraEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val nameArabic: String,
    val verseCount: Int,
    val revelationPlace: String
)

@Entity(
    tableName = "verses",
    indices = [
        androidx.room.Index(value = ["suraId", "verseNumber"], unique = true),
        androidx.room.Index(value = ["juz"])
    ]
)
data class VerseEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val suraId: Int,
    val verseNumber: Int,
    val text: String, // Arabic text
    val translation: String, // Turkish translation
    val transcription: String, // Turkish transcription (Okunuş)
    val juz: Int, // Juz number (1-30)
    val audioUrl: String? = null,
    val localAudioPath: String? = null,
    val localAudioUri: String? = null,
    val translationLang: String = "tr", // "tr" or "de"
    val timestampMs: Long? = null // For sync player
)

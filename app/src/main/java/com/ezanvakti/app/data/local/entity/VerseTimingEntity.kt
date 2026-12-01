package com.ezanvakti.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(
    tableName = "verse_timings",
    indices = [
        androidx.room.Index(value = ["suraId", "verseNumber", "reciterId"]),
        androidx.room.Index(value = ["reciterId"])
    ]
)
data class VerseTimingEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val suraId: Int,
    val verseNumber: Int,
    val reciterId: String,
    val wordIndex: Int,
    val startTime: Float,
    val endTime: Float
)

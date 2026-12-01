package com.ezanvakti.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "dualar")
data class DuaEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val titleDe: String? = null,
    val contentArabic: String,
    val contentTurkish: String,
    val contentDe: String? = null,
    val transcription: String,
    val transcriptionDe: String? = null,
    val category: String,
    val categoryDe: String? = null,
    val source: String? = null,
    val isFavorite: Boolean = false
)

package com.ezanvakti.app.data.local.entity

import androidx.room.*

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val author: String,
    val description: String,
    val category: String,
    val coverUrl: String,
    val downloadUrl: String,
    val localPath: String? = null,
    val localUri: String? = null,
    val isDownloaded: Boolean = false,
    val fileSize: Long = 0L
)

package com.ezanvakti.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "zikirs")
data class ZikirEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val meaning: String = "",
    val arabic: String = "",
    val pronunciation: String = "",
    val targetCount: Int = 0,
    val currentCount: Int = 0,
    val totalCount: Int = 0,
    val isPredefined: Boolean = false,
    val lastUpdateTime: Long = System.currentTimeMillis()
)

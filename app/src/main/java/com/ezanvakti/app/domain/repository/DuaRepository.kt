package com.ezanvakti.app.domain.repository

import com.ezanvakti.app.data.local.entity.DuaEntity
import kotlinx.coroutines.flow.Flow

interface DuaRepository {
    fun getAllDualar(): Flow<List<DuaEntity>>
    fun getDualarByCategory(category: String): Flow<List<DuaEntity>>
    fun getCategories(): Flow<List<String>>
    suspend fun getDuaById(id: Int): DuaEntity?
    suspend fun updateDua(dua: DuaEntity)
    suspend fun preloadDualar()
}

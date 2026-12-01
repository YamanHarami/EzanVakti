package com.ezanvakti.app.domain.repository

import com.ezanvakti.app.data.local.entity.ZikirEntity
import kotlinx.coroutines.flow.Flow

interface ZikirRepository {
    fun getAllZikirs(): Flow<List<ZikirEntity>>
    suspend fun getZikirById(id: Int): ZikirEntity?
    suspend fun insertZikir(zikir: ZikirEntity): Long
    suspend fun updateZikir(zikir: ZikirEntity)
    suspend fun deleteZikir(zikir: ZikirEntity)
    suspend fun updateCount(id: Int, count: Int)
    suspend fun incrementTotalCount(id: Int, increment: Int)
    suspend fun initializePredefinedZikirs()
}

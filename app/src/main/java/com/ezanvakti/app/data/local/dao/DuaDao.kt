package com.ezanvakti.app.data.local.dao

import androidx.room.*
import com.ezanvakti.app.data.local.entity.DuaEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DuaDao {
    @Query("SELECT * FROM dualar ORDER BY id ASC")
    fun getAllDualar(): Flow<List<DuaEntity>>

    @Query("SELECT * FROM dualar WHERE category = :category ORDER BY id ASC")
    fun getDualarByCategory(category: String): Flow<List<DuaEntity>>

    @Query("SELECT * FROM dualar WHERE id = :id")
    suspend fun getDuaById(id: Int): DuaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDualar(dualar: List<DuaEntity>)

    @Update
    suspend fun updateDua(dua: DuaEntity)

    @Query("SELECT DISTINCT category FROM dualar")
    fun getCategories(): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM dualar")
    suspend fun getDuaCount(): Int
}

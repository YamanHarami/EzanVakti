package com.ezanvakti.app.data.local.dao

import androidx.room.*
import com.ezanvakti.app.data.local.entity.ZikirEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ZikirDao {
    @Query("SELECT * FROM zikirs ORDER BY lastUpdateTime DESC")
    fun getAllZikirs(): Flow<List<ZikirEntity>>

    @Query("SELECT * FROM zikirs WHERE id = :id")
    suspend fun getZikirById(id: Int): ZikirEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertZikir(zikir: ZikirEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertZikirs(zikirs: List<ZikirEntity>)

    @Update
    suspend fun updateZikir(zikir: ZikirEntity)

    @Delete
    suspend fun deleteZikir(zikir: ZikirEntity)

    @Query("UPDATE zikirs SET currentCount = :count, lastUpdateTime = :timestamp WHERE id = :id")
    suspend fun updateCount(id: Int, count: Int, timestamp: Long)

    @Query("UPDATE zikirs SET totalCount = totalCount + :increment, lastUpdateTime = :timestamp WHERE id = :id")
    suspend fun incrementTotalCount(id: Int, increment: Int, timestamp: Long)

    @Query("DELETE FROM zikirs WHERE isPredefined = 1")
    suspend fun deletePredefinedZikirs()

    @Query("SELECT COUNT(*) FROM zikirs")
    suspend fun getZikirsCount(): Int
}

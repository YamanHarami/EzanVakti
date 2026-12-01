package com.ezanvakti.app.domain.repository

import com.ezanvakti.app.data.local.dao.QuranDao
import com.ezanvakti.app.data.local.entity.SuraEntity
import com.ezanvakti.app.data.local.entity.VerseEntity
import com.ezanvakti.app.data.remote.QuranApiService
import com.ezanvakti.app.util.AppConstants
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

interface QuranRepository {
    fun getSuras(): Flow<List<SuraEntity>>
    fun getVerses(suraId: Int): Flow<List<VerseEntity>>
    fun getVersesByJuz(juzId: Int): Flow<List<VerseEntity>>
    suspend fun fetchSuras()
    suspend fun fetchSurahDetail(suraId: Int, reciterId: String = AppConstants.ReciterIds.ALAFASY)
    suspend fun fetchJuzDetail(juzId: Int, reciterId: String = AppConstants.ReciterIds.ALAFASY)
    suspend fun downloadFullQuran(reciterId: String)
    suspend fun syncAllMetadata(reciterId: String)
    suspend fun scanLocalFiles()
    suspend fun clearLocalLinks()
    fun getDownloadedVerseCount(reciterId: String): Flow<Int>
    fun getDownloadedSuraTimingCount(reciterId: String): Flow<Int>
    fun getVerseTimings(suraId: Int, reciterId: String): Flow<List<com.ezanvakti.app.data.local.entity.VerseTimingEntity>>
    fun getVerseTimingsByJuz(juzId: Int, reciterId: String): Flow<List<com.ezanvakti.app.data.local.entity.VerseTimingEntity>>
    suspend fun fetchVerseTimings(suraId: Int, reciterId: String)
    suspend fun syncAllTimings(reciterId: String, onProgress: ((Int) -> Unit)? = null)
}

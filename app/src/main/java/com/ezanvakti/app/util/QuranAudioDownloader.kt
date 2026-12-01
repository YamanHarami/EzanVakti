package com.ezanvakti.app.util

import android.content.Context
import com.ezanvakti.app.data.local.dao.QuranDao
import com.ezanvakti.app.data.local.entity.VerseEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QuranAudioDownloader @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val quranDao: QuranDao
) {
    private val downloadClient by lazy {
        okHttpClient.newBuilder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Downloads a single verse directly and updates the local database path immediately.
     */
    suspend fun downloadVerse(verse: VerseEntity, reciterId: String): Boolean = withContext(Dispatchers.IO) {
        val existingFile = QuranAudioStorageHelper.getVerseFile(reciterId, verse.suraId, verse.verseNumber, context)
        if (existingFile.exists() && existingFile.length() > 0L) {
            quranDao.updateVerseLocalPath(verse.suraId, verse.verseNumber, existingFile.absolutePath)
            return@withContext true
        }

        val audioUrl = verse.audioUrl ?: return@withContext false
        val targetDir = QuranAudioStorageHelper.getReciterDir(reciterId, context)
        if (!targetDir.exists()) targetDir.mkdirs()

        val fileName = QuranAudioStorageHelper.getVerseFileName(reciterId, verse.suraId, verse.verseNumber)
        val targetFile = File(targetDir, fileName)
        val tempFile = File(targetDir, "$fileName.tmp")

        try {
            val request = Request.Builder().url(audioUrl).build()
            downloadClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext false
                val body = response.body ?: return@withContext false
                FileOutputStream(tempFile).use { output ->
                    body.byteStream().use { input ->
                        input.copyTo(output)
                    }
                }
            }
            if (tempFile.exists() && tempFile.length() > 0L) {
                if (targetFile.exists()) targetFile.delete()
                val moved = tempFile.renameTo(targetFile)
                val finalFile = if (moved) targetFile else tempFile
                quranDao.updateVerseLocalPath(verse.suraId, verse.verseNumber, finalFile.absolutePath)
                return@withContext true
            }
            false
        } catch (e: Exception) {
            tempFile.delete()
            false
        }
    }

    /**
     * Downloads multiple verses in bounded parallel batches without overwhelming Android's DownloadManager.
     */
    suspend fun downloadVerses(verses: List<VerseEntity>, reciterId: String) {
        verses.chunked(6).forEach { batch ->
            coroutineScope {
                batch.map { verse ->
                    async(Dispatchers.IO) {
                        downloadVerse(verse, reciterId)
                    }
                }.awaitAll()
            }
        }
    }
}

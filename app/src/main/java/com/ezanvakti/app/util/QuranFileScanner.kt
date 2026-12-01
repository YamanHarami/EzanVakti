package com.ezanvakti.app.util

import com.ezanvakti.app.data.local.dao.QuranDao
import kotlinx.coroutines.flow.first
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QuranFileScanner @Inject constructor(
    private val quranDao: QuranDao,
    private val preferencesManager: PreferencesManager
) {
    /**
     * Scans multiple storage locations for Quran audio files and updates the database links.
     */
    suspend fun scanAndLinkFiles() {
        val selectedReciter = preferencesManager.selectedReciterId.first()
        val baseDirs = QuranAudioStorageHelper.getAllPossibleBaseDirs(preferencesManager.getContext())
        
        baseDirs.forEach { baseDir ->
            if (baseDir.exists() && baseDir.isDirectory) {
                val reciterDir = File(baseDir, selectedReciter)
                if (reciterDir.exists() && reciterDir.isDirectory) {
                    reciterDir.listFiles()?.forEach { audioFile ->
                        if (audioFile.isFile && audioFile.extension.equals("mp3", ignoreCase = true)) {
                            parseFileName(audioFile.name)?.let { (sura, ayah) ->
                                quranDao.updateVerseLocalPath(sura, ayah, audioFile.absolutePath)
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Clears all local path links in the database. 
     * Note: This doesn't delete the files, just the DB links.
     */
    suspend fun clearAllLinks() {
        quranDao.clearLocalPaths()
    }

    /**
     * Logic to parse filename back to sura and ayah.
     * Expected format: reciter_001_007.mp3
     */
    private fun parseFileName(fileName: String): Pair<Int, Int>? {
        return try {
            val cleanName = fileName.removeSuffix(".mp3")
            // Format: {reciterId}_{sura}_{ayah}
            // We need to be careful if reciterId contains underscores.
            // Simplified: we know it ends with _SSS_AAA
            val parts = cleanName.split("_")
            if (parts.size >= 3) {
                val ayahStr = parts.last()
                val suraStr = parts[parts.size - 2]
                Pair(suraStr.toInt(), ayahStr.toInt())
            } else null
        } catch (e: Exception) {
            null
        }
    }
}

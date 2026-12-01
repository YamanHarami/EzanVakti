package com.ezanvakti.app.util

import android.content.Context
import android.os.Environment
import java.io.File

object QuranAudioStorageHelper {

    private const val BASE_FOLDER = "EzanVakti/QuranAudio"

    /**
     * Returns a list of all possible base directories for Quran audio (app-specific + legacy public).
     */
    fun getAllPossibleBaseDirs(context: Context? = null): List<File> {
        val list = mutableListOf<File>()
        context?.getExternalFilesDir(Environment.DIRECTORY_MUSIC)?.let {
            list.add(File(it, "QuranAudio"))
        }
        list.add(File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), BASE_FOLDER))
        list.add(File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), BASE_FOLDER))
        return list
    }

    /**
     * Returns the base directory for Quran audio files.
     * Prefers app-specific external storage if context is provided, falling back to public Documents.
     */
    fun getBaseAudioDir(context: Context? = null): File {
        if (context != null) {
            val appExternal = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
            if (appExternal != null) {
                return File(appExternal, "QuranAudio")
            }
        }
        val documentsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        return File(documentsDir, BASE_FOLDER)
    }

    /**
     * Returns the specific folder for a reciter.
     */
    fun getReciterDir(reciterId: String, context: Context? = null): File {
        return File(getBaseAudioDir(context), reciterId)
    }

    /**
     * Generates a standardized filename for a verse audio file.
     * Format: reciter_sura_verse.mp3 (e.g., ar.abdulbasitmurattal_001_007.mp3)
     */
    fun getVerseFileName(reciterId: String, suraId: Int, verseNumber: Int): String {
        val s = suraId.toString().padStart(3, '0')
        val v = verseNumber.toString().padStart(3, '0')
        return "${reciterId}_${s}_${v}.mp3"
    }

    /**
     * Returns an existing File for a verse across any known location, or the primary target File.
     */
    fun getVerseFile(reciterId: String, suraId: Int, verseNumber: Int, context: Context? = null): File {
        val fileName = getVerseFileName(reciterId, suraId, verseNumber)
        for (base in getAllPossibleBaseDirs(context)) {
            val candidate = File(File(base, reciterId), fileName)
            if (candidate.exists() && candidate.length() > 0L) {
                return candidate
            }
        }
        return File(getReciterDir(reciterId, context), fileName)
    }

    /**
     * Checks if the local audio file exists.
     */
    fun isVerseDownloaded(reciterId: String, suraId: Int, verseNumber: Int, context: Context? = null): Boolean {
        val file = getVerseFile(reciterId, suraId, verseNumber, context)
        return file.exists() && file.length() > 0L
    }
    
    /**
     * Checks if a custom path exists.
     */
    fun fileExists(path: String?): Boolean {
        if (path == null) return false
        return File(path).exists()
    }

    /**
     * Counts the number of downloaded mp3 files for a specific reciter.
     */
    fun getDownloadedVerseCount(reciterId: String): Int {
        val dir = getReciterDir(reciterId)
        if (!dir.exists() || !dir.isDirectory) return 0
        return dir.listFiles { _, name -> name.endsWith(".mp3") }?.size ?: 0
    }
}

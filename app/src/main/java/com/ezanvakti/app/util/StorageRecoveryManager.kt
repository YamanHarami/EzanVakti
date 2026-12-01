package com.ezanvakti.app.util

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.ezanvakti.app.data.local.dao.LibraryDao
import com.ezanvakti.app.data.local.dao.QuranDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StorageRecoveryManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val libraryDao: LibraryDao,
    private val quranDao: QuranDao,
    private val preferencesManager: PreferencesManager
) {

    /**
     * Scans the provided tree URI for books and Quran audio using direct ContentResolver queries for high performance.
     */
    suspend fun recoverFiles(treeUri: Uri, onStep: (String) -> Unit): Int = withContext(Dispatchers.IO) {
        android.util.Log.d("StorageRecovery", "Efficient scan started for: $treeUri")
        onStep("Analiz başlatılıyor...")
        var recoveredCount = 0

        try {
            val contentResolver = context.contentResolver
            val treeDocumentId = android.provider.DocumentsContract.getTreeDocumentId(treeUri)

            // 1. Fetch all books from DB once
            val books = libraryDao.getAllBooksOnce()
            
            // 2. Scan for Books and QuranAudio folders specifically
            val childrenUri = android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocumentId)
            val projection = arrayOf(
                android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME
            )

            var booksDocId: String? = null
            var quranDocId: String? = null

            contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndexOrThrow(android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME)

                while (cursor.moveToNext()) {
                    val docId = cursor.getString(idIdx)
                    val displayName = cursor.getString(nameIdx) ?: ""
                    if (displayName.equals("Books", ignoreCase = true)) booksDocId = docId
                    else if (displayName.equals("QuranAudio", ignoreCase = true)) quranDocId = docId
                }
            }
            
            // 3. Process Books first
            var booksCount = 0
            if (booksDocId != null) {
                onStep("Kitaplar klasörü taranıyor...")
                booksCount = scanBooksFolder(treeUri, booksDocId!!, books)
            } else {
                onStep("Kitaplar aranıyor...")
                booksCount = scanBooksFolder(treeUri, treeDocumentId, books)
            }
            recoveredCount += booksCount
            if (booksCount > 0) {
                onStep("$booksCount kitap başarıyla kurtarıldı.")
            }

            // 4. Process Quran Audio second
            if (quranDocId != null) {
                onStep("Kur'an sesleri analiz ediliyor...")
                recoveredCount += scanQuranFolder(treeUri, quranDocId!!, onStep)
            }

        } catch (e: Exception) {
            android.util.Log.e("StorageRecovery", "Scan failed", e)
            throw e
        }

        android.util.Log.d("StorageRecovery", "Scan finished. Total items: $recoveredCount")
        recoveredCount
    }

    private suspend fun scanBooksFolder(treeUri: Uri, folderDocId: String, books: List<com.ezanvakti.app.data.local.entity.BookEntity>): Int {
        var count = 0
        val childrenUri = android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, folderDocId)
        val projection = arrayOf(
            android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )

        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndexOrThrow(android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME)

            while (cursor.moveToNext()) {
                val docId = cursor.getString(idIdx)
                val displayName = cursor.getString(nameIdx) ?: ""

                if (displayName.lowercase().endsWith(".pdf")) {
                    val bookId = displayName.substringAfterLast("_").substringBeforeLast(".")
                    books.find { it.id == bookId }?.let { book ->
                        val fileUri = android.provider.DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        // Directly link the SAF URI without copying, as requested by the user
                        libraryDao.updateLocalUri(book.id, fileUri.toString())
                        count++
                        android.util.Log.d("StorageRecovery", "Linked book directly: $displayName -> $fileUri")
                    }
                }
            }
        }
        return count
    }

    private suspend fun scanQuranFolder(treeUri: Uri, folderDocId: String, onStep: (String) -> Unit): Int {
        var count = 0
        val recitersUri = android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, folderDocId)
        val projection = arrayOf(
            android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            android.provider.DocumentsContract.Document.COLUMN_MIME_TYPE
        )

        val selectedReciter = preferencesManager.selectedReciterId.first()
        // Iterate reciter folders
        context.contentResolver.query(recitersUri, projection, null, null, null)?.use { reciterCursor ->
            val rIdIdx = reciterCursor.getColumnIndexOrThrow(android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val rNameIdx = reciterCursor.getColumnIndexOrThrow(android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val rMimeIdx = reciterCursor.getColumnIndexOrThrow(android.provider.DocumentsContract.Document.COLUMN_MIME_TYPE)

            while (reciterCursor.moveToNext()) {
                val reciterDocId = reciterCursor.getString(rIdIdx)
                val reciterId = reciterCursor.getString(rNameIdx)
                val mimeType = reciterCursor.getString(rMimeIdx)

                if (mimeType == android.provider.DocumentsContract.Document.MIME_TYPE_DIR && reciterId == selectedReciter) {
                    onStep("Hafız: $reciterId taranıyor...")
                    
                    // Scan audio files inside reciter folder
                    val audioUri = android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, reciterDocId)
                    context.contentResolver.query(audioUri, projection, null, null, null)?.use { audioCursor ->
                        val aIdIdx = audioCursor.getColumnIndexOrThrow(android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                        val aNameIdx = audioCursor.getColumnIndexOrThrow(android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME)

                        while (audioCursor.moveToNext()) {
                            val audioDocId = audioCursor.getString(aIdIdx)
                            val fileName = audioCursor.getString(aNameIdx)

                            if (fileName.lowercase().endsWith(".mp3")) {
                                parseFileName(fileName, reciterId)?.let { (sura, ayah) ->
                                    val fileUri = android.provider.DocumentsContract.buildDocumentUriUsingTree(treeUri, audioDocId)
                                    quranDao.updateVerseLocalUri(sura, ayah, fileUri.toString())
                                    count++
                                }
                            }
                        }
                    }
                }
            }
        }
        return count
    }

    private fun parseFileName(fileName: String, reciterId: String): Pair<Int, Int>? {
        return try {
            val cleanName = fileName.removeSuffix(".mp3")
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

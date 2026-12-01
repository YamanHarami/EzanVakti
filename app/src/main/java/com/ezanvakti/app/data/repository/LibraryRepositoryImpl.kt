package com.ezanvakti.app.data.repository

import android.content.Context
import com.ezanvakti.app.data.local.dao.LibraryDao
import com.ezanvakti.app.data.local.entity.BookEntity
import com.ezanvakti.app.domain.repository.LibraryRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LibraryRepositoryImpl @Inject constructor(
    private val libraryDao: LibraryDao,
    private val okHttpClient: OkHttpClient,
    @ApplicationContext private val context: Context
) : LibraryRepository {

    override fun getBooks(): Flow<List<BookEntity>> = libraryDao.getAllBooks()

    override suspend fun syncBooks() {
        val mockBooks = listOf(
            // --- İLMİHAL ---
            BookEntity("101", "Se'âdet-i Ebediyye", "Hüseyin Hilmi Işık", "Tam İlmihal; İslam'ın tüm fıkhi ve akadi konularını kapsayan dev eser.", "İlmihal", "https://archive.org/services/img/saadeti-ebediyye-tam-ilmihal", "https://www.hakikatkitabevi.net/downloads/001.pdf", null, null, false, 35000000L),
            BookEntity("13", "Kimya-yı Saadet", "İmam Gazali", "Ahlak ve tasavvuf dünyasının en büyük eserlerinden biri.", "İlmihal", "https://archive.org/services/img/kimyayi-saadet-imam-gazali", "https://www.ahmettunalilar.com/Kitaplar/imam_Gazali-Kimya-yi_Saadet.PDF", null, null, false, 25000000L),
            BookEntity("14", "Hidayet Rehberi", "İmam Gazali", "Dini hayat için temel rehber ve öğütler.", "İlmihal", "https://archive.org/services/img/hidayet-rehberi-imam-gazali", "https://www.ahmettunalilar.com/Kitaplar/imam_Gazali-Hidayet_Rehberi.pdf", null, null, false, 12000000L),
            
            // --- SİYER & TARİH ---
            BookEntity("5", "Siyer-i Nebi", "Salih Suruç", "Efendimiz'in (sav) hayatı.", "Siyer", "https://archive.org/services/img/siyeriNebi_201601", "https://webdosyasp.diyanet.gov.tr/muftuluk/UserFiles/tekirdag/Ilceler/cerkezkoy/UserFiles/Files/Siyer-i%20Nebi%2032.%20BASKI%20(3)_5a5b8667-e54c-4275-ae29-ac91dcaf42cb.pdf", null, null, false, 12000000L),
            BookEntity("15", "Ayetlerin Nüzül Sebebi", "Derleme", "Kuran-ı Kerim ayetlerinin iniş bağlamları.", "Siyer", "https://archive.org/services/img/nuzul-sebepleri-tefsiri", "https://www.ahmettunalilar.com/Kitaplar/Ayetlerin_Nuzul_Sebebi.pdf", null, null, false, 18000000L),
            BookEntity("103", "Menâkıb-ı Çihâr Yâr-i Güzîn", "Hakikat Kitabevi", "Peygamberimiz'in dört halifesinin ve eshabın hayatı.", "Siyer", "https://archive.org/services/img/menakibi-cihar-yari-guzin", "https://www.hakikatkitabevi.net/downloads/003.pdf", null, null, false, 15000000L),
            BookEntity("107", "İngiliz Câsûsunun İ'tirâfları", "M. Sıddık Gümüş", "İslam dünyasında kurulan tuzaklar ve tarihi gerçekler.", "Siyer", "https://archive.org/services/img/ingiliz-casusunun-itiraflari", "https://www.hakikatkitabevi.net/downloads/007.pdf", null, null, false, 8000000L),
 
            // --- DUA & NAMAZ ---
            BookEntity("105", "Namâz Kitâbı", "Hakikat Kitabevi", "Namâzın tüm detayları, şartları ve doğru kılınış rehberi.", "Dua", "https://archive.org/services/img/namaz-kitabi-hakikat", "https://www.hakikatkitabevi.net/downloads/005.pdf", null, null, false, 10000000L),
            BookEntity("16", "Esmaül Hüsna", "İmam Gazali", "Allah'ın güzel isimlerinin manaları ve sırları.", "Dua", "https://archive.org/services/img/imam-i-gazali-esma-ul-husna-serhi", "https://www.ahmettunalilar.com/Kitaplar/imam_Gazali-Esmaul_Husna.pdf", null, null, false, 10000000L),
            BookEntity("9", "Dualar ve Zikirler", "Diyanet", "Kuran ve Sünnet duaları.", "Dua", "https://archive.org/services/img/dualar-ve-zikirler-kitabi", "https://webdosyasp.diyanet.gov.tr/muftuluk/UserFiles/tekirdag/Ilceler/cerkezkoy/UserFiles/Files/Dualar_0c5b8b8c-5f4c-4275-ae29-ac91dcaf42cb.pdf", null, null, false, 7000000L)
        )
        
        // Auto-detect existing local storage status
        val existingBooks = try { 
            libraryDao.getAllBooksOnce() 
        } catch (e: Exception) { 
            emptyList<BookEntity>() 
        }

        val persistedPermissions = context.contentResolver.persistedUriPermissions

        val syncedBooks = mockBooks.map { mockBook ->
            val existing = existingBooks.find { it.id == mockBook.id }
            val appFile = getAppBookFile(mockBook)
            val legacyFile = getPublicBookFile(mockBook)
            
            when {
                appFile.exists() && appFile.length() > 0L -> mockBook.copy(isDownloaded = true, localPath = appFile.absolutePath)
                legacyFile.exists() && legacyFile.length() > 0L -> mockBook.copy(isDownloaded = true, localPath = legacyFile.absolutePath)
                existing?.localUri != null -> {
                    val uri = android.net.Uri.parse(existing.localUri)
                    val hasPermission = persistedPermissions.any { 
                        uri.toString().startsWith(it.uri.toString().substringBefore("?")) 
                    }
                    if (hasPermission) {
                         mockBook.copy(isDownloaded = true, localUri = existing.localUri)
                    } else {
                         mockBook
                    }
                }
                else -> mockBook
            }
        }

        // Use upsert-like behavior instead of clearBooks() to avoid data loss during race conditions
        libraryDao.insertBooks(syncedBooks)
    }

    private fun getAppBookFile(book: BookEntity): File {
        val base = context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOCUMENTS) ?: File(context.filesDir, "books")
        val appDir = File(base, "Books")
        if (!appDir.exists()) appDir.mkdirs()
        val fileName = "${book.title.replace(" ", "_")}_${book.id}.pdf"
        return File(appDir, fileName)
    }

    private fun getPublicBookFile(book: BookEntity): File {
        val root = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOCUMENTS)
        val appDir = File(root, "EzanVakti/Books")
        val fileName = "${book.title.replace(" ", "_")}_${book.id}.pdf"
        return File(appDir, fileName)
    }

    override suspend fun downloadBook(bookId: String) {
        val book = libraryDao.getBookById(bookId) ?: return
        if (book.isDownloaded) return

        withContext(Dispatchers.IO) {
            try {
                // High-performance client with timeouts and User-Agent to bypass blocks
                val request = Request.Builder()
                    .url(book.downloadUrl)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36")
                    .build()
                
                val client = okHttpClient.newBuilder()
                    .connectTimeout(45, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(90, java.util.concurrent.TimeUnit.SECONDS)
                    .build()
                
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body ?: throw Exception("Content NULL")
                        val (targetFile, outputStream) = try {
                            val pub = getPublicBookFile(book)
                            pub.parentFile?.mkdirs()
                            pub to FileOutputStream(pub)
                        } catch (_: Exception) {
                            val fallback = getAppBookFile(book)
                            fallback to FileOutputStream(fallback)
                        }
                        outputStream.use { output ->
                            body.byteStream().use { input ->
                                input.copyTo(output)
                            }
                        }
                        
                        libraryDao.updateDownloadStatus(bookId, true, targetFile.absolutePath, null)
                    } else {
                        throw Exception("Server Error: ${response.code}")
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                // Propagate to ViewModel
                throw e
            }
        }
    }

    override suspend fun deleteBook(bookId: String) {
        val book = libraryDao.getBookById(bookId) ?: return
        book.localPath?.let { path ->
            val file = File(path)
            if (file.exists()) file.delete()
        }
        book.localUri?.let { uriStr ->
            try {
                android.provider.DocumentsContract.deleteDocument(context.contentResolver, android.net.Uri.parse(uriStr))
            } catch (_: Exception) {
            }
        }
        libraryDao.updateDownloadStatus(bookId, false, null, null)
    }
}

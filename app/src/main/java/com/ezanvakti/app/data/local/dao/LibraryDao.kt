package com.ezanvakti.app.data.local.dao

import androidx.room.*
import com.ezanvakti.app.data.local.entity.BookEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryDao {
    @Query("SELECT * FROM books")
    fun getAllBooks(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books")
    suspend fun getAllBooksOnce(): List<BookEntity>

    @Query("SELECT * FROM books WHERE id = :bookId")
    suspend fun getBookById(bookId: String): BookEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooks(books: List<BookEntity>)

    @Update
    suspend fun updateBook(book: BookEntity)

    @Query("UPDATE books SET isDownloaded = :isDownloaded, localPath = :localPath, localUri = :localUri WHERE id = :bookId")
    suspend fun updateDownloadStatus(bookId: String, isDownloaded: Boolean, localPath: String?, localUri: String? = null)

    @Query("UPDATE books SET localUri = :uri, isDownloaded = 1 WHERE id = :bookId")
    suspend fun updateLocalUri(bookId: String, uri: String)

    @Query("DELETE FROM books")
    suspend fun clearBooks()
}

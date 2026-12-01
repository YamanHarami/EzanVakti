package com.ezanvakti.app.domain.repository

import com.ezanvakti.app.data.local.entity.BookEntity
import kotlinx.coroutines.flow.Flow

interface LibraryRepository {
    fun getBooks(): Flow<List<BookEntity>>
    suspend fun syncBooks()
    suspend fun downloadBook(bookId: String)
    suspend fun deleteBook(bookId: String)
}

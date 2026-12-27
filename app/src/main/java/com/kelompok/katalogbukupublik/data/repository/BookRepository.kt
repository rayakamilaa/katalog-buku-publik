
package com.kelompok.katalogbukupublik.data.repository

import com.kelompok.katalogbukupublik.data.model.Book
import com.kelompok.katalogbukupublik.data.remote.RetrofitClient
import kotlinx.coroutines.CancellationException

class BookRepository {

    private val api = RetrofitClient.instance

    suspend fun searchBooks(query: String): Result<List<Book>> {

        if (query.isBlank()) {
            return Result.failure(
                IllegalArgumentException("Kata kunci pencarian tidak boleh kosong")
            )
        }

        return try {
            val response = api.searchBooks(query.trim())
            Result.success(response.books)

        } catch (e: CancellationException) {
            throw e

        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

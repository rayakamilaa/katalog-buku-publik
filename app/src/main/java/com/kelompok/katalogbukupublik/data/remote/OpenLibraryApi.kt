package com.kelompok.katalogbukupublik.data.remote

import com.kelompok.katalogbukupublik.data.model.BookSearchResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface OpenLibraryApi {

    @GET("search.json")
    suspend fun searchBooks(
        @Query("q") query: String
    ): BookSearchResponse
}
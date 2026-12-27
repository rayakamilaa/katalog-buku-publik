package com.kelompok.katalogbukupublik.data.remote

import com.kelompok.katalogbukupublik.data.model.BookSearchResponse
import com.kelompok.katalogbukupublik.data.model.EditionResponse
import com.kelompok.katalogbukupublik.data.model.EditionsListResponse
import com.kelompok.katalogbukupublik.data.model.WorkResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface OpenLibraryApi {

    @GET("search.json")
    suspend fun searchBooks(
        @Query("q") query: String
    ): BookSearchResponse

    @GET("search.json")
    suspend fun searchBooksByIsbn(
        @Query("isbn") isbn: String
    ): BookSearchResponse

    @GET("{workPath}.json")
    suspend fun getWorkDetails(
        @Path(value = "workPath", encoded = true) workPath: String
    ): WorkResponse

    @GET("books/{editionKey}.json")
    suspend fun getEditionDetails(
        @Path("editionKey") editionKey: String
    ): EditionResponse

    @GET("{workPath}/editions.json")
    suspend fun getWorkEditions(
        @Path(value = "workPath", encoded = true) workPath: String,
        @Query("limit") limit: Int = 5
    ): EditionsListResponse
}

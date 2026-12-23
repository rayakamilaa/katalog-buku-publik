package com.kelompok.katalogbukupublik.data.model

import com.google.gson.annotations.SerializedName

data class BookSearchResponse(
    @SerializedName("numFound")
    val numFound: Int = 0,

    @SerializedName("start")
    val start: Int = 0,

    @SerializedName("docs")
    val books: List<Book> = emptyList()
)
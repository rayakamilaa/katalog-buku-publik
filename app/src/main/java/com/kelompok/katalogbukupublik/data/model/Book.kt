package com.kelompok.katalogbukupublik.data.model

import com.google.gson.annotations.SerializedName

data class Book(
    @SerializedName("key")
    val key: String? = null,

    @SerializedName("title")
    val title: String? = null,

    @SerializedName("author_name")
    val authors: List<String>? = null,

    @SerializedName("first_publish_year")
    val firstPublishYear: Int? = null,

    @SerializedName("edition_count")
    val editionCount: Int? = null,

    @SerializedName("cover_i")
    val coverId: Int? = null
)
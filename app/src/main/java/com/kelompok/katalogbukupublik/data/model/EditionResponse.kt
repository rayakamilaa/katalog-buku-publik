package com.kelompok.katalogbukupublik.data.model

import com.google.gson.annotations.SerializedName

data class EditionResponse(
    @SerializedName("key")
    val key: String? = null,

    @SerializedName("title")
    val title: String? = null,

    @SerializedName("physical_format")
    val physicalFormat: String? = null,

    @SerializedName("languages")
    val languages: List<LanguageKey>? = null,

    @SerializedName("publish_date")
    val publishDate: String? = null,

    @SerializedName("publishers")
    val publishers: List<String>? = null,

    @SerializedName("covers")
    val covers: List<Int>? = null,

    @SerializedName("number_of_pages")
    val numberOfPages: Int? = null
)

data class LanguageKey(
    @SerializedName("key")
    val key: String? = null
)

data class EditionsListResponse(
    @SerializedName("entries")
    val entries: List<EditionResponse> = emptyList()
)

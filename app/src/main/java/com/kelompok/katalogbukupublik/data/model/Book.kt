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
    val coverId: Int? = null,

    @SerializedName("cover_edition_key")
    val coverEditionKey: String? = null,

    @SerializedName("edition_key")
    val editionKeys: List<String>? = null,

    @SerializedName("isbn")
    val isbns: List<String>? = null,

    @SerializedName("language")
    val languages: List<String>? = null,

    @SerializedName("physical_format")
    val physicalFormats: List<String>? = null,

    @SerializedName("publish_date")
    val publishDates: List<String>? = null,

    @SerializedName("publisher")
    val publishers: List<String>? = null
) {
    /**
     * URL untuk mengambil gambar sampul dari Open Library Covers API.
     * Menggunakan coverId (cover_i), coverEditionKey, atau ISBN.
     */
    val coverUrl: String?
        get() = when {
            coverId != null && coverId > 0 -> "https://covers.openlibrary.org/b/id/$coverId-L.jpg"
            !coverEditionKey.isNullOrBlank() -> "https://covers.openlibrary.org/b/olid/$coverEditionKey-L.jpg"
            !editionKeys.isNullOrEmpty() -> "https://covers.openlibrary.org/b/olid/${editionKeys.first()}-L.jpg"
            !isbns.isNullOrEmpty() -> "https://covers.openlibrary.org/b/isbn/${isbns.first()}-L.jpg"
            else -> null
        }
}

package com.kelompok.katalogbukupublik.data.model

data class BookDetail(
    val key: String? = null,
    val title: String = "-",
    val authors: List<String> = emptyList(),
    val firstPublishYear: Int? = null,
    val editionCount: Int = 0,
    val coverUrl: String? = null,
    val language: String = "Tidak tersedia",
    val description: String = "Informasi sinopsis belum tersedia",
    val publishFormat: String = "Tidak tersedia",
    val openLibraryWebUrl: String = "https://openlibrary.org"
) {
    val authorsFormatted: String
        get() = if (authors.isNotEmpty()) authors.joinToString(", ") else "Penulis tidak diketahui"

    val openLibraryUrl: String
        get() = if (!key.isNullOrBlank()) {
            val cleanKey = key.removePrefix("/")
            "https://openlibrary.org/$cleanKey"
        } else {
            openLibraryWebUrl
        }
}

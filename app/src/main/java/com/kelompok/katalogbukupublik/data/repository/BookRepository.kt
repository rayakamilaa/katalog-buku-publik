package com.kelompok.katalogbukupublik.data.repository

import com.kelompok.katalogbukupublik.data.model.Book
import com.kelompok.katalogbukupublik.data.model.BookDetail
import com.kelompok.katalogbukupublik.data.model.EditionResponse
import com.kelompok.katalogbukupublik.data.model.WorkResponse
import com.kelompok.katalogbukupublik.data.remote.RetrofitClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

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

    /**
     * Mengambil detail lengkap buku untuk halaman Detail Buku.
     * Mengombinasikan data dari Book (Search API), Work API (Sinopsis/Deskripsi),
     * dan Edition API (Bahasa, Format Terbit, Cover).
     */
    suspend fun getBookDetail(book: Book): Result<BookDetail> {
        return try {
            coroutineScope {
                val workPath = book.key?.removePrefix("/") ?: ""

                // Concurrent fetch Work details (Synopsis / Description & Covers)
                val workDeferred = if (workPath.isNotBlank()) {
                    async {
                        try {
                            api.getWorkDetails(workPath)
                        } catch (_: Exception) {
                            null
                        }
                    }
                } else null

                // Determine Edition Key
                val editionKey = book.coverEditionKey
                    ?: book.editionKeys?.firstOrNull()

                // Concurrent fetch Edition details (Language & Physical Format)
                val editionDeferred = if (!editionKey.isNullOrBlank()) {
                    async {
                        try {
                            api.getEditionDetails(editionKey.removePrefix("/books/"))
                        } catch (_: Exception) {
                            null
                        }
                    }
                } else if (workPath.isNotBlank()) {
                    async {
                        try {
                            val editionsRes = api.getWorkEditions(workPath, limit = 5)
                            editionsRes.entries.firstOrNull()
                        } catch (_: Exception) {
                            null
                        }
                    }
                } else null

                val workResponse: WorkResponse? = workDeferred?.await()
                val editionResponse: EditionResponse? = editionDeferred?.await()

                // 1. Sampul Buku (Cover Image)
                val coverUrl = resolveCoverUrl(book, workResponse, editionResponse)

                // 2. Deskripsi / Sinopsis
                val description = workResponse?.descriptionText
                    ?.takeIf { it.isNotBlank() }
                    ?: "Informasi sinopsis belum tersedia"

                // 3. Bahasa
                val languageList = mutableListOf<String>()
                editionResponse?.languages?.forEach { lang ->
                    lang.key?.let { languageList.add(it) }
                }
                book.languages?.let { languageList.addAll(it) }

                val formattedLanguage = formatLanguageCodes(languageList)

                // 4. Format Terbit (Physical Format)
                val physicalFormat = editionResponse?.physicalFormat
                    ?: book.physicalFormats?.firstOrNull()
                    ?: "Tidak tersedia"

                val detail = BookDetail(
                    key = book.key,
                    title = book.title ?: "Tanpa Judul",
                    authors = book.authors ?: emptyList(),
                    firstPublishYear = book.firstPublishYear,
                    editionCount = book.editionCount ?: 0,
                    coverUrl = coverUrl,
                    language = formattedLanguage,
                    description = description,
                    publishFormat = physicalFormat
                )

                Result.success(detail)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Fallback dengan data dasar jika terjadi kesalahan fatal
            val fallbackDetail = BookDetail(
                key = book.key,
                title = book.title ?: "Tanpa Judul",
                authors = book.authors ?: emptyList(),
                firstPublishYear = book.firstPublishYear,
                editionCount = book.editionCount ?: 0,
                coverUrl = book.coverUrl,
                language = formatLanguageCodes(book.languages ?: emptyList()),
                description = "Informasi sinopsis belum tersedia",
                publishFormat = book.physicalFormats?.firstOrNull() ?: "Tidak tersedia"
            )
            Result.success(fallbackDetail)
        }
    }

    private fun resolveCoverUrl(
        book: Book,
        work: WorkResponse?,
        edition: EditionResponse?
    ): String? {
        // Prioritas 1: coverId dari Search API
        if (book.coverId != null && book.coverId > 0) {
            return "https://covers.openlibrary.org/b/id/${book.coverId}-L.jpg"
        }
        // Prioritas 2: coverId dari Work API
        val workCoverId = work?.covers?.firstOrNull { it > 0 }
        if (workCoverId != null) {
            return "https://covers.openlibrary.org/b/id/$workCoverId-L.jpg"
        }
        // Prioritas 3: coverId dari Edition API
        val editionCoverId = edition?.covers?.firstOrNull { it > 0 }
        if (editionCoverId != null) {
            return "https://covers.openlibrary.org/b/id/$editionCoverId-L.jpg"
        }
        // Prioritas 4: coverEditionKey dari Search API
        if (!book.coverEditionKey.isNullOrBlank()) {
            return "https://covers.openlibrary.org/b/olid/${book.coverEditionKey}-L.jpg"
        }
        // Prioritas 5: editionKeys pertama
        val firstEditionKey = book.editionKeys?.firstOrNull()
        if (!firstEditionKey.isNullOrBlank()) {
            return "https://covers.openlibrary.org/b/olid/$firstEditionKey-L.jpg"
        }
        // Prioritas 6: ISBN
        val firstIsbn = book.isbns?.firstOrNull()
        if (!firstIsbn.isNullOrBlank()) {
            return "https://covers.openlibrary.org/b/isbn/$firstIsbn-L.jpg"
        }
        return null
    }

    private fun formatLanguageCodes(codes: List<String>): String {
        if (codes.isEmpty()) return "Tidak tersedia"

        val formattedList = codes.mapNotNull { code ->
            val cleanCode = code.removePrefix("/languages/").trim().lowercase()
            if (cleanCode.isBlank()) return@mapNotNull null

            when (cleanCode) {
                "eng" -> "Inggris (English)"
                "ind" -> "Indonesia"
                "fre", "fra" -> "Prancis (French)"
                "ger", "deu" -> "Jerman (German)"
                "spa" -> "Spanyol (Spanish)"
                "ita" -> "Italia (Italian)"
                "jpn" -> "Jepang (Japanese)"
                "zho", "chi" -> "Mandarin (Chinese)"
                "rus" -> "Rusia (Russian)"
                "kor" -> "Korea (Korean)"
                "ara" -> "Arab (Arabic)"
                "lat" -> "Latin"
                "dutch", "nld", "dut" -> "Belanda (Dutch)"
                else -> {
                    try {
                        val locale = java.util.Locale.forLanguageTag(cleanCode)
                        val display = locale.getDisplayLanguage(java.util.Locale.forLanguageTag("id"))
                        if (display.isNotBlank() && !display.equals(cleanCode, ignoreCase = true)) {
                            display.replaceFirstChar { it.uppercase() }
                        } else {
                            cleanCode.uppercase()
                        }
                    } catch (_: Exception) {
                        cleanCode.uppercase()
                    }
                }
            }
        }.distinct()

        return if (formattedList.isNotEmpty()) {
            formattedList.joinToString(", ")
        } else {
            "Tidak tersedia"
        }
    }
}

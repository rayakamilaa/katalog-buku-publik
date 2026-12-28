package com.kelompok.katalogbukupublik.data.repository

import com.kelompok.katalogbukupublik.data.model.BarcodeSearchResult
import com.kelompok.katalogbukupublik.data.model.Book
import com.kelompok.katalogbukupublik.data.model.BookDetail
import com.kelompok.katalogbukupublik.data.model.EditionResponse
import com.kelompok.katalogbukupublik.data.model.WorkResponse
import com.kelompok.katalogbukupublik.data.remote.RetrofitClient
import com.kelompok.katalogbukupublik.util.IsbnValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

class BookRepository {

    private val api = RetrofitClient.instance

    /**
     * Mencari buku berdasarkan kata kunci/judul (query 'q').
     */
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
     * Mencari buku berdasarkan nomor ISBN (query 'isbn').
     * Melakukan validasi dan normalisasi ISBN terlebih dahulu.
     */
    suspend fun searchBooksByIsbn(isbn: String): Result<List<Book>> {
        val cleanIsbn = IsbnValidator.normalize(isbn)
        if (cleanIsbn.isBlank()) {
            return Result.failure(
                IllegalArgumentException("ISBN tidak boleh kosong")
            )
        }

        if (!IsbnValidator.isValid(cleanIsbn)) {
            return Result.failure(
                IllegalArgumentException("Format ISBN '$isbn' tidak valid")
            )
        }

        return try {
            val response = api.searchBooksByIsbn(cleanIsbn)
            Result.success(response.books)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Memproses hasil pembacaan mentah dari kamera/barcode scanner.
     * Mengembalikan [BarcodeSearchResult] yang membedakan:
     * - InvalidIsbn: barcode mentah bukan ISBN-10/ISBN-13.
     * - Success: buku ditemukan dan detail lengkap berhasil diambil.
     * - NotFound: ISBN valid tapi buku tidak terdaftar di Open Library atau tidak cocok.
     * - Error: terjadi kesalahan jaringan/API.
     */
    suspend fun processBarcodeScan(rawBarcode: String): BarcodeSearchResult {
        val cleanIsbn = IsbnValidator.normalize(rawBarcode)
        if (!IsbnValidator.isValid(cleanIsbn)) {
            return BarcodeSearchResult.InvalidIsbn(
                rawBarcode = rawBarcode,
                message = "Barcode '$rawBarcode' bukan merupakan nomor ISBN buku yang valid."
            )
        }

        return try {
            val searchResult = searchBooksByIsbn(cleanIsbn)
            searchResult.fold(
                onSuccess = { books ->
                    if (books.isEmpty()) {
                        BarcodeSearchResult.NotFound(
                            isbn = cleanIsbn,
                            message = "Buku dengan ISBN $cleanIsbn tidak ditemukan di Open Library."
                        )
                    } else {
                        // Verifikasi kecocokan ISBN dari hasil pencarian
                        val matchedBook = books.firstOrNull { isMatchingIsbn(it, cleanIsbn) }

                        if (matchedBook == null) {
                            BarcodeSearchResult.NotFound(
                                isbn = cleanIsbn,
                                message = "Buku dengan ISBN $cleanIsbn tidak cocok atau tidak ditemukan di Open Library."
                            )
                        } else {
                            val detailResult = getBookDetail(matchedBook)
                            val detail = detailResult.getOrElse {
                                BookDetail(
                                    key = matchedBook.key,
                                    title = matchedBook.title ?: "Tanpa Judul",
                                    authors = matchedBook.authors ?: emptyList(),
                                    firstPublishYear = matchedBook.firstPublishYear,
                                    editionCount = matchedBook.editionCount ?: 0,
                                    coverUrl = matchedBook.coverUrl,
                                    language = formatLanguageCodes(matchedBook.languages ?: emptyList()),
                                    description = "Informasi sinopsis belum tersedia",
                                    publishFormat = matchedBook.physicalFormats?.firstOrNull() ?: "Tidak tersedia"
                                )
                            }
                            BarcodeSearchResult.Success(
                                isbn = cleanIsbn,
                                book = matchedBook,
                                bookDetail = detail
                            )
                        }
                    }
                },
                onFailure = { exception ->
                    BarcodeSearchResult.Error(
                        isbn = cleanIsbn,
                        exception = exception
                    )
                }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            BarcodeSearchResult.Error(
                isbn = cleanIsbn,
                exception = e
            )
        }
    }

    /**
     * Memeriksa apakah buku dari API memiliki ISBN yang cocok dengan ISBN hasil scan (termasuk konversi ISBN-10 <-> ISBN-13).
     */
    private fun isMatchingIsbn(book: Book, cleanIsbn: String): Boolean {
        val targetIsbns = mutableSetOf(cleanIsbn)
        if (IsbnValidator.isValidIsbn13(cleanIsbn) && cleanIsbn.startsWith("978")) {
            IsbnValidator.convertIsbn13To10(cleanIsbn)?.let { targetIsbns.add(it) }
        } else if (IsbnValidator.isValidIsbn10(cleanIsbn)) {
            IsbnValidator.convertIsbn10To13(cleanIsbn)?.let { targetIsbns.add(it) }
        }

        val bookIsbns = book.isbns?.map { IsbnValidator.normalize(it) } ?: emptyList()
        return bookIsbns.isEmpty() || bookIsbns.any { it in targetIsbns }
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

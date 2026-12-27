package com.kelompok.katalogbukupublik

import com.kelompok.katalogbukupublik.data.model.Book
import com.kelompok.katalogbukupublik.data.repository.BookRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    private val repository = BookRepository()

    @Test
    fun searchBooks_returnsDataFromOpenLibrary() = runBlocking {
        val result = repository.searchBooks("Harry Potter and the Philosopher's Stone")

        assertTrue("Pencarian harus berhasil", result.isSuccess)
        val books = result.getOrNull() ?: emptyList()

        assertTrue("Jumlah buku yang ditemukan seharusnya lebih dari 0", books.isNotEmpty())

        val harryPotterBook = books.first()
        println("=== BUKU HASIL PENCARIAN ===")
        println("Judul: ${harryPotterBook.title}")
        println("Penulis: ${harryPotterBook.authors}")
        println("Key: ${harryPotterBook.key}")
        println("Cover ID: ${harryPotterBook.coverId}")
        println("Edition Count: ${harryPotterBook.editionCount}")
    }

    @Test
    fun getBookDetail_fetchesCompleteInformationForHarryPotter() = runBlocking {
        val searchResult = repository.searchBooks("Harry Potter and the Philosopher's Stone")
        val books = searchResult.getOrThrow()
        val harryPotterBook = books.first()

        val detailResult = repository.getBookDetail(harryPotterBook)
        assertTrue("Detail buku harus berhasil dimuat", detailResult.isSuccess)

        val detail = detailResult.getOrThrow()
        println("=== DETAIL BUKU ===")
        println("Judul: ${detail.title}")
        println("Penulis: ${detail.authorsFormatted}")
        println("Cover URL: ${detail.coverUrl}")
        println("Bahasa: ${detail.language}")
        println("Sinopsis / Deskripsi: ${detail.description}")
        println("Format Terbit: ${detail.publishFormat}")
        println("Jumlah Edisi: ${detail.editionCount}")
        println("Open Library Web URL: ${detail.openLibraryUrl}")

        assertNotNull("Judul tidak boleh null", detail.title)
        assertTrue("Jumlah edisi harus > 0", detail.editionCount > 0)
        assertTrue("Cover URL harus valid jika tersedia", detail.coverUrl == null || detail.coverUrl.startsWith("http"))
    }

    @Test
    fun getBookDetail_handlesEmptyOrInvalidDataGracefully() = runBlocking {
        val emptyBook = Book(key = "/works/OL000000W", title = "Buku Tidak Ditemukan")
        val detailResult = repository.getBookDetail(emptyBook)

        assertTrue("Harus tetap berhasil (fallback mode)", detailResult.isSuccess)
        val detail = detailResult.getOrThrow()

        println("=== FALLBACK DETAIL ===")
        println("Bahasa Fallback: ${detail.language}")
        println("Sinopsis Fallback: ${detail.description}")
        println("Format Fallback: ${detail.publishFormat}")

        assertTrue(detail.language == "Tidak tersedia")
        assertTrue(detail.description == "Informasi sinopsis belum tersedia")
        assertTrue(detail.publishFormat == "Tidak tersedia")
    }
}

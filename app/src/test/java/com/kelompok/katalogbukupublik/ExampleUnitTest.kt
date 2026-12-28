package com.kelompok.katalogbukupublik

import com.kelompok.katalogbukupublik.data.model.BarcodeSearchResult
import com.kelompok.katalogbukupublik.data.model.Book
import com.kelompok.katalogbukupublik.data.repository.BookRepository
import com.kelompok.katalogbukupublik.util.IsbnValidator
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    private val repository = BookRepository()

    // -------------------------------------------------------------
    // PENGUJIANKAN VALIDASI LOKAL (TANPA INTERNET)
    // -------------------------------------------------------------

    @Test
    fun test1_isbn10Valid() {
        assertTrue("0306406152 harus valid sebagai ISBN-10", IsbnValidator.isValidIsbn10("0306406152"))
        assertTrue("080442957X harus valid sebagai ISBN-10 (dengan X)", IsbnValidator.isValidIsbn10("080442957X"))
        assertTrue("Check via isValid", IsbnValidator.isValid("080442957X"))
    }

    @Test
    fun test2_isbn10Invalid() {
        assertFalse("0306406153 checksum salah", IsbnValidator.isValidIsbn10("0306406153"))
        assertFalse("030640615A huruf bukan X", IsbnValidator.isValidIsbn10("030640615A"))
        assertFalse("12345 panjang kurang dari 10", IsbnValidator.isValidIsbn10("12345"))
    }

    @Test
    fun test3_isbn13Valid() {
        assertTrue("9780747532699 harus valid sebagai ISBN-13", IsbnValidator.isValidIsbn13("9780747532699"))
        assertTrue("9780306406157 harus valid sebagai ISBN-13", IsbnValidator.isValidIsbn13("9780306406157"))
        assertTrue("Check via isValid", IsbnValidator.isValid("9780747532699"))
    }

    @Test
    fun test4_isbn13Invalid() {
        assertFalse("9780747532690 checksum salah", IsbnValidator.isValidIsbn13("9780747532690"))
        assertFalse("978074753269A ada karakter non-digit", IsbnValidator.isValidIsbn13("978074753269A"))
    }

    @Test
    fun test5_isbnWithSpacesAndHyphens() {
        val rawInput1 = "978-0-7475-3269-9"
        val rawInput2 = "0 306 40615 2"
        val rawInput3 = "0-8044-2957-X"

        assertEquals("9780747532699", IsbnValidator.normalize(rawInput1))
        assertEquals("0306406152", IsbnValidator.normalize(rawInput2))
        assertEquals("080442957X", IsbnValidator.normalize(rawInput3))

        assertTrue("Raw dengan tanda hubung harus valid", IsbnValidator.isValid(rawInput1))
        assertTrue("Raw dengan spasi harus valid", IsbnValidator.isValid(rawInput2))
        assertTrue("Raw dengan X dan tanda hubung harus valid", IsbnValidator.isValid(rawInput3))
    }

    @Test
    fun test6_nonIsbnBarcode() {
        // EAN-13 barcode makanan/minuman non-buku (misal air mineral 899...)
        val nonBookBarcode = "8991002100085"
        val randomBarcode = "1234567890123"

        assertFalse("Barcode EAN-13 non-buku tidak boleh dianggap ISBN", IsbnValidator.isValid(nonBookBarcode))
        assertFalse("Barcode acak tidak valid", IsbnValidator.isValid(randomBarcode))

        runBlocking {
            val scanResult = repository.processBarcodeScan(nonBookBarcode)
            assertTrue("Hasil scan harus InvalidIsbn", scanResult is BarcodeSearchResult.InvalidIsbn)
            println("Pesan InvalidIsbn: ${(scanResult as BarcodeSearchResult.InvalidIsbn).message}")
        }
    }

    @Test
    fun test9_isbnEmpty() {
        assertFalse("String kosong tidak valid", IsbnValidator.isValid(""))
        assertFalse("String spasi saja tidak valid", IsbnValidator.isValid("   "))

        runBlocking {
            val searchResult = repository.searchBooksByIsbn("")
            assertTrue("Pencarian ISBN kosong harus gagal", searchResult.isFailure)

            val scanResult = repository.processBarcodeScan("")
            assertTrue("Scan barcode kosong harus InvalidIsbn", scanResult is BarcodeSearchResult.InvalidIsbn)
        }
    }

    @Test
    fun test11_isbnConversion10And13() {
        // Harry Potter ISBN-10 "0747532699" <-> ISBN-13 "9780747532699"
        val isbn10 = "0747532699"
        val isbn13 = "9780747532699"

        assertEquals(isbn13, IsbnValidator.convertIsbn10To13(isbn10))
        assertEquals(isbn10, IsbnValidator.convertIsbn13To10(isbn13))
    }

    // -------------------------------------------------------------
    // PENGUJIANKAN INTEGRASI API (MEMERLUKAN KONEKSI INTERNET)
    // -------------------------------------------------------------

    @Test
    fun test7_isbnValidReturnsBookData() = runBlocking {
        // ISBN-13 Harry Potter and the Philosopher's Stone
        val harryPotterIsbn = "9780747532699"

        val scanResult = repository.processBarcodeScan(harryPotterIsbn)
        assertTrue("Pencarian barcode ISBN harus sukses", scanResult is BarcodeSearchResult.Success)

        val success = scanResult as BarcodeSearchResult.Success
        println("=== INTEGRASI SCAN BARCODE ISBN SUKSES ===")
        println("ISBN Cleaned: ${success.isbn}")
        println("Judul Buku: ${success.book.title}")
        println("Detail Judul: ${success.bookDetail.title}")
        println("Detail Penulis: ${success.bookDetail.authorsFormatted}")
        println("Detail Cover URL: ${success.bookDetail.coverUrl}")
        println("Detail Bahasa: ${success.bookDetail.language}")
        println("Detail Sinopsis: ${success.bookDetail.description}")
        println("Detail Format Terbit: ${success.bookDetail.publishFormat}")

        assertNotNull("Judul buku tidak boleh null", success.bookDetail.title)
        assertTrue("Bahasa harus terisi atau memicu fallback aman", success.bookDetail.language.isNotBlank())
    }

    @Test
    fun test12_isbn10ManualInputFindsBook() = runBlocking {
        // ISBN-10 Harry Potter (input manual)
        val harryPotterIsbn10 = "0747532699"

        val scanResult = repository.processBarcodeScan(harryPotterIsbn10)
        assertTrue("Pencarian barcode/input manual ISBN-10 harus sukses", scanResult is BarcodeSearchResult.Success)
    }

    @Test
    fun test8_isbnValidButNotFound() = runBlocking {
        // Valid ISBN-13 format (checksum valid: 9790000000001) yang tidak terdaftar di Open Library
        val dummyIsbn = "9790000000001"

        val scanResult = repository.processBarcodeScan(dummyIsbn)
        println("Actual scanResult in test8: $scanResult")
        assertTrue("Hasil pencarian harus NotFound", scanResult is BarcodeSearchResult.NotFound)

        val notFound = scanResult as BarcodeSearchResult.NotFound
        println("=== RESULT NOT FOUND ===")
        println("ISBN: ${notFound.isbn}")
        println("Pesan: ${notFound.message}")
    }

    @Test
    fun test10_networkErrorHandling() = runBlocking {
        val invalidResult = repository.searchBooksByIsbn("INVALID_ISBN_TEXT")
        assertTrue("Pencarian dengan string tidak valid harus mengembalikan Result.failure", invalidResult.isFailure)
        println("Pesan Error Gagal: ${invalidResult.exceptionOrNull()?.message}")
    }

    // -------------------------------------------------------------
    // PENGUJIANKAN FITUR TERDAHULU (TITLE SEARCH & DETAIL)
    // -------------------------------------------------------------

    @Test
    fun searchBooks_returnsDataFromOpenLibrary() = runBlocking {
        val result = repository.searchBooks("Harry Potter and the Philosopher's Stone")
        assertTrue("Pencarian judul harus berhasil", result.isSuccess)
        val books = result.getOrNull() ?: emptyList()
        assertTrue("Jumlah buku > 0", books.isNotEmpty())
    }

    @Test
    fun getBookDetail_fetchesCompleteInformationForHarryPotter() = runBlocking {
        val searchResult = repository.searchBooks("Harry Potter and the Philosopher's Stone")
        val harryPotterBook = searchResult.getOrThrow().first()

        val detailResult = repository.getBookDetail(harryPotterBook)
        assertTrue("Detail buku harus berhasil", detailResult.isSuccess)
    }

    @Test
    fun getBookDetail_handlesEmptyOrInvalidDataGracefully() = runBlocking {
        val emptyBook = Book(key = "/works/OL000000W", title = "Buku Tidak Ditemukan")
        val detailResult = repository.getBookDetail(emptyBook)
        assertTrue("Fallback mode harus berhasil", detailResult.isSuccess)
    }
}

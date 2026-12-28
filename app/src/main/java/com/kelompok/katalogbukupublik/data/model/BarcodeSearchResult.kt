package com.kelompok.katalogbukupublik.data.model

sealed class BarcodeSearchResult {

    /**
     * Barcode yang dibaca tidak valid sebagai ISBN (misal barcode produk non-buku, format salah, dsb).
     */
    data class InvalidIsbn(
        val rawBarcode: String,
        val message: String = "Barcode bukan merupakan nomor ISBN buku yang valid."
    ) : BarcodeSearchResult()

    /**
     * Barcode ISBN valid dan buku berhasil ditemukan dari Open Library API.
     */
    data class Success(
        val isbn: String,
        val book: Book,
        val bookDetail: BookDetail
    ) : BarcodeSearchResult()

    /**
     * ISBN valid, tetapi tidak ada buku yang terdaftar di Open Library API untuk ISBN ini.
     */
    data class NotFound(
        val isbn: String,
        val message: String = "Buku dengan ISBN ini tidak ditemukan di Open Library."
    ) : BarcodeSearchResult()

    /**
     * Terjadi kesalahan koneksi internet atau error API saat melakukan request.
     */
    data class Error(
        val isbn: String?,
        val exception: Throwable,
        val message: String = exception.localizedMessage ?: "Terjadi kesalahan saat menghubungi API."
    ) : BarcodeSearchResult()
}

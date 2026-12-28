# TEST CASE – BIBLIO

Dokumen ini berisi skenario pengujian fungsional aplikasi BIBLIO menggunakan metode Black Box Testing.

Isi kolom **Hasil Aktual** dan **Status** berdasarkan hasil pengujian yang dilakukan. Gunakan status `Pass`, `Fail`, atau `Belum diuji`.

| **ID** | **Fitur** | **Langkah Pengujian** | **Hasil yang Diharapkan** | **Hasil Aktual** | **Status** | **Bukti** |
| ------ | --------------------------------- | ------------------------------------------------------------------ | --------------------------------------------------------------- | --------------------------------------------------------------- | ----------- | ----------------------------------------- |
| TC-01 | Splash Screen | Buka aplikasi BIBLIO. | Splash screen tampil dan pengguna dapat masuk ke halaman katalog. | Splash screen berhasil ditampilkan dan pengguna dapat masuk ke halaman katalog. | Pass | `screenshots/TC-01-splash-screen.png` |
| TC-02 | Pencarian Judul | Masukkan judul buku yang diketahui, kemudian jalankan pencarian. | Daftar buku yang relevan dengan judul pencarian ditampilkan. | Buku berhasil ditemukan dan hasil pencarian berdasarkan judul ditampilkan. | Pass | `screenshots/TC-02-search-title.png` |
| TC-03 | Pencarian Penulis | Masukkan nama penulis, kemudian jalankan pencarian. | Daftar buku yang relevan dengan nama penulis ditampilkan. | Buku berhasil ditemukan dan hasil pencarian berdasarkan nama penulis ditampilkan. | Pass | `screenshots/TC-03-search-author.png` |
| TC-04 | Pengambilan Data API | Lakukan pencarian buku dengan koneksi internet aktif. | Aplikasi berhasil mengambil dan menampilkan data buku dari Open Library API. | Data buku berhasil diambil dari Open Library API dan ditampilkan pada aplikasi. | Pass | `screenshots/TC-04-api-results.png` |
| TC-05 | Detail Buku | Pilih salah satu buku dari hasil pencarian. | Halaman detail menampilkan informasi buku yang tersedia. | Halaman detail buku berhasil dibuka dan informasi buku ditampilkan. | Pass | `screenshots/TC-05-book-detail.png` |
| TC-06 | Izin Kamera | Buka fitur Scan ISBN ketika izin kamera belum diberikan. | Aplikasi meminta izin kamera dan dapat melanjutkan sesuai pilihan pengguna. | Aplikasi berhasil menampilkan permintaan izin kamera dan dapat mengakses kamera setelah izin diberikan. | Pass | `screenshots/TC-06-camera-permission.png` |
| TC-07 | Pemindaian Barcode ISBN | Berikan izin kamera dan arahkan kamera ke barcode ISBN-10 atau ISBN-13. | Aplikasi berhasil mengenali dan membaca nomor ISBN dari barcode. | Barcode berhasil dipindai dan nomor ISBN berhasil dibaca oleh aplikasi. | Pass | `screenshots/TC-07-scan-isbn.png` |
| TC-08 | Pencarian Buku Berdasarkan ISBN | Pindai barcode ISBN yang valid dan tunggu proses pencarian data buku selesai. | Aplikasi menampilkan informasi buku yang tersedia berdasarkan ISBN hasil pemindaian. | ISBN berhasil dibaca, tetapi data buku tidak ditemukan. Aplikasi menampilkan pesan "Buku dengan ISBN ... tidak ditemukan". | Fail | `screenshots/BUG-001-isbn-not-found.png` |
| TC-09 | Panduan dan Riwayat Scan | Buka halaman Panduan & Riwayat, kemudian periksa informasi panduan dan riwayat pemindaian. | Halaman panduan dapat dibuka dan riwayat pemindaian yang tersedia ditampilkan. | Halaman panduan berhasil dibuka dan informasi riwayat pemindaian berhasil ditampilkan. | Pass | `screenshots/TC-09-guide-history.png` |
| TC-10 | Navigasi dan Penanganan Kesalahan | Berpindah antarhalaman dan lakukan pencarian dengan kata kunci yang tidak menghasilkan data atau ketika koneksi internet terputus. | Navigasi berjalan dengan baik dan aplikasi menampilkan pesan atau kondisi kosong yang sesuai tanpa berhenti mendadak. | Navigasi antarhalaman berjalan dengan baik dan aplikasi dapat menampilkan kondisi atau pesan ketika pencarian tidak menghasilkan data. | Pass | `screenshots/TC-10-navigation-error.png` |

## Catatan Pengujian

1. Gunakan barcode ISBN-10 atau ISBN-13 yang valid dan pastikan nomor ISBN dapat dibaca oleh aplikasi.
2. Keberhasilan membaca barcode tidak selalu berarti informasi buku berhasil ditemukan.
3. Keberhasilan pengambilan data API harus dibuktikan dengan informasi buku yang benar-benar ditampilkan.
4. Jika data buku tidak ditemukan, pastikan ISBN tersebut tersedia di Open Library sebelum menyimpulkan adanya kesalahan pada proses pencarian.
5. Jika suatu skenario belum dapat dijalankan, tulis alasannya pada kolom Hasil Aktual dan gunakan status `Belum diuji`.
6. Setiap kendala yang ditemukan harus didokumentasikan dalam `BUG_REPORT.md` beserta screenshot atau bukti pendukung.

## Ringkasan Hasil Pengujian

| **Keterangan** | **Jumlah** |
| --------------- | ---------- |
| Total Test Case | 10 |
| Pass | 9 |
| Fail | 1 |
| Belum diuji | 0 |

**Kesimpulan:** Berdasarkan hasil pengujian, sebanyak 9 dari 10 test case berhasil dijalankan sesuai hasil yang diharapkan. Satu test case mengalami kendala pada pencarian informasi buku berdasarkan ISBN setelah barcode berhasil dipindai. Kendala tersebut dicatat dalam `BUG_REPORT.md` untuk ditindaklanjuti.

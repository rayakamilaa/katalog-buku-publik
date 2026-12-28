# TEST CASES – BIBLIO

Isi kolom **Hasil Aktual** dan **Status** setelah skenario benar-benar dijalankan. Gunakan status `Pass`, `Fail`, atau `Belum diuji`.

| ID | Fitur | Langkah Pengujian | Hasil yang Diharapkan | Hasil Aktual | Status | Bukti |
|---|---|---|---|---|---|---|
| TC-01 | Splash Screen | Buka aplikasi BIBLIO. | Splash screen tampil dan pengguna dapat masuk ke katalog. | Belum diuji | Belum diuji | `screenshots/TC-01-splash-screen.png` |
| TC-02 | Pencarian judul | Masukkan judul buku yang diketahui, lalu jalankan pencarian. | Daftar buku yang relevan dengan judul ditampilkan. | Belum diuji | Belum diuji | `screenshots/TC-02-search-title.png` |
| TC-03 | Pencarian penulis | Masukkan nama penulis, lalu jalankan pencarian. | Daftar buku yang relevan dengan penulis ditampilkan. | Belum diuji | Belum diuji | `screenshots/TC-03-search-author.png` |
| TC-04 | Hasil pencarian API | Lakukan pencarian dengan koneksi internet aktif. | Data dari Open Library API ditampilkan pada katalog. | Belum diuji | Belum diuji | `screenshots/TC-04-api-results.png` |
| TC-05 | Detail buku | Pilih salah satu buku dari hasil pencarian. | Halaman detail menampilkan informasi buku yang tersedia. | Belum diuji | Belum diuji | `screenshots/TC-05-book-detail.png` |
| TC-06 | Izin kamera | Buka fitur Scan ISBN saat izin kamera belum diberikan. | Aplikasi meminta izin kamera dan dapat melanjutkan sesuai pilihan pengguna. | Belum diuji | Belum diuji | `screenshots/TC-06-camera-permission.png` |
| TC-07 | Scan ISBN | Berikan izin kamera dan arahkan kamera ke barcode ISBN yang valid. | Aplikasi mengenali nomor ISBN dari barcode. | Belum diuji | Belum diuji | `screenshots/TC-07-scan-isbn.png` |
| TC-08 | Pencarian ISBN | Pindai barcode ISBN yang valid dan tunggu hasil pencarian. | ISBN digunakan untuk mencari buku dan hasil yang tersedia ditampilkan. | Belum diuji | Belum diuji | `screenshots/TC-08-isbn-search-result.png` |
| TC-09 | Panduan dan riwayat | Buka halaman Panduan & Riwayat, lalu periksa informasi dan riwayat scan. | Halaman panduan tampil dan riwayat scan yang tersedia ditampilkan. | Belum diuji | Belum diuji | `screenshots/TC-09-guide-history.png` |
| TC-10 | Navigasi dan kondisi gagal | Berpindah antarhalaman; bila memungkinkan, coba pencarian dengan kata kunci yang tidak menghasilkan data atau saat koneksi terputus. | Navigasi berjalan; aplikasi menampilkan keadaan kosong atau pesan kegagalan yang sesuai, bukan berhenti mendadak. | Belum diuji | Belum diuji | `screenshots/TC-10-navigation-error.png` |

## Catatan
- Gunakan barcode ISBN-10 atau ISBN-13 yang benar-benar tersedia pada buku saat menguji pemindaian.
- Jangan menyimpulkan API berhasil hanya karena aplikasi berhasil di-build; pastikan hasil data benar-benar muncul.
- Jika suatu skenario tidak dapat dijalankan, tulis alasannya pada kolom Hasil Aktual dan catat di `BUG_REPORT.md`.

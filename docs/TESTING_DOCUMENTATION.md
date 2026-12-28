# TESTING DOCUMENTATION

## Aplikasi Katalog Buku Publik (BIBLIO)

### 1. Tujuan Pengujian

Pengujian dilakukan untuk memastikan setiap fitur pada aplikasi BIBLIO berjalan sesuai kebutuhan, menghasilkan keluaran yang diharapkan, serta mengidentifikasi kesalahan atau kendala yang mungkin terjadi selama penggunaan aplikasi.

### 2. Ruang Lingkup

Pengujian meliputi:

- Splash screen dan tampilan katalog buku.
- Pencarian buku berdasarkan judul.
- Pencarian buku berdasarkan nama penulis.
- Pengambilan data buku melalui Open Library API.
- Tampilan halaman detail buku.
- Permintaan dan pengelolaan izin kamera.
- Pemindaian barcode ISBN menggunakan kamera.
- Pencarian informasi buku berdasarkan ISBN hasil pemindaian.
- Tampilan halaman panduan.
- Tampilan riwayat pemindaian ISBN.
- Navigasi antarhalaman.
- Penanganan kondisi ketika data buku tidak ditemukan atau terjadi kegagalan pada API.

### 3. Metode Pengujian

Metode pengujian yang digunakan adalah **Black Box Testing**. Pengujian dilakukan dengan menjalankan fitur aplikasi, memberikan input, serta mengamati keluaran yang dihasilkan tanpa memeriksa struktur kode program.

Hasil aktual kemudian dibandingkan dengan hasil yang diharapkan untuk mengetahui apakah setiap fitur telah berjalan sesuai fungsinya.

### 4. Lingkungan Pengujian

- **Nama aplikasi:** BIBLIO – Katalog Buku Publik
- **Perangkat:** [Isi nama HP atau emulator]
- **Versi Android:** [Isi versi Android]
- **Tanggal pengujian:** 28 Desember 2026
- **Versi/build aplikasi:** [Isi jika tersedia]
- **Koneksi internet:** [Wi-Fi/Data Seluler]

### 5. Hasil Pengujian

Pengujian dilakukan berdasarkan skenario yang telah disusun dalam file `TEST_CASES.md`.

Bukti pelaksanaan pengujian berupa screenshot disimpan dalam folder `screenshots/`. Setiap skenario dicatat berdasarkan hasil aktual yang diperoleh selama pengujian.

Selama pengujian ditemukan kendala pada fitur pencarian buku berdasarkan ISBN. Sistem berhasil membaca ISBN dari barcode, tetapi informasi buku tidak ditemukan dan aplikasi menampilkan pesan pemberitahuan.

Kendala tersebut didokumentasikan dalam file `BUG_REPORT.md` dengan ID BUG-001 dan dilengkapi screenshot sebagai bukti pengujian.

### 6. Kesimpulan

Berdasarkan pengujian yang telah dilakukan, sebagian besar fungsi aplikasi dapat dijalankan sesuai dengan skenario pengujian. Namun, masih ditemukan kendala pada proses pencarian informasi buku berdasarkan ISBN, meskipun barcode berhasil dipindai dan nomor ISBN berhasil dibaca.

Kendala tersebut perlu ditindaklanjuti untuk memastikan proses pencarian data buku berjalan dengan baik. Pengujian ulang perlu dilakukan setelah perbaikan dan integrasi aplikasi selesai dilakukan.

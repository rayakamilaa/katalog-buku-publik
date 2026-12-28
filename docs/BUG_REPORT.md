# BUG REPORT – BIBLIO

Pencaatatan setiap masalah yang benar-benar ditemukan selama pengujian.

## BUG-001 – Data Buku Tidak Ditemukan Setelah Pemindaian ISBN

- **Tanggal ditemukan:** 28 Desember 2026
- **Skenario terkait:** TC-07 – ISBN Search Result
- **Perangkat/Android:** [Isi sesuai perangkat yang digunakan]
- **Prasyarat:** Aplikasi BIBLIO telah terpasang dan fitur pemindaian ISBN dapat digunakan.
- **Langkah reproduksi:**
  1. Buka aplikasi BIBLIO.
  2. Masuk ke fitur pemindaian ISBN.
  3. Arahkan kamera ke barcode buku.
  4. Tunggu hingga ISBN berhasil terbaca dan proses pencarian data selesai.
- **Hasil yang diharapkan:** Sistem menampilkan informasi buku berdasarkan ISBN yang berhasil dipindai.
- **Hasil aktual:** Sistem berhasil membaca ISBN dari barcode, tetapi data buku tidak ditemukan. Aplikasi menampilkan pesan "Buku dengan ISBN ... tidak ditemukan".
- **Tingkat dampak:** Sedang
- **Bukti:** `screenshots/BUG-001-isbn-not-found.png`
- **Status perbaikan:** Open

---

## Ringkasan bug

| **ID** | **Ringkasan** | **Skenario** | **Dampak** | **Status** |
|---|---|---|---|---|
| BUG-001 | Data buku tidak ditemukan setelah ISBN berhasil dipindai | TC-07 | Sedang | Open |

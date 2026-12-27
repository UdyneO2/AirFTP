# Changelog

Riwayat perubahan AirFTP.

## v1.3 (27 Des 2026)

Migrasi ke Jetpack Compose dan perbaikan bug utama.

- Antarmuka pindah dari ImGui ke Jetpack Compose dengan tema terang dan gelap yang langsung terhubung ke ikon status bar.
- Tambah pilihan gaya tema (`Modern`, `Material You` dinamis di Android 12+, `Liquid Glass`), kerapatan layout (`Lega`/`Padat`), toggle blur, dan kartu pratinjau langsung di Pengaturan.
- Tambah pemindai QR portrait berbasis Compose (`QrScannerActivity`) dengan tombol senter dan perbaikan format URI pairing.
- Tambah multi-pilih di File Manager dengan bilah aksi batch (`Kirim Wi-Fi`, `Salin`, `Potong`, `ZIP`, `Hapus`).
- Tambah aksi menu sesuai tipe file (`Pasang` untuk APK/XAPK, `Ekstrak` untuk ZIP, `Pratinjau` gambar, `Kompres ZIP`).
- Tambah pencarian langsung di tab File dan APK, serta tombol ganti tema terang/gelap di beranda.
- Tambah bookmark Dual-Pane dan simpan `recvDir` serta `allowBrowse` ke SharedPreferences.
- Perluas daftar MIME type di `ShareProvider` supaya foto, video, audio, dokumen, dan kode bisa dibuka dengan fallback kategori.
- Perbaiki potensi crash saat memasang APK (penanganan `shareUri` kanonikal, cek ukuran file, dan tangkap pengecualian installer).

## v1.2 (20 Nov 2026)

Dialog kaca.

- Menu tekan-lama dan menu header memakai kaca transparan dengan blur GL dua pass.
- Dialog Android memakai latar bulat setengah transparan; blur di belakang jendela aktif di Android 12 ke atas.
- Bar bawah empat tab: Lokal, Wi-Fi, FTP, Pengaturan.

## v1.1 (18 Nov 2026)

Tampilan baru.

- Bar bawah melayang dengan lima tab, header di tengah, dan tema terang/gelap.
- Tab Lokal: bagian Akses cepat dan Isi folder dalam kartu, kolom cari, mode daftar dan grid.
- Tab file manager menjadi chip di bawah header; bilah aksi melayang untuk Salin, Potong, Tempel, Kirim, Hapus.
- Ikon aplikasi baru.

## v1.0 (16 Nov 2026)

Rilis pertama.

- Kirim file dan folder lewat Wi-Fi, dipasangkan dengan PIN atau QR, bisa ke beberapa perangkat sekaligus.
- Transfer yang putus disambung lagi otomatis.
- FTP dua panel, file manager, pratinjau gambar, arsip ZIP.
- Pasang APK, XAPK, APKS, APKM dan cadangkan aplikasi jadi `.xapk`.
- Akses `Android/data` dan `Android/obb` lewat Shizuku, tanpa root.
- Tema terang dan gelap, Bahasa Indonesia dan Inggris.

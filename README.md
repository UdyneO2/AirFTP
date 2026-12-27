# AirFTP

Aplikasi Android untuk kirim file antar HP lewat Wi-Fi, file manager, dan panel transfer dua arah. Akses `Android/data` dan `Android/obb` jalan lewat Shizuku, tanpa root dan tanpa SAF.

Situs: [udyneo2.github.io/AirFTP](https://udyneo2.github.io/AirFTP/) (sumber di folder `docs/`).
Rilis APK ada di [GitHub Releases](https://github.com/UdyneO2/AirFTP/releases). Riwayat perubahan di [CHANGELOG.md](CHANGELOG.md).

## Fitur

- Transfer Wi-Fi antar perangkat di jaringan yang sama lewat PIN 6 digit atau QR portrait (`QrScannerActivity`).
- Kirim file dan folder utuh ke beberapa perangkat secara berurutan, dengan tombol ulangi untuk yang gagal.
- Transfer terputus disambung otomatis (`.afpart`).
- File manager lokal dengan multi-pilih, bilah aksi batch (`Kirim Wi-Fi`, `Salin`, `Potong`, `ZIP`, `Hapus`), pencarian langsung, dan urutkan.
- Dual-Pane untuk salin dua arah antar folder lokal dan perangkat remote, lengkap dengan bookmark cepat.
- Buka semua jenis file (foto, video, audio, dokumen, arsip, kode) lewat `ShareProvider` dengan fallback MIME otomatis.
- Pasang APK, XAPK, APKS, APKM (installer sistem atau Shizuku senyap) dan cadangkan aplikasi jadi `.xapk` (opsional OBB/data).
- Antarmuka Jetpack Compose: pilihan gaya tema (`Modern`, `Material You` dinamis Android 12+, `Liquid Glass`), kerapatan layout (`Lega` / `Padat`), toggle blur, mode terang/gelap sekali tap, dan pratinjau langsung di Pengaturan.
- Pembaruan langsung dari GitHub Releases.

## Persyaratan

- Android 11 atau lebih baru (`minSdk 30`, target Android 15).
- [Shizuku](https://shizuku.rikka.app/) terpasang dan aktif (wireless debugging atau root).
- Untuk kirim lewat Wi-Fi: dua perangkat di jaringan atau hotspot yang sama, dan izin Perangkat di sekitar (Android 13+).

## Struktur proyek

- `app/src/main/kotlin/com/udyneos/airftp/MainActivity.kt`: lifecycle, Shizuku, transfer, NSD, installer, dan pemilih file.
- `app/src/main/kotlin/com/udyneos/airftp/QrScannerActivity.kt`: pemindai QR portrait berbasis Compose dan ZXing.
- `app/src/main/kotlin/com/udyneos/airftp/ShareProvider.kt`: penyedia URI baca-saja dengan pemetaan MIME lengkap.
- `app/src/main/kotlin/com/udyneos/airftp/FileService.kt`: layanan AIDL untuk operasi file, arsip, backup, dan instalasi lewat Shizuku.
- `app/src/main/kotlin/com/udyneos/airftp/ui/`: seluruh layar, komponen, tema, ikon vektor, dan state bridge Compose.
- `app/src/main/cpp/`: terjemahan i18n dan pustaka native pendukung.

## Build

Build rilis berjalan lewat GitHub Actions (`.github/workflows/release.yml`). Untuk build lokal, buka proyek di Android Studio dengan JDK 17 dan Android SDK 35, lalu jalankan:

```bash
gradle :app:assembleDebug
```

## Kredit

- [Shizuku](https://github.com/RikkaApps/Shizuku) (Apache 2.0)
- [ZXing](https://github.com/zxing/zxing) dan [zxing-android-embedded](https://github.com/journeyapps/zxing-android-embedded) (Apache 2.0)
- [Source Sans 3](https://github.com/adobe-fonts/source-sans) (SIL OFL 1.1)
- Jetpack Compose dan Material 3

## Lisensi

[MIT](LICENSE). Dibuat dan dirawat oleh [UdyneO2](https://github.com/UdyneO2).

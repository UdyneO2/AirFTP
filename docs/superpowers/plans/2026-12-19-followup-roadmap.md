# Rencana Tindak Lanjut AirFTP

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Menjalankan ide tindak lanjut AirFTP yang bernilai tinggi, diurutkan berdasarkan dampak terhadap usaha, tanpa mengubah protokol transfer, tanda tangan JNI, atau layanan Android yang sudah ada.

**Architecture:** Pertahankan `MainActivity` sebagai pemilik layanan Android, I/O file, dan panggilan JNI. Tambahkan fitur baru di belakang saklar fitur (feature flag) bila menyentuh UI. Uji headless di `rust/airftp-native/src/ui_tests.rs` untuk logika UI, dan uji unit di `airftp-core` untuk format dan model.

**Tech Stack:** Kotlin, Jetpack Compose (bertahap), Rust (`airftp-core`, `airftp-native`, `airftp-pc`), Shizuku, NSD, GitHub Releases.

## Batasan Global

- Minimum SDK tetap 30; target SDK tetap 35.
- Jangan ubah tanda tangan JNI, binding layanan Kotlin, atau protokol transfer.
- Pertahankan kunci teks Indonesia/Inggris dari `rust/airftp-core/src/i18n_table.rs`.
- Semua aksi merusak tetap di belakang dialog konfirmasi.
- Target sentuh minimal 48 dp.
- Mendukung tema terang dan gelap.
- Jangan hapus renderer egui sampai Compose lulus uji paritas.

## Fase 0: Persiapan (nilai tinggi, usaha kecil)

### Task 1: Integrasi share sheet (kirim dari app lain) (selesai)

**Files:**
- Modify: `app/src/main/kotlin/com/udyneos/airftp/MainActivity.kt`
- Modify: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/kotlin/com/udyneos/airftp/ShareReceiver.kt`

- [ ] Tambah intent filter `ACTION_SEND` dan `ACTION_SEND_MULTIPLE` untuk `*/*`.
- [ ] Terima URI yang dibagikan, salin ke antrean kirim yang ada.
- [ ] Tampilkan notifikasi ringkas bila antrean penuh.
- [ ] Verifikasi: kirim satu file dan banyak file dari galeri ke AirFTP.

### Task 2: Dialog resolusi konflik nama (selesai)

**Files:**
- Modify: `rust/airftp-native/src/ui.rs`
- Modify: `app/src/main/kotlin/com/udyneos/airftp/FileService.kt`

- [ ] Ganti penggantian nama otomatis dengan dialog: Timpa / Lewati / Ubah nama.
- [ ] Terapkan pilihan untuk seluruh antrean (terapkan ke semua).
- [ ] Verifikasi: uji dengan nama yang sama di tujuan.

### Task 3: Widget saklar Terima (selesai)

**Files:**
- Create: `app/src/main/kotlin/com/udyneos/airftp/widget/ReceiveWidget.kt`
- Modify: `app/src/main/AndroidManifest.xml`

- [ ] Buat widget kecil yang menampilkan status Terima dan saklar cepat.
- [ ] Sinkronkan status dengan layanan transfer.
- [ ] Verifikasi: nyalakan/matikan dari widget.

### Task 4: Riwayat transfer + ulangi yang gagal (selesai)

**Files:**
- Create: `app/src/main/kotlin/com/udyneos/airftp/TransferHistory.kt`
- Modify: `rust/airftp-native/src/ui.rs`

- [ ] Simpan riwayat transfer (waktu, perangkat, jumlah, status).
- [ ] Tambah tombol "Ulangi yang gagal" di layar Wi-Fi.
- [ ] Batasi riwayat ke N entri terakhir.
- [ ] Verifikasi: ulangi transfer yang gagal.

## Fase 1: Keandalan dan keamanan (nilai tinggi, usaha sedang)

### Task 5: Transfer berjalan di background (foreground service)

**Files:**
- Create: `app/src/main/kotlin/com/udyneos/airftp/TransferService.kt`
- Modify: `app/src/main/kotlin/com/udyneos/airftp/MainActivity.kt`
- Modify: `app/src/main/AndroidManifest.xml`

- [ ] Buat foreground service dengan notifikasi progress.
- [ ] Pindahkan koneksi TCP dan I/O file ke service.
- [ ] Izinkan batalkan dari notifikasi.
- [ ] Verifikasi: transfer berlanjut saat layar mati.

### Task 6: Lanjutkan transfer + cek integritas (checksum)

**Files:**
- Modify: `rust/airftp-native/src/lib.rs`
- Modify: `app/src/main/kotlin/com/udyneos/airftp/FileService.kt`

- [ ] Hitung hash SHA-256 per file di pengirim.
- [ ] Verifikasi hash di penerima setelah transfer.
- [ ] Simpan offset yang valid untuk lanjutkan ulang.
- [ ] Verifikasi: putus lalu sambung kembali.

### Task 7: Pulihkan sampah + masa simpan

**Files:**
- Modify: `rust/airftp-native/src/ui.rs`
- Modify: `app/src/main/kotlin/com/udyneos/airftp/FileService.kt`

- [ ] Tambah layar Sampah dengan daftar item dan tombol Pulihkan.
- [ ] Hapus item otomatis setelah N hari (bisa diatur).
- [ ] Verifikasi: hapus, pulihkan, hapus permanen.

### Task 8: Enkripsi ujung-ke-ujung (TLS/Noise)

**Files:**
- Modify: `rust/airftp-native/src/lib.rs`
- Modify: `app/build.gradle.kts`

- [ ] Pilih protokol (TLS 1.3 atau Noise).
- [ ] Tambah pertukaran kunci saat pairing.
- [ ] Enkripsi seluruh aliran data.
- [ ] Tambah saklar "Mode aman" di Pengaturan.
- [ ] Verifikasi: transfer di jaringan umum aman.

## Fase 2: Aksesibilitas dan tata letak (nilai sedang, usaha sedang)

### Task 9: Aksesibilitas (TalkBack, keyboard)

**Files:**
- Modify: `rust/airftp-native/src/ui.rs` (dan Compose nanti)
- Create: `app/src/main/kotlin/com/udyneos/airftp/ui/Accessibility.kt`

- [ ] Tambah label konten dan urutan fokus.
- [ ] Dukung navigasi keyboard di PC.
- [ ] Verifikasi: uji dengan TalkBack.

### Task 10: Tata letak tablet/lipat

**Files:**
- Modify: `rust/airftp-native/src/ui.rs`

- [ ] Deteksi lebar layar dan gunakan tata letak dua panel di tablet.
- [ ] Dukung mode lipat (unfolded).
- [ ] Verifikasi: uji di emulator tablet.

## Fase 3: Fitur penemuan dan pembersihan (nilai kecil-sedang, usaha kecil-sedang)

### Task 11: Analisis penyimpanan

**Files:**
- Create: `app/src/main/kotlin/com/udyneos/airftp/StorageAnalyzer.kt`
- Modify: `rust/airftp-native/src/ui.rs`

- [ ] Hitung ukuran per folder secara asinkron.
- [ ] Tampilkan diagram sederhana penggunaan ruang.
- [ ] Verifikasi: buka folder besar tanpa macet.

### Task 12: Ubah nama massal dengan pola

**Files:**
- Modify: `rust/airftp-native/src/ui.rs`
- Modify: `app/src/main/kotlin/com/udyneos/airftp/FileService.kt`

- [ ] Tambah dialog ubah nama massal (awalan, akhiran, penomoran).
- [ ] Pratinjau hasil sebelum terapkan.
- [ ] Verifikasi: ubah nama 100 file.

### Task 13: Pencari duplikat

**Files:**
- Create: `app/src/main/kotlin/com/udyneos/airftp/DuplicateFinder.kt`

- [ ] Cari file dengan ukuran dan hash sama.
- [ ] Tampilkan daftar duplikat dengan pilihan hapus.
- [ ] Verifikasi: temukan duplikat di folder uji.

## Fase 4: Jangkauan dan integrasi (nilai besar, usaha besar)

### Task 14: Target cloud (WebDAV/SMB)

**Files:**
- Create: `app/src/main/kotlin/com/udyneos/airftp/cloud/WebDavClient.kt`
- Modify: `rust/airftp-native/src/ui.rs`

- [ ] Tambah koneksi WebDAV/SMB di panel FTP.
- [ ] Dukung salin dua arah.
- [ ] Verifikasi: salin file ke server uji.

### Task 15: Paritas penuh PC

**Files:**
- Modify: `rust/airftp-pc/src/main.rs`
- Modify: `rust/airftp-core/src/lib.rs`

- [ ] Aktifkan transfer Wi-Fi di PC (butuh layanan jaringan).
- [ ] Aktifkan jelajah FTP di PC.
- [ ] Aktifkan pemindai QR via kamera PC.
- [ ] Verifikasi: kirim file dari PC ke HP.

### Task 16: P2P lewat internet (relay)

**Files:**
- Create: `app/src/main/kotlin/com/udyneos/airftp/relay/RelayClient.kt`

- [ ] Rancang protokol relay dan pairing jarak jauh.
- [ ] Tambah server relay opsional (self-host).
- [ ] Verifikasi: transfer antar jaringan.

## Fase 5: Kualitas dan pemeliharaan (nilai kecil, usaha kecil)

### Task 17: Laporan crash/telemetri opsional

**Files:**
- Create: `app/src/main/kotlin/com/udyneos/airftp/Telemetry.kt`

- [ ] Tambah opt-in di Pengaturan.
- [ ] Kirim laporan crash anonim.
- [ ] Verifikasi: matikan/nyalakan tanpa dampak.

### Task 18: Selesaikan migrasi Compose (lanjut dari rencana yang ada)

**Files:**
- Lihat `docs/superpowers/plans/2026-12-19-compose-kotlin-ui-ux.md`.

- [ ] Jalankan Task 1-13 dari rencana Compose.
- [ ] Hapus renderer egui setelah paritas.
- [ ] Verifikasi: build rilis lolos.

## Urutan yang Disarankan

1. Fase 0 (semua task) — nilai cepat.
2. Fase 1 Task 5 (background) + Task 7 (sampah) — keandalan.
3. Fase 1 Task 8 (enkripsi) — keamanan.
4. Fase 2 — aksesibilitas.
5. Fase 3 — penemuan/pembersihan.
6. Fase 4 — jangkauan.
7. Fase 5 — kualitas.

## Definisi Selesai

- Semua task di fase yang dikerjakan lolos uji manual.
- `cargo test --workspace --locked` dan `cargo check` target Android lolos.
- `verify_jni.py` lolos bila ada perubahan JNI.
- Build rilis lolos.
- Tidak ada regresi pada transfer, file manager, dan FTP.

## Yang Tidak Dikerjakan Sekarang

- Perubahan protokol transfer.
- Penghapusan egui sebelum paritas Compose.
- Fitur yang butuh server berbayar tanpa persetujuan pengguna.
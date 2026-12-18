# AirFTP

Aplikasi Android untuk kirim file antar HP lewat Wi-Fi, sekaligus file manager dengan FTP dua panel.
Folder `Android/data` dan `Android/obb` bisa dibuka lewat Shizuku, jadi tidak perlu root dan tidak
perlu SAF.

Situs: [udyneo2.github.io/AirFTP](https://udyneo2.github.io/AirFTP/) (sumbernya di folder `docs/`).
Rilis ada di [GitHub Releases](https://github.com/UdyneO2/AirFTP/releases), riwayat versi di
[CHANGELOG.md](CHANGELOG.md).

## Fitur

Yang sudah ada (`[x]`) dan yang mungkin dibuat (`[ ]`). Daftar `[ ]` baru ide, belum janji.

Kirim dan terima
- [x] Transfer antar-HP di Wi-Fi yang sama, dipasangkan dengan PIN 6 digit
- [x] Kirim file maupun folder lengkap dengan isinya
- [x] Saklar Terima ON/OFF; HP lain yang aktif muncul sendiri di daftar
- [x] Progress langsung (persen, kecepatan, sisa waktu) dan bisa dibatalkan
- [ ] Enkripsi transfer (TLS) supaya aman di jaringan umum
- [x] Lanjutkan transfer yang terputus (otomatis menyambung lagi, sisa file disimpan sebagai `.afpart`)
- [x] Pairing lewat QR: tampilkan QR di penerima, pindai dengan kamera apa pun (tanpa ketik PIN)
- [x] Pemindai QR di dalam aplikasi (tombol Pindai QR)
- [x] Kirim ke beberapa perangkat sekaligus (antrean berurutan, ulangi yang gagal)

FTP dua panel
- [x] Dua folder berdampingan dengan pintasan folder dan favorit sendiri
- [x] Panel kanan bisa diarahkan ke HP lain yang sudah dipasangkan, salin ke dua arah
- [x] Multi-pilih lewat geser di kolom kotak centang (FTP dan Lokal)
- [x] Menu tekan-lama seperti klik kanan (salin, tempel, arsip, pasang, dll.)
- [x] Tombol Kembali: naik folder, 2x untuk keluar

File manager (tab Lokal)
- [x] Salin, potong, tempel, hapus (ke tempat sampah), ubah nama, folder baru, properti, cari, urutkan
- [x] Buka file, bagikan, pasang APK, ekstrak ZIP
- [x] Akses cepat ke Download, DCIM, Pictures, Data, OBB, dan folder yang kamu sematkan
- [x] Mode daftar dan grid, tab file manager sebagai chip, bilah aksi untuk item terpilih
- [x] Buat arsip ZIP dari item terpilih
- [x] Pratinjau gambar (zoom, geser, gambar berikutnya di folder yang sama)
- [x] Pasang XAPK/APKS/APKM langsung dari file manager (OBB ikut disalin)

Backup aplikasi
- [x] Simpan beberapa aplikasi langsung jadi `.xapk` (manifest, ikon, base + split APK)
- [x] OBB dan DATA game bisa ikut disertakan

Tampilan dan pengaturan
- [x] Tema Terang dan Gelap, tampilan bergaya iOS (bar bawah melayang, kartu berkelompok)
- [x] Bahasa Indonesia dan Inggris, otomatis mengikuti bahasa sistem
- [x] Riwayat perubahan ringkas dalam satu bagian lipat
- [x] Cek pembaruan dari GitHub Release dengan catatan rilis, lalu pasang langsung
- [x] Mode pasang APK: installer sistem atau Shizuku (senyap)
- [x] Shizuku Legacy: jalur cadangan lewat Shizuku.Process bila bind service gagal
- [ ] Bahasa lain beraksara Latin (Spanyol, Jerman, dll.)
- [ ] Bahasa beraksara non-Latin (butuh font tambahan)

Ada usul atau bug? Buka issue di repo.

## Menambah bahasa

Semua terjemahan ada di `rust/airftp-core/src/i18n_table.rs` (tabel `EN`). Teks sumbernya bahasa
Indonesia; tiap bahasa punya satu tabel pasangan `(indonesia, terjemahan)`.

1. Salin tabel `EN` di berkas baru (misal `i18n_table_es.rs`), ganti namanya menjadi `ES`, lalu
   terjemahkan elemen kedua. Teks tak ditemukan akan tampil dalam bahasa Indonesia, jadi tabel boleh
   diisi bertahap.
2. Daftarkan tabel itu di `rust/airftp-core/src/i18n.rs`: tambahkan `mod i18n_table_es;`, masukkan
   kode bahasa dan nama ke `LANGS` (misal `LangInfo { code: "es", name: "Espanol" }`), lalu muat
   tabelnya di `load()` untuk kode tersebut.
3. Bahasa baru otomatis muncul di Pengaturan > Bahasa (Android dan PC) dan dipakai bila bahasa
   sistem cocok.

Pola dengan `*` (misal `Pembaruan *`) menangkap bagian dinamis; di terjemahan ditulis `{1}`, `{2}`, dst.
Untuk sekarang hanya aksara Latin, karena font bawaan antarmuka belum memuat aksara lain.

## Struktur Rust

- `rust/airftp-core`: tabel bahasa, pembuat QR, model data UI, dan pemformat teks. Dipakai bersama Android dan PC.
- `rust/airftp-native`: pustaka native Android (`cdylib`, nama `libairftp.so`) berisi UI egui, renderer OpenGL ES 3, dan seluruh fungsi JNI yang dipanggil Kotlin.
- `rust/airftp-pc`: aplikasi desktop egui/eframe.

## Persyaratan

- Android 11 atau lebih baru (minSdk 30), target Android 15
- [Shizuku](https://shizuku.rikka.app/) terpasang dan sedang berjalan (wireless debugging atau root)
- Untuk Wi-Fi: dua perangkat di jaringan/hotspot yang sama, dan izin Perangkat di sekitar (Android 13+)

## Kredit dan sumber

- [egui](https://github.com/emilk/egui), eframe, dan egui_glow oleh Emil Ernerfeldt dkk., lisensi MIT / Apache-2.0. Dipakai untuk antarmuka Android dan PC.
- [jni-rs](https://github.com/jni-rs/jni-rs) (MIT / Apache-2.0) untuk jembatan Kotlin-Rust di Android.
- [Shizuku](https://github.com/RikkaApps/Shizuku) dan Shizuku-API oleh RikkaApps, lisensi Apache 2.0. Dasar akses file tanpa root.
- [ZXing](https://github.com/zxing/zxing) dan [zxing-android-embedded](https://github.com/journeyapps/zxing-android-embedded) oleh JourneyApps, lisensi Apache 2.0. Dipakai untuk pemindai QR.
- [Source Sans 3](https://github.com/adobe-fonts/source-sans) oleh Adobe, lisensi SIL Open Font License 1.1 (berkas `app/src/main/assets/fonts/LICENSE-SourceSans3.txt`). Font antarmuka, dipakai tanpa diubah.
- Android NSD (mDNS) untuk menemukan perangkat, GitHub Releases API untuk cek pembaruan.
- Gaya visual terinspirasi iOS: bar bawah melayang, kartu berkelompok.
- Dibuat dan dirawat oleh [UdyneO2](https://github.com/UdyneO2).

## Lisensi

AirFTP dirilis dengan [lisensi MIT](LICENSE): boleh dipakai, diubah, dan dibagikan, termasuk untuk keperluan
komersial, selama pemberitahuan hak cipta dan teks lisensi disertakan. Perangkat lunak ini diberikan apa adanya,
tanpa jaminan.

Pustaka pihak ketiga tetap memakai lisensinya masing-masing: egui, eframe, egui_glow, glow, jni-rs (MIT / Apache 2.0),
Shizuku dan Shizuku-API (Apache 2.0), ZXing dan zxing-android-embedded (Apache 2.0).

## Cara pakai

### File manager (tab Lokal)
1. Buka AirFTP, pastikan status Shizuku hijau (ketuk **Hubungkan Shizuku** lalu izinkan jika perlu).
2. Ketuk folder untuk masuk, atau pakai *Akses cepat* dan *Naik*. Ketuk kotak centang untuk memilih.
3. **Tekan lama** item untuk membuka menu (Salin, Potong, Hapus, Pasang, Arsipkan, dll.). Pindah ke folder tujuan lalu pilih **Tempel**. **Hapus** memindahkan ke
   `/sdcard/AirFTP/.Sampah` (bisa dimatikan di Pengaturan; isi `Android/data` dan `Android/obb` dihapus permanen).
4. **Sematkan folder ini** menambahkan pintasan favorit. **Kirim** (di menu tekan-lama) memasukkan item terpilih ke daftar kirim Wi-Fi.

### Backup APK ke XAPK
1. Di tab Lokal ketuk **Backup APK**, pilih format (XAPK atau APK + split dalam folder).
2. Centang aplikasi (*Tampilkan app sistem* bila perlu). Opsional: **Sertakan OBB** dan **Sertakan DATA game**.
3. Ketuk **BACKUP ... KE XAPK**. Hasil di `/sdcard/AirFTP/XAPK` (ubah di Pengaturan).

DATA bukan bagian standar XAPK; berkas disimpan di `Android/data/<paket>/` dalam arsip dan dicantumkan di
`expansions` pada manifest. Batas ZIP 4 GB berlaku.

### Transfer lewat Wi-Fi (tab Wi-Fi)
1. **Izin**: bila status belum hijau, ketuk *Berikan izin / periksa ulang*.
2. **Perangkat penerima**: nyalakan saklar **Terima**. Perangkat langsung terlihat aktif oleh perangkat lain;
   layar menampilkan `IP:port` dan **PIN 6 digit**. Folder simpan default `/sdcard/AirFTP/Terima` (bisa diubah).
3. **Perangkat pengirim**: bagian *Perangkat aktif* terisi otomatis (ketuk *Segarkan* atau *IP manual* bila
   perlu). Ketuk perangkat, masukkan PIN (pairing).
4. Tambahkan file/folder lewat *+ File / folder*, lalu **KIRIM SEKARANG**.

Folder dikirim lengkap beserta isi dan subfolder. Jika nama file sudah ada di penerima, file baru
disimpan dengan akhiran ` (1)`, ` (2)`, dan seterusnya (tidak menimpa).

### FTP dua panel (tab FTP)
1. Pilih panel (ketuk di dalamnya), lalu ketuk pintasan folder, *Naik*, atau ketuk folder untuk masuk.
   *Simpan pintasan* menambah folder saat ini ke daftar pintasan favorit.
2. Panel kanan: pilih *HP ini* atau nama perangkat yang sudah dipairing.
3. Centang item di satu panel, lalu **Kiri >> Kanan** atau **Kiri << Kanan**. Salin/Pindah berlaku untuk
   dua panel lokal; ke/dari perangkat lain hanya salin.
4. Agar perangkat lain bisa menjelajah, di perangkat itu nyalakan Terima **dan** *Izinkan jelajah FTP*.

## Keamanan

- Pairing memakai PIN 6 digit acak per sesi; PIN tidak pernah dikirim, hanya bukti HMAC-SHA256 atas
  nonce acak dari penerima.
- Penerima berhenti otomatis setelah 5 kali PIN salah.
- Path dari pengirim divalidasi (tidak boleh `..`, absolut, atau keluar dari folder tujuan).
- Jelajah FTP dari perangkat lain hanya aktif bila saklar *Izinkan jelajah FTP* menyala, dibatasi ke `/sdcard`
  (termasuk `Android/data` dan `Android/obb`), dan tetap butuh PIN. Nyalakan hanya untuk perangkat yang dipercaya.
- **Data tidak dienkripsi** selama transfer; gunakan hanya di jaringan yang dipercaya.

## Protokol singkat

TCP, port acak (diumumkan lewat mDNS `_airftp._tcp` dan ditampilkan di layar).
Server mengirim `MAGIC "AFT1" + versi (2) + nonce + nama`; klien membalas `mode + nama + HMAC`.
Mode: 1 cek PIN, 2 kirim ke folder terima, 3 daftar folder, 4 ambil (pull), 5 kirim ke folder pilihan (push).
Untuk mode 2/5 (dan 4 dengan arah terbalik), manifest (`jumlah, total, [path, isDir, ukuran]*`), konfirmasi penerima, aliran isi file
berurutan, lalu ACK akhir. Seluruh jaringan dan file I/O berjalan di proses Shizuku (uid shell).

## Troubleshooting

| Masalah | Solusi |
|---|---|
| Perangkat tidak muncul di *Perangkat aktif* | Pastikan saklar Terima di penerima menyala, satu Wi-Fi, dan pakai *IP manual* |
| Tetap tidak terhubung | Matikan *AP/Client isolation* di router, atau pakai hotspot salah satu HP |
| `Shizuku belum berjalan` | Start Shizuku lewat app Shizuku (tombol *Buka app Shizuku*); AirFTP tersambung otomatis |
| Bind service Shizuku gagal | Ketuk **Shizuku Legacy** (jalur Shizuku.Process, tanpa UserService) atau *Hubungkan Shizuku* untuk bind manual; tidak ada coba ulang otomatis |
| Shizuku tidak merespons | Stop lalu Start Shizuku, ketuk *Hubungkan Shizuku* |
| Daftar `Android/data` kosong | Pastikan izin Shizuku diberikan ke AirFTP |
| Transfer terputus saat layar mati | Biarkan layar menyala (AirFTP menahan layar saat dibuka) |

## Build

Repo ini tidak menyertakan Gradle wrapper. Pakai Gradle 8.9 atau lebih baru, atau jalankan `gradle wrapper` dulu.

```
gradle :app:assembleDebug
```

Butuh JDK 17, Android SDK, NDK, Rust (stable) dengan target `aarch64-linux-android` dan
`armv7-linux-androideabi`, serta `cargo-ndk` (`cargo install cargo-ndk --locked`). Gradle menjalankan
`cargo ndk` otomatis lewat task `cargoBuild` dan menaruh `libairftp.so` di `app/build/rustJniLibs`.
Tidak ada lagi lapisan C++ atau CMake.

Setelah build native, jalankan pemeriksaan kontrak JNI (nama fungsi, signature, simbol `.so`, ABI, dan audit repo):

```
python3 rust/scripts/verify_jni.py
```

Skrip mencari `libairftp.so` di `app/build/rustJniLibs` atau `rust/target`, dan bisa juga diberi berkas
tersendiri dengan `--so`. Workflow `.github/workflows/rust-check.yml` menjalankan tes, cek tipe Android,
dan pemeriksaan ini otomatis.

PC (persiapan UI):

```
cargo run --release --manifest-path rust/Cargo.toml -p airftp-pc
```

UI PC sudah punya penjelajah file lokal dan kerangka tab Kirim, FTP, serta Pengaturan. Fitur yang
butuh layanan Android (Shizuku, transfer Wi-Fi, pasang APK, kamera QR) belum aktif di PC.

## Rilis otomatis (GitHub Actions)

Workflow `.github/workflows/release.yml` membangun APK **bertanda tangan** dan membuat GitHub Release.

1. Buat keystore:
   ```
   keytool -genkeypair -v -keystore release.jks -alias airftp -keyalg RSA -keysize 2048 -validity 10000
   base64 -w0 release.jks
   ```
2. Tambahkan secrets repo: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
3. Rilis: `git tag v1.2 && git push origin v1.2` (atau jalankan manual dari tab Actions).

`versionName` diambil dari nama tag, `versionCode` dari nomor run. Tag berisi `alpha`, `beta`, atau `rc`
ditandai pre-release. Catatan rilis diambil dari bagian yang cocok di `CHANGELOG.md`.
Jangan commit file `.jks` (sudah ada di `.gitignore`).

## Situs GitHub Pages

Halaman depan ada di `docs/` (HTML statis, tanpa build). Aktifkan di repo: Settings, Pages, Source
"Deploy from a branch", Branch `main`, folder `/docs`. Tombol unduh membaca rilis terbaru lewat API GitHub.

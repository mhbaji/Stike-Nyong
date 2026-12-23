# Analisis & Rencana Pengembangan Iklan — "Stike Nyong"

- Versi dokumen: 0.1
- Tanggal: 23 Desember 2026
- Status: **rencana**. Belum ada kode iklan. Dikerjakan **setelah Fase 8** (uji & poles) selesai.
- Bagian "Keputusan terbuka" (Bagian 9) perlu dijawab pemilik proyek sebelum Fase I-2.

---

## 1. Tujuan dan batas mutlak

**Tujuan:** menghasilkan pendapatan dari iklan tanpa mengganggu pengguna dan tanpa pernah mengorbankan kendali mobil.

**Batas mutlak (tidak boleh dilanggar oleh fitur iklan apa pun):**

1. Tidak ada iklan di layar kontrol saat status **Terhubung** atau **Menghubungkan**.
2. Tidak ada iklan yang mengubah ukuran atau posisi kontrol (tidak ada reflow). Posisi kontrol milik pengguna.
3. Aplikasi tetap berfungsi penuh tanpa iklan: tanpa internet, iklan gagal dimuat, atau SDK iklan error.
4. Iklan tidak boleh menambah jeda kirim karakter. Pemuatan iklan tidak boleh berjalan saat terhubung.
5. Tidak ada iklan di dekat tombol yang menyimpan, membatalkan, atau menghapus sesuatu.

## 2. Analisis: format iklan terhadap layar aplikasi

| Layar | Cocok untuk iklan? | Alasan |
|-------|--------------------|--------|
| Layar kontrol, terhubung | **Tidak pernah** | Tombol ditekan tanpa melihat; salah sentuh bisa membuka browser dan mobil lepas kendali. |
| Layar kontrol, mode Ubah tata letak | Tidak | Pengguna sedang menggeser; sentuhan nyasar sangat mungkin. |
| Layar kontrol, tidak terhubung | Terbatas (kartu kecil, lihat 3.2) | Kontrol tidak aktif, tetapi tampilan tidak boleh bergeser saat iklan muncul atau hilang. |
| Panel Pengaturan, mode lihat | **Ya** (banner di bagian bawah) | Dibuka sebentar, pengguna membaca dengan sengaja. |
| Panel Pengaturan, mode Ubah | Tidak | Pengguna mengetik dan memilih; hindari salah sentuh. |
| Daftar profil | Tidak (diubah dari rencana awal) | Berupa dialog kecil; banner menempel dengan tombol Baru/Gandakan/Hapus. |

### Format yang dipilih

| Format | Keputusan | Catatan |
|--------|-----------|---------|
| **Banner adaptif kecil** di bawah panel Pengaturan (mode lihat) | **Ya, fase pertama** | Jauh dari tombol Edit/Simpan/Batal di bagian atas panel. |
| **Iklan hadiah (rewarded)** | **Ya, fase kedua** | Pengguna memilih sendiri. Paling kecil risikonya. |
| **Kartu kecil di layar utama saat tidak terhubung** | **Opsional, ditunda** | Lihat 3.2; berisiko menutupi kontrol yang ditaruh pengguna. |
| **Interstitial** | **Opsional, paling akhir, mati secara default** | Lihat 3.3. |
| App open ad | **Tidak** | Muncul saat membuka aplikasi; bertentangan dengan tujuan "tidak mengganggu". |

## 3. Analisis kebijakan (koreksi atas saran awal)

Saran awal menyebut interstitial "setelah Putus" dan "setelah menyimpan pengaturan". Setelah dicek ke dokumentasi AdMob, kedua titik itu **masih boleh tetapi berisiko**, jadi diturunkan prioritasnya:

- AdMob melarang interstitial saat **aplikasi dibuka** dan saat **aplikasi ditutup**; interstitial hanya boleh di antara halaman konten. Sumber: [Interstitials — AdMob policy](https://support.google.com/admob/answer/6201362).
- Interstitial **tidak boleh muncul tiba-tiba saat pengguna sedang fokus pada tugasnya** (contoh yang disebut: bermain, mengisi formulir, membaca), dan tidak boleh lebih dari **satu iklan per dua aksi pengguna**, termasuk saat menekan Back (sumber sama).
- Untuk aplikasi tipe utilitas yang tidak punya alur linear dengan awal dan akhir yang jelas, AdMob menyarankan format lain seperti banner. Sumber: [Interstitial implementation guidelines](https://support.google.com/admob/answer/6066980). Aplikasi ini adalah remote control, jadi mendekati tipe utilitas.
- Tombol atau konten yang berada di atas atau dekat iklan dihitung sebagai pelanggaran "layout mendorong klik". Sumber: [Policy center](https://support.google.com/admob/answer/10448803).
- Tampilan yang bergeser karena iklan (reflow) juga disebut sebagai pelanggaran (sumber sama).

### 3.1 Banner di Pengaturan
Aman bila: tinggi tetap (tidak membuat panel melompat), tidak berdekatan dengan tombol, hanya mode lihat.

### 3.2 Kartu di layar utama saat tidak terhubung
Masalah: area kontrol dihitung dari ruang yang tersisa, dan posisi kontrol milik pengguna bisa berada di mana saja. Kalau kartu mengurangi ruang, kontrol bergeser saat terhubung (reflow). Kalau kartu ditaruh di atas area kontrol (overlay), ia bisa menutup kontrol milik pengguna.
Syarat bila tetap dibuat: overlay (tanpa mengubah ukuran), ada tombol tutup yang jelas, hilang otomatis saat mulai Menghubungkan, tidak muncul di mode Ubah, dan hanya sekali per sesi. **Ditunda sampai banner dan iklan hadiah terbukti berjalan baik.**

### 3.3 Interstitial
Hanya dipertimbangkan sebagai titik transisi yang dipicu pengguna: **setelah menekan Putus** dengan jeda minimal beberapa menit antar iklan. **Tidak** setelah Simpan (pengguna masih di tengah tugas pengaturan). Dipasang di belakang tombol fitur (feature flag) yang **mati secara default**, diaktifkan hanya bila banner + hadiah belum cukup.

## 4. Aturan waktu (satu tempat, dapat diuji)

Semua keputusan "boleh tampil atau tidak" dikumpulkan di satu kelas murni Kotlin `AdGate`, tanpa ketergantungan Android, sehingga bisa diuji unit.

Iklan **boleh** hanya bila **semua** syarat ini benar:

| # | Syarat | Nilai awal |
|---|--------|-----------|
| 1 | Status koneksi `DISCONNECTED` atau `FAILED` (bukan `CONNECTING`/`CONNECTED`) | tetap |
| 2 | Bukan mode Ubah tata letak | tetap |
| 3 | Sudah lewat waktu tenang sejak aplikasi dibuka | 60 detik |
| 4 | Sudah lewat waktu tenang sejak koneksi terakhir putus | 15 detik |
| 5 | Jeda sejak iklan layar penuh terakhir (bila ada) | ≥ 5 menit |
| 6 | Batas iklan layar penuh per sesi | 2 |
| 7 | Persetujuan (consent) sudah diselesaikan bila diwajibkan | tetap |

Perilaku tambahan:
- Begitu status menjadi `CONNECTING`, iklan yang sedang tampil disembunyikan dan pemuatan iklan dihentikan.
- Iklan dimuat **lebih dulu** (preload) saat tidak terhubung, tidak pernah dimuat saat terhubung.
- Kegagalan memuat iklan dibiarkan diam (log saja). Tidak ada dialog galat untuk pengguna.

## 5. Rancangan teknis

### 5.1 Struktur
```
app/src/main/java/com/mhbaji/stikenyong/features/ads/
  AdGate.kt            // aturan waktu (murni Kotlin, diuji unit)
  AdsController.kt     // antarmuka: init, banner, rewarded, interstitial
  NoOpAdsController.kt // tanpa iklan (debug tanpa SDK, tes, fallback)
  AdMobAdsController.kt// implementasi Google Mobile Ads SDK
  ConsentManager.kt    // UMP (persetujuan) bila diwajibkan
  BannerSlot.kt        // composable: AndroidView + tinggi tetap
```
Aplikasi hanya bergantung pada `AdsController`. Mematikan iklan = mengganti ke `NoOpAdsController`.

### 5.2 SDK
- Google Mobile Ads SDK (AdMob). Rilis terbaru yang tercatat saat dokumen ini ditulis: seri 25.x (25.5.0 pada 17 Sep 2026, menaikkan minimum API ke 24; minSdk proyek ini 26, jadi aman). Ada juga **GMA Next-Gen SDK** (seri 1.x). Pilih yang resmi direkomendasikan dokumentasi saat Fase I-2 dimulai, lalu kunci versinya. Sumber: [Release notes](https://developers.google.com/admob/android/rel-notes).
- ID iklan **tidak ditulis di kode yang di-commit**. Debug memakai ID iklan uji resmi Google; rilis membaca ID asli dari `local.properties` (sudah masuk `.gitignore`) lewat `BuildConfig`.
- Manifest: ID aplikasi AdMob (`com.google.android.gms.ads.APPLICATION_ID`), izin iklan (AD_ID) sesuai petunjuk SDK.

### 5.3 Penempatan di UI
- **Banner:** `BannerSlot` di bagian bawah panel Pengaturan, di bawah area gulir, tinggi tetap sejak awal (ruang tetap dicadangkan, tampil kosong sampai iklan siap) agar tidak ada lompatan. Hanya tampil bila `!editing` dan `AdGate` mengizinkan.
- **Iklan hadiah:** tombol biasa di Pengaturan (mode lihat), misalnya "Tonton iklan untuk membuka ...". Hadiah diberikan hanya setelah SDK memanggil callback hadiah.
- Tidak ada perubahan pada `ControlArea` atau `PlacedControl`.

### 5.4 Apa yang dibuka oleh iklan hadiah (butuh keputusan, Bagian 9)
Syarat: tidak boleh menahan fungsi inti (mengendalikan mobil, Wi-Fi/Bluetooth, mengatur karakter). Kandidat:
- **A.** Profil tambahan di atas batas gratis (misalnya 3 profil gratis).
- **B.** Background gambar dari galeri (warna tetap gratis), terbuka 24 jam per tonton atau selamanya.
- **C.** Tidak ada hadiah; hanya banner.
Disarankan A atau B, bukan keduanya sekaligus, agar mudah dijelaskan.
Status hadiah disimpan di berkas pengaturan aplikasi (bukan di profil), dengan waktu kedaluwarsa bila memakai batas waktu.

### 5.5 Persetujuan dan privasi
- Gunakan Google **User Messaging Platform (UMP)** untuk persetujuan di wilayah yang mewajibkan (EEA, Inggris, Swiss). Tanpa CMP, iklan di sana dibatasi. Sumber: [Policy center](https://support.google.com/admob/answer/15697162).
- Siapkan **kebijakan privasi** (URL publik) yang menyebut penggunaan iklan; dibutuhkan di Play Console.
- Isi formulir **Data safety** dan deklarasi iklan di Play Console sesuai data yang dikumpulkan SDK.
- Sediakan tombol "Pengaturan iklan/privasi" di Pengaturan (membuka ulang formulir UMP) bila UMP menyatakan wajib.

### 5.6 Audiens anak (penting)
Mainan mobil bisa menarik anak-anak. Jika audiens target mencakup anak di bawah 13 tahun (atau usia setempat), aturan **Families Policy / COPPA** berlaku: hanya jaringan iklan yang tersertifikasi, penandaan `tag_for_child_directed_treatment`, dan iklan hadiah/banner wajib sesuai. **Ini harus diputuskan sebelum membuat akun AdMob dan mengisi Play Console**, karena memengaruhi pilihan format dan pendapatan. Lihat Bagian 9.

## 6. Dampak ke arsitektur yang sudah ada

| Bagian | Perubahan |
|--------|-----------|
| `HomeScreen` | Memberi `AdsController` ke `SettingsDialog`; meneruskan status koneksi dan `editing` ke `AdGate`. |
| `SettingsDialog` | Menambah slot banner di bawah dan tombol iklan hadiah. Header (Edit/Simpan/Batal) tidak berubah. |
| `ControlSession` / `CommandSender` | **Tidak berubah.** Jalur kirim karakter tidak boleh bersentuhan dengan kode iklan. |
| Profil / JSON | Tidak berubah. Status hadiah disimpan terpisah (bukan per profil). |
| `app/build.gradle.kts` | Dependensi SDK iklan, `buildConfigField` untuk ID, `buildFeatures { buildConfig = true }`. |

## 7. Rencana pengembangan (fase)

| Fase | Isi | Kriteria selesai | Estimasi |
|------|-----|------------------|----------|
| **I-0. Keputusan & akun** | Jawab Bagian 9; buat akun AdMob; daftarkan aplikasi; siapkan kebijakan privasi | Keputusan tercatat; ID uji dan ID asli tersedia | 1–2 hari (sebagian di luar kode) |
| **I-1. Fondasi tanpa SDK** | `AdsController`, `NoOpAdsController`, `AdGate` + tes unit, penyimpanan status hadiah (bila dipakai) | Semua aturan Bagian 4 lulus tes unit; aplikasi berjalan sama persis seperti sebelumnya | 1–2 hari |
| **I-2. SDK, persetujuan, banner** | Dependensi SDK, UMP, `BannerSlot` di Pengaturan (mode lihat), ID dari `BuildConfig` | Banner uji tampil di Pengaturan; tidak tampil saat terhubung/mengedit; panel tidak melompat | 2–3 hari |
| **I-3. Iklan hadiah** | Tombol hadiah, callback hadiah, pembukaan fitur sesuai keputusan 5.4 | Hadiah hanya diberikan setelah iklan selesai; tetap berfungsi bila iklan gagal | 2–3 hari |
| **I-4. (Opsional) Kartu utama / interstitial** | Hanya bila diputuskan; di belakang feature flag | Memenuhi 3.2 / 3.3; flag mati secara default | 2–3 hari |
| **I-5. Kepatuhan & rilis** | Data safety, deklarasi iklan, audiens, uji dengan ID asli (tanpa mengeklik iklan sendiri), APK rilis | Checklist Bagian 8 lulus | 2–3 hari |

Total kasar I-0 sampai I-3: **± 1–2 minggu**.

## 8. Rencana pengujian

**Tes unit (`AdGate`):** tidak tampil saat `CONNECTED`/`CONNECTING`; tampil hanya setelah waktu tenang; tidak tampil di mode Ubah tata letak; jeda dan batas per sesi untuk layar penuh; berhenti saat status berubah ke `CONNECTING`; consent belum selesai = tidak tampil.

**Uji manual di perangkat (ID iklan uji):**
1. Terhubung ke penerima (mock atau `docs/tools/receiver.py`): tidak ada permintaan iklan, tidak ada banner.
2. Putus lalu buka Pengaturan: banner tampil di bawah; header tidak bergeser.
3. Ubah dan Simpan: banner hilang saat mengedit, panel tidak melompat.
4. Mode pesawat: tidak ada dialog galat; aplikasi normal.
5. Iklan hadiah ditutup sebelum selesai: tidak ada hadiah. Selesai: hadiah diberikan sekali.
6. Ukur jeda kirim (stream 50 ms) saat iklan dimuat di Pengaturan, lalu kembali ke layar kontrol: tidak ada penurunan dibanding tanpa iklan.
7. Putar layar, sembunyikan aplikasi, kembali: tidak ada iklan muncul tiba-tiba.

**Kepatuhan:** jalankan *Ad Inspector* AdMob; periksa Policy center AdMob setelah rilis; jangan pernah mengeklik iklan asli milik sendiri.

## 9. Keputusan terbuka (perlu jawaban pemilik proyek)

1. **Audiens aplikasi:** apakah anak di bawah 13 tahun termasuk target? (menentukan Families Policy/COPPA, Bagian 5.6)
2. **Hadiah iklan:** pilih A (profil tambahan), B (background gambar), atau C (tanpa hadiah)? Bila A, berapa profil gratis?
3. **Interstitial dan kartu utama:** dilewati dulu (disarankan), atau tetap direncanakan sebagai fase I-4?
4. **Opsi bebas iklan:** perlu pembelian sekali bayar untuk menghilangkan iklan (Play Billing) di versi berikutnya?
5. **Kebijakan privasi:** di mana akan dihosting (halaman GitHub Pages dari repositori ini cukup)?
6. **Akun AdMob/Play Console:** sudah punya, atau perlu dibuat dulu? (langkah di luar kode)

## 10. Risiko dan mitigasi

| Risiko | Dampak | Mitigasi |
|--------|--------|----------|
| Salah sentuh iklan saat mengendalikan | Mobil lepas kendali, ulasan buruk | Batas mutlak 1–5; `AdGate` diuji; tidak ada iklan di layar kontrol saat terhubung |
| Pelanggaran kebijakan AdMob (interstitial, layout) | Iklan dibatasi atau akun ditangguhkan | Interstitial mati default; banner jauh dari tombol; tinggi tetap; cek Policy center |
| Audiens anak tidak ditangani | Penolakan Play Store / sanksi | Putuskan Bagian 9 no. 1 sebelum I-0 |
| SDK iklan menambah ukuran dan jeda | Aplikasi lebih berat | Uji jeda kirim (8.6); preload hanya saat tidak terhubung |
| Pendapatan kecil (aplikasi niche) | Upaya tidak sebanding | Mulai dari banner + hadiah saja; evaluasi sebelum menambah format |
| Perubahan SDK/kebijakan | Kode usang | Kunci versi; cek release notes saat I-2 dan sebelum rilis |

## 11. Pesan commit yang diusulkan per fase

- I-1: `Add ads abstraction and AdGate rules with unit tests`
- I-2: `Add consent flow and settings banner behind AdGate`
- I-3: `Add rewarded ad unlock`
- I-5: `Prepare release with ads configuration`

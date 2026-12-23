# Analisis & Rencana Pengembangan Iklan — "Stike Nyong"

- Versi dokumen: 0.9 (daftar Play Console di `docs/PLAY_CONSOLE.md`; Fase I-1 sampai I-4 ditulis; kartu sesi mati secara bawaan, nyalakan dengan `ads.card=true` di `local.properties`; draf kebijakan privasi di `docs/privacy.md`)
- Tanggal: 23 Desember 2026
- Status: **rencana**. Belum ada kode iklan. Dikerjakan **setelah Fase 8** (uji & poles) selesai.
- Keputusan pemilik proyek (23 Des 2026): target pengunduh adalah **orang tua**; hadiah iklan = **background gambar dari galeri**; interstitial/kartu tetap direncanakan tetapi **berukuran kecil di tengah, bukan layar penuh** (lihat 3.2).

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
| **Kartu ringkasan sesi dengan iklan persegi sedang (300x250), kecil di tengah** | **Ya, fase I-4**, mati secara default | Pengganti interstitial layar penuh; lihat 3.2. |
| Interstitial layar penuh | **Tidak dipakai** | Ukurannya tidak bisa diperkecil dan bertentangan dengan keputusan "bukan satu layar penuh". |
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

### 3.2 Kartu kecil di tengah (pengganti interstitial)

**Fakta teknis:** iklan interstitial pada dasarnya selalu **layar penuh**; ukurannya tidak bisa diatur. Iklan kecil di tengah layar hanya bisa dibuat dengan format lain, yaitu **banner persegi sedang (Medium Rectangle, 300x250 dp)** atau iklan native dengan tata letak sendiri. Karena itu rencananya memakai banner persegi sedang di dalam sebuah kartu.

**Bentuk kartu:** muncul di tengah layar utama sebagai lapisan (overlay) di atas tampilan, **tidak mengubah ukuran area kontrol**, dengan latar redup. Dipicu **hanya oleh aksi pengguna: sesudah menekan Putus**.

**Isi kartu harus punya konten sungguhan, bukan hanya iklan.** Kebijakan AdMob melarang iklan di layar tanpa konten penerbit ("Google-served ads on screens without publisher-content", [Policy center](https://support.google.com/admob/answer/15697162)). Karena itu kartunya adalah **ringkasan sesi**: lama terhubung dan jumlah karakter terkirim (data sudah ada di `SendLog`/`ControlSession`), lalu iklan di bagian bawahnya.

```
+--------------------------------+
|  Sesi selesai                  |
|  Terhubung 12 menit            |
|  1.482 karakter terkirim       |
|                                |
|  +--------------------------+  |
|  |  iklan 300 x 250         |  |
|  +--------------------------+  |
|          (jarak ≥ 24 dp)       |
|           [ Tutup ]            |
+--------------------------------+
```

**Aturan penempatan:**
- Tombol **Tutup** diberi jarak yang jelas dari iklan (tombol di dekat iklan dihitung pelanggaran) dan sudah aktif sejak awal, bukan ditunda.
- Tinggi layar landscape ponsel hanya sekitar 360–420 dp; kartu 300x250 muat tetapi rapat. Bila ruang kurang (layar pendek), kartu **tidak ditampilkan**, bukan dipaksa muat.
- Tidak muncul saat Menghubungkan/Terhubung, di mode Ubah, atau bila `AdGate` tidak mengizinkan. Tidak muncul saat aplikasi baru dibuka atau saat keluar aplikasi.
- Iklan dimuat sebelum kartu ditampilkan. Bila belum siap atau gagal, kartu **tidak muncul sama sekali** (tidak ada kartu kosong).
- Batas: sekali per Putus, jeda minimal 5 menit, maksimal 2 per sesi aplikasi (Bagian 4).

Kartu yang sama bisa dipakai untuk "kartu saat tidak terhubung" bila nanti diperlukan, tetapi untuk sekarang hanya satu pemicu: sesudah Putus.

## 4. Aturan waktu (satu tempat, dapat diuji)

Semua keputusan "boleh tampil atau tidak" dikumpulkan di satu kelas murni Kotlin `AdGate`, tanpa ketergantungan Android, sehingga bisa diuji unit.

Iklan **boleh** hanya bila **semua** syarat ini benar:

| # | Syarat | Nilai awal |
|---|--------|-----------|
| 1 | Status koneksi `DISCONNECTED` atau `FAILED` (bukan `CONNECTING`/`CONNECTED`) | tetap |
| 2 | Bukan mode Ubah tata letak | tetap |
| 3 | Sudah lewat waktu tenang sejak aplikasi dibuka | 60 detik |
| 4 | Sudah lewat waktu tenang sejak koneksi terakhir putus (hanya untuk banner) | 15 detik |
| 5 | Jeda sejak kartu iklan terakhir (bila ada) | ≥ 5 menit |
| 6 | Batas kartu iklan per sesi aplikasi (sejak aplikasi dibuka sampai ditutup) | 2 |
| 7a | Kartu hanya sesudah pengguna menekan **Putus** pada sesi yang berlangsung minimal 30 detik. Koneksi gagal atau terputus sendiri tidak memicu kartu | tetap |
| 7b | Layar cukup tinggi untuk kartu 300x250 (bila tidak, kartu tidak tampil) | tetap |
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

### 5.4 Hadiah iklan: background gambar (diputuskan)
- Memilih background **warna** dan **bawaan** tetap gratis. Memilih **gambar dari galeri** membutuhkan hadiah.
- Setelah menonton satu iklan hadiah, gambar terbuka **24 jam** (diputuskan). Waktu mulai dan akhir disimpan sebagai cap waktu; saat habis, background gambar yang sedang dipakai kembali ke warna/bawaan sampai pengguna menonton lagi, dan berkas gambarnya **tidak dihapus**.
- Berkas gambar yang sudah dipilih tidak dihapus saat masa 24 jam habis, sehingga muncul lagi begitu pengguna menonton ulang.
- Status hadiah disimpan di berkas pengaturan aplikasi (bukan di profil), sehingga berlaku untuk semua profil.
- Tombol "Pilih gambar" di Pengaturan (mode Ubah) tampil dengan keterangan "Tonton iklan singkat untuk membuka" bila belum terbuka. Hadiah diberikan hanya setelah callback hadiah dari SDK. Bila iklan gagal dimuat, tombol memberi tahu dengan sopan dan tidak mengunci fitur selamanya.

### 5.5 Persetujuan dan privasi
- Gunakan Google **User Messaging Platform (UMP)** untuk persetujuan di wilayah yang mewajibkan (EEA, Inggris, Swiss). Tanpa CMP, iklan di sana dibatasi. Sumber: [Policy center](https://support.google.com/admob/answer/15697162).
- Siapkan **kebijakan privasi** (URL publik) yang menyebut penggunaan iklan; dibutuhkan di Play Console.
- Isi formulir **Data safety** dan deklarasi iklan di Play Console sesuai data yang dikumpulkan SDK.
- Sediakan tombol "Pengaturan iklan/privasi" di Pengaturan (membuka ulang formulir UMP) bila UMP menyatakan wajib.

### 5.6 Audiens: orang tua yang mengunduh, anak yang mungkin memakai (diputuskan sebagian)
Target pengunduh adalah orang tua. Namun mainan mobil dimainkan anak, jadi aplikasi ini bisa dianggap menyasar anak-anak. Yang dinilai Google Play adalah **untuk siapa aplikasi dirancang dan apakah menarik bagi anak**, bukan siapa yang menekan tombol unduh. Karena itu pilihan teknis yang aman dan murah dipakai sejak awal:

- Isi **Target audience** di Play Console dengan jujur, dan jangan menandai aplikasi hanya untuk dewasa bila anak-anak jelas memakainya. Putusan akhir ada pada Anda, dan perlu dicek ke [Families Policy](https://support.google.com/googleplay/android-developer/answer/9893335) saat I-0; saya bukan penasihat hukum.
- Pada `RequestConfiguration`: `setTagForChildDirectedTreatment(TRUE)`, `setTagForUnderAgeOfConsent(TRUE)`, dan `setMaxAdContentRating(G)`. Ini membuat iklan tidak dipersonalisasi dan konten dibatasi; pendapatan per tayangan lebih rendah, tetapi tidak perlu menangani persetujuan personalisasi dan risiko kebijakan jauh lebih kecil.
- Konsekuensi: UMP (persetujuan) menjadi tidak banyak berperan; tetap diperiksa di I-2 apakah masih wajib.
- Iklan hadiah dan kartu dibatasi oleh pengaturan di atas; **tidak ada** tautan keluar tanpa gerbang. Pertimbangkan **gerbang orang tua** sederhana (misalnya soal hitung) sebelum tombol "Tonton iklan", agar anak tidak memicunya sendiri.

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
| **I-1. Fondasi tanpa SDK** (ditulis; menunggu tes dijalankan) | `AdsController`, `NoOpAdsController`, `AdGate` + tes unit, penyimpanan status hadiah (bila dipakai) | Semua aturan Bagian 4 lulus tes unit; aplikasi berjalan sama persis seperti sebelumnya | 1–2 hari |
| **I-2. SDK, persetujuan, banner** (ditulis; menunggu uji di perangkat) | Dependensi SDK, UMP, `BannerSlot` di Pengaturan (mode lihat), ID dari `BuildConfig` | Banner uji tampil di Pengaturan; tidak tampil saat terhubung/mengedit; panel tidak melompat | 2–3 hari |
| **I-3. Iklan hadiah** (ditulis; menunggu uji di perangkat) | Gerbang "Pilih gambar" memakai hadiah, callback hadiah, penyimpanan status (5.4), gerbang orang tua | Hadiah hanya diberikan setelah iklan selesai; tetap berfungsi bila iklan gagal | 2–3 hari |
| **I-4. Kartu ringkasan sesi (iklan 300x250)** | Kartu overlay sesudah Putus, isi ringkasan sesi, di belakang feature flag | Memenuhi 3.2; tidak mengubah ukuran area kontrol; flag mati secara default | 2–3 hari |
| **I-5. Kepatuhan & rilis** | Data safety, deklarasi iklan, audiens, uji dengan ID asli (tanpa mengeklik iklan sendiri), APK rilis | Checklist Bagian 8 lulus | 2–3 hari |

Total kasar I-0 sampai I-3: **± 1–2 minggu**.

## 8. Rencana pengujian

**Tes unit (`AdGate`):** tidak tampil saat `CONNECTED`/`CONNECTING`; tampil hanya setelah waktu tenang; tidak tampil di mode Ubah tata letak; jeda dan batas per sesi untuk kartu iklan; berhenti saat status berubah ke `CONNECTING`; consent belum selesai = tidak tampil.

**Uji manual di perangkat (ID iklan uji):**
1. Terhubung ke penerima (mock atau `docs/tools/receiver.py`): tidak ada permintaan iklan, tidak ada banner.
2. Putus lalu buka Pengaturan: banner tampil di bawah; header tidak bergeser.
3. Ubah dan Simpan: banner hilang saat mengedit, panel tidak melompat.
4. Mode pesawat: tidak ada dialog galat; aplikasi normal.
5. Iklan hadiah ditutup sebelum selesai: tidak ada hadiah. Selesai: hadiah diberikan sekali.
6. Ukur jeda kirim (stream 50 ms) saat iklan dimuat di Pengaturan, lalu kembali ke layar kontrol: tidak ada penurunan dibanding tanpa iklan.
7. Putar layar, sembunyikan aplikasi, kembali: tidak ada iklan muncul tiba-tiba.

**Kepatuhan:** jalankan *Ad Inspector* AdMob; periksa Policy center AdMob setelah rilis; jangan pernah mengeklik iklan asli milik sendiri.

## 9. Keputusan

**Sudah diputuskan (23 Des 2026):**
1. Target pengunduh: orang tua (anak tetap mungkin memakai; lihat 5.6).
2. Hadiah iklan: background gambar dari galeri.
3. Iklan di tengah layar berukuran kecil, bukan layar penuh: dipenuhi dengan kartu ringkasan sesi + iklan 300x250 (3.2).

4. Gambar terbuka **24 jam** per tonton.
5. **Gerbang orang tua**: ya (jawaban "perlu untuk anak").
6. Opsi bebas iklan sekali bayar: **ditunda**, bukan bagian rencana ini; bisa dibahas lagi setelah aplikasi dirilis.
7. Kebijakan privasi: dihosting di **GitHub Pages** dari repositori ini (folder `docs/`). Draf sudah ada di `docs/privacy.md`; tinggal mengisi nama pemilik dan email, lalu mengaktifkan Pages.
8. Akun AdMob dan Play Console: **sudah ada**.

**Masih terbuka:** tidak ada yang menghalangi fase I-1.

## 10. Risiko dan mitigasi

| Risiko | Dampak | Mitigasi |
|--------|--------|----------|
| Salah sentuh iklan saat mengendalikan | Mobil lepas kendali, ulasan buruk | Batas mutlak 1–5; `AdGate` diuji; tidak ada iklan di layar kontrol saat terhubung |
| Pelanggaran kebijakan AdMob (interstitial, layout) | Iklan dibatasi atau akun ditangguhkan | Interstitial mati default; banner jauh dari tombol; tinggi tetap; cek Policy center |
| Audiens anak tidak ditangani | Penolakan Play Store / sanksi | Konfigurasi 5.6 sejak I-2; cek Families Policy di I-0 |
| Kartu 300x250 sempit di layar pendek | Kartu menutupi atau terpotong | Tidak ditampilkan bila ruang kurang |
| SDK iklan menambah ukuran dan jeda | Aplikasi lebih berat | Uji jeda kirim (8.6); preload hanya saat tidak terhubung |
| Pendapatan kecil (aplikasi niche) | Upaya tidak sebanding | Mulai dari banner + hadiah saja; evaluasi sebelum menambah format |
| Perubahan SDK/kebijakan | Kode usang | Kunci versi; cek release notes saat I-2 dan sebelum rilis |

## 11. Pesan commit yang diusulkan per fase

- I-1: `Add ads abstraction and AdGate rules with unit tests`
- I-2: `Add consent flow and settings banner behind AdGate`
- I-3: `Add rewarded ad unlock for gallery backgrounds`
- I-4: `Add session summary card with small ad after disconnect`
- I-5: `Prepare release with ads configuration`

## 12. Catatan implementasi I-2 (23 Des 2026)

- **SDK:** `com.google.android.gms:play-services-ads:25.6.0` (SDK klasik). Dokumentasi resmi menyebut SDK klasik berstatus pemeliharaan dan menganjurkan GMA Next-Gen SDK ([Quick start](https://developers.google.com/admob/android/quick-start)). Dipilih SDK klasik dulu karena API-nya sudah mapan; migrasi ke Next-Gen dijadwalkan sebelum SDK klasik dihentikan, dan hanya menyentuh `AdMobAdsController` dan `BannerSlot` berkat antarmuka `AdsController`.
- **ID iklan:** debug memakai ID uji Google. Release membaca `admob.appId`, `admob.banner.settings`, `admob.banner.card`, `admob.reward.gallery` dari `local.properties` (tidak masuk git). Build rilis **gagal** bila salah satu kunci kosong, agar iklan uji tidak ikut terbit. Matikan iklan saat pengembangan dengan `ads.enabled=false` di `local.properties`.
- **Anak:** setiap permintaan iklan memakai `tagForChildDirectedTreatment=TRUE`, `tagForUnderAgeOfConsent=TRUE`, dan rating konten maksimal G. Izin `AD_ID` dihapus dari manifes.
- **Persetujuan (UMP):** belum dipasang, karena semua permintaan sudah tanpa personalisasi. Periksa **Policy center** AdMob setelah rilis; bila AdMob meminta CMP, UMP ditambahkan sebelum fase I-5 selesai.
- **Banner:** `BannerSlot` (banner adaptif, tinggi dicadangkan sejak awal) tampil di bawah panel Pengaturan hanya bila `AdGate` mengizinkan saat panel dibuka, dan tidak pada mode Ubah. SDK dimulai hanya saat tidak ada koneksi.

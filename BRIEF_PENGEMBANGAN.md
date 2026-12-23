# Brief & Rencana Pengembangan — "Stike Nyong"

> **Nama aplikasi: Stike Nyong** (nama kerja awal: "Remote Control Arduino"). Aplikasi mobile landscape untuk mengendalikan mainan mobil berbasis Arduino melalui Wi-Fi atau Bluetooth.
> Folder ini (`Remote Control Mainan Mobil`) adalah **penyimpanan utama** seluruh pengembangan: kode aplikasi, firmware Arduino, dan dokumentasi.
> **Cakupan saat ini: hanya aplikasi Android.** Firmware ESP/Arduino bukan bagian pekerjaan ini; setiap pengembang ESP membuatnya sendiri mengikuti spesifikasi protokol di `docs/`. Pengembangan firmware (contoh) baru dipertimbangkan setelah aplikasi selesai.

- Versi dokumen: 0.9 (Fase 8: alasan gagal koneksi, layar tetap menyala, build rilis; panduan uji di `docs/UJI_DAN_RILIS.md`)
- Tanggal: 19 Desember 2026
- Status: keputusan awal sudah dikonfirmasi (Bagian 11); firmware ESP ditunda dan diurus pihak lain; siap masuk Fase 0

---

## 1. Ringkasan

Aplikasi berfungsi sebagai remote control virtual. Layar landscape dibagi dua: **kiri** untuk kemudi (kanan/kiri), **kanan** untuk gas/rem. Ada 3 tombol tambahan yang bebas diisi fungsinya oleh pengguna. Seluruh tampilan (tema, background, ukuran dan posisi kontrol, karakter perintah) dapat diatur pengguna, dan perubahan hanya tersimpan lewat alur **Edit → Save**.

## 2. Tujuan & Non-Tujuan

**Tujuan**
1. Mengendalikan mobil Arduino dengan responsif dan aman (berhenti otomatis saat kontrol dilepas atau koneksi putus).
2. Mendukung Wi-Fi dan Bluetooth, dengan mode kirim data *stream* atau *on-press*.
3. Semua tampilan dan karakter perintah bisa disesuaikan pengguna.
4. Satu HP dapat dipakai banyak orang lewat **profil** masing-masing.

**Non-tujuan (versi 1)**
- Streaming kamera/video dari mobil.
- Telemetri kompleks (baterai, sensor), dicatat sebagai pengembangan lanjut.
- Kontrol banyak mobil sekaligus.
- **Firmware ESP/Arduino** (diurus masing-masing pengembang ESP; contoh firmware menyusul setelah aplikasi jadi).

## 3. Kebutuhan Fungsional

| ID | Kebutuhan | Prioritas |
|----|-----------|-----------|
| F1 | Aplikasi terkunci landscape | Wajib |
| F2 | Koneksi via **Wi-Fi** atau **Bluetooth** (dipilih pengguna) | Wajib |
| F3 | Mode kirim: **Stream** (terus-menerus tiap N ms) atau **On-press** (hanya saat ditekan/diubah) | Wajib |
| F4 | Kontrol kanan: geser ke atas = **gas**, ke bawah = **rem**; posisi default tengah = berhenti; dilepas otomatis kembali ke tengah (*spring-back*) | Wajib |
| F5 | Kontrol kiri: geser ke kiri/kanan = **belok kiri/kanan**; dilepas kembali ke tengah | Wajib |
| F6 | 3 tombol tambahan, nama/ikon dan karakter diatur pengguna | Wajib |
| F7 | Tema **gelap** atau **terang** | Wajib |
| F8 | Background dapat diganti (warna atau gambar dari galeri) | Wajib |
| F9 | Karakter yang dikirim dapat diubah per aksi | Wajib |
| F10 | Pengaturan hanya berubah lewat tombol **Edit** lalu **Save** (ada **Cancel**) | Wajib |
| F11 | Tombol & indikator status koneksi selalu tampil di layar utama | Wajib |
| F12 | Ukuran dan posisi tiap kontrol dapat diatur pengguna (drag & resize) | Wajib |
| F13 | **Profil pengguna**: buat, pilih, ganti nama, duplikat, hapus; tiap profil punya pengaturan sendiri (koneksi, karakter, tema, background, layout) | Wajib |
| F14 | Bahasa antarmuka **Inggris / Indonesia**, default **Inggris**, dapat diganti di pengaturan | Wajib |

## 4. Kebutuhan Non-Fungsional

- **Latensi**: target < 100 ms dari sentuhan sampai karakter terkirim.
- **Keamanan operasi**: kirim perintah *stop* saat kontrol dilepas, aplikasi masuk background, atau koneksi putus.
- **Multi-touch**: dua jempol harus bisa dipakai bersamaan (kemudi + gas).
- **Layar berbeda**: posisi disimpan sebagai proporsi layar, bukan piksel mutlak.
- **Offline**: tidak butuh internet; semua pengaturan tersimpan lokal.
- **Bahasa UI**: Inggris (default) dan Indonesia; semua teks lewat berkas terjemahan (tidak ditulis langsung di kode) agar bahasa lain mudah ditambah.

## 5. Analisis & Keputusan Teknis

### 5.1 Platform aplikasi — keputusan: **Kotlin native + Jetpack Compose (Android)**
- Dipilih pengguna; dijalankan dan diuji lewat **Android Studio**.
- Akses Bluetooth (Classic dan BLE) dan izin runtime Android paling langsung dan stabil, tanpa paket pihak ketiga.
- Compose cocok untuk UI kustom (joystick, drag & resize) dan multi-touch lewat `pointerInput`.
- `minSdk 26` (Android 8.0), `compileSdk`/`targetSdk 36`. Build: Gradle 9.6.0 + Android Gradle Plugin 9.5.3 (Kotlin bawaan AGP), sehingga bisa dijalankan dengan JDK 17 sampai 25. Id aplikasi: `com.mhbaji.stikenyong`.
- Konsekuensi: aplikasi hanya Android. Untuk iPhone nanti perlu aplikasi terpisah (Swift) dengan jalur BLE; keputusan itu ditunda.
- Penyimpanan: berkas JSON per profil atau DataStore; status UI: `ViewModel` + `StateFlow`.
- Bahasa: resource string Android (`values/` = English default, `values-in/` = Indonesia); pemilihan bahasa per-aplikasi lewat `AppCompatDelegate.setApplicationLocales`.

### 5.2 Konektivitas — hal yang menentukan perangkat keras

| Jalur | Modul yang dibutuhkan | Protokol di app | Catatan |
|-------|----------------------|-----------------|---------|
| Wi-Fi | **ESP8266/ESP32** (Arduino Uno/Nano **tidak punya Wi-Fi**) | TCP socket atau UDP (default: TCP, port dapat diatur) | ESP bisa mode Access Point (HP sambung langsung ke ESP, tanpa router) atau Station |
| Bluetooth Classic | HC-05 / HC-06, **atau Bluetooth bawaan ESP32** (library `BluetoothSerial`) | SPP (serial) | Hanya Android; perlu pairing di pengaturan HP. Bluetooth Classic hanya ada di ESP32 asli, **tidak** di varian S3/C3/C6 (BLE saja) |
| Bluetooth BLE | HM-10 / ESP32 (BLE bawaan) | GATT (karakteristik tulis/UART) | Android + iOS; throughput lebih kecil, cukup untuk karakter tunggal. Jalur untuk iPhone nanti |

Pada versi 1, dibangun **lapisan transport abstrak** (`Transport` dengan `connect()`, `send()`, `disconnect()`, `status`) sehingga Wi-Fi, BT Classic, dan BLE bisa ditambah tanpa mengubah UI.

### 5.3 Protokol data (karakter dapat diubah pengguna)

Setiap aksi dipetakan ke **satu karakter** (bisa diubah, ditambah terminator opsional seperti `\n`). Default yang diusulkan:

| Aksi | Default | Keterangan |
|------|---------|------------|
| Gas (maju) | `F` | joystick kanan ke atas |
| Rem / mundur | `B` | joystick kanan ke bawah; dapat diubah di pengaturan |
| Netral gas | `S` | dilepas / posisi tengah |
| Belok kiri | `L` | joystick kiri ke kiri |
| Belok kanan | `R` | joystick kiri ke kanan |
| Netral kemudi | `C` | dilepas / posisi tengah |
| Tombol 1 / 2 / 3 | `1` `2` `3` | bebas diisi pengguna |

Aturan pengiriman:
- **Stream**: tiap interval (default 50 ms, dapat diatur 20–500 ms) aplikasi mengirim karakter keadaan saat ini untuk tiap kanal (gas dan kemudi).
- **On-press**: karakter dikirim hanya saat keadaan **berubah** (tekan, ganti arah, dan lepas → karakter netral).
- Validasi: karakter tidak boleh kosong; tidak boleh ada dua aksi dengan karakter sama (aplikasi menolak saat Save dan menunjukkan konflik).
- **Opsi lanjutan (v1.1)**: mode proporsional, misalnya `T<-100..100>\n` dan `D<-100..100>\n`, agar kecepatan bisa bertahap. Default v1 tetap karakter tunggal karena paling kompatibel dengan sketch Arduino yang umum.

### 5.4 Keselamatan (fail-safe)
- **App**: kirim karakter netral saat jari dilepas, app masuk background, koneksi terputus, atau pengguna masuk mode Edit.
- **Firmware** (di luar cakupan, dicatat sebagai rekomendasi untuk pengembang ESP di dokumen protokol): jika mode Stream dan tidak ada data > 500 ms, motor sebaiknya berhenti.
- Kontrol dikunci (tidak mengirim apa pun) selama mode Edit.

### 5.5 Penyimpanan pengaturan & profil
- Pengaturan disimpan lokal sebagai JSON, **satu berkas per profil**, ditambah satu berkas pengaturan global.
- **Per profil**: `name`, `connection` (jenis, perangkat/IP, port, TCP/UDP), `sendMode`, `streamIntervalMs`, `commands` (peta aksi→karakter), `theme`, `background`, `layout` (posisi/ukuran tiap widget sebagai pecahan 0–1), `buttons` (label dan karakter 3 tombol).
- **Global**: `activeProfileId`, `language` (`en` default / `id`), `schemaVersion` untuk migrasi di masa depan.
- Pada peluncuran pertama dibuat profil bawaan "Default". Profil tidak boleh dihapus jika tinggal satu.
- Ganti profil saat sedang terhubung: koneksi diputus dulu (dengan karakter netral dikirim) agar tidak ada perintah nyasar.
- Profil hanya dipisah, **tanpa PIN/kunci**. **Tidak ada ekspor/impor profil** (di luar cakupan).

## 6. Rancangan Layar

### 6.1 Layar utama (landscape)
```
┌──────────────────────────────────────────────────────────────┐
│ [● Terhubung: HC-05]  [Wi-Fi/BT]  [Sambung]       [✎ Edit]  │  ← bar atas: indikator + tombol
│                                                              │
│                  [ Btn 1 ]  [ Btn 2 ]  [ Btn 3 ]             │
│                                                              │
│   ◄──( • )──►                              ▲                 │
│   Kemudi                                  ( • )  Gas/Rem     │
│   (kiri-kanan)                             ▼                 │
└──────────────────────────────────────────────────────────────┘
```
- Indikator: abu-abu = putus, kuning = menyambung, hijau = terhubung, merah = gagal. Warna **selalu disertai teks/ikon** (tidak hanya warna).
- Joystick kiri: sumbu horizontal saja. Joystick kanan: sumbu vertikal saja; atas = gas, bawah = rem.

### 6.2 Mode Edit
- Tombol **Edit** mengubah layar ke mode edit: semua kontrol bisa digeser (drag) dan diubah ukurannya (handle sudut), kontrol tidak mengirim data.
- Tombol **Save** menyimpan; **Cancel** membatalkan semua perubahan sejak Edit dibuka (konfirmasi bila ada perubahan).
- **Reset layout** mengembalikan ke susunan bawaan.
- Panel pengaturan (dibuka dari mode Edit) berisi: koneksi, mode kirim & interval, karakter tiap aksi, nama tombol 1–3, tema, background, dan **bahasa** (English / Indonesia).
- **Profil**: nama profil aktif ada di bar atas; mengetuknya membuka pemilih profil (pilih, buat, duplikat, ganti nama, hapus). Edit/Save berlaku untuk profil aktif.

### 6.3 Layar koneksi
- Pilih jenis: Wi-Fi (IP, port, TCP/UDP) atau Bluetooth (daftar perangkat berpasangan / hasil scan).
- Tombol Sambung/Putus, status, dan pesan galat yang jelas (mis. "Izin Bluetooth belum diberikan").

## 7. Arsitektur & Struktur Folder

```
Remote Control Mainan Mobil/
├─ BRIEF_PENGEMBANGAN.md      ← dokumen ini
├─ settings.gradle.kts, build.gradle.kts, gradle/   ← proyek Android Studio (buka folder root)
├─ app/                        ← modul Android "Stike Nyong" (com.mhbaji.stikenyong)
│  └─ src/main/
│     ├─ AndroidManifest.xml
│     ├─ java/com/mhbaji/stikenyong/
│     │  ├─ MainActivity.kt
│     │  ├─ ui/                   ← tema
│     │  ├─ core/transport/       ← Transport, WifiTransport, BtClassicTransport, BleTransport
│     │  ├─ core/protocol/        ← pemetaan aksi→karakter, pengirim (stream/on-press)
│     │  ├─ features/control/     ← joystick, tombol, layar utama
│     │  ├─ features/editor/      ← mode edit (drag & resize), panel pengaturan
│     │  ├─ features/connection/  ← layar & status koneksi
│     │  ├─ data/settings/        ← model & penyimpanan JSON
│     │  └─ data/profiles/        ← manajemen profil
│     └─ res/values/ (English), res/values-in/ (Indonesia)
├─ firmware/                   ← (ditunda) contoh firmware, dibuat setelah aplikasi jadi
└─ docs/                       ← spesifikasi protokol untuk pengembang ESP, tangkapan layar, catatan pengujian
```

Status UI: `ViewModel` + `StateFlow` (Compose). Pemisahan UI ↔ protokol ↔ transport menjaga agar menambah jalur koneksi tidak merusak UI.

## 8. Rencana Pengembangan (Fase)

Estimasi untuk 1 pengembang, bekerja paruh waktu–penuh; angka kasar dan akan disesuaikan.

| Fase | Isi | Hasil / Kriteria selesai | Estimasi |
|------|-----|--------------------------|----------|
| **0. Persiapan** | Proyek Kotlin + Compose di Android Studio, kunci landscape, layar penuh, resource string en/id dari awal | Aplikasi landscape berjalan di HP/emulator, teks sudah lewat resource string | 1–2 hari |
| **1. Spesifikasi protokol & mock** | Tulis spesifikasi protokol di `docs/` (karakter default, mode Stream/On-press, terminator, saran fail-safe untuk pengembang ESP). Buat `MockTransport` + layar log pengiriman agar aplikasi bisa diuji **tanpa perangkat keras** | Aplikasi bisa menampilkan karakter yang akan dikirim; dokumen protokol siap dibagikan | 2–3 hari |
| **2. Kontrol inti** | Joystick kiri/kanan dengan spring-back, 3 tombol, multi-touch | Dua jempol bekerja bersamaan tanpa saling ganggu | 4–5 hari |
| **3. Koneksi Wi-Fi** | `WifiTransport` (TCP/UDP), indikator status, reconnect, kirim netral saat putus | Terkirim ke ESP (diuji dengan ESP milik pengembang atau penerima TCP di PC) | 3–4 hari |
| **4. Koneksi Bluetooth** | `BtClassicTransport` (HC-05/HC-06/ESP32) + izin runtime Android 12+; BLE sebagai tambahan | Terkirim lewat Bluetooth | 4–6 hari |
| **5. Mode kirim** | Stream dan On-press sudah ada sejak Fase 1; interval, terminator, dan pemilihan mode dipindah ke pengaturan profil (digabung ke Fase 6). Sisa: ukur latensi di perangkat nyata | Mode dan interval diatur lewat Edit → Pengaturan; latensi < 100 ms | 1 hari |
| **6. Pengaturan, profil & mode Edit** | Model JSON, profil (buat/pilih/duplikat/ganti nama/hapus), panel pengaturan, Edit/Save/Cancel, validasi karakter ganda | Perubahan hanya tersimpan setelah Save; tiap profil terpisah | 5–7 hari |
| **7. Kustomisasi tampilan** | Tema gelap/terang, background (warna/gambar), drag & resize kontrol, posisi proporsional, pemilih bahasa | Layout dan bahasa bertahan setelah aplikasi ditutup | 5–6 hari |
| **8. Uji & poles** | Uji di beberapa ukuran layar, uji lapangan, penanganan galat, ikon & nama aplikasi, APK rilis | APK siap pakai + checklist uji lulus | 4–5 hari |
| **I. (Menyusul) Iklan** | Banner di Pengaturan, iklan hadiah, persetujuan (UMP). Rinci di [`docs/RENCANA_IKLAN.md`](docs/RENCANA_IKLAN.md). Dimulai setelah Fase 8; tidak pernah ada iklan di layar kontrol saat terhubung | Lihat dokumen iklan | ± 1–2 minggu |
| **9. Firmware contoh** | Contoh sketch ESP32 (Wi-Fi dan Bluetooth), ESP8266, Arduino + HC-05 di folder `firmware/` | Ditulis; logika bersama diuji di komputer, belum dikompilasi untuk papannya | — |

Total kasar Fase 0–8: **± 5–7 minggu**. Karena firmware bukan bagian pekerjaan ini, pengujian koneksi memakai `MockTransport`, penerima TCP/serial di PC, atau perangkat ESP milik pengembang lain.

## 9. Rencana Pengujian

- **Unit**: pemetaan aksi→karakter, validasi karakter ganda, serialisasi pengaturan JSON, logika Stream vs On-press, pemisahan data antarprofil, migrasi `schemaVersion`.
- **Compose UI**: joystick kembali ke tengah saat dilepas, multi-touch, mode Edit mengunci kontrol.
- **Perangkat nyata**: Wi-Fi (mode AP dan Station), Bluetooth (HC-05/HC-06/ESP32), putus koneksi mendadak, HP terkunci/ke background, jarak sinyal. Bila belum ada ESP, gunakan penerima TCP/serial di PC.
- **Bahasa**: semua layar diperiksa dalam English dan Indonesia (teks tidak terpotong).
- **Kriteria penerimaan**: semua F1–F14 terpenuhi; karakter netral terkirim seketika saat jari dilepas atau koneksi putus.

## 10. Risiko & Mitigasi

| Risiko | Dampak | Mitigasi |
|--------|--------|----------|
| Izin Bluetooth Android berbeda antarversi (Android 12+ memakai `BLUETOOTH_CONNECT`/`SCAN`) | Koneksi gagal di sebagian HP | Tangani izin runtime per versi, uji di minimal dua versi Android |
| iOS tidak mendukung BT Classic | Aplikasi tidak jalan di iPhone dengan HC-05 | Rilis Android dulu; BLE untuk iOS |
| Firmware dibuat pihak lain dan tidak sesuai protokol | Aplikasi tidak bisa mengendalikan mobil | Dokumen protokol jelas; karakter, terminator, dan interval semuanya dapat diatur di aplikasi |
| Mobil terus berjalan saat sinyal hilang | Bahaya / tabrakan | Fail-safe di app (netral saat lepas/putus/background); rekomendasi timeout 500 ms ditulis di dokumen protokol untuk pengembang ESP |
| Izin Bluetooth/lokasi Android berbeda tiap versi | Gagal scan/koneksi | Penanganan izin runtime per versi, pesan galat jelas |
| Posisi kontrol berantakan di layar lain | Kontrol di luar layar | Simpan posisi proporsional, batasi kontrol di dalam layar, tombol Reset layout |

## 11. Keputusan yang Sudah Dikonfirmasi

Dikonfirmasi pengguna (19 Des 2026):
1. **Android dulu**, iPhone menyusul (via BLE).
2. **Wi-Fi** memakai ESP32/ESP8266. **Bluetooth** bisa memakai HC-05/HC-06 **atau** Bluetooth bawaan ESP32.
3. **Satu karakter per aksi** (tanpa kecepatan bertahap di v1).
4. **Rem dikirim sebagai `B`** secara default, dapat diubah pengguna di pengaturan.
5. **Firmware ESP bukan urusan proyek ini**; setiap pengembang ESP membuatnya sendiri. Pengembangan firmware (contoh) menyusul setelah aplikasi selesai.
6. **Profil** didukung, karena satu HP bisa dipakai banyak orang.
7. **Bahasa antarmuka** Inggris/Indonesia, **default Inggris**.

Catatan: Bluetooth Classic hanya ada di ESP32 klasik (bukan varian S3/C3/C6, yang BLE saja). Ini urusan perangkat keras pengguna aplikasi; aplikasi mendukung keduanya.

8. Profil **dipisah tanpa kunci/PIN**.
9. **Tidak ada ekspor/impor profil**.
10. **Platform: Kotlin native + Jetpack Compose**, dijalankan di Android Studio.
11. **Bluetooth Classic dulu** (HC-05/HC-06/ESP32 klasik); **BLE ditunda** sampai dibutuhkan (iPhone atau ESP32 S3/C3/C6).
12. **Nama aplikasi: "Stike Nyong"**. Id aplikasi Android: `com.mhbaji.stikenyong`. Nama tidak memuat merek "Arduino", sehingga aman dari sengketa merek di toko aplikasi. Ketersediaan nama di Google Play belum dicek.

Tidak ada pertanyaan terbuka yang menghalangi pengerjaan.

## 12. Alur Git & Pesan Commit

- Repositori Git dihubungkan oleh pemilik proyek; root repositori adalah folder ini.
- Setiap **tahap pengembangan selesai**, diberikan pesan commit **satu baris**, bahasa Inggris, kalimat perintah (imperatif), tanpa titik di akhir, siap tempel, misalnya:
  `git add . && git commit -m "Add twin joystick controls with spring-back"`

## 13. Langkah Berikutnya

1. Tidak ada keputusan yang tertunda; siap mulai.
2. Fase 0 selesai setelah proyek berhasil sync dan berjalan di Android Studio; lanjut ke Fase 1.
3. Setelah Fase 1–2 selesai, uji langsung ke mobil sebelum melanjutkan ke kustomisasi.

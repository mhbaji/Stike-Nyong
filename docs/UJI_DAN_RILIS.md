# Uji & Rilis — "Stike Nyong" (Fase 8)

Dokumen ini berisi checklist uji manual dan langkah membuat APK/AAB rilis. Semua tes unit dijalankan di Android Studio (`Run tests in 'app'`).

## 1. Tes unit

Jalankan seluruh tes. Yang baru di Fase 8: `WifiTransportTest.refusedConnectionSaysWhy` (alasan gagal "ditolak") dan `BluetoothTransportTest` (alasan "tidak ada Bluetooth").

## 2. Uji tampilan di berbagai layar (emulator)

Buat perangkat virtual (Device Manager) lalu jalankan dalam mode landscape. Periksa setiap item pada tiap perangkat.

| Perangkat | Tujuan |
|-----------|--------|
| Ponsel kecil, 4,7" (720×1280) | Bar atas tidak terpotong; teks tidak bertabrakan |
| Ponsel biasa, 6" (1080×2400) | Tampilan acuan |
| Ponsel panjang dengan takik kamera, 6,7"+ | Tombol tidak tertutup takik; panel Pengaturan tidak terpotong di kanan |
| Tablet 10" | Kontrol tetap proporsional; panel Pengaturan tidak melebar penuh |

Checklist per perangkat:
- [ ] Bar atas: status, Hubungkan, Log, profil, Pengaturan terlihat semua (keterangan koneksi dipotong "…" bila panjang).
- [ ] Kedua joystick dan tiga tombol terlihat dan bisa ditekan bersamaan (dua jempol).
- [ ] Pengaturan > Ubah > Ubah tata letak: geser dan ubah ukuran semua kontrol; tidak ada yang keluar layar.
- [ ] Panel Pengaturan: seluruh isi terbaca, bisa digulir, tidak ada yang terpotong di kanan.
- [ ] Putar layar landscape kiri dan kanan: tampilan tetap benar.
- [ ] Bahasa Indonesia: tidak ada teks terpotong.

## 3. Versi Android

| Versi | Mengapa |
|-------|---------|
| Android 8 / 8.1 (API 26, minimum) | Batas bawah; ikon adaptif; tanpa izin Bluetooth runtime |
| Android 12 (API 31) | Izin `BLUETOOTH_CONNECT` runtime |
| Android 14 atau 15 | Perilaku layar penuh (edge-to-edge) |
| Android 16 (API 36, target) | Versi target |

## 4. Uji koneksi

Gunakan `docs/tools/receiver.py` di PC (mode TCP dan UDP) atau ESP sungguhan.

- [ ] Wi-Fi TCP: karakter tiba sesuai (`F`, `B`, `L`, `R`, `1`–`3`, netral `S` dan `C`).
- [ ] Wi-Fi UDP: satu paket per karakter.
- [ ] Bluetooth: HC-05/HC-06 atau ESP32 yang sudah dipasangkan.
- [ ] Mode Stream: aliran terus-menerus sesuai interval. Mode Sekali tekan: hanya saat berubah.
- [ ] Lepas joystick: netral terkirim. Tinggalkan aplikasi (Home): netral terkirim.
- [ ] Matikan ESP saat terhubung: status berubah ke Gagal dengan pesan "Koneksi terputus".

### Pesan alasan gagal (harus sesuai)

| Skenario | Pesan yang diharapkan |
|----------|----------------------|
| Port salah (TCP) | Mobil menolak koneksi |
| Alamat IP salah / ESP mati | Tidak ada jawaban |
| Wi-Fi ponsel dimatikan | Ponsel tidak terhubung ke Wi-Fi |
| Bluetooth ponsel dimatikan | Bluetooth mati |
| Izin Bluetooth ditolak (Android 12+) | Izin Bluetooth diperlukan |
| Perangkat BT tidak menyala | Gagal terhubung. Pastikan perangkat menyala... |
| ESP dimatikan saat terhubung | Koneksi terputus |

## 5. Uji ketahanan

- [ ] Layar tetap menyala selama Terhubung; kembali normal setelah Putus.
- [ ] Tutup aplikasi dari daftar aplikasi lalu buka lagi: profil, tata letak, tema, background bertahan.
- [ ] Hapus profil yang memakai background gambar, lalu buka ulang: tidak ada galat.
- [ ] Berkas profil rusak (edit manual hingga JSON tidak valid): aplikasi tetap terbuka dengan profil bawaan.
- [ ] Tekan Ubah, ubah pengaturan, tekan Back: muncul konfirmasi buang perubahan.
- [ ] Ganti bahasa lalu Simpan: seluruh teks berganti, tidak ada layar kosong.

## 6. Ukur latensi (target < 100 ms)

1. Jalankan `python3 -u docs/tools/receiver.py` di PC pada jaringan Wi-Fi yang sama dengan ponsel (atau hotspot ponsel).
2. Mode Stream interval 50 ms; gerakkan joystick bolak-balik.
3. Catat selisih waktu antara perubahan karakter yang tampil di Log aplikasi dan di receiver (rekam layar ponsel + terminal PC lalu bandingkan per frame), atau pakai ESP yang menyalakan LED saat menerima.
4. Catat hasil di bawah (diisi saat uji lapangan):

| Tanggal | Perangkat | Jaringan | Interval | Hasil |
|---------|-----------|----------|----------|-------|
|         |           |          |          |       |

## 7. Membuat APK / AAB rilis

Build rilis memakai R8 (kode dikecilkan) dan penyusutan resource. **Selalu uji APK rilis di perangkat nyata** sebelum dibagikan, karena kesalahan yang hanya muncul di build rilis tidak terlihat di build debug.

### 7.1 Membuat kunci tanda tangan (sekali saja)

```
keytool -genkeypair -v -keystore stikenyong-release.jks -alias stikenyong -keyalg RSA -keysize 2048 -validity 10000
```

Simpan berkas `.jks` di luar repositori (atau di folder yang sudah di-.gitignore) dan **cadangkan di dua tempat**. Kehilangan kunci ini berarti aplikasi tidak bisa diperbarui di toko aplikasi. Kata sandi jangan pernah di-commit.

### 7.2 key.properties

Buat `key.properties` di root proyek (sudah di `.gitignore`):

```
storeFile=stikenyong-release.jks
storePassword=...
keyAlias=stikenyong
keyPassword=...
```

`storeFile` dibaca relatif terhadap root proyek.

### 7.2b ID iklan (AdMob)

Build rilis membaca ID iklan dari `local.properties` (tidak masuk git) dan **gagal** bila ada yang kosong:

```
admob.appId=ca-app-pub-xxxxxxxxxxxxxxxx~yyyyyyyyyy
admob.banner.settings=ca-app-pub-xxxxxxxxxxxxxxxx/zzzzzzzzzz
admob.banner.card=ca-app-pub-xxxxxxxxxxxxxxxx/zzzzzzzzzz
admob.reward.gallery=ca-app-pub-xxxxxxxxxxxxxxxx/zzzzzzzzzz
```

Build debug selalu memakai ID uji Google. Tambahkan `ads.enabled=false` untuk mematikan iklan sama sekali.

### 7.3 Build

- Android Studio: **Build > Generate Signed App Bundle / APK**, atau
- Terminal: `./gradlew assembleRelease` (APK, di `app/build/outputs/apk/release/`) dan `./gradlew bundleRelease` (AAB untuk Google Play, di `app/build/outputs/bundle/release/`).

Tanpa `key.properties`, build rilis tetap jalan tetapi **tidak ditandatangani** (tidak bisa dipasang).

### 7.4 Sebelum membagikan

- [ ] Naikkan `versionCode` (wajib naik tiap rilis) dan `versionName` di `app/build.gradle.kts`.
- [ ] Pasang APK rilis di perangkat nyata; ulangi bagian 4 dan 5 di atas.
- [ ] Buka ikon dan nama aplikasi di launcher.

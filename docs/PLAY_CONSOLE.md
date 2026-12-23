# Daftar isian Play Console dan rilis (Fase I-5)

Versi 0.1, 23 Des 2026. Ini daftar kerja, bukan nasihat hukum: baca ulang kebijakan Google Play saat mengisi, karena bisa berubah.

## 1. Data yang sudah siap

| Hal | Nilai |
|---|---|
| Nama aplikasi | Stike Nyong |
| Package | `com.mhbaji.stikenyong` |
| Akun AdMob | `pub-3713372774479029` (sama dengan aplikasi sebelumnya) |
| Kebijakan privasi | https://mhbaji.github.io/RC-Kebijakan-Privacy/privacy |
| app-ads.txt | https://mhbaji.github.io/app-ads.txt (satu file untuk semua aplikasi di akun yang sama) |
| Email kontak | projectsrobotikid@gmail.com |

app-ads.txt hanya perlu satu baris per akun penerbit:
`google.com, pub-3713372774479029, DIRECT, f08c47fec0942fa0`

## 2. Urutan pengisian di Play Console

1. **Store listing, Contact details**: Website = `https://mhbaji.github.io` (domain tempat app-ads.txt berada), email kontak, lalu simpan.
2. **App content, Privacy policy**: tempel URL kebijakan privasi di atas.
3. **App content, Ads**: pilih "Ya, aplikasi ini berisi iklan". Ini harus diisi sebelum bagian target audiens.
4. **App content, Target audience and content**: lihat bagian 3.
5. **App content, Data safety**: lihat bagian 4.
6. **App content, lainnya** (peringkat konten, app access: tidak perlu login, news app: bukan, dst.).
7. Unggah AAB ke jalur Internal testing dulu, uji di perangkat sungguhan, baru naik ke Production.

## 3. Target audiens (keputusan Anda)

Pilih jujur sesuai siapa yang memakai aplikasi. Karena mobil mainan dipakai anak, jangan hanya memilih "18+" bila anak memang pemakainya.
- Bila ada kelompok umur anak yang dipilih, aturan Families berlaku: iklan hanya dari SDK yang diizinkan untuk anak, tanpa iklan personal, dan format iklan tidak boleh memancing klik tak sengaja.
- Aplikasi sudah menyiapkannya: semua permintaan iklan diberi tag child-directed dan under-age-of-consent, peringkat maksimum G, `AD_ID` dibuang, tidak ada iklan saat mobil terhubung, iklan hadiah dilindungi gerbang orang tua, dan tombol dijauhkan dari iklan.
- Setelah target audiens disimpan, cek di AdMob (Apps, Stike Nyong) bahwa tidak ada peringatan kebijakan.

## 4. Data safety (cocokkan dengan kebijakan privasi)

- Data aplikasi sendiri (profil, alamat Wi-Fi, perangkat Bluetooth, gambar background) tersimpan hanya di ponsel dan tidak dikirim ke server Anda.
- SDK iklan (Google Mobile Ads) dapat memproses alamat IP, informasi perangkat dan aplikasi, serta diagnostik. Isi bagian "data dibagikan" mengikuti panduan resmi AdMob untuk Data safety, jangan menebak.
- Tandai data terenkripsi saat transit sesuai panduan tersebut, dan "pengguna dapat meminta penghapusan": data lokal terhapus dengan menghapus aplikasi.

## 5. Build rilis

1. `local.properties` berisi `admob.appId`, `admob.banner.settings`, `admob.banner.card`, `admob.reward.gallery` (lihat docs/UJI_DAN_RILIS.md bagian 7.2b). Build rilis gagal bila ada yang kosong.
2. `key.properties` dan keystore sudah dibuat (bagian keystore di docs/UJI_DAN_RILIS.md). **Cadangkan keystore di tempat aman**: kehilangannya berarti tidak bisa memperbarui aplikasi.
3. Untuk Play, buat AAB: `gradlew bundleRelease` (hasil: `app/build/outputs/bundle/release/app-release.aab`).
4. Untuk menguji kartu sesi di rilis, tambahkan `ads.card=true`. Kartu mati secara bawaan.
5. Jangan pernah mengklik iklan sendiri di build rilis. Uji dengan build debug (ID uji Google).

## 6. Setelah terbit

- Di AdMob, hubungkan aplikasi ke entri Play Store, lalu tunggu app-ads.txt terverifikasi.
- Bila Policy center AdMob meminta formulir persetujuan (UMP/CMP), tambahkan di fase terpisah.
- Pantau pesan dari Play Console dan AdMob.

# Gratisin 2.0

Aplikasi Android dua tab untuk promo aplikasi dan game. Semua toko dan jenis ditampilkan saat aplikasi dibuka. Urutan bawaan menyelingi sumber. Tersedia A–Z, Z–A dan segera berakhir (tanpa tanggal di bagian akhir). Pengaturan berisi tema, bahasa, notifikasi opsional, serta kontak email.

## Implementasi

Rust memproses dan menggabungkan respons melalui JNI. Java menangani HTTPS, cache per sumber, izin dan JobScheduler. WebView lokal menggunakan tampilan bergaya Material 3 dan Ubuntu Regular. Tidak ada akun, Firebase atau kunci API. ID paket id.freegames.app dan origin lokal lama dipertahankan untuk pembaruan dari freegames. Gunakan Android 6+ dengan Android System WebView terkini.

- PC menggunakan [GamerPower API](https://www.gamerpower.com/api-read).
- Google Play menggunakan daftar publik [AppSales Now Free](https://www.app-sales.net/nowfree/) halaman pertama. Game dan aplikasi Android dikelompokkan bersama karena sumber tidak memberikan genre. Harga penawaran berasal dari AppSales dan harus diperiksa di Google Play Indonesia.
- iOS memakai kandidat dari [CheapCharts Currently Free](https://www.cheapcharts.com/us/itunes/apps/currently-free) dan [Apple Lookup](https://itunes.apple.com/lookup) dengan country=id. Hanya hasil berharga nol dalam IDR yang ditampilkan.

Daftar promo pihak ketiga bukan API resmi kedua toko dan dapat berubah struktur. Cakupan tidak menyeluruh. Harga bisa berubah, termasuk pada data tersimpan. Konten toko mengikuti bahasa sumber. Aplikasi meminta data dari layanan tersebut dan memuat gambar dari server penyedia. Tidak ada server perantara. Ketika notifikasi aktif, Android menjadwalkan pemeriksaan sekitar enam jam sekali saat tersambung internet. Waktu aktual bergantung pada penghematan baterai. Data pertama menjadi acuan, pembaruan manual juga menandai daftar sebagai sudah dilihat.

## Build pengujian

Linux x86_64, JDK 17+, curl, zip, SDK Platform 34, Build Tools 34.0.0, NDK r27c, Rust 1.85.1. Atur ANDROID_HOME dan ANDROID_NDK_HOME. Jalankan perintah berikut dari akar proyek.

```sh
rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android
cargo test --locked
bash build.sh
```

Hasil gratisin.apk memuat tiga ABI. Build mengunduh Ubuntu Regular dari Google Fonts jika belum tersedia dan memeriksa SHA-256. Lisensi Ubuntu terlampir di UFL.txt dan aplikasi. Simpan kunci uji lokal build/test.jks untuk pembaruan. Kunci berbeda memerlukan pencopotan APK lama. Gunakan kunci privat tersendiri untuk rilis. Lisensi proyek rujukan [get_games](https://github.com/mzsdev1/get_games) tersedia di LICENSE.

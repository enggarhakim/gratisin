# Gratisin 2.2

Aplikasi Android dengan tab Gratis dan Pengaturan. Geser deretan tombol platform ke samping untuk memilih toko atau konsol. Semua toko dan jenis ditampilkan saat aplikasi dibuka. Urutan bawaan menyelingi sumber. Tersedia A–Z, Z–A, segera berakhir (tanpa tanggal di bagian akhir), dan harga tertinggi. Pengaturan berisi tema, bahasa, notifikasi opsional, serta kontak email.

## Implementasi

Rust memproses dan menggabungkan respons melalui JNI. Java menangani HTTPS, cache per sumber, izin dan JobScheduler. WebView lokal menggunakan tampilan bergaya Material 3 dan Ubuntu Regular. Tidak ada akun, Firebase atau kunci API. ID paket id.freegames.app dan origin lokal lama dipertahankan untuk pembaruan dari freegames. Gunakan Android 6+ dengan Android System WebView terkini.

- [GamerPower API](https://www.gamerpower.com/api-read) diakses sekali per pembaruan melalui [daftar aktif](https://www.gamerpower.com/api/giveaways). Filter lokal mencakup PC, Steam, Epic Games Store, itch.io, GOG, Xbox, PlayStation, Nintendo Switch, Android, iOS dan DRM-Free. Tombol Aplikasi dan Game muncul hanya pada Android / Google Play dan iOS / App Store. Ketuk tombol aktif lagi untuk menghapus filter. Berpindah platform juga menghapus pilihan kategori. DLC, akses awal dan promo tanpa kategori tetap muncul tanpa filter. Tanggal akhir sebelum hari ini di perangkat disaring, termasuk ketika cache dibuka. Status toko tetap perlu dicek sebelum klaim.
- Google Play menggunakan daftar publik [AppSales Now Free](https://www.app-sales.net/nowfree/) halaman pertama. Kategori berasal dari applicationCategory di halaman Google Play Indonesia. Aplikasi menyertakan metadata 20 paket yang diperiksa pada 27 Desember 2026. Saat memilih Android, kategori baru diambil sesuai kebutuhan dengan dua permintaan bersamaan dan hasilnya disimpan selama 30 hari. Jika metadata tidak tersedia, item tidak dimasukkan dalam salah satu kategori khusus. Harga penawaran berasal dari AppSales dan harus diperiksa di Google Play Indonesia.
- iOS memakai kandidat dari [CheapCharts Currently Free](https://www.cheapcharts.com/us/itunes/apps/currently-free) dan [Apple Lookup](https://itunes.apple.com/lookup) dengan country=id. Genre utama Apple membedakan game dan aplikasi. Hanya hasil berharga nol dalam IDR yang ditampilkan.

Penawaran disatukan berdasarkan ID, tautan, lalu judul yang dinormalisasi tanpa akhiran nama toko atau penanda giveaway. Setiap kartu menyimpan tautan alternatif di halaman detail. Game, DLC dan uji coba dipisahkan. Judul terjemahan yang berbeda dapat lolos sebagai dua produk, sedangkan produk berbeda dengan nama identik dapat tergabung. Notifikasi menghitung kelompok unik.

Konversi USD ke IDR memakai [Rates By Exchange Rate API](https://www.exchangerate-api.com) dengan cache 24 jam. Harga tercoret merupakan perkiraan nilai normal atau nilai hadiah menurut sumber, dibulatkan ke rupiah. Untuk iOS harga lama berasal dari CheapCharts AS dan harga nol diperiksa di Apple Indonesia. Jika kurs atau harga awal tidak tersedia, aplikasi hanya menampilkan Rp0. Saat jaringan terganggu, tanggal kurs terakhir tetap muncul. Harga lokal, wilayah dan ketersediaan bisa berbeda.

Daftar promo pihak ketiga bukan API resmi kedua toko dan dapat berubah struktur. Cakupan tidak menyeluruh. Harga bisa berubah, termasuk pada data tersimpan. Konten toko mengikuti bahasa sumber. Aplikasi meminta data dari layanan tersebut dan memuat gambar dari server penyedia. Tidak ada server perantara. Ketika notifikasi aktif, Android menjadwalkan pemeriksaan sekitar enam jam sekali saat tersambung internet. Waktu aktual bergantung pada penghematan baterai. Data pertama menjadi acuan, pembaruan manual juga menandai daftar sebagai sudah dilihat.

## Build pengujian

Linux x86_64, JDK 17+, curl, zip, SDK Platform 34, Build Tools 34.0.0, NDK r27c, Rust 1.85.1. Atur ANDROID_HOME dan ANDROID_NDK_HOME. Jalankan perintah berikut dari akar proyek.

```sh
rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android
cargo test --locked
bash build.sh
```

Hasil gratisin.apk memuat tiga ABI. Build mengunduh Ubuntu Regular dari Google Fonts jika belum tersedia dan memeriksa SHA-256. Lisensi Ubuntu terlampir di UFL.txt dan aplikasi. Simpan kunci uji lokal build/test.jks untuk pembaruan. Kunci berbeda memerlukan pencopotan APK lama. Gunakan kunci privat tersendiri untuk rilis. Lisensi proyek rujukan [get_games](https://github.com/mzsdev1/get_games) tersedia di LICENSE.

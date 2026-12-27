# Gratisin

Gratisin mengumpulkan promo game dan aplikasi gratis di Android. Pilih platform, cek kapan promonya berakhir, lalu buka tautan untuk klaim di toko asal.

[Unduh APK terbaru](../../releases/latest) · [Laporkan masalah](../../issues)

## Cara pakai

Di halaman rilis, buka **Assets** dan pilih berkas `.apk`. Gunakan Android 6 atau lebih baru dengan Android System WebView yang sudah diperbarui. Versi 3.0 memakai kunci tanda tangan baru. Kalau masih memakai Freegames atau Gratisin 2.3 ke bawah, copot dulu aplikasi lamanya.

Pilih kategori di tab **Gratis**. Angka di dalam kurung adalah jumlah promonya. Tahan satu kategori lalu geser untuk mengatur urutannya. Kalau satu judul tersedia di beberapa toko, buka detailnya untuk memilih tempat klaim.

Setiap promo menyebutkan jalur klaimnya, misalnya "Langsung ke Steam" atau "Untuk Steam · lewat alienwarearena.com". Promo yang langsung ke toko tampil lebih dulu di kategori tokonya. Kode dan item dalam game yang tidak terkait toko mana pun ada di **Giveaways PC**.

Tautan dibuka di aplikasi tokonya kalau sudah terpasang. Selain itu, halaman tampil di browser dalam aplikasi. Kalau halaman login menolak browser ini, pilih **Buka di browser lain** dari menunya.

Gratisin mengecek versi baru di halaman rilis dan bisa memasangnya dari **Pengaturan**. Android akan meminta izin dan persetujuan sebelum memasang.

Harga yang dicoret adalah perkiraan dalam rupiah. Cek lagi harga di toko sebelum mengonfirmasi transaksi, terutama untuk promo yang berlaku di wilayah tertentu.

## Dari mana datanya?

- [GamerPower](https://www.gamerpower.com/) untuk game, DLC, dan akses awal di PC, konsol, Android, dan iOS.
- [Epic Games Store](https://store.epicgames.com/free-games) untuk game gratis mingguan dan yang segera hadir.
- [AppSales](https://www.app-sales.net/nowfree/) untuk aplikasi dan game yang sedang gratis di Google Play.
- [CheapCharts](https://www.cheapcharts.com/us/itunes/apps/currently-free) untuk aplikasi dan game yang sedang gratis di App Store.
- [LootScraper](https://github.com/eikowagenknecht/lootscraper) sebagai cadangan kalau GamerPower bermasalah.
- [ExchangeRate-API](https://www.exchangerate-api.com) untuk kurs USD ke rupiah, disimpan selama 24 jam.
- Google Terjemahan lewat perantara, atau [MyMemory](https://mymemory.translated.net/), untuk menerjemahkan deskripsi ke bahasa Indonesia.

GitHub Actions mengumpulkan semuanya tiap setengah jam lewat [tools/collect.py](tools/collect.py) dan menyimpannya di branch [data](../../tree/data). Aplikasi cukup membaca hasilnya. Kalau hasil itu tidak bisa diambil atau berumur lebih dari 6 jam, aplikasi membaca GamerPower langsung. Status dan waktu sinkron tiap sumber ada di **Pengaturan**.

Sumber bisa dinyalakan atau dimatikan di [tools/sources.json](tools/sources.json) tanpa merilis APK baru. Kalau sebuah sumber gagal tiga kali berturut-turut, pengembang mendapat email.

## Build lokal

Gunakan Linux x86_64, JDK 17 atau lebih baru, Rust 1.85.1, Android SDK 34, Build Tools 34.0.0, dan NDK r27c. Pastikan `curl` dan `zip` tersedia. Atur `ANDROID_HOME` ke direktori SDK dan `ANDROID_NDK_HOME` ke direktori NDK.

```sh
rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android
cargo test --locked --lib
bash build.sh
```

Laporan dari aplikasi masuk otomatis ke email pengembang kalau perantaranya sudah dipasang. Ikuti [panduan perantara](relay/README.md). Tanpa itu, laporan disiapkan di aplikasi email pengguna.

Hasilnya `gratisin.apk`. Skrip membuat kunci uji lokal di `build/test.jks`. APK hasil build sendiri memakai tanda tangan berbeda dari APK di halaman rilis.

Proyek ini terinspirasi dari [get_games](https://github.com/mzsdev1/get_games). Lihat [riwayat perubahan](CHANGELOG.md), [kebijakan privasi](PRIVACY.md), [lisensi proyek asal](LICENSE), dan [lisensi font Ubuntu](UFL.txt). Font Inter, Atkinson Hyperlegible Next, Plus Jakarta Sans, dan Cousine memakai SIL Open Font License 1.1. Ikon toko berasal dari [Simple Icons](https://simpleicons.org) (CC0) dan [Font Awesome Free](https://fontawesome.com/license/free) (CC BY 4.0, ikon Xbox). Logo toko adalah merek dagang pemiliknya masing-masing.

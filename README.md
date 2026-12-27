# Gratisin

Gratisin mengumpulkan promo game dan aplikasi gratis di Android. Pilih platform, cek kapan promonya berakhir, lalu buka tautan untuk klaim di toko asal.

[Unduh APK terbaru](https://github.com/enggarhakim/freegames/releases/latest) · [Laporkan masalah](https://github.com/enggarhakim/freegames/issues)

## Cara pakai

Di halaman rilis, buka **Assets** dan pilih berkas `.apk`. Gunakan Android 6 atau lebih baru dengan Android System WebView yang sudah diperbarui. Kalau masih memakai Freegames, APK Gratisin bisa langsung dipasang sebagai pembaruan.

Geser deretan platform di tab **Gratis**. Setiap halaman berisi paling banyak 15 promo. Kalau satu judul tersedia di beberapa toko, buka detailnya untuk memilih tempat klaim. Ketuk tombol muat ulang untuk mengambil daftar terbaru.

Harga yang dicoret adalah perkiraan dalam rupiah. Cek lagi harga di toko sebelum mengonfirmasi transaksi, terutama untuk promo yang berlaku di wilayah tertentu.

## Dari mana datanya?

- [GamerPower](https://www.gamerpower.com/) untuk game, DLC, dan akses awal di PC, konsol, dan perangkat seluler.
- [AppSales](https://www.app-sales.net/nowfree/) untuk promo Google Play.
- [CheapCharts](https://www.cheapcharts.com/us/itunes/apps/currently-free) untuk menemukan promo iOS. Gratisin memeriksa harga di App Store Indonesia lewat Apple Lookup.
- [ExchangeRate-API](https://www.exchangerate-api.com) untuk kurs USD ke rupiah, disimpan selama 24 jam.

Kalau satu sumber gagal dimuat, Gratisin menampilkan data terakhir yang tersimpan. Waktu pembaruan tiap sumber ada di **Pengaturan**. Daftar promo bisa berubah tanpa perlu memasang APK baru. Perubahan format situs sumber kadang memerlukan perbaikan kode.

## Build lokal

Gunakan Linux x86_64, JDK 17 atau lebih baru, Rust 1.85.1, Android SDK 34, Build Tools 34.0.0, dan NDK r27c. Pastikan `curl` dan `zip` tersedia. Atur `ANDROID_HOME` ke direktori SDK dan `ANDROID_NDK_HOME` ke direktori NDK.

```sh
rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android
cargo test --locked --lib
bash build.sh
```

Hasilnya `gratisin.apk`. Skrip membuat kunci uji lokal di `build/test.jks`. APK hasil build sendiri memakai tanda tangan berbeda dari APK di halaman rilis.

Proyek ini berawal dari [get_games](https://github.com/mzsdev1/get_games). Lihat [lisensi proyek asal](LICENSE) dan [lisensi font Ubuntu](UFL.txt).

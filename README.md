# Gratisin

[![Build APK](https://github.com/enggarhakim/gratisin/actions/workflows/apk.yml/badge.svg)](https://github.com/enggarhakim/gratisin/actions/workflows/apk.yml) [![Data promo](https://github.com/enggarhakim/gratisin/actions/workflows/data.yml/badge.svg)](https://github.com/enggarhakim/gratisin/actions/workflows/data.yml)

Temukan game dan aplikasi yang sedang gratis untuk **PC, konsol, Android, dan iOS** dari satu aplikasi Android. Bandingkan penawaran dari beberapa toko, cek kapan promo berakhir, lalu pilih tempat klaim.

**[Unduh APK terbaru](https://github.com/enggarhakim/gratisin/releases/latest)** · [Riwayat perubahan](CHANGELOG.md) · [Privasi](PRIVACY.md) · [Laporkan masalah](https://github.com/enggarhakim/gratisin/issues)

## Instalasi di Android

Gunakan Android 6 atau lebih baru dan perbarui Android System WebView.

> **Pengguna 3.3** — Versi ini masih mencari pembaruan di alamat lama. Unduh APK dari [rilis resmi Gratisin](https://github.com/enggarhakim/gratisin/releases/latest) dan pasang langsung di atas versi 3.3 jika berasal dari rilis resmi yang sama. Pengguna 3.4 dapat memperbarui lewat **Pengaturan**.
>
> **Versi 2.3 dan sebelumnya** — Sejak Gratisin 3.0, APK menggunakan kunci tanda tangan baru. Jika masih menggunakan Freegames atau Gratisin 2.3 ke bawah, copot aplikasi lama sebelum memasang versi terbaru.

1. Buka [rilis terbaru](https://github.com/enggarhakim/gratisin/releases/latest) dan cari bagian **Assets**.
2. Unduh berkas berakhiran `.apk` dan buka berkas tersebut untuk memasang Gratisin.
3. Untuk pembaruan berikutnya, buka **Pengaturan** di Gratisin dan ikuti petunjuk pemasangan dari Android.

Mulai versi 3.5, Gratisin memeriksa alamat dan tag rilis sebelum mengunduh pembaruan. Aplikasi hanya meneruskan berkas ke pemasang Android jika nilai SHA-256 cocok dengan yang tercantum pada aset rilis GitHub. Jika pemeriksaan gagal, coba lagi setelah aset rilis tersedia lengkap.

## Cara klaim promo

1. **Pilih platform** di tab **Gratis**. Angka dalam kurung menunjukkan jumlah promo. Tekan lama dan geser kategori untuk mengubah urutannya.
2. **Buka detail promo** dan cek batas waktunya. Jika satu judul tersedia di beberapa toko, pilih toko yang sesuai dengan akun Anda.
3. **Periksa jalur klaim.** “Langsung ke Steam” membuka toko Steam. “Untuk Steam · lewat alienwarearena.com” berarti Anda perlu mengambil penawaran di situs tersebut terlebih dahulu.
4. **Cek harga akhir dan wilayah promo** sebelum mengonfirmasi transaksi. Harga yang dicoret di Gratisin merupakan perkiraan dalam rupiah.

Promo langsung muncul lebih dulu di kategori tokonya. Untuk mencari kode dan item dalam game yang tidak terkait dengan toko tertentu, buka **Giveaways PC**.

Gratisin membuka tautan di aplikasi toko jika tersedia. Jika halaman masuk tidak berfungsi di browser dalam aplikasi, pilih **Buka di browser lain** dari menu.

## Dari mana datanya?

- [GamerPower](https://www.gamerpower.com/) untuk game, DLC, dan akses awal di PC, konsol, Android, dan iOS.
- [Epic Games Store](https://store.epicgames.com/free-games) untuk game gratis mingguan dan yang segera hadir.
- [AppSales](https://www.app-sales.net/nowfree/) untuk aplikasi dan game yang sedang gratis di Google Play.
- [CheapCharts](https://www.cheapcharts.com/us/itunes/apps/currently-free) untuk aplikasi dan game yang sedang gratis di App Store.
- [LootScraper](https://github.com/eikowagenknecht/lootscraper) sebagai cadangan kalau GamerPower bermasalah.
- [ExchangeRate-API](https://www.exchangerate-api.com) untuk kurs USD ke rupiah, disimpan selama 24 jam.
- Google Terjemahan lewat perantara, atau [MyMemory](https://mymemory.translated.net/), untuk menerjemahkan deskripsi ke bahasa Indonesia.

[GitHub Actions](https://github.com/enggarhakim/gratisin/actions/workflows/data.yml) mengumpulkan data sekitar tiap setengah jam lewat [tools/collect.py](tools/collect.py) dan menyimpannya di branch [data](../../tree/data). Jadwal GitHub bisa terlambat, jadi sebaiknya pasang juga [jadwal cadangan](relay/README.md#3-jadwal-cadangan-untuk-data-promo-disarankan). Aplikasi cukup membaca hasilnya. Kalau hasil itu tidak bisa diambil atau berumur lebih dari 6 jam, aplikasi membaca GamerPower langsung dan tetap menampilkan promo terakhir dari sumber lain sampai 2 hari.

Setiap kali data dikumpulkan, promo yang sudah berakhir dibuang dan promo yang membuka halaman produk yang sama digabung. Tautan dicek sekitar 3 jam sekali. Yang dua kali berturut-turut tidak ditemukan (404 atau 410) disembunyikan sampai halamannya ada lagi. Situs yang menolak robot tidak bisa dipastikan, jadi promonya tetap ditampilkan. Status dan waktu sinkron tiap sumber ada di **Pengaturan**.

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

## Merilis versi baru

1. Naikkan versi di `AndroidManifest.xml` (nama dan kode), `Cargo.toml`, dan `Cargo.lock`.
2. Tulis perubahannya di `CHANGELOG.md` dan di `RELEASES` dalam `assets/text.js`. Actions menolak build kalau versi atau catatannya tidak sama.
3. Gabungkan ke `main`, lalu buka **Actions → APK → Run workflow**. Rilis terbit sekaligus dengan APK dan catatan dari `CHANGELOG.md`.

Jangan menerbitkan rilis lewat halaman Releases. Selama APK-nya masih dibuat, aplikasi versi 3.5 mengira tidak ada pembaruan dan baru mengecek lagi 3 jam kemudian.

## Lisensi dan atribusi

Gratisin terinspirasi dari [get_games](https://github.com/mzsdev1/get_games). [Lisensi proyek asal](LICENSE) mensyaratkan izin tertulis dari pemegang hak untuk penggunaan komersial. Salinan perangkat lunak atau bagian substansialnya harus menyertakan pemberitahuan hak cipta dan izin yang tercantum di sana.

- **Font** — Ubuntu menggunakan [Ubuntu Font Licence](UFL.txt). Inter, Atkinson Hyperlegible Next, Plus Jakarta Sans, dan Cousine menggunakan SIL Open Font License 1.1.
- **Ikon** — [Simple Icons](https://simpleicons.org) (CC0) dan [Font Awesome Free](https://fontawesome.com/license/free) (ikon Xbox, CC BY 4.0). Merek dagang tetap milik masing-masing pemiliknya.

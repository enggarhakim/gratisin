<p align="center"><img src=".github/ikon.svg" width="96" alt="Ikon Gratisin"></p>
<h1 align="center">Gratisin</h1>
<p align="center">Cari game dan aplikasi berbayar yang lagi digratiskan, langsung dari Android.</p>
<p align="center">
<a href="https://github.com/enggarhakim/gratisin/releases/latest"><img src="https://img.shields.io/github/v/release/enggarhakim/gratisin?label=versi" alt="Versi terbaru"></a>
<a href="https://github.com/enggarhakim/gratisin/actions/workflows/data.yml"><img src="https://github.com/enggarhakim/gratisin/actions/workflows/data.yml/badge.svg" alt="Status data promo"></a>
<a href="LICENSE"><img src="https://img.shields.io/github/license/enggarhakim/gratisin?label=lisensi" alt="Lisensi"></a>
</p>
<p align="center"><b><a href="https://github.com/enggarhakim/gratisin/releases/latest">Unduh APK terbaru</a></b> · <a href="CHANGELOG.md">Yang baru</a> · <a href="PRIVACY.md">Privasi</a> · <a href="https://github.com/enggarhakim/gratisin/issues">Lapor masalah</a></p>

Steam, Epic Games, Google Play, dan toko lain sering menggratiskan game atau aplikasi, kadang cuma beberapa hari. Gratisin mengumpulkannya di satu daftar, lengkap dengan batas waktu dan tautan klaimnya.

<p align="center">
<img src=".github/layar/daftar.png" width="24%" alt="Daftar promo di tab Gratis">
<img src=".github/layar/pengaturan.png" width="24%" alt="Menu Pengaturan">
<img src=".github/layar/tema.png" width="24%" alt="Pilihan tema dan warna aksen">
<img src=".github/layar/sumber.png" width="24%" alt="Status sumber data">
</p>

- Promo untuk PC, konsol, Android, dan iOS.
- Ada notifikasi kalau muncul promo atau versi baru.
- Deskripsinya otomatis diterjemahkan ke bahasa Indonesia.
- Tema, warna, huruf, dan ukurannya bisa kamu atur sendiri.
- Tanpa akun, iklan, atau pelacak. Ukuran APK-nya cuma sekitar 1,3 MB.

## Cara memasang

Butuh Android 6 ke atas.

1. Buka [halaman rilis](https://github.com/enggarhakim/gratisin/releases/latest) dari ponsel, lalu unduh berkas `.apk` di bagian **Assets**.
2. Buka berkasnya. Kalau Android minta izin memasang aplikasi dari browser, izinkan.
3. Ketuk **Pasang**.

Versi berikutnya bisa dipasang dari **Pengaturan → Pembaruan**, dan pengaturanmu tetap ada. Kalau ada versi baru, menunya bertitik merah dan kamu dapat notifikasi.

> **Masih pakai versi 3.6 ke bawah?** Pasang versi terbaru dengan cara di atas, lalu copot Gratisin atau Freegames yang lama. ID aplikasinya berganti sejak 3.7, jadi versi lama tidak bisa memperbarui sendiri dan pengaturannya tidak ikut pindah.

## Cara mengambil promo

1. Pilih toko atau perangkat di tab **Gratis**. Angka dalam kurung itu jumlah promonya.
2. Buka promonya, lalu cek kapan berakhir.
3. Lihat jalur klaimnya. **Langsung ke Steam** berarti tinggal ambil di Steam. **Untuk Steam · lewat alienwarearena.com** berarti kodenya diambil di situs itu dulu.
4. Pastikan harganya memang nol sebelum menekan tombol beli atau pasang. Promo bisa habis lebih cepat atau tidak berlaku di Indonesia.

## Isi Pengaturan

| Kelompok | Isi |
|---|---|
| Tampilan | Tema dan warna, slider transparansi kaca, jenis huruf, slider ukuran huruf dan tampilan, bahasa |
| Promo | Jumlah promo per halaman, urutan kategori, notifikasi promo dan versi baru, status sumber data |
| Aplikasi | Pembaruan, bagikan, tentang |
| Bantuan | Panduan, lapor & saran, privasi |

Di bagian paling bawah ada nomor versi dan lisensi. Ketuk versinya untuk melihat yang baru.

## Tanya jawab

**Beneran gratis?**
Gratisin gratis. Promonya dari toko atau situs masing-masing, dan sebagian minta kamu bikin akun di sana.

**Seberapa sering daftarnya diperbarui?**
Server mencoba mengumpulkan promo tiap setengah jam, tapi kadang telat beberapa jam. Kalau datanya sudah lebih dari 6 jam, aplikasi mengambil langsung dari GamerPower. Waktu terakhir tiap sumber ada di **Pengaturan → Sumber data**.

**Kok harga yang dicoret beda dengan di toko?**
Itu harga perkiraan, dihitung dari dolar ke rupiah.

**Tidak bisa masuk akun di browser dalam aplikasi?**
Buka menunya, lalu pilih **Buka di browser lain**.

**Notifikasinya telat?**
Buka **Pengaturan → Notifikasi → Penghemat baterai**, lalu matikan untuk Gratisin.

**Ada masalah atau ide?**
Kirim dari **Pengaturan → Lapor & saran**, atau lewat [GitHub Issues](https://github.com/enggarhakim/gratisin/issues).

## Sumber data

| Sumber | Isi |
|---|---|
| [GamerPower](https://www.gamerpower.com/) | Game, DLC, dan item untuk PC, konsol, Android, dan iOS |
| [Epic Games Store](https://store.epicgames.com/free-games) | Game gratis mingguan, termasuk yang segera hadir |
| [AppSales](https://www.app-sales.net/nowfree/) | Aplikasi dan game Android |
| [CheapCharts](https://www.cheapcharts.com/us/itunes/apps/currently-free) | Aplikasi dan game iOS |
| [LootScraper](https://github.com/eikowagenknecht/lootscraper) | Cadangan kalau GamerPower bermasalah |
| [ExchangeRate-API](https://www.exchangerate-api.com) | Kurs dolar ke rupiah |

Terjemahan memakai Google Terjemahan, atau [MyMemory](https://mymemory.translated.net/) sebagai cadangan. Gratisin tidak berafiliasi dengan toko dan layanan di atas.

<details>
<summary><b>Untuk pengembang</b></summary>

### Cara kerjanya

[GitHub Actions](https://github.com/enggarhakim/gratisin/actions/workflows/data.yml) menjalankan [tools/collect.py](tools/collect.py) dan menyimpan hasilnya di branch [data](../../tree/data). Aplikasi membaca hasil itu, jadi branch `data` jangan dihapus.

Setiap kali data dikumpulkan, promo yang sudah berakhir dibuang dan promo yang sama dari beberapa sumber digabung. Tautan dicek sekitar 3 jam sekali, dan yang dua kali berturut-turut tidak ditemukan akan disembunyikan.

Sumber dinyalakan atau dimatikan di [tools/sources.json](tools/sources.json) tanpa merilis APK baru. Kalau sebuah sumber gagal tiga kali berturut-turut, pengembang mendapat email.

Laporan dan terjemahan melewati skrip kecil di Google Apps Script. Cara memasangnya ada di [relay/README.md](relay/README.md).

### Membuat APK sendiri

Aplikasinya ditulis dengan Kotlin dan Jetpack Compose. Siapkan JDK 17, Gradle 8.14.3, Android SDK 36, Build Tools 35.0.0, dan Python 3 dengan `fonttools`. Isi `ANDROID_HOME` dengan folder SDK. Rust 1.85.1 hanya dipakai untuk mengumpulkan data promo.

```sh
pip install fonttools==4.67.0
bash build.sh
```

Hasilnya `gratisin.apk`, ditandatangani dengan kunci uji di `build/test.jks`. Karena kuncinya berbeda, APK ini tidak bisa dipasang di atas versi dari halaman rilis.

### Merilis versi baru

1. Naikkan versi di `AndroidManifest.xml` (nama dan kode), `Cargo.toml`, dan `Cargo.lock`.
2. Tulis perubahannya di `CHANGELOG.md` dan di `RELEASES` dalam `assets/text.js`. Actions menolak build kalau keduanya tidak sama.
3. Gabungkan ke `main`, lalu buka **Actions → APK → Run workflow**. APK-nya dipasang dulu di emulator dengan Google Play. Kalau tidak diblokir Play Protect, rilis terbit bersama APK dan catatannya.

Jangan membuat rilis dari halaman Releases, karena rilisnya akan terbit sebelum APK-nya siap.

</details>

## Lisensi

Kode Gratisin memakai [lisensi MIT](LICENSE). Kamu boleh memakai, mengubah, dan membagikannya, termasuk untuk keperluan komersial, asalkan pemberitahuan hak cipta dan lisensinya tetap disertakan.

Font, ikon toko, dan pustaka pihak lain punya lisensi masing-masing, yang dicatat di [THIRD-PARTY.md](THIRD-PARTY.md). Ide awalnya terinspirasi dari [get_games](https://github.com/mzsdev1/get_games) buatan Muhammed Zeyd Satılmış.

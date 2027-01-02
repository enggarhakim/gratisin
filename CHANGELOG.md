# Riwayat perubahan

## 4.4

- Tampilan baru bergaya liquid glass: menu bawah mengambang dan memburamkan isi di belakangnya, begitu juga kartu, tombol, dan pop-up. Di Android 11 ke bawah tampilannya tanpa efek buram.
- Pengaturan sekarang tersusun ke bawah dalam satu daftar: Tampilan, Promo, Aplikasi, dan Bantuan. Pilihan yang aktif langsung terlihat di sebelah kanan.
- Tiap menu dibuka di halamannya sendiri, tidak lagi menumpuk di atas Pengaturan.
- Ukuran huruf dan ukuran tampilan diatur dengan slider, lengkap dengan contohnya.
- Transparansi kacanya juga bisa diatur dengan slider, di menu Tema.
- Versi dan lisensi ada di bagian paling bawah Pengaturan. Ketuk versinya untuk melihat yang baru.
- Notifikasi versi baru bisa dinyalakan di menu Notifikasi, terpisah dari notifikasi promo. Ketuk notifikasinya untuk langsung membuka Pembaruan.
- Di Android 13 ke atas, Gratisin meminta izin notifikasi sekali supaya kabar versi baru bisa muncul.
- Font Ubuntu derivative Gratisin dan Atkinson Hyperlegible dihapus. Kalau kamu memakai salah satunya, hurufnya berganti ke Inter.

## 4.3

- Aplikasi lebih ringan saat dibuka. Daftar promo tidak lagi ikut dibaca sebelum layar pertama muncul.
- Daftar promo hanya diunduh kalau isinya berubah, dan gambar di daftar memakai versi yang lebih kecil.
- Kalau server data terlambat, aplikasi memakai tautan yang sudah diketahui dan hanya mengecek promo baru.
- Kalau notifikasi dimatikan, daftar promo tidak lagi diunduh di latar belakang.
- Ukuran APK turun dari 1,4 MB menjadi 1,3 MB karena font Ubuntu dikecilkan.

## 4.2

- Menu Pengaturan sekarang berupa kotak ikon dengan nama di bawahnya, dalam empat kelompok: Tampilan, Promo, Aplikasi, dan Bantuan.
- Tema, Huruf, dan Bahasa punya kotak sendiri, tidak lagi menumpuk di satu tempat.
- Menu Lainnya dihapus. Bagikan, Tentang, Panduan, Lapor & saran, dan Privasi langsung terlihat di Pengaturan.
- Kotak Pembaruan diberi titik merah kalau ada versi baru.

## 4.1

- Browser di dalam aplikasi diperbaiki. Halaman yang tidak bisa digulir atau diketuk di 4.0 sekarang berfungsi lagi.
- Kalau ada versi baru, kamu bisa memilih: perbarui dalam aplikasi atau unduh dari GitHub.
- Izin memasang aplikasi dipakai lagi, khusus untuk memperbarui dalam aplikasi. Android menanyakannya saat pertama kali dipakai.
- Cek pembaruan menampilkan versi dan nomor build yang terpasang.
- Yang baru pindah ke Pembaruan aplikasi, dan tombol halaman rilis dihapus.
- Pilihan ukuran huruf di Tampilan: Kecil, Normal, Besar, dan Ekstra.

## 4.0

- Tampilan ditulis ulang dengan Kotlin dan Jetpack Compose. Pengaturan dari 3.7 ikut pindah.
- Ukuran APK turun dari 1,7 MB menjadi 1,4 MB.
- Izin memasang aplikasi dihapus, karena izin itu bisa membuat Google Play Protect menandai Gratisin. Versi baru sekarang diunduh lewat browser ponsel, lalu berkasnya kamu buka untuk memasang.
- Izin pengecualian baterai juga dihapus. Tombol Penghemat baterai sekarang membuka daftarnya di pengaturan Android.
- Kode Gratisin sekarang memakai lisensi MIT.

## 3.7

- ID aplikasi berganti dari `id.freegames.app` menjadi `id.nggr.gratisin`, jadi Android menganggap versi ini sebagai aplikasi baru.
- Pengguna 3.6 ke bawah perlu mengunduh APK dari [halaman rilis](https://github.com/enggarhakim/gratisin/releases/latest) dan memasangnya sendiri. Pembaruan dari dalam aplikasi lama tidak bisa memasang versi ini.
- Pengaturan dari aplikasi lama tidak ikut pindah. Setelah versi ini terpasang, copot Gratisin yang lama supaya notifikasinya tidak dobel.
- Pembaruan berikutnya kembali bisa dipasang dari **Pengaturan → Pembaruan aplikasi**.

## 3.6

- Pembaruan aplikasi lebih andal. Kalau GitHub sedang membatasi permintaan, Gratisin membaca info rilis dari jalur cadangan, dan unduhan yang terputus dicoba lagi.
- Tautan APK Gratisin di GitHub yang dibuka dari dalam aplikasi langsung diperiksa dan dipasang. Ada juga tombol untuk mengunduh lewat browser ponsel.
- Setelah izin memasang aplikasi diberikan, pembaruan lanjut sendiri. Kalau gagal, penyebabnya ditampilkan.
- Promo yang sudah berakhir dibersihkan dari data. Promo Epic Games hilang tepat pada jam berakhirnya.
- Tautan promo dicek berkala. Halaman yang dua kali tidak ditemukan tidak ditampilkan lagi.
- Promo yang membuka halaman produk yang sama digabung, walaupun judul atau alamatnya ditulis berbeda.
- Kalau server data terlambat, promo Epic Games, Android, dan iOS tetap tampil dan tidak lagi dihitung sebagai promo baru.
- Riwayat versi 3.5 yang sempat terlewat sekarang ada di halaman Yang baru.

## 3.5

- Gratisin kini hanya menggunakan enggarhakim/gratisin untuk mengambil data promo dan memeriksa rilis.
- Saat memperbarui dari 3.5, aplikasi memeriksa asal APK dan tag rilis. Jika checksum SHA-256 tidak tersedia atau tidak cocok, pemasangan dibatalkan.
- Pengguna 3.3 perlu mengunduh APK secara manual dari [halaman rilis](https://github.com/enggarhakim/gratisin/releases/latest). Pengguna 3.4 bisa membuka **Pengaturan → Pembaruan aplikasi**.

## 3.4

- Kategori sekarang memakai ikon tokonya, jadi lebih cepat dikenali.
- Dua font baru yang enak dibaca: Atkinson Hyperlegible dan Plus Jakarta Sans. Totalnya jadi lima.
- Pengaturan lebih ringkas. Isinya hanya judul, dan pilihannya muncul setelah judulnya diketuk.
- Alamat proyek di GitHub pindah dari freegames ke gratisin.

## 3.3

- Data promo sekarang dikumpulkan otomatis di GitHub tiap setengah jam. Kalau sebuah sumber berubah, perbaikannya langsung sampai tanpa memasang versi baru.
- Promo Epic Games diambil langsung dari tokonya, termasuk yang segera gratis.
- Promo Android dan iOS untuk sementara diambil dari GamerPower.
- Kalau server data tidak bisa dihubungi, aplikasi mengambil langsung dari GamerPower.

## 3.2

- Pembaruan aplikasi. Gratisin mengecek versi baru di GitHub dan bisa langsung mengunduh serta memasangnya.
- Status tiap sumber data di Pengaturan: tersambung atau tidak, dan kapan terakhir sinkron.
- Promo yang langsung ke tokonya sekarang tampil paling atas di semua kategori.
- Kategori Bonus game berganti nama menjadi Giveaways PC.
- Daftar promo lebih sering diperbarui: saat dibuka, tiap 10 menit selama dipakai, dan berkala di latar belakang.

## 3.1

- Kategori Giveaway dihapus. Promonya masuk ke Steam, Epic Games, dan toko lain yang sesuai, lengkap dengan keterangan jalur klaimnya.
- Kategori baru Bonus game untuk kode dan item dalam game.
- Laporan dan saran dikirim lewat email, tidak perlu akun GitHub.
- Bahasa di Pengaturan lebih santai dan judul bagiannya lebih jelas.

## 3.0

- Browser di dalam aplikasi. Tautan toko tetap dibuka di aplikasinya kalau sudah terpasang.
- Steam, Epic Games, GOG, dan itch.io hanya berisi promo yang langsung membuka tokonya. Promo lewat situs lain masuk kategori Giveaway. Kategori PC dihapus.
- Semua kategori tampil di satu layar dengan jumlah promonya. Tahan lalu geser untuk mengatur urutan.
- Deskripsi diterjemahkan otomatis saat bahasa aplikasi Indonesia.
- Pilihan 15, 30, atau 50 promo per halaman.
- Mode OLED, Dim, Light, dan System, delapan warna aksen, tiga pilihan font, dan teks lebih kecil.
- Tes notifikasi dan pengecualian dari penghemat baterai.
- Formulir lapor masalah, tombol bagikan, petunjuk awal, kebijakan privasi, dan halaman Tentang.
- Ikon baru.
- Satu data promo yang rusak tidak lagi menggagalkan seluruh daftar GamerPower.

## 2.3

- Daftar lebih ringkas dengan 15 promo per halaman.
- Waktu pembaruan tiap sumber, tema sistem, dan tema AMOLED.

## 2.2

- Tab Gratis dengan deretan platform yang bisa digeser.
- Pemisahan aplikasi dan game untuk Android dan iOS.

## 2.1

- Filter untuk toko PC, konsol, dan perangkat seluler.
- Judul yang sama dari beberapa toko digabung.
- Perkiraan harga normal dalam rupiah.

## 2.0

- Freegames berganti nama menjadi Gratisin.
- Promo Google Play dan App Store.
- Notifikasi promo baru, urutan daftar, dan font Ubuntu.

## 1.0

- Rilis pertama dengan nama Freegames, berisi promo game PC dari GamerPower.

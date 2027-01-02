// Longer texts. Each pair is [Indonesia, English].
const RELEASES=[
 ['4.4',[
  ['Tampilan baru bergaya liquid glass: menu bawah mengambang dan memburamkan isi di belakangnya, begitu juga kartu, tombol, dan pop-up. Di Android 11 ke bawah tampilannya tanpa efek buram.','New liquid glass look: the bottom menu floats and blurs what is behind it, with matching cards, buttons, and popups. Android 11 and earlier get it without the blur.'],
  ['Pengaturan sekarang tersusun ke bawah dalam satu daftar: Tampilan, Promo, Aplikasi, dan Bantuan. Pilihan yang aktif langsung terlihat di sebelah kanan.','Settings is now one list from top to bottom: Appearance, Offers, App, and Help. What you chose shows on the right.'],
  ['Tiap menu dibuka di halamannya sendiri, tidak lagi menumpuk di atas Pengaturan.','Each item opens on its own page instead of on top of Settings.'],
  ['Ukuran huruf dan ukuran tampilan diatur dengan slider, lengkap dengan contohnya.','Text size and display size have sliders, with a sample below them.'],
  ['Transparansi kacanya juga bisa diatur dengan slider, di menu Tema.','A slider in the Theme menu also sets how transparent the glass is.'],
  ['Versi dan lisensi ada di bagian paling bawah Pengaturan. Ketuk versinya untuk melihat yang baru.','The version and license are at the very bottom of Settings. Tap the version to see what’s new.'],
  ['Notifikasi versi baru bisa dinyalakan di menu Notifikasi, terpisah dari notifikasi promo. Ketuk notifikasinya untuk langsung membuka Pembaruan.','New version notifications can be turned on under Notifications, separately from offers. Tapping one goes straight to Updates.'],
  ['Di Android 13 ke atas, Gratisin meminta izin notifikasi sekali supaya kabar versi baru bisa muncul.','On Android 13 and later, Gratisin asks once to send notifications so you hear about new versions.'],
  ['Font Ubuntu derivative Gratisin dan Atkinson Hyperlegible dihapus. Kalau kamu memakai salah satunya, hurufnya berganti ke Inter.','The Ubuntu derivative Gratisin and Atkinson Hyperlegible fonts are gone. If you used one of them, the text switches to Inter.']]],
 ['4.3',[
  ['Aplikasi lebih ringan saat dibuka. Daftar promo tidak lagi ikut dibaca sebelum layar pertama muncul.','The app has less to do when it opens. The offer list is no longer read before the first screen appears.'],
  ['Daftar promo hanya diunduh kalau isinya berubah, dan gambar di daftar memakai versi yang lebih kecil.','The offer list is only downloaded when it changed, and the list uses smaller pictures.'],
  ['Kalau server data terlambat, aplikasi memakai tautan yang sudah diketahui dan hanya mengecek promo baru.','When the data server is late, the app reuses the links it already knows and only checks new offers.'],
  ['Kalau notifikasi dimatikan, daftar promo tidak lagi diunduh di latar belakang.','With notifications off, the offer list is no longer downloaded in the background.'],
  ['Ukuran APK turun dari 1,4 MB menjadi 1,3 MB karena font Ubuntu dikecilkan.','The APK shrank from 1.4 MB to 1.3 MB because the Ubuntu font was cut down.']]],
 ['4.2',[
  ['Menu Pengaturan sekarang berupa kotak ikon dengan nama di bawahnya, dalam empat kelompok: Tampilan, Promo, Aplikasi, dan Bantuan.','Settings now shows icon squares with their names below, in four groups: Appearance, Offers, App, and Help.'],
  ['Tema, Huruf, dan Bahasa punya kotak sendiri, tidak lagi menumpuk di satu tempat.','Theme, Text, and Language each have their own square instead of sharing one long list.'],
  ['Menu Lainnya dihapus. Bagikan, Tentang, Panduan, Lapor & saran, dan Privasi langsung terlihat di Pengaturan.','The More menu is gone. Share, About, Guide, Feedback, and Privacy are right there in Settings.'],
  ['Kotak Pembaruan diberi titik merah kalau ada versi baru.','The Updates square gets a red dot when a new version is out.']]],
 ['4.1',[
  ['Browser di dalam aplikasi diperbaiki. Halaman yang tidak bisa digulir atau diketuk di 4.0 sekarang berfungsi lagi.','Fixed the built-in browser. Pages that could not be scrolled or tapped in 4.0 work again.'],
  ['Kalau ada versi baru, kamu bisa memilih: perbarui dalam aplikasi atau unduh dari GitHub.','When a new version is out, you can choose to update in the app or download it from GitHub.'],
  ['Izin memasang aplikasi dipakai lagi, khusus untuk memperbarui dalam aplikasi. Android menanyakannya saat pertama kali dipakai.','The permission to install apps is back, only for updating in the app. Android asks for it the first time.'],
  ['Cek pembaruan menampilkan versi dan nomor build yang terpasang.','Check for updates shows the installed version and build number.'],
  ['Yang baru pindah ke Pembaruan aplikasi, dan tombol halaman rilis dihapus.','What’s new moved to App updates, and the release page button is gone.'],
  ['Pilihan ukuran huruf di Tampilan: Kecil, Normal, Besar, dan Ekstra.','Text size options in Appearance: Small, Normal, Large, and Extra.']]],
 ['4.0',[
  ['Tampilan ditulis ulang dengan Kotlin dan Jetpack Compose. Pengaturan dari 3.7 ikut pindah.','The interface was rewritten in Kotlin and Jetpack Compose. Settings from 3.7 carry over.'],
  ['Ukuran APK turun dari 1,7 MB menjadi 1,4 MB.','The APK shrank from 1.7 MB to 1.4 MB.'],
  ['Izin memasang aplikasi dihapus, karena izin itu bisa membuat Google Play Protect menandai Gratisin. Versi baru sekarang diunduh lewat browser ponsel, lalu berkasnya kamu buka untuk memasang.','Gratisin no longer asks to install apps, because that permission can make Google Play Protect flag it. New versions now download in your phone’s browser, and you open the file to install.'],
  ['Izin pengecualian baterai juga dihapus. Tombol Penghemat baterai sekarang membuka daftarnya di pengaturan Android.','The battery exemption permission is gone too. Battery optimization now opens the list in Android settings.'],
  ['Kode Gratisin sekarang memakai lisensi MIT.','Gratisin’s code now uses the MIT license.']]],
 ['3.7',[
  ['ID aplikasi berganti dari id.freegames.app menjadi id.nggr.gratisin, jadi Android menganggap versi ini sebagai aplikasi baru.','The app ID changed from id.freegames.app to id.nggr.gratisin, so Android treats this version as a new app.'],
  ['Pengguna 3.6 ke bawah perlu mengunduh APK dari halaman rilis dan memasangnya sendiri. Pembaruan dari dalam aplikasi lama tidak bisa memasang versi ini.','If you use 3.6 or earlier, download the APK from the release page and install it yourself. The old app cannot install this version as an update.'],
  ['Pengaturan dari aplikasi lama tidak ikut pindah. Setelah versi ini terpasang, copot Gratisin yang lama supaya notifikasinya tidak dobel.','Settings from the old app do not carry over. Once this version is installed, uninstall the old Gratisin so you do not get notifications twice.'],
  ['Pembaruan berikutnya kembali bisa dipasang dari Pengaturan → Pembaruan aplikasi.','Later updates can be installed from Settings → App updates again.']]],
 ['3.6',[
  ['Pembaruan aplikasi lebih andal. Kalau GitHub sedang membatasi permintaan, Gratisin membaca info rilis dari jalur cadangan, dan unduhan yang terputus dicoba lagi.','More reliable app updates. When GitHub limits requests, Gratisin reads the release details from a backup, and interrupted downloads are tried again.'],
  ['Tautan APK Gratisin di GitHub yang dibuka dari dalam aplikasi langsung diperiksa dan dipasang. Ada juga tombol untuk mengunduh lewat browser ponsel.','Gratisin APK links on GitHub opened inside the app are now checked and installed directly. There is also a button to download with your phone’s browser.'],
  ['Setelah izin memasang aplikasi diberikan, pembaruan lanjut sendiri. Kalau gagal, penyebabnya ditampilkan.','After you allow app installs, the update continues by itself. If it fails, you see the reason.'],
  ['Promo yang sudah berakhir dibersihkan dari data. Promo Epic Games hilang tepat pada jam berakhirnya.','Ended offers are removed from the data. Epic Games offers disappear at the exact time they end.'],
  ['Tautan promo dicek berkala. Halaman yang dua kali tidak ditemukan tidak ditampilkan lagi.','Offer links are checked regularly. Pages that are missing twice in a row are no longer shown.'],
  ['Promo yang membuka halaman produk yang sama digabung, walaupun judul atau alamatnya ditulis berbeda.','Offers that open the same product page are combined, even when the title or address is written differently.'],
  ['Kalau server data terlambat, promo Epic Games, Android, dan iOS tetap tampil dan tidak lagi dihitung sebagai promo baru.','When the data server is late, Epic Games, Android, and iOS offers stay on the list and are no longer counted as new.'],
  ['Riwayat versi 3.5 yang sempat terlewat sekarang ada di halaman Yang baru.','The missing version 3.5 notes are now in What’s new.']]],
 ['3.5',[
  ['Gratisin kini hanya menggunakan enggarhakim/gratisin untuk mengambil data promo dan memeriksa rilis.','Gratisin now uses only enggarhakim/gratisin for offer data and release checks.'],
  ['Saat memperbarui dari 3.5, aplikasi memeriksa asal APK dan tag rilis. Jika checksum SHA-256 tidak tersedia atau tidak cocok, pemasangan dibatalkan.','When updating from 3.5, the app checks where the APK comes from and its release tag. If the SHA-256 checksum is missing or does not match, the installation is canceled.'],
  ['Pengguna 3.3 perlu mengunduh APK secara manual dari halaman rilis. Pengguna 3.4 bisa membuka Pengaturan → Pembaruan aplikasi.','Version 3.3 users need to download the APK from the release page. Version 3.4 users can open Settings → App updates.']]],
 ['3.4',[
  ['Kategori sekarang memakai ikon tokonya, jadi lebih cepat dikenali.','Categories now show their store icon, so they are quicker to spot.'],
  ['Dua font baru yang enak dibaca: Atkinson Hyperlegible dan Plus Jakarta Sans. Totalnya jadi lima.','Two new easy-to-read fonts: Atkinson Hyperlegible and Plus Jakarta Sans, five in total.'],
  ['Pengaturan lebih ringkas. Isinya hanya judul, dan pilihannya muncul setelah judulnya diketuk.','Shorter Settings. The page lists titles only, and tapping one opens its options.'],
  ['Alamat proyek di GitHub pindah dari freegames ke gratisin.','The GitHub project moved from freegames to gratisin.']]],
 ['3.3',[
  ['Data promo sekarang dikumpulkan otomatis di GitHub tiap setengah jam. Kalau sebuah sumber berubah, perbaikannya langsung sampai tanpa memasang versi baru.','Offers are now gathered automatically on GitHub every half hour. When a source changes, the fix arrives without a new version.'],
  ['Promo Epic Games diambil langsung dari tokonya, termasuk yang segera gratis.','Epic Games offers come straight from the store, including the ones that are free soon.'],
  ['Promo Android dan iOS untuk sementara diambil dari GamerPower.','For now, Android and iOS offers come from GamerPower.'],
  ['Kalau server data tidak bisa dihubungi, aplikasi mengambil langsung dari GamerPower.','If the data server is unreachable, the app reads GamerPower directly.']]],
 ['3.2',[
  ['Pembaruan aplikasi. Gratisin mengecek versi baru di GitHub dan bisa langsung mengunduh serta memasangnya.','App updates. Gratisin checks GitHub for new versions and can download and install them.'],
  ['Status tiap sumber data di Pengaturan: tersambung atau tidak, dan kapan terakhir sinkron.','Status of each data source in Settings: whether it is connected and when it last synced.'],
  ['Promo yang langsung ke tokonya sekarang tampil paling atas di semua kategori.','Offers that open the store directly now come first in every category.'],
  ['Kategori Bonus game berganti nama menjadi Giveaways PC.','The In-game bonus category is now called Giveaways PC.'],
  ['Daftar promo lebih sering diperbarui: saat dibuka, tiap 10 menit selama dipakai, dan berkala di latar belakang.','The list refreshes more often: when opened, every 10 minutes while in use, and regularly in the background.']]],
 ['3.1',[
  ['Kategori Giveaway dihapus. Promonya masuk ke Steam, Epic Games, dan toko lain yang sesuai, lengkap dengan keterangan jalur klaimnya.','The Giveaway category is gone. Its offers are now under Steam, Epic Games, and other matching stores, with a note on where to claim them.'],
  ['Kategori baru Bonus game untuk kode dan item dalam game.','New In-game bonus category for game codes and items.'],
  ['Laporan dan saran dikirim lewat email, tidak perlu akun GitHub.','Reports and suggestions are sent by email, no GitHub account needed.'],
  ['Bahasa di Pengaturan lebih santai dan judul bagiannya lebih jelas.','Friendlier wording and clearer headings in Settings.']]],
 ['3.0',[
  ['Browser di dalam aplikasi. Tautan toko tetap dibuka di aplikasinya kalau sudah terpasang.','Built-in browser. Store links still open in the store app when it is installed.'],
  ['Steam, Epic Games, GOG, dan itch.io hanya berisi promo yang langsung membuka tokonya. Promo lewat situs lain masuk kategori Giveaway. Kategori PC dihapus.','Steam, Epic Games, GOG, and itch.io list only offers that open that store. Offers on other websites are under Giveaway. The PC category is gone.'],
  ['Semua kategori tampil di satu layar dengan jumlah promonya. Tahan lalu geser untuk mengatur urutan.','All categories fit on one screen with their offer counts. Hold and drag to reorder.'],
  ['Deskripsi diterjemahkan otomatis saat bahasa aplikasi Indonesia.','Descriptions are translated automatically when the app is in Indonesian.'],
  ['Pilihan 15, 30, atau 50 promo per halaman.','Choose 15, 30, or 50 offers per page.'],
  ['Mode OLED, Dim, Light, dan System, delapan warna aksen, tiga pilihan font, dan teks lebih kecil.','OLED, Dim, Light, and System modes, eight accent colors, three fonts, and smaller text.'],
  ['Tes notifikasi dan pengecualian dari penghemat baterai.','Notification test and battery optimization exemption.'],
  ['Formulir lapor masalah, tombol bagikan, petunjuk awal, kebijakan privasi, dan halaman Tentang.','Problem report form, share button, first-run guide, privacy policy, and About page.'],
  ['Ikon baru.','New icon.'],
  ['Satu data promo yang rusak tidak lagi menggagalkan seluruh daftar GamerPower.','One broken offer no longer discards the whole GamerPower list.']]],
 ['2.3',[
  ['Daftar lebih ringkas dengan 15 promo per halaman.','Compact list with 15 offers per page.'],
  ['Waktu pembaruan tiap sumber, tema sistem, dan tema AMOLED.','Update time for each source, system theme, and AMOLED theme.']]],
 ['2.2',[
  ['Tab Gratis dengan deretan platform yang bisa digeser.','Free tab with a scrollable row of platforms.'],
  ['Pemisahan aplikasi dan game untuk Android dan iOS.','Separate apps and games for Android and iOS.']]],
 ['2.1',[
  ['Filter untuk toko PC, konsol, dan perangkat seluler.','Filters for PC stores, consoles, and mobile.'],
  ['Judul yang sama dari beberapa toko digabung.','The same title from several stores is combined.'],
  ['Perkiraan harga normal dalam rupiah.','Estimated regular price in rupiah.']]],
 ['2.0',[
  ['Freegames berganti nama menjadi Gratisin.','Freegames was renamed Gratisin.'],
  ['Promo Google Play dan App Store.','Google Play and App Store offers.'],
  ['Notifikasi promo baru, urutan daftar, dan font Ubuntu.','New offer notifications, sorting, and the Ubuntu font.']]],
 ['1.0',[
  ['Rilis pertama dengan nama Freegames, berisi promo game PC dari GamerPower.','First release as Freegames, with PC game offers from GamerPower.']]]
];
const PRIVACY=[
 [['Ringkasnya','In short'],['Gratisin tidak meminta akun, tidak memasang iklan, dan tidak memakai pelacak atau analitik.','Gratisin has no accounts, no ads, and no trackers or analytics.']],
 [['Data di ponsel','Data on your phone'],['Pengaturan, daftar promo terakhir, hasil terjemahan, dan cookie dari browser internal disimpan di ponsel. Semuanya terhapus kalau kamu menghapus data aplikasi lewat pengaturan Android atau mencopot aplikasi.','Settings, the last offer list, translations, and cookies from the built-in browser stay on your phone. Clearing the app data in Android settings or uninstalling removes them.']],
 [['Layanan yang dihubungi','Services contacted'],['Daftar promo dan pembaruan aplikasi diunduh dari GitHub. Kalau GitHub tidak bisa dihubungi, aplikasi membaca GamerPower dan ExchangeRate-API langsung. Gambar dimuat dari GamerPower, Epic Games, Google, dan Apple. Seperti situs web pada umumnya, layanan itu dapat melihat alamat IP kamu.','The offer list and app updates are downloaded from GitHub. If GitHub is unreachable, the app reads GamerPower and ExchangeRate-API directly. Images come from GamerPower, Epic Games, Google, and Apple. Like any website, these services can see your IP address.']],
 [['Terjemahan','Translation'],['Kalau bahasa aplikasi Indonesia, teks deskripsi promo yang kamu buka dikirim ke Google lewat Google Apps Script milik pengembang, atau ke MyMemory. Yang dikirim hanya teks promo.','When the app is in Indonesian, the text of offers you open is sent to Google through the developer’s Google Apps Script, or to MyMemory. Only the offer text is sent.']],
 [['Laporan masalah','Problem reports'],['Isi formulir, versi aplikasi, versi Android, model ponsel, dan alamat email yang kamu isi dikirim ke email pengembang lewat Google Apps Script. Kalau cara itu gagal, laporan disiapkan di aplikasi email kamu. Data ini hanya dipakai untuk menangani laporan. Jangan menulis kata sandi.','The form text, app version, Android version, phone model, and any email address you enter are sent to the developer’s email through Google Apps Script. If that fails, the report is prepared in your own email app. This data is used only to handle the report. Leave out passwords.']],
 [['Browser internal','Built-in browser'],['Halaman toko dan giveaway mengikuti kebijakan privasi masing-masing. Gratisin tidak membaca isi halaman atau data login kamu di sana.','Store and giveaway pages follow their own privacy policies. Gratisin does not read those pages or your sign-in details.']],
 [['Izin Android','Android permissions'],['Internet untuk memuat promo, notifikasi untuk memberi tahu promo dan versi baru, dan berjalan setelah ponsel dinyalakan untuk menjaga jadwal pemeriksaan. Izin memasang aplikasi hanya dipakai kalau kamu memilih Perbarui dalam aplikasi.','Internet to load offers, notifications for new offers and versions, and start after boot to keep the check scheduled. Permission to install apps is only used when you choose Update in the app.']],
 [['Pertanyaan','Questions'],['Kirim lewat menu Lapor masalah atau beri saran.','Send them through Report a problem or suggestion.']]
];
const ABOUT=[
 [['Terinspirasi dari','Inspired by'],[['get_games','https://github.com/mzsdev1/get_games','Muhammed Zeyd Satılmış · MIT']]],
 [['Sumber data','Data sources'],[
  ['GamerPower','https://www.gamerpower.com/',['Game, DLC, Android, dan iOS','Games, DLC, Android, and iOS']],
  ['Epic Games Store','https://store.epicgames.com/free-games',['Game gratis mingguan','Weekly free games']],
  ['AppSales','https://www.app-sales.net/nowfree/',['Aplikasi dan game Android','Android apps and games']],
  ['CheapCharts','https://www.cheapcharts.com/us/itunes/apps/currently-free',['Aplikasi dan game iOS','iOS apps and games']],
  ['LootScraper','https://github.com/eikowagenknecht/lootscraper',['Cadangan kalau GamerPower bermasalah','Backup when GamerPower has problems']],
  ['Rates By Exchange Rate API','https://www.exchangerate-api.com',['Kurs dolar ke rupiah','US dollar to rupiah rate']],
  ['MyMemory','https://mymemory.translated.net/',['Terjemahan','Translation']]]]
];
const LICENSES=[
 [['Gratisin','Gratisin'],[['MIT License','/LICENSE','Copyright (c) 2026 Enggar Hakim']]],
 [['Font','Fonts'],[
  ['Inter','/Inter-OFL.txt','SIL Open Font License 1.1'],
  ['Plus Jakarta Sans','/Jakarta-OFL.txt','SIL Open Font License 1.1'],
  ['Cousine','/Cousine-OFL.txt','SIL Open Font License 1.1']]],
 [['Ikon toko','Store icons'],[
  ['Simple Icons','https://simpleicons.org','CC0 1.0'],
  ['Font Awesome Free','https://fontawesome.com/license/free','Xbox · CC BY 4.0']]],
 [['Pustaka','Libraries'],[
  ['Jetpack Compose','https://developer.android.com/jetpack/compose','Apache 2.0'],
  ['Kotlin','https://kotlinlang.org','Apache 2.0']]]
];
const TOUR=[
 [null,['Selamat datang di Gratisin','Welcome to Gratisin'],['Game dan aplikasi yang sedang digratiskan, dikumpulkan di satu daftar.','Games and apps that are free right now, in one list.']],
 ['#stores',['Pilih kategori','Pick a category'],['Angka di dalam kurung adalah jumlah promonya. Tahan satu kategori lalu geser untuk mengubah urutan.','The number in brackets is how many offers it has. Hold a category and drag to reorder.']],
 ['.bar',['Urutkan daftar','Sort the list'],['Misalnya menurut harga tertinggi atau yang segera berakhir.','For example by highest price or ending soon.']],
 ['#refresh',['Ambil promo terbaru','Get the latest offers'],['Daftar juga diperbarui saat aplikasi dibuka.','The list also updates when you open the app.']],
 ['#prefs',['Atur sesuai selera','Make it yours'],['Nyalakan notifikasi, ganti warna dan font, atau buka lagi petunjuk ini.','Turn on notifications, change colors and fonts, or see this guide again.']]
];

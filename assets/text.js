// Longer texts. Each pair is [Indonesia, English].
const RELEASES=[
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
 [['Data di ponsel','Data on your phone'],['Pengaturan, daftar promo terakhir, hasil terjemahan, dan cookie dari browser internal disimpan di ponsel. Semuanya terhapus kalau Anda menghapus data aplikasi lewat pengaturan Android atau mencopot aplikasi.','Settings, the last offer list, translations, and cookies from the built-in browser stay on your phone. Clearing the app data in Android settings or uninstalling removes them.']],
 [['Layanan yang dihubungi','Services contacted'],['Untuk memuat promo, aplikasi menghubungi GamerPower, AppSales, CheapCharts, Apple, dan ExchangeRate-API. Gambar dimuat dari GamerPower, Google, dan Apple. Seperti situs web pada umumnya, layanan itu dapat melihat alamat IP Anda.','To load offers, the app contacts GamerPower, AppSales, CheapCharts, Apple, and ExchangeRate-API. Images come from GamerPower, Google, and Apple. Like any website, these services can see your IP address.']],
 [['Terjemahan','Translation'],['Kalau bahasa aplikasi Indonesia, teks deskripsi promo yang Anda buka dikirim ke Google lewat Google Apps Script milik pengembang, atau ke MyMemory. Yang dikirim hanya teks promo.','When the app is in Indonesian, the text of offers you open is sent to Google through the developer’s Google Apps Script, or to MyMemory. Only the offer text is sent.']],
 [['Laporan masalah','Problem reports'],['Isi formulir, versi aplikasi, versi Android, dan model ponsel dikirim ke GitHub, baik lewat Google Apps Script milik pengembang maupun formulir GitHub. Laporan tampil untuk umum, jadi jangan menulis kata sandi, nomor telepon, atau data pribadi lain.','The form text, app version, Android version, and phone model are sent to GitHub, either through the developer’s Google Apps Script or GitHub’s own form. Reports are public, so leave out passwords, phone numbers, and other personal data.']],
 [['Browser internal','Built-in browser'],['Halaman toko dan giveaway mengikuti kebijakan privasi masing-masing. Gratisin tidak membaca isi halaman atau data login Anda di sana.','Store and giveaway pages follow their own privacy policies. Gratisin does not read those pages or your sign-in details.']],
 [['Izin Android','Android permissions'],['Internet untuk memuat promo, notifikasi untuk memberi tahu promo baru, berjalan setelah ponsel dinyalakan untuk menjaga jadwal pemeriksaan, dan pengecualian baterai kalau Anda memintanya.','Internet to load offers, notifications for new offers, start after boot to keep the check scheduled, and a battery exemption if you ask for it.']],
 [['Pertanyaan','Questions'],['Kirim lewat menu Lapor masalah atau saran.','Send them through Report a problem or suggestion.']]
];
const ABOUT=[
 [['Berawal dari','Started from'],[['get_games','https://github.com/mzsdev1/get_games','Muhammed Zeyd Satılmış · MIT']]],
 [['Sumber data','Data sources'],[
  ['GamerPower','https://www.gamerpower.com/',['Game dan DLC','Games and DLC']],
  ['AppSales','https://www.app-sales.net/nowfree/','Google Play'],
  ['CheapCharts','https://www.cheapcharts.com/us/itunes/apps/currently-free','App Store'],
  ['Apple Lookup','https://itunes.apple.com/',['Harga App Store Indonesia','App Store Indonesia prices']],
  ['Rates By Exchange Rate API','https://www.exchangerate-api.com',['Kurs dolar ke rupiah','US dollar to rupiah rate']],
  ['MyMemory','https://mymemory.translated.net/',['Terjemahan','Translation']]]],
 [['Font','Fonts'],[
  ['Ubuntu','/UFL.txt','Ubuntu Font Licence 1.0'],
  ['Inter','/Inter-OFL.txt','SIL Open Font License 1.1'],
  ['Cousine','/Cousine-OFL.txt','SIL Open Font License 1.1']]],
 [['Pustaka','Libraries'],[
  ['serde_json','https://github.com/serde-rs/json','MIT / Apache 2.0'],
  ['jni-rs','https://github.com/jni-rs/jni-rs','MIT / Apache 2.0']]]
];
const TOUR=[
 [null,['Selamat datang di Gratisin','Welcome to Gratisin'],['Game dan aplikasi yang sedang digratiskan, dikumpulkan di satu daftar.','Games and apps that are free right now, in one list.']],
 ['#stores',['Pilih kategori','Pick a category'],['Angka di dalam kurung adalah jumlah promonya. Tahan satu kategori lalu geser untuk mengubah urutan.','The number in brackets is how many offers it has. Hold a category and drag to reorder.']],
 ['.bar',['Urutkan daftar','Sort the list'],['Misalnya menurut harga tertinggi atau yang segera berakhir.','For example by highest price or ending soon.']],
 ['#refresh',['Ambil promo terbaru','Get the latest offers'],['Daftar juga diperbarui saat aplikasi dibuka.','The list also updates when you open the app.']],
 ['#prefs',['Atur sesuai selera','Make it yours'],['Nyalakan notifikasi, ganti warna dan font, atau buka lagi petunjuk ini.','Turn on notifications, change colors and fonts, or see this guide again.']]
];

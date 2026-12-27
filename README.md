# freegames 1.0
Implementasi Android mandiri dengan WebView lokal, terinspirasi oleh https://github.com/mzsdev1/get_games (lisensi proyek rujukan disertakan). Data dan tautan penawaran dari https://www.gamerpower.com/api/giveaways?platform=pc. Tidak ada kunci API, Firebase, pelacakan, atau dependensi Gradle.

Gunakan Android 6 atau lebih baru dengan Android System WebView terkini. Akses internet diperlukan untuk unduhan pertama. Data terakhir dan preferensi disimpan di penyimpanan lokal WebView. Konten asli penawaran mengikuti bahasa sumber. Tanggal akhir mengikuti tanggal dari API tanpa konversi zona waktu. Periksa ketersediaan di toko saat klaim.

## Build lokal untuk pengujian
Linux, JDK 17+, zip, Android SDK Platform 34 dan Build Tools 34.0.0. Atur ANDROID_HOME ke direktori SDK lalu jalankan bash build.sh. Hasilnya freegames.apk. Skrip membuat kunci uji lokal di build/test.jks. Simpan kunci untuk memperbarui hasil build sendiri. APK yang dibuat dengan kunci berbeda memerlukan penghapusan instalasi sebelumnya. Gunakan kunci rilis sendiri untuk distribusi.

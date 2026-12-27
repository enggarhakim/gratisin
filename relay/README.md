# Memasang perantara Gratisin

Perantara ini menerima laporan dari aplikasi lalu membuat issue di GitHub, sehingga pengguna tidak perlu akun GitHub. Token GitHub disimpan di Google Apps Script, bukan di APK. Perantara juga dipakai untuk menerjemahkan deskripsi.

Tanpa perantara, aplikasi tetap berjalan: tombol kirim membuka formulir issue GitHub yang sudah terisi, dan terjemahan memakai MyMemory.

## 1. Buat token GitHub

1. Buka [Fine-grained tokens](https://github.com/settings/personal-access-tokens/new).
2. Di **Repository access**, pilih **Only select repositories**, lalu `freegames`.
3. Di **Permissions**, beri **Issues: Read and write**. Jangan tambahkan izin tulis lain.
4. Buat token dan salin. Catat tanggal kedaluwarsanya, karena laporan berhenti terkirim setelah itu.

## 2. Pasang skrip

1. Buka [script.google.com](https://script.google.com/) dan buat proyek baru.
2. Ganti isinya dengan `Code.gs`.
3. Buka **Project Settings**, lalu **Script Properties**. Tambahkan `GITHUB_TOKEN` berisi token tadi.
4. Jalankan fungsi `cekPemasangan` dan setujui izinnya. Log harus menampilkan `GitHub: 200`.
5. Pilih **Deploy**, **New deployment**, **Web app**. Isi **Execute as: Me** dan **Who has access: Anyone**.
6. Salin alamat yang berakhir dengan `/exec`.

## 3. Sambungkan ke aplikasi

Isi alamat itu di `src/Config.java`:

```java
static final String RELAY = "https://script.google.com/macros/s/.../exec";
```

Lalu build ulang APK.

Alamat ini bisa dibaca orang dari APK. Karena itu skrip membatasi 20 laporan dan 300 terjemahan baru per jam untuk semua pengguna. Kalau disalahgunakan, buat deployment baru dan hapus yang lama.

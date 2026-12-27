# Memasang perantara Gratisin

Perantara ini menerima laporan dari aplikasi lalu mengirimnya ke email pengembang. Perantara juga menerjemahkan deskripsi promo. Semuanya berjalan di akun Google Anda sendiri.

Tanpa perantara, aplikasi tetap berjalan: laporan disiapkan di aplikasi email pengguna, dan terjemahan memakai MyMemory.

## 1. Pasang skrip

1. Buka [script.google.com](https://script.google.com/) dengan akun yang menerima laporan, lalu buat proyek baru.
2. Ganti isinya dengan `Code.gs`, lalu simpan.
3. Pilih fungsi `cekPemasangan`, klik **Run**, dan setujui izinnya. Satu email percobaan akan masuk.
4. Pilih **Deploy**, **New deployment**, **Web app**. Isi **Execute as: Me** dan **Who has access: Anyone**.
5. Salin alamat yang berakhir dengan `/exec`.

## 2. Sambungkan ke aplikasi

Isi alamat itu di `src/Config.java`:

```java
static final String RELAY = "https://script.google.com/macros/s/.../exec";
```

Lalu build ulang APK.

Alamat ini bisa dibaca orang dari APK. Karena itu skrip hanya mengirim ke satu alamat tetap, dan membatasi 20 laporan serta 300 terjemahan baru per jam untuk semua pengguna. Kalau disalahgunakan, buat deployment baru dan hapus yang lama.

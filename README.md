# Tansy Barbershop – Sistem Informasi Manajemen & Kasir

Aplikasi desktop **Java Swing + MySQL/MariaDB** untuk Tansy Barbershop (Kuningan, Jawa Barat):
transaksi kasir, data barber & layanan, komisi, riwayat, laporan, dan rekap penggajian barber.

![Dashboard](docs/10-dashboard.png)

## 1. Kebutuhan

| Komponen | Versi |
|---|---|
| JDK | 17 atau lebih baru (diuji dengan JDK 21) |
| Database | MariaDB 10.x **atau** MySQL 8 |
| IDE (opsional) | NetBeans 12+ |

Driver JDBC MariaDB sudah ada di `lib/mariadb-java-client-2.7.6.jar`. Untuk MySQL lihat catatan MySQL 8 di bagian 7.

## 2. Menyiapkan database

1. Jalankan server MySQL/MariaDB.
2. **Buat user database** (disarankan, karena `root` pada instalasi Linux sering memakai autentikasi socket sehingga tidak bisa login lewat JDBC):
   ```sql
   CREATE USER 'tansy'@'localhost' IDENTIFIED BY 'GANTI_PASSWORD';
   GRANT ALL PRIVILEGES ON tansy_barbershop.* TO 'tansy'@'localhost';
   GRANT CREATE, DROP ON *.* TO 'tansy'@'localhost';   -- hanya bila ingin memakai tombol "Buat Database Baru"
   FLUSH PRIVILEGES;
   ```
   (Di XAMPP/Laragon/WAMP, user `root` tanpa password biasanya langsung bisa dipakai.)
3. Siapkan isi database, pilih **salah satu**:
   - **Lewat aplikasi (paling mudah):** jalankan aplikasi → dialog *Pengaturan Database* muncul bila koneksi gagal → isi host, port, user, password → klik **Buat Database Baru** (centang *Isi data contoh* bila ingin data uji) → **Simpan & Gunakan**.
   - **Lewat SQL manual:** import `database/schema.sql` (struktur + data awal), lalu opsional `database/sample_data.sql` (±257 transaksi contoh 35 hari terakhir).
     ```
     mysql -u tansy -p < database/schema.sql
     mysql -u tansy -p tansy_barbershop < database/sample_data.sql
     ```
     Peringatan: `schema.sql` **menghapus dan membuat ulang** database `tansy_barbershop`.

Pengaturan koneksi disimpan di `config/db.properties` (bisa diedit manual).

## 3. Menjalankan

**NetBeans:** *File → Open Project* → pilih folder `TansyBarbershop` → tekan **Run (F6)**. Main class: `tansy.Main`. Bila NetBeans meminta, biarkan ia membuat ulang `nbproject/build-impl.xml`.

**Tanpa NetBeans:**
- Linux/macOS: `./run.sh` (build otomatis bila belum ada)
- Windows: `run.bat`
- Build saja: `build.sh` / `build.bat`

## 4. Akun bawaan

| Peran | Username | Password |
|---|---|---|
| Owner (Tansy) | `tansy` | `tansy123` |
| Admin/Kasir (Azka) | `azka` | `azka123` |

**Segera ganti password** lewat menu Pengaturan setelah login pertama. Owner dapat mengelola akun di Pengaturan.

## 5. Fitur

**Admin (Kasir)** – Kasir (pilih beberapa layanan, tiap layanan punya barber sendiri; Cash/QRIS; simpan; struk), Riwayat transaksi (tanpa kolom komisi).

**Owner** – Dashboard pendapatan, kelola Barber, kelola Layanan, seluruh Riwayat (cari/filter, detail, batalkan transaksi), Laporan (omzet harian, per layanan, per barber, ekspor CSV), Komisi, Rekap Penggajian (buat rekap per periode, tandai dibayar, hapus rekap belum dibayar), Pengaturan (identitas toko & footer struk, persentase komisi, gambar QRIS, akun).

Data awal sesuai konsep: 3 barber (Fadil, Reki, Azka), 12 layanan dalam 4 kategori dengan harga seperti dokumen, komisi 40%, tanpa diskon dan tanpa penjualan produk.

## 6. Keputusan teknis (tidak ditentukan di konsep)

- Harga dan persentase komisi **disalin ke setiap item transaksi**; mengubah harga/persentase tidak mengubah transaksi lama. Server membaca ulang harga dari database saat menyimpan.
- Nomor struk: `TNS-yyyymmdd-NNN` (urut per hari, unik; penyimpanan diulang otomatis bila bentrok).
- Rekap penggajian mengunci item transaksi (`payroll_id`) sehingga tidak dibayar dua kali. Transaksi yang sudah masuk rekap tidak dapat dibatalkan.
- Barber/layanan yang sudah punya riwayat hanya bisa dinonaktifkan, tidak dihapus.
- Bukti QRIS wajib (tangkapan layar dipilih dari file atau ditempel dari clipboard) dan disalin ke `data/qris_proofs/`.
- Owner tidak memiliki menu Kasir (sesuai pembagian peran di konsep); Admin tidak melihat komisi.
- Password disimpan dengan hash PBKDF2.
- Tampilan memakai tema Swing buatan sendiri (bukan FlatLaf) karena library tambahan tidak bisa diunduh saat pembuatan.

## 7. Status pengujian (jujur)

**Sudah diuji** (MariaDB 10.11, JDK 21, Linux, layar virtual Xvfb):
- `test/tansy/DaoTest.java`: 76 pengecekan lapisan data (login, transaksi Cash/QRIS, snapshot harga, laporan, penggajian, integritas data, 6 penyimpanan paralel) → semua lulus.
- `test/tansy/UiSmokeTest.java`: mengklik kontrol UI sungguhan dan memotret semua halaman/dialog; tidak ada exception.
- Tangkapan layar ditinjau manual (`docs/`).

**Belum diuji:** dibuka di NetBeans asli (file proyek ditulis manual), Windows, printer fisik, MySQL 8 (hanya MariaDB), dan sentuhan layar/DPI tinggi.

Catatan MySQL 8: bila gagal login (`caching_sha2_password`), pilih jenis server *MySQL* di dialog koneksi dan taruh MySQL Connector/J di folder `lib/`; atau buat user dengan `mysql_native_password`.

## 8. Struktur folder

```
src/tansy/{db,model,dao,util,ui}   kode sumber
src/tansy/sql/                      SQL (juga dipakai tombol "Buat Database Baru")
database/                           salinan schema.sql & sample_data.sql
config/db.properties                koneksi database
data/qris_proofs/                   bukti QRIS (berisi 6 contoh)
lib/                                driver JDBC
test/tansy/                         DaoTest, UiSmokeTest
docs/                               tangkapan layar
```

Tes bersifat opsional: `DaoTest` dan `UiSmokeTest` memakai kredensial lingkungan pengembangan (user `tansy` / `tansy_pass`, database `tansy_test`) yang ditulis langsung di kodenya; ubah dulu bila ingin menjalankannya, dan jangan arahkan ke database yang berisi data asli.

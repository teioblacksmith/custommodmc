# Ekonomi Emerald (Fabric, Minecraft Java 1.21.1)

Mata uang: item Emerald vanilla.

> Status: kode ini belum di-compile atau dites di dalam game. Kalau build gagal,
> salin pesan errornya untuk diperbaiki.

## Fitur
- HUD kiri atas: satu ikon untuk setiap emerald di kantong (maks. 160 ikon, sisanya "+N lagi"),
  total, saldo bank, jumlah blok emerald, dan penanda +/- saat jumlahnya berubah.
  Tombol **H**: lengkap -> ringkas -> sembunyi.
- Bank aman dari kematian (emerald di kantong tetap jatuh saat mati).
- Toko berbentuk peti dan pembayaran antar pemain.

## Perintah
| Perintah | Fungsi |
|---|---|
| `/saldo` atau `/bank` | Lihat isi kantong dan bank |
| `/bank setor <jumlah>` / `/bank setor semua` | Simpan ke bank |
| `/bank tarik <jumlah>` | Ambil dari bank (maks. 2304 sekali tarik) |
| `/bayar <pemain> <jumlah>` | Bayar pemain lain dari kantong |
| `/toko` | Buka toko (bisa dari mana saja) |
| `/toko muatulang` | Muat ulang harga (operator) |

Harga diatur di `config/ekonomiemerald-toko.json` (dibuat saat game pertama dijalankan).
`jumlah` = isi satu paket, `beli`/`jual` = harga emerald per paket, 0 = tidak tersedia.

## Cara mendapatkan file .jar

### A. Lewat GitHub (tanpa memasang alat apa pun)
1. Buat akun dan repository baru di github.com.
2. Ekstrak zip, lalu upload **isi** folder `ekonomi-emerald` (termasuk folder `.github`).
   `build.gradle` harus berada di halaman utama repository.
3. Buka tab **Actions**, tunggu "Build mod" selesai (centang hijau).
4. Klik hasil build itu, unduh **ekonomi-emerald-jar**, lalu ekstrak.

### B. Di komputer sendiri
1. Pasang JDK 21.
2. Buka terminal di folder `ekonomi-emerald`.
3. Windows: `gradlew.bat build` — Mac/Linux: `bash gradlew build`
4. Hasilnya di `build/libs/`.

Pakai file `ekonomi-emerald-1.0.0.jar` (bukan yang berakhiran `-sources`).

## Memasang
1. Pasang Fabric Loader untuk Minecraft **1.21.1** (fabricmc.net).
2. Masukkan ke folder `mods`: Fabric API untuk 1.21.1 dan `ekonomi-emerald-1.0.0.jar`.
3. Jalankan profil Fabric.

Multiplayer: server wajib memasang mod ini. Pemain tanpa mod tetap bisa memakai perintah
dan toko, tetapi tidak melihat HUD.

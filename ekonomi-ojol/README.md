# Ekonomi Emerald + Ojol (NeoForge 1.21.1, v2.3.0)

Butuh: NeoForge 21.1.229 ke atas, Mobile Networks 4.5.1 NeoForge (dan Simple Voice Chat).
Opsional: Immersive Vehicles 24.0.0 + content pack, Easy NPC (tanpa itu penumpang berupa villager).
Hapus jar ekonomi-emerald versi Fabric dari folder mods.

## Build lewat GitHub (repo custommodmc)
1. Extract zip ini.
2. Di repo: Add file > Upload files, seret folder `ekonomi-ojol`, lalu Commit changes.
3. Buka `.github/workflows/build.yml`, klik ikon pensil, ganti semua `ekonomi-emerald` menjadi
   `ekonomi-ojol`, lalu Commit changes.
4. Tab Actions > tunggu centang hijau > unduh di bagian Artifacts > Extract.
5. Masukkan `ekonomi-ojol-2.3.0.jar` ke folder mods, dan hapus jar lama.

Kalau silang merah: klik build-nya, buka langkah yang merah, salin baris yang ada tulisan `error`.

## Main Ojol
- HP > aplikasi Ojol.
- Penumpang: tekan Pesan Ojol, tunggu sampai driver sampai.
- Pengemudi: Mulai Cari Order > Terima > ikuti panah dan tiang cahaya > klik kanan penumpang >
  naik kendaraan di dekatnya > antar > berhenti di tujuan. Upah 5-15 emerald.
- Penumpang hanya muncul di atas smooth stone slab (trotoar), tujuannya di atas stone bricks (jalan).
  Harus terbuka ke langit dan beda tingginya tidak lebih dari 8 blok.
- Skin penumpang diambil dari akun pemain asli (butuh internet). Daftar username ada di
  `config/ekonomiemerald-skin.txt`. Perintah: `/ojol skin`, `/ojol skin tambah <username>`,
  `/ojol skin muatulang`. Kalau offline, dipakai skin bawaan Easy NPC.
- Kalau duduknya masih kurang pas: `/ojol duduk -0.6` (makin kecil angkanya makin rendah, bawaan -0.4).
- Kendaraan harus punya kursi penumpang kosong (selain kursi kemudi).

## Perintah ekonomi
/saldo, /bank setor <jumlah|semua>, /bank tarik <jumlah>, /bayar <pemain> <jumlah>, /toko
Tombol HUD: H ganti mode, panah atas/bawah geser, panah kiri/kanan ukuran.

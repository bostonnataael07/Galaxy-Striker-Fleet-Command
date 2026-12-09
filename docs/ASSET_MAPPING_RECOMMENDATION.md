# ASSET MAPPING RECOMMENDATION (Fase 5)

> **STATUS: REKOMENDASI SAJA — BELUM DISETUJUI dan BELUM DITERAPKAN ke game.**
> HUD dan Fleet Command Center masih memakai kode teks (SM / EC / RM / WC) dan skin kapal yang sudah dipakai sejak Fase 4.
> Pratinjau lengkap berupa gambar: `RESOURCE_ICON_PREVIEW.png` (50 ikon + 4 resource utama) dan `SHIP_SKIN_PREVIEW.png` (semua kapal pemain, armada, boss, musuh).
> Semua gambar berasal dari aset yang sudah ada di proyek (`src/resources/images/items` dan `.../ships`); tidak ada ikon pengganti buatan baru.

## A. Ikon resource (4 resource utama)

| Resource | Pilihan utama | Cadangan 1 | Cadangan 2 | Alasan |
|---|---|---|---|---|
| Scrap Metal | <img src="preview_assets/icon_r1c01.png" width="72"> `icon_r1c01` | <img src="preview_assets/icon_r1c05.png" width="48"> `icon_r1c05` | <img src="preview_assets/icon_r1c04.png" width="48"> `icon_r1c04` | Lempeng logam abu-abu paling jelas terbaca sebagai besi tua / logam bekas. |
| Energy Core | <img src="preview_assets/icon_r5c05.png" width="72"> `icon_r5c05` | <img src="preview_assets/icon_r4c06.png" width="48"> `icon_r4c06` | <img src="preview_assets/icon_r4c03.png" width="48"> `icon_r4c03` | Kubus biru bercahaya terbaca sebagai inti energi dan serasi dengan palet cyan Galaxy Striker. |
| Repair Module | <img src="preview_assets/icon_r5c02.png" width="72"> `icon_r5c02` | <img src="preview_assets/icon_r2c07.png" width="48"> `icon_r2c07` | <img src="preview_assets/icon_r2c08.png" width="48"> `icon_r2c08` | Kotak perkakas kuning langsung terbaca sebagai perbaikan. |
| Weapon Chip | <img src="preview_assets/icon_r5c01.png" width="72"> `icon_r5c01` | <img src="preview_assets/icon_r5c04.png" width="48"> `icon_r5c04` | <img src="preview_assets/icon_r5c07.png" width="48"> `icon_r5c07` | Modul sirkuit ungu-oranye terbaca sebagai chip/teknologi dan unik (ungu = kelangkaan). |

Ikon bertanda `?` di galeri pratinjau (`icon_r2c01`, `icon_r2c03`, `icon_r2c04`, `icon_r3c07`, `icon_r4c04`, `icon_r5c04`) **belum teridentifikasi pasti** fungsinya; tidak dipakai sebagai pilihan utama.
Deskripsi singkat tiap ikon ada di galeri `RESOURCE_ICON_PREVIEW.png` — itu hanya label deskriptif visual, bukan klaim fungsi di game.

## B. Skin kapal

| Aset | Gambar | Berkas | Rekomendasi fungsi (belum final) |
|---|---|---|---|
| Kapal pemain (saat ini) | <img src="preview_assets/player_player_ship.png" width="90"> | `player/player_ship.png` | Tetap skin pemain default. |
| Alternatif pemain | <img src="preview_assets/player_alt_white_blue.png" width="90"> | `player/alt_white_blue.png` | Skin alternatif pemain (hangar). |
| Alternatif pemain (besar) | <img src="preview_assets/player_alt_silver_cyan.png" width="90"> | `player/alt_silver_cyan.png` | Skin alternatif / tampilan tier Ultimate. |
| Fighter Wingman (saat ini) | <img src="preview_assets/fleet_fighter_wingman.png" width="90"> | `fleet/fighter_wingman.png` | Armada pendukung: serangan cepat. |
| Guardian Ship (saat ini) | <img src="preview_assets/fleet_guardian_ship.png" width="90"> | `fleet/guardian_ship.png` | Armada pendukung: lambung berat, pelindung. |
| Bomber Support (saat ini) | <img src="preview_assets/fleet_bomber_support.png" width="90"> | `fleet/bomber_support.png` | Armada pendukung: serangan berat. |
| Clone Ship (saat ini) | <img src="preview_assets/fleet_clone_ship.png" width="90"> | `fleet/clone_ship.png` | Armada khusus: meniru senjata pemain. |
| Squadron member | <img src="preview_assets/fleet_squadron_member.png" width="90"> | `fleet/squadron_member.png` | Satu drone skuadron (mirip Clone Ship; kandidat untuk Squadron atau Clone). |
| Squadron Support (saat ini) | <img src="preview_assets/fleet_squadron_support.png" width="90"> | `fleet/squadron_support.png` | Armada khusus: formasi 3 kapal. |

Boss (merah The Destroyer, ungu Galactic Overlord, alternatif kepiting Overlord yang tidak dipakai) dan enam musuh reguler tampil di `SHIP_SKIN_PREVIEW.png`.
Pemetaan skin yang dipakai game saat ini **tidak diubah** di Fase 5.

## C. Cara mengubah pemetaan nanti
- Resource: ikon dimuat lewat `AssetLoader` kategori `items`; mengganti pilihan cukup mengubah satu nama berkas per resource (pada saat disetujui).
- Kapal: nama berkas ada di `ShipType.getSprite()` (armada) dan `Enemy`/`Boss` (musuh); tidak ada pemetaan tersembunyi.

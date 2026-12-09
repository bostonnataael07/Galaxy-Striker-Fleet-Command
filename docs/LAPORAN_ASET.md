# Laporan Pemetaan Aset - Galaxy Striker

Sumber: `aset_gambar_game.zip` (28 PNG). File asli **tidak diubah**; salinan utuh ada di `asset_source/`.
Hasil olahan: `src/resources/images/<kategori>/` (155 file; daftar lengkap di `docs/asset_manifest.csv`).
Skrip yang menghasilkannya: `tools/process_assets.py` (bisa dijalankan ulang; urutan nomor = urutan alfabet nama file).

## 1. Temuan teknis
- Semua PNG berformat **palette (mode P)**. Hanya 3 atlas (#0, #6, #9) yang benar-benar transparan; 11 gambar lain (kapal & efek) memiliki latar **putih, abu, atau kotak-kotak yang ikut tergambar** (bukan transparansi asli). Latar tersebut dihapus otomatis (flood-fill dari tepi) dan hasilnya sudah diperiksa visual.
- Tiga atlas (#0, #6, #9) adalah **sprite sheet tak-bergrid** (objek berserakan). Dipotong per objek dengan deteksi komponen, bukan grid seragam.
- #2 (ikon item) dan #4 (ikon senjata) bergrid seragam -> dipotong per sel.
- #12 dan #24 adalah sprite sheet animasi (4x4 dan 5x4); sudah dibuat transparan tetapi belum dipakai animasi.
- Background beresolusi besar (#14 = 5120x2160, 5 MB; #20 = 3700x1684) diperkecil ke maks. 1920 px dan disimpan JPEG agar RAM/JAR tidak membengkak.
- **Gaya visual tidak seragam**: atlas pixel-art (#0/#6/#9) vs ilustrasi bersih (#15, #17, #27) vs render 3D (#26). Untuk gameplay dipakai atlas pixel-art agar konsisten; ilustrasi hi-res dipakai untuk armada/boss tertentu dan hanya muncul pada ukuran kecil.
- **Duplikat/fungsi serupa**: #0, #6, #9 berisi kapal pemain/musuh yang sama dalam tiga susunan (varian resolusi/komposisi); satu set dipakai (utama #9, tambahan dari #6), sisanya dibiarkan sebagai cadangan. #17, #27, #15 sama-sama kapal biru -> dijadikan kandidat alternatif.

## 2. Tabel pemetaan (28 file)
| # | File asli | Ukuran | Berat | Isi | Dipetakan ke | Status |
|---|---|---|---|---|---|---|
| 0 | `080f60de-411…` | 1536x1024 | 581 KB | Atlas sprite A (1536x1024, transparan) | Cadangan; sumber UI tombol/bar, kapal kecil | Sebagian dipotong (squadron_support, bar HUD) |
| 1 | `0VCqr2xpEVrd…` | 512x512 | 73 KB | Efek: bola perisai heksagon | effects/shield_sphere | Siap (alpha dibuat dari kecerahan) |
| 2 | `0ZlbanIMLDJM…` | 752x501 | 161 KB | Ikon resource & material 10x5 (50 ikon) | items/icon_rXcYY | Siap; pemetaan 4 resource perlu konfirmasi |
| 3 | `0a2hcfT06IMo…` | 1024x576 | 188 KB | Background nebula + planet ungu | backgrounds/wave_15_purple_nebula | Siap |
| 4 | `1EiDVGE1-t1U…` | 1920x1000 | 509 KB | Ikon senjata/modul 6x3 (18 ikon) | weapons/icon_rXcY | Siap; untuk panel upgrade |
| 5 | `3xI_OSRr23g3…` | 1200x675 | 108 KB | Efek sinar laser biru lebar (latar tidak transparan) | - | Belum dipakai: latar ikut; perlu versi transparan |
| 6 | `423ec30c-56f…` | 1536x1024 | 622 KB | Atlas sprite B (1536x1024, transparan) - paling lengkap | enemies/*, bosses/alt, fleet/clone, ui/banner_victory | Siap (dipotong) |
| 7 | `5F5GFUlznGHd…` | 1280x720 | 150 KB | Sprite sheet kapal 3 warna x 4 frame + efek (latar gelap) | - | Ditahan: animasi frame perlu pemetaan, latar tidak transparan |
| 8 | `62mLDfgodTEa…` | 900x900 | 98 KB | Kapal biru berat gaya pixel (latar putih) | fleet/guardian_ship | Siap (latar dihapus otomatis) |
| 9 | `6c052318-2aa…` | 1536x1024 | 541 KB | Atlas sprite C (1536x1024, transparan) - utama | player, enemies, boss Destroyer, weapons, effects, items, ui | Siap (dipotong) |
| 10 | `RVlHkUpRXzK2…` | 1024x500 | 103 KB | Mockup/screenshot adegan gameplay | - | Referensi tata letak; tidak dipakai di game |
| 11 | `SuCIbWX8EMRt…` | 900x754 | 90 KB | Kapal sayap biru gelap (kotak-kotak palsu terbakar di gambar) | fleet/bomber_support | Siap (latar dihapus otomatis) |
| 12 | `VFQkRfLDLl0l…` | 1005x1005 | 167 KB | Sprite sheet ledakan ungu 4x4 (latar kotak-kotak terbakar) | effects/boss_blast_sheet | Perlu penyesuaian: kontras rendah |
| 13 | `WWNMWrAB26ou…` | 1714x964 | 384 KB | Background bangkai kapal & asteroid gelap | backgrounds/wave_13_14_wreck (+ Game Over) | Siap |
| 14 | `X_fD0YtGfGYa…` | 5120x2160 | 5180 KB | Background nebula + asteroid (5120x2160, 5 MB) | backgrounds/wave_04_06_nebula | Siap (diperkecil ke 1920px) |
| 15 | `YT69qLZFvR_s…` | 445x484 | 50 KB | Kapal tempur cyan-biru (latar putih) | fleet/fighter_wingman | Siap (latar dihapus otomatis) |
| 16 | `cC37Ex1dY576…` | 2048x1463 | 311 KB | Efek kubah perisai biru (latar gelap) | effects/shield_dome | Siap (alpha dari kecerahan) |
| 17 | `kAPK56O6Fmtt…` | 451x459 | 33 KB | Kapal putih-biru bermesin ganda (latar abu gelap) | player/alt_white_blue | Siap; kandidat skin/hangar |
| 18 | `m3mtRoLea9ng…` | 665x665 | 111 KB | Boss kepiting hitam-merah, 8 kaki (latar abu terang) | bosses/galactic_overlord_alt_crab | Disimpan sebagai ASET ALTERNATIF (keputusan pengguna); tidak dipakai di gameplay |
| 19 | `nAMDqStu4Peh…` | 2048x1090 | 342 KB | Background biru bintang + asteroid | backgrounds/wave_01_03_blue_field | Siap |
| 20 | `nOHEndM8AjC5…` | 3700x1684 | 1882 KB | Background asteroid hijau-oranye (3700px, 1.8 MB) | backgrounds/wave_11_12_green_asteroids | Siap (diperkecil) |
| 21 | `rFXiM3U1Evrp…` | 1344x768 | 510 KB | Background planet bercincin + nebula | backgrounds/victory_ringed_planet | Siap |
| 22 | `tw-pDhJp0DxL…` | 2184x1224 | 1021 KB | Background planet alien (lanskap) | backgrounds/menu_alien_planet | Siap - dipakai Main Menu |
| 23 | `wmfJvrUOZX_F…` | 1920x1080 | 556 KB | Background asteroid terbakar kuning | backgrounds/wave_10_burning_asteroid | Siap |
| 24 | `xMaC1XT9AC86…` | 1800x1200 | 161 KB | Sprite sheet ledakan cyan 5x4 (latar gelap) | effects/cyan_blast_sheet | Perlu penyesuaian: frame tak seragam |
| 25 | `xZ118U_f0I12…` | 1920x1080 | 808 KB | Background awan biru + medan asteroid | backgrounds/wave_07_09_cloud | Siap |
| 26 | `ybp4hz8PDomp…` | 794x446 | 182 KB | Sheet 'Ships & Missiles/Bombs' 5 faksi warna (latar gelap + judul) | - | Ditahan: gaya render berbeda dari atlas pixel; kandidat varian musuh |
| 27 | `z0sRzs-jVw3r…` | 1024x1024 | 276 KB | Kapal perak-cyan besar (latar putih) | player/alt_silver_cyan | Siap; kandidat tier Ultimate |

## 3. Pemetaan karakter (keputusan sementara - mohon dikonfirmasi)
| Peran di game | Sprite | Sumber |
|---|---|---|
| Pesawat pemain (biru-putih) | `player/player_ship` | atlas #9 |
| Scout Fighter | `enemies/scout_fighter` (merah kecil) | atlas #6 |
| Interceptor | `enemies/interceptor` (kuning kecil, cepat) | atlas #6 |
| Heavy Cruiser | `enemies/heavy_cruiser` (merah besar berarmor) | atlas #9 |
| Bomber | `enemies/bomber` (kuning-oranye besar) | atlas #9 |
| Phantom | `enemies/phantom` (ungu berkristal) | atlas #9 |
| Elite Guardian | `enemies/elite_guardian` (hitam-merah bertanduk) | atlas #6 |
| Boss 1 - The Destroyer | `bosses/the_destroyer` | atlas #9 |
| Boss final - Galactic Overlord | `bosses/galactic_overlord` (ungu pixel-art, atlas #6, KEPUTUSAN PENGGUNA); alternatif `bosses/galactic_overlord_alt_crab` (kepiting #18, tidak dihapus) | atlas #6 / #18 |
| Fighter Wingman | `fleet/fighter_wingman` | #15 |
| Guardian Ship | `fleet/guardian_ship` | #8 |
| Bomber Support | `fleet/bomber_support` | #11 |
| Clone Ship | `fleet/clone_ship` (kembaran kapal pemain) | atlas #6 |
| Squadron Support | `fleet/squadron_support` (tiga kapal kecil) | atlas #0 |
| Resource: Scrap Metal / Energy Core / Repair Module / Weapon Chip | **belum dipilih** - 50 ikon tersedia (`items/icon_r*`) | #2 |

## 4. Yang BELUM ada di ZIP (placeholder Java2D dipakai)
- **Logo Galaxy Striker** (tidak ada file logo) -> logo digambar dengan teks Java2D bercahaya.
- **Interior hanggar** -> Preparation Room memakai background angkasa + landasan hologram Java2D.
- **Tombol menu bertulisan Continue / Credits** -> atlas hanya memuat PLAY, SETTINGS, LEADERBOARD, EXIT dengan teks terbakar dan resolusi kecil (~150x30 px); semua tombol digambar Java2D bergaya sama.
- Cutscene intro/boss/ending, animasi frame kapal, dan ikon untuk 4 resource utama bernama (hanya ikon material umum).
- Musik dan efek suara (folder `sounds` masih kosong).

## 5. Status integrasi (Fase 1)
| Bagian | Aset | Status |
|---|---|---|
| Main Menu | background #22, kapal pemain, perisai #1, 4 musuh dekoratif | **Terintegrasi & teruji** |
| Player Setup | background #14 | **Terintegrasi** |
| Difficulty | background #25 | **Terintegrasi** |
| Preparation Room | background #19, kapal pemain, perisai, 5 ikon armada | **Terintegrasi** |
| Settings / Credits | background #22 / #21 | **Terintegrasi** |
| Semua sprite lain (musuh, boss, peluru, ledakan, item, UI HUD) | sudah dipotong & dimuat lewat `AssetLoader` | **Siap, belum dipakai** (dipakai mulai Fase 2-8) |

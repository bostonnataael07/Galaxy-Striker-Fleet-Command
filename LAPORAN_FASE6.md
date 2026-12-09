# LAPORAN FASE 6 — Galaxy Striker: Fleet Command (v0.6.0)

Fase 6 adalah kelanjutan langsung dari Fase 5 (bukan patch terpisah): struktur paket (`main, game, objects, fleet, combat, systems, ui, database, utils`) dan semua fitur lama dipertahankan.

## 1. Ringkasan perubahan
1. **Balancing tempur**: damage armada naik, kepadatan wave dan damage musuh turun (bagian 3).
2. **Ekonomi**: drop dan bonus naik, beberapa harga turun (bagian 4, detail `docs/EKONOMI_FASE6.md`).
3. **Ikon resource asli** di HUD, Fleet Command Center, panel reward/loot, panel biaya, dengan nama di samping ikon (bagian 5).
4. **Foto profil** (bagian 6).
5. **Clone Ship**: level senjata selalu sama dengan senjata pemain (bagian 7).
6. **Squadron Support**: repair dihapus, menjadi pembom Area Bombardment (bagian 8).
7. Versi game `v0.6.0 - Fase 6`.

## 2. Bug yang ditemukan dan diperbaiki
- Berkas parsial Fase 6 di ZIP tidak dapat dikompilasi (`ResourceType.getIconName/nameKey`, `FleetCombat.detonate` belum ada) — dilengkapi.
- Tab kapal Fleet Command: baris reinforcement menimpa teks "Posisi tempur" (bug lama) — tata letak diperbaiki.
- Panel wave-clear: teks lore menimpa tombol "berikutnya" — blok digeser, tinggi panel 612.
- Tiap musuh hanya bisa menjatuhkan satu jenis resource, sehingga resource langka saling menyingkirkan — diganti lemparan terpisah per resource.
- Clone Ship memakai satu damage untuk semua peluru dan punya level senjata sendiri — kini mengikuti pemain.
- Selama pengujian ditemukan dan diperbaiki 3 kegagalan tes milik saya sendiri (posisi musuh karena antrean spawn, kredit damage bom, simulasi repair terlalu keras) dan `Phase5Test` disesuaikan dengan API baru.

## 3. Balancing damage dan jumlah musuh
- Damage dasar: Wingman 11, Guardian 10, Bomber Support 46, Clone 10, Squadron 22; pertumbuhan per level Wingman 0,18, Guardian 0,12, Bomber 0,20.
- DPS (tools/FleetDps): Wingman Lv1 36,7 → Lv5 232; Bomber Lv1 30,7 → Lv5 291; Guardian 15 → 148; Clone mengikuti tier pemain; Squadron 8,5 per target per bom → 81 (area).
- Musuh: pertambahan damage per wave 0,09 → 0,065; fire-rate 0,07 → 0,055; damage Bomber 25 (kontak)/30 (peluru), Phantom 20/15, Heavy 28/14, Elite 36/16, Destroyer 40/16. Wave 6 dan 9 dirampingkan; wave 11–14 kepadatan 22→18 dan 44→30; bonus HP boss Hard 1,5 → 1,35.
- Musuh tetap berbeda karakter dan boss tetap meningkat (Destroyer wave 10, Overlord wave 15).
- Simulasi bot (`docs/hasil_simulasi_pertempuran_fase6.txt`): Easy skill 0,9 menang (wave 15); Easy skill 0,6 gugur di wave 15; Easy skill 0,4 menang; Hard skill 0,9 gugur di wave 10, skill 0,6 di wave 11, skill 0,4 di wave 15. **Hasil bot sangat bervariasi dan tidak bisa membaca pola boss — bukan prediksi pemain manusia.** Hard di sekitar boss wave 10 mungkin masih berat; perlu uji main Anda.

## 4. Ekonomi
Ringkasan: pembelian gagal pada skenario boss turun 10→3 (Easy) dan 15→3 (Hard); skenario sering-rusak 5→0. Weapon Chip tetap sumber daya yang paling membatasi. Tabel drop, bonus, harga lengkap: `docs/EKONOMI_FASE6.md`.

## 5. Ikon resource
Scrap Metal `icon_r1c01`, Energy Core `icon_r5c05`, Repair Module `icon_r5c02`, Weapon Chip `icon_r5c01` (pemetaan di `ResourceType`, gambar lewat `ui/ResourceIcons`). Dipakai di: panel resource HUD (ikon + nama + jumlah), biaya skill, toast pickup, drop di arena (ikon dengan "+N"), header dan biaya Fleet Command Center, saldo Preparation, panel reward wave-clear. Bila ikon tidak ditemukan, dipakai placeholder Java2D (bukan crash). Nama diterjemahkan ID/EN lewat kunci `res.*`.

## 6. Foto profil
Layar `AvatarScreen` dibuka dari tombol "FOTO PROFIL" di Profil. Memilih berkas lokal (PNG/JPG/JPEG) lewat JFileChooser; validasi ekstensi, ukuran maks 5 MB, isi berkas benar-benar PNG/JPEG (bukan sekadar nama), dimensi 32–8192 px; di-crop tengah menjadi 256×256; pratinjau sebelum disimpan; tombol reset ke default; bingkai lingkaran futuristik (`AvatarView`). Disimpan sebagai `avatar.png` di samping berkas profil (salinan, sehingga tetap ada bila berkas sumber dipindah). Tanpa upload ke mana pun. Profil lama tanpa kunci `avatar` dimuat sebagai "belum ada foto" (default). Menghapus profil ikut menghapus foto.
Batas: foto baru tampil di layar Profil (belum di menu utama/Preparation); dialog pemilih berkas belum dicoba di jendela asli, hanya logikanya yang diuji.

## 7. Clone Ship
Level senjata Clone = tier senjata pemain (1–4, termasuk Overcharge), diterapkan seketika; pola, jumlah peluru, damage per peluru dan armor-pierce disalin dari tier itu. Identitasnya tetap: tembakan "gema" tertunda, peluru ungu `FLEET_MIRROR`, HP/armor sendiri. Tidak ada tombol upgrade senjata Clone (status SYNCED). Sinkronisasi lewat `FleetManager.syncPlayerWeapon`, `GameSession.setWeaponTier/restoreCheckpoint/fromCampaign`. Diuji: level minimum, tengah, maksimum, setelah upgrade, setelah reinforcement (level dan EXP tetap), save/load, save lama.

## 8. Squadron Support
Tidak lagi memperbaiki. Menjatuhkan bom Area Bombardment: radius (78+7·level)×min(1,25, kekuatan khusus), damage = damage kapal×(1+0,14·level), interval 2,6 s×0,94^level, jumlah bom 1/1/2/2/3 menurut level senjata. Mengenai semua musuh dalam radius (damage turun 100%→70% ke tepi), nol di luar radius; ada bayangan target, bom jatuh 0,55 s, ledakan visual dan suara baru (`FLEET_BOMB_LAUNCH/BLAST`; suara sintetis belum didengar). Beda dengan Bomber Support yang menembakkan rudal satu target. Panel Fleet Command menampilkan radius.

## 9. Credits (prioritas rendah, tidak diubah)
Perlu dirapikan nanti: tambahkan Fase 6 (ikon resource, foto profil) di daftar fitur, dan pastikan daftar lisensi aset/audio sama dengan `docs/AUDIO_LISENSI.md` dan `asset_manifest.csv`.

## 10. Pengujian
- `test/phase6/Phase6Test.java`: 29 tes (Clone, Squadron, damage dan kepadatan, drop/pity/reward/harga/ketercukupan, ikon, foto profil, bahasa).
- Hasil terakhir: **150 lulus, 0 gagal**.
- **Batas jujur:** sandbox hanya JDK 21 (dikompilasi `javac --release 17`), tanpa Ant/NetBeans dan tanpa JUnit 5 asli; tes dijalankan dengan stub JUnit buatan sendiri (`tools/junitstub`) dan runner. Clean and Build NetBeans dengan JDK 17 asli dan JUnit 5 asli **belum pernah dijalankan** — mohon dicoba di komputer Anda. Audio tidak dapat diuji (tanpa perangkat suara). Screenshot di `docs/screenshots_fase6/` dibuat dari kode akhir.

## 11. Petunjuk NetBeans
1. Ekstrak ZIP. 2. File → Open Project → pilih folder `GalaxyStriker`. 3. Project Properties → Libraries: Java Platform JDK 17; Test Libraries: tambahkan JUnit 5 (jupiter api + engine) bila belum. 4. Clean and Build, lalu Run (kelas utama `main.Main`). 5. Test: klik kanan project → Test. Bila Clean and Build gagal, kirimkan pesan error-nya.
MySQL bersifat opsional; tanpa database, game memakai penyimpanan lokal.

## 12. Roadmap
Lihat `ROADMAP_PROYEK.md` (jawaban A–E).

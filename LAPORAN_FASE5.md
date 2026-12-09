# GALAXY STRIKER — Laporan Fase 5
Armada tempur, upgrade senjata, ekonomi, lore novel, pratinjau aset. Fondasi: ZIP Fase 4 (fitur Fase 4 dipertahankan; data Fase 4 tetap dapat dimuat).

## 1. Bug armada "mengikuti tanpa menembak" — temuan jujur
- Saya **tidak berhasil mereproduksi** kondisi "tidak menembak sama sekali" pada kode Fase 4: dalam tes headless (boss wave 10, 18 detik, pemain bergerak, keempat perintah armada) kelima tipe kapal menembak (Wingman 53, Guardian 27, Bomber 11, Clone 42, Squadron 60 peluru) dan memberi damage ke boss.
- Penyebab yang paling mungkin (dugaan, bukan bukti): (a) peluru Guardian hanya 3 damage — nyaris tak berefek ke musuh berarmor, (b) semua kapal memakai sprite peluru yang sama sehingga sulit dibedakan dan Bomber hanya menembak ±1 kali/1,5 detik, (c) armada memang berhenti menembak bila tak ada target yang bisa dibidik (musuh yang masih masuk arena) atau saat pemain mati/respawn.
- Perbaikan: setiap tipe punya senjata, peluru, pola dan kilatan moncong sendiri (`WeaponProfile`, `Projectile.FLEET_*`); damage dasar Guardian 3→7, Wingman 8→9, Bomber 30→36, Clone 10→11, Squadron 18→11 (dengan 2–4 peluru/salvo); tembus armor sehingga tak ada senjata yang useless; riwayat tembakan/damage per kapal dihitung (`FleetShip.getTotalShots/getTotalDamage`) dan ditampilkan di Fleet Command Center sehingga pemain dapat memeriksa sendiri.
- Tes pembuktian: `Phase5Test.everyFleetShipTypeShootsAndDamagesEnemiesWhilePlayerMoves` (semua perintah × semua tipe × boss), `fleetKeepsFiringAfterSwitchingTargets...`, `noFleetShipWeaponIsUselessAgainstArmor`, `fleetTypesKeepDistinctWeaponCharacter`.

## 2. Perubahan lain Fase 5
1. **Upgrade senjata** (level 1–5 per kapal, per karakter) — `docs/UPGRADE_SENJATA_FASE5.md`. Tanpa cooldown, tersimpan, efek nyata di pertempuran, tampil sebelum/sesudah.
2. **Fleet Command Center**: tab KAPAL / SENJATA; tab SENJATA menampilkan panel besar Sekarang vs Level Berikut, biaya, syarat level, riwayat tembakan; tombol UPGRADE SENJATA. Tata letak diperbaiki pada pemeriksaan akhir (teks tumpang tindih; label tombol kini mengecil otomatis agar muat).
3. **Ekonomi** — `docs/EKONOMI_FASE5.md` + `docs/hasil_simulasi_ekonomi.txt`.
4. **Lore novel** (ID/EN, tanpa "Bab 1/2/3", 17 paragraf mengalir + adegan unlock tiap kapal + latar boss) — `docs/LORE_FASE5_ID.md`, `docs/LORE_FASE5_EN.md` (teks yang sama dengan yang tampil di Field Manual).
5. **Pratinjau aset** — `docs/RESOURCE_ICON_PREVIEW.png`, `docs/SHIP_SKIN_PREVIEW.png`, `docs/ASSET_MAPPING_RECOMMENDATION.md`. Hanya rekomendasi; **pemetaan belum diterapkan** dan menunggu persetujuan Anda.
6. Dipertahankan: semua skill tanpa cooldown, shield tidak pulih otomatis, Emergency Shield tidak mengisi bar, Reinforcement tanpa cooldown dengan biaya naik per level, rekrutmen bertahap, EXP/level (tes Fase 4 tetap lulus).

## 3. Pengujian
Metode: kompilasi `javac --release 17` dan tes dijalankan lewat **runner/stub JUnit buatan sendiri** (`tools/junitstub`) karena JUnit 5 tidak tersedia di sandbox dan tidak ada akses unduh. Tes memakai API `org.junit.jupiter.api` standar; belum saya buktikan berjalan di JUnit 5 asli. Sandbox memakai JDK 21 (bukan JDK 17 persis) dan tidak memiliki Ant, jadi **Clean and Build Ant/NetBeans belum dijalankan** — hanya kompilasi `--release 17`.
Hasil: **121 tes lulus, 0 gagal** (Fase 5: 21 tes di `test/phase5/Phase5Test`; sisanya Fase 1–4). Cakupan Fase 5: armada menembak/damage (tiap tipe, tiap perintah, vs boss, saat pemain bergerak), upgrade mengubah statistik dan serangan nyata, biaya tepat, syarat level, tanpa cooldown, simpan/muat + kampanye + data Fase 4, listener simpan Fleet Command, reward/ekonomi dan pembelian ditolak saat kurang resource, lore tanpa bab bernomor dan memuat adegan unlock tiap kapal (ID/EN), kunci bahasa ID = EN.
Screenshot (headless): `screenshots_fase5_id.png`, `screenshots_fase5_en.png`.

## 4. Keterbatasan
- Audio tidak pernah didengar (sandbox tanpa perangkat audio).
- Seluruh balancing (pertempuran maupun ekonomi) berbasis simulasi bot/kebijakan, bukan pemain manusia; Hard di wave akhir bisa ketat (lihat EKONOMI_FASE5).
- Ikon resource dan skin kapal belum dipetakan final; HUD masih teks SM/EC/RM/WC.
- Tidak ada UI scale / pemetaan ulang tombol di Settings.
- Sebagian teks pratinjau ikon bertanda `?` karena fungsi gambar tidak pasti.

## 5. Membuka dan menjalankan di NetBeans
1. Ekstrak ZIP, **File → Open Project** pilih folder `GalaxyStriker`.
2. Project Properties → Libraries: Java Platform **JDK 17**.
3. **Clean and Build** (Shift+F11), lalu **Run** (F6). Main class sudah diset di `nbproject/project.properties`.
4. Tes: tambahkan library **JUnit 5** di Test Libraries, klik kanan proyek → **Test** (Alt+F6). Alternatif tanpa JUnit: `tools/junitstub` berisi runner sederhana (`Runner <kelas tes>`).
5. Data pemain tersimpan di `~/.galaxystriker` (profil + kampanye); hapus folder itu untuk mulai dari nol.

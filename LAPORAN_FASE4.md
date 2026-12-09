# GALAXY STRIKER — Laporan Fase 4 (Boss System + Tambahan Spesifikasi)

Build: JDK 17, Swing/Java2D, NetBeans/Ant. Semua perubahan ini digabung dengan implementasi Boss System sesuai instruksi (bukan revisi terpisah).

## 1. Perubahan
1. **Kesulitan musuh** – damage peluru & tabrakan naik di seluruh enam tipe; damage naik +9%/wave dan laju tembak +7%/wave (wave 9 = +72% damage, +56% laju tembak); Scout menembak lebih sering; jumlah musuh wave 1–9 ditambah (wave 1: 10, wave 9: 28). Setiap tipe tetap punya pola unik, bukan hanya HP.
2. **Progres armada** – kapal pendukung terbuka bertahap (Wingman awal, Guardian W3, Bomber W5, Clone W7, Squadron W9). Kapal ikut bertempur, mendapat EXP dari kontribusi (damage/serap/heal), level 1–5 dengan jalur stat per tipe (Guardian → HP/armor, Bomber → damage, dst.). EXP/level tampil di Fleet Command Center dan panel Wave Selesai; tersimpan lintas wave, checkpoint, dan keluar/lanjut kampanye (disimpan di profil). Ada tombol LATIH (1 Weapon Chip + Scrap).
3. **Shield** – tidak ada regenerasi (juga tidak antar wave/respawn); hanya pickup Shield (peluang naik saat shield rendah). Emergency Shield = gelembung sementara, tidak mengisi bar. HUD: "SHIELD HABIS" berkedip dan bingkai/bar gelembung.
4. **Tanpa cooldown** – semua skill aktif (Emergency Shield, Overcharge, Ultimate, Fleet Repair, Reinforcement). Hanya biaya resource dan syarat (mis. Overcharge tidak bisa ditumpuk saat aktif, Repair butuh kapal rusak). Repair/latih di Fleet Command Center juga tanpa cooldown tetapi berbiaya.
5. **Reinforcement** – biaya = dasar 20 Scrap dan naik mengikuti level kapal; biaya tampil di slot HUD sebelum dipakai; resource kurang → pesan penolakan jelas, tidak ada panggilan gratis; level/EXP tidak hilang.
6. **Lore** – Field Manual kategori **K – Kronik** (50 baris, bab berjudul, peristiwa penting, wave terkait, efek/unlock) dalam ID & EN; setiap unlock kapal punya alasan cerita (`lore.unlock.*`), ditampilkan juga saat kapal baru terbuka. Bagian A/D/E/G dan tutorial sudah diperbarui (tanpa klaim cooldown/regen).
7. **Boss System** – The Destroyer (wave 10), Galactic Overlord + Destroyer bersamaan (wave 15; Victory hanya setelah KEDUANYA hancur). 3 fase (jeda kebal + peringatan di tiap perpindahan), pola tembak berbeda per fase, bar HP boss, animasi kedatangan/kematian, audio boss, layar Victory (VictoryPanel, mencatat hasil ke profil, mengakhiri kampanye), statistik boss kill/achievement.

## 2. Hasil Tes (stub runner, bukan JUnit 5 asli)
Sandbox tidak memiliki JAR JUnit 5 dan tidak ada akses jaringan, jadi tes dijalankan dengan runner/stub buatan sendiri yang meniru API `org.junit.jupiter.api` (folder `tools/junitstub` bila disertakan). Tes memakai API standar sehingga dapat dijalankan langsung di NetBeans dengan JUnit 5 asli, tetapi **itu belum saya buktikan di sini**.

**Hasil: 102 tes lulus, 0 gagal** (11 kelas). Tes baru (`test/phase4/Phase4Test`, 24 tes): kenaikan damage per wave, shield tanpa regen (termasuk antar wave), bubble tidak mengisi bar, skill tanpa cooldown, unlock bertahap, EXP/level/stat per tipe, simpan-muat progres, kampanye lanjut, biaya Reinforcement vs level + tanpa cooldown + penolakan saat miskin, jadwal boss, 3 fase, kebal saat transisi, wave 15 perlu dua boss, wave 10 bukan Victory, struktur lore ID/EN, kunci bahasa identik, manual tanpa klaim cooldown/regen.
Tes lama yang usang diperbaiki (CombatTest cooldown, rekrutmen perlu `setClearedWave`, reward test tidak lagi tergantung pickup loot).

## 3. Simulasi balancing (bot headless — bukan pemain manusia)
Bot menghindari peluru, memakai Ultimate/Shield/Overcharge. Hanya indikasi, **bukan bukti keseimbangan sempurna**. Detail: `sim_results2.txt`.

| Skenario | Hasil |
|---|---|
| EASY, bot teliti (0.8), kapal utama + 1 wingman | lolos wave 1–9, gugur di wave 10 (Destroyer) |
| EASY, bot ceroboh (0.5), solo | sampai wave 14, gugur di wave 15 |
| EASY, bot teliti + rekrut penuh & EXP | menang di wave 15 pada run sebelum penyesuaian akhir; setelahnya gugur di wave 15 (lawan dua boss) |
| HARD, bot teliti + rekrut | gugur di wave 5–6 |

Catatan: bot sangat presisi, jadi pemain manusia pada EASY kemungkinan lebih sulit, dan HARD jelas keras. Perlu uji manual oleh Anda.

## 4. Keterbatasan / belum selesai
- Audio belum pernah saya dengar (sandbox tanpa perangkat audio); hanya dipastikan file ada/valid.
- Pemetaan ikon/skin resource & kapal belum disetujui (HUD masih teks SM/EC/RM/WC).
- Bar HP boss tampil di atas sprite dan peringatan "mendekat" sempat menumpuk dengan bar wave 15 (kosmetik).
- Tidak ada UI scale / pemetaan tombol ulang di Settings.
- Koneksi MySQL tetap opsional/offline.

## 5. Menjalankan di NetBeans
Buka proyek → Clean and Build (JDK 17) → Run. Tes: klik kanan proyek → Test (butuh JUnit 5 pada library tes). Kampanye tersimpan di profil pemain; tombol lanjut memuat wave berikutnya beserta armada.

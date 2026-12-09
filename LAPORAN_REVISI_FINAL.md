# LAPORAN REVISI FINAL — Galaxy Striker: Fleet Command

Basis: `GalaxyStriker_Fase6.zip`. Tidak ada fitur yang dibangun ulang dan tidak ada fase baru. Hanya empat permintaan yang dikerjakan.

## 1. Daftar bug yang diperbaiki
| # | Bug | Penyebab | Perbaikan |
|---|---|---|---|
| 1 | Peluru musuh yang mengenai kapal armada tidak memberi damage | `CollisionManager` hanya memeriksa peluru musuh terhadap pemain; tidak ada pemeriksaan terhadap kapal armada (hanya ledakan bom musuh yang melukai armada) | Tambah pemeriksaan peluru musuh → kapal armada aktif (`CollisionManager.resolveFleet` → `FleetCombat.enemyBulletHit`) |
| 2 | Pilihan kapal di Fleet Command bisa menunjuk kapal sesi lama setelah sesi baru dimulai | `onEnter` hanya mengisi `selected` bila null | `onEnter` selalu memetakan pilihan ke armada yang sedang dipakai |
| 3 | Tulisan versi tampil di semua layar berbasis `BaseScreen` | Dirender di `BaseScreen.render` | Dihapus beserta konstanta `GameConfig.VERSION` |
| 4 | Credits memakai "Nama Pengembang" | Konstanta placeholder | `GameConfig.AUTHOR = "boston siregar"` |

Perilaku peluru musuh → armada setelah perbaikan:
- Peluru mengenai kapal armada yang hidup mana pun; HP berkurang `max(1, damage − armor)` (aturan armor lama dipakai ulang: `FleetShip.takeDamage`).
- Setiap peluru hanya melukai satu kapal satu kali (peluru dihancurkan saat kena). Bila dua kapal tumpang tindih, hanya satu yang kena.
- Setelah kena, kapal kebal 0,15 detik (mekanisme lama `Agent.invul`); peluru yang bertemu kapal kebal singkat atau kapal yang sudah hancur melewatinya tanpa terpakai (sama seperti perilaku terhadap pemain yang kebal).
- Status berubah ACTIVE → DAMAGED (HP < 50%) → DESTROYED (HP 0) lewat `FleetShip.getStatus`; kapal hancur tidak menerima damage lagi; kehancuran memicu efek dan peringatan satu kali.
- Pencatatan baru: `FleetShip.getDamageTaken()` per kapal dan `SessionStats.getFleetDamageTaken()` untuk satu pertempuran; nilai yang dicatat dibatasi sisa HP kapal (tidak mencatat damage berlebih).
- Bom musuh yang menyentuh kapal armada meledak dan melukai sekali (jalur ledakan lama dipakai).
- Sistem damage ke pemain tidak diubah (diuji: damage ke pemain sama dengan dan tanpa armada).

Dampak balancing (jujur): karena armada kini benar-benar bisa terkena, Campaign memang lebih menekan armada, dan kapal perlu diperbaiki/Reinforcement lebih sering. Nilai damage musuh dan ekonomi **tidak diubah**. Simulasi bot (`docs/hasil_simulasi_revisi_final.txt`): dengan bot yang memperbaiki kapal antar-wave, Easy tetap bersih sampai wave 14 dan wave 15 (Overlord) lebih sulit dibanding perilaku lama (skill 0,9 dan 0,6 gagal di wave 15 dibanding sebelumnya menang/gagal; skill 0,4 menang); Hard tetap gagal di wave 10–11 seperti sebelumnya. Bot tidak membaca pola boss dan tidak memakai Fleet Repair, Reinforcement, atau Emergency Shield di tengah pertempuran, sehingga ini batas bawah, bukan prediksi pemain manusia. Bila setelah uji main Anda wave 10/15 terasa terlalu berat, parameter yang paling aman disetel adalah `EnemyType` (damage peluru Destroyer/Overlord) atau `Difficulty.bossHp`.

## 2. Mode Latihan
Cara membuka: menu utama → **FLEET COMMAND** → tombol **MODE LATIHAN** (kiri atas, di samping KEMBALI). Tombol yang sama menjadi **KEMBALI KE CAMPAIGN**; keluar dari layar otomatis kembali ke Campaign.

Yang tersedia:
- Semua lima kapal tersedia dan terbuka (tanpa rekrutmen, tanpa kunci wave). Level kapal 1–5 dan level senjata 1–5 dapat diatur bebas lewat tombol LV KAPAL −/+ dan SENJATA −/+ (Clone selalu mengikuti senjata pemain, sehingga tombolnya nonaktif).
- Grid formasi bebas seperti biasa: seret kapal ke sel mana pun (7×5), tukar posisi, pilih formasi preset/Custom, perintah, dan prioritas target. Susunan awal disalin dari armada Campaign.
- **UJI KAPAL INI**: arena dengan hanya kapal terpilih. Panel menampilkan nama senjata, jumlah peluru × damage, tembus armor, tembakan per detik, sudut/kecepatan/tembus, deskripsi, jumlah tembakan, damage total, dan DPS terukur.
- **UJI SELURUH ARMADA**: semua kapal sekaligus dengan baris statistik per kapal dan total damage/DPS gabungan.
- Tiga **target latihan** (dummy) berarmor 5, HP 4000 dengan bar HP dan angka terlihat serta angka damage terakhir; dummy tidak menembak dan tidak pernah mati (HP otomatis pulih penuh).
- Kontrol arena: WASD/panah gerak, SPASI tembak pemain, 1–4 ganti tier senjata pemain (untuk menguji Clone), F perintah, G formasi, R reset statistik, ESC kembali.

Pemisahan dari Campaign:
- Armada latihan adalah objek `FleetManager` terpisah (`createTraining`), tanpa penyimpanan (`persist=false`), tanpa `progressListener`, tanpa resource.
- Dunia arena memakai `ResourceManager` baru sekali pakai dan `SessionStats` sendiri; arena tidak menyentuh `GameSession`, profil, save, atau checkpoint.
- Aturan unlock Campaign (Guardian Wave 3, Bomber Wave 5, Clone Wave 7, Squadron Wave 9), rekrutmen, harga, dan posisi formasi Campaign tidak berubah; kontrol level latihan ditolak oleh armada Campaign.

## 3. Credits dan versi
- Credits menampilkan **boston siregar** pada baris "Desain & Pemrograman Game" (juga di footer menu utama). Info engine, database, aset visual, audio, dan proyek tidak diubah.
- Tulisan versi dihapus dari seluruh antarmuka; judul GALAXY STRIKER dan subtitle FLEET COMMAND: THE LAST STAND tetap. Tes memastikan tidak ada pemakaian `GameConfig.VERSION` atau teks `v0.6.0` di sumber, dan tidak ada "Nama Pengembang".
- Catatan: dokumen laporan lama (Fase 4–6) masih menyebut nomor versi sebagai sejarah; itu bukan bagian antarmuka game.

## 4. Daftar file yang diedit
**Diubah**
- `src/combat/CollisionManager.java` — pemeriksaan peluru musuh → armada (`resolveFleet`), dipanggil juga saat pemain mati.
- `src/combat/FleetCombat.java` — `enemyBulletHit(Bullet)`; `hurt()` mencatat damage armada ke statistik.
- `src/fleet/FleetShip.java` — `damageTaken`, `getDamageTaken/resetDamageTaken`; `takeDamage` mengembalikan damage nyata (dibatasi sisa HP); `setWeaponLevel` (paket).
- `src/fleet/FleetManager.java` — Mode Latihan: `isTraining`, `createTraining`, `copyForTest`, `trainingSetLevel`, `trainingSetWeaponLevel`.
- `src/game/SessionStats.java` — `fleetDamageTaken`.
- `src/game/GameState.java` — `TRAINING_ARENA`.
- `src/game/GameManager.java` — `getTrainingFleet`, `startTrainingArena`, `getTrainingArena`, `getScreen`; mendaftarkan `TrainingArenaScreen`.
- `src/ui/FleetCommandScreen.java` — mode latihan (tombol mode, tombol level, tombol uji, banner, sumber armada/resource), perbaikan pemetaan `selected`.
- `src/ui/BaseScreen.java` — tulisan versi dihapus.
- `src/utils/GameConfig.java` — `VERSION` dihapus; `AUTHOR = "boston siregar"`.
- `src/utils/MusicDirector.java` — `TRAINING_ARENA` memakai musik gameplay.
- `src/resources/lang/id.properties`, `en.properties` — 25 kunci `training.*` (id dan en) (kedua bahasa, jumlah kunci sama).
- `tools/Sim.java` — opsi `repair` (perbaikan antar-wave).

**Baru**
- `src/objects/TrainingDummy.java`, `src/ui/TrainingArenaScreen.java`
- `test/finalrev/FinalRevisionTest.java` (20 tes)
- `tools/ShotsFinal.java`, `docs/screenshots_final/` (5 gambar), `docs/hasil_simulasi_revisi_final.txt`, `LAPORAN_REVISI_FINAL.md`

## 5. Hasil pengujian
Metode: kompilasi seluruh sumber dengan `javac --release 17`, lalu menjalankan semua kelas `*Test` dengan runner dan stub JUnit buatan sendiri (`tools/junitstub`, API sama dengan JUnit 5 untuk anotasi dan assert yang dipakai). Pengujian tanpa layar (headless); UI dijalankan lewat klik mouse/keyboard sintetis seperti `MenuFlowTest`.

**Hasil: 170 tes lulus, 0 gagal** (150 tes lama + 20 tes baru; semua tes lama tetap lulus).

| # | Permintaan pengujian | Tes (`finalrev.FinalRevisionTest`) |
|---|---|---|
| 1 | Peluru musuh mengenai tiap tipe armada | `enemyBulletDamagesEveryFleetShipType` (Wingman, Guardian, Bomber, Clone, Squadron), `enemyBombExplodesOnFleetShipAndDamagesOnce`, `realEnemyFireReachesTheFleetDuringABattle` |
| 2 | HP, armor, status, kehancuran, tanpa damage ganda | `armorStillApplies_minimumOneDamage`, `oneBulletHitsOnlyOnceEvenWhenTwoShipsOverlap`, `statusBecomesDamagedThenDestroyedAndDestroyedShipTakesNoMore`, `damageToPlayerUnchangedByFleetPresence` |
| 3 | Semua armada tersedia di Mode Latihan | `trainingFleetHasEverythingUnlocked...`, `uiFlow...` |
| 4 | Posisi dan formasi | `trainingPositionsAndFormationNeverTouchCampaignLayout`, `trainingDoesNotWriteToTheProfile` |
| 5 | Tembakan tiap kapal individual | `everyShipFiresIndividuallyInTheTrainingArena` (5 kapal × 12 detik; tembakan > 0, damage ke dummy > 0, dummy tidak mati) |
| 6 | Seluruh armada sekaligus | `wholeFleetTestUsesAllShipsAndShowsCombinedDamage` (+ render panel statistik) |
| 7 | Resource dan progres Campaign tidak berubah | `trainingRunNeverChangesCampaignResourcesOrProgress` (resource, ekspor progres kapal, wave, skor, nyawa, formasi, rekrutmen, kunci Squadron) |
| 8 | Unlock bertahap Campaign tetap | `trainingFleetHasEverythingUnlocked...` (awal: hanya Wingman; Wave 3/5/9 membuka sesuai aturan; Wave 7 dicek lewat `unlockWave`) |
| 9 | Credits | `creditsShowDeveloperNameAndKeepAttributions` |
| 10 | Versi hilang | `noVersionTextOnAnyScreen` |
| — | Teks dua bahasa dan format | `trainingTextsExistInBothLanguages`, `trainingArenaTextsAreFormattedNotRaw`, `trainingDummyShowsHpAndResetsInsteadOfDying`, `trainingLevelControlsOnlyWorkOnTrainingFleet` |

Uji mutasi: dengan pemeriksaan peluru→armada dinonaktifkan, 6 tes baru gagal (HP armada tidak berkurang); setelah dikembalikan semuanya lulus. Artinya tes benar-benar mendeteksi bug asli.

Screenshot dari kode akhir: `docs/screenshots_final/` (Mode Latihan di Fleet Command, arena satu kapal, arena seluruh armada, Credits, menu utama tanpa versi).

## 6. Keterbatasan (belum bisa diuji)
- **Clean and Build NetBeans dengan JDK 17 asli dan JUnit 5 asli belum dijalankan.** Sandbox hanya punya JDK 21 (dikompilasi `--release 17`, jadi tidak memakai API di atas 17) tanpa Ant/NetBeans dan tanpa JUnit 5. Tes memakai API JUnit 5 standar, sehingga seharusnya berjalan di NetBeans, tetapi hal itu belum dibuktikan. Silakan jalankan Clean and Build, lalu Test Project, dan kirim pesan error bila ada.
- Tes `noVersionTextOnAnyScreen` membaca folder `src` relatif terhadap direktori kerja; NetBeans menjalankan tes dari folder proyek sehingga cocok.
- Audio tidak dapat didengar di sandbox; arena memakai suara tembakan/ledakan yang sudah ada.
- Mode Latihan tidak punya tombol "terapkan ke Campaign" (sengaja, agar Campaign tidak tersentuh); formasi yang dicoba di latihan perlu diatur ulang manual di Campaign.
- Field Manual belum mencantumkan Mode Latihan (tidak diminta).
- Simulasi bot bukan pemain manusia (lihat bagian 1); balancing wave 10 dan wave 15 setelah armada bisa terkena perlu dikonfirmasi lewat uji main Anda.

## 7. Petunjuk NetBeans
1. Ekstrak ZIP. 2. File → Open Project → pilih folder `GalaxyStriker`. 3. Project Properties → Libraries: JDK 17; Test Libraries: JUnit 5 (jupiter api + engine). 4. Clean and Build, Run (kelas utama `main.Main`). 5. Klik kanan project → Test.

# Laporan Revisi Besar (basis: GalaxyStriker_Fase2-3)

Seluruh isi Fase 1–3 dipertahankan (struktur package, aset gambar, 21 SFX, Player/Enemy/Weapon/HUD/Collision/WaveManager/StageManager/BattleScreen). Fase 4 (boss) **belum** dikerjakan sesuai instruksi.

## 1. Bug yang ditemukan dan diperbaiki (tes per bug: `systems.BugRegressionTest`)
| # | Bug | Akar masalah | Perbaikan | Tes |
|---|---|---|---|---|
| 1 | Resource/reward reset tiap wave | Data pertempuran dan data sesi tercampur | Resource, tier senjata, nyawa, statistik berada di `GameSession` (hidup antar-wave); BattleWorld hanya data sementara; hull/shield dibawa dengan pemulihan antar-wave yang jelas | resourcesUpgradesAndStatsSurviveWaveTransition, playerHullCarriesOver..., rewardIsShownAndBankedExactlyOnce |
| 2 | Wave selesai padahal musuh hidup | Scout/Interceptor terbang keluar layar dan dihitung hilang; wave hanya melihat jumlah spawn | Siklus hidup musuh `belum muncul → ACTIVE → DYING → DEAD`; wave clear hanya jika semua jadwal sudah muncul **dan** tidak ada musuh hidup/sekarat | waveDoesNotClearWhileAnEnemyIsStillAlive, dyingEnemyStillCountsUntilRemoved, spawnedAndUnspawnedAreBothCountedBeforeClear |
| 3 | Musuh menembus/hilang dari arena | Tidak ada batas arena untuk gerak musuh | Batas arena + patroli/tarik naik/bounce; hilang hanya sebagai perilaku sengaja (Phantom cloak); peluru dibuang di luar arena | noEnemyTypeEverLeavesTheArenaOrVanishesWhileAlive, phantomCloakIsDeliberate..., playerBulletsAndEnemyBulletsAreRemoved... |
| 4 | Musuh wave lanjut terlalu mudah vs Normal Laser | Armor kecil/tak ada, tier senjata kurang bermanfaat | Armor, HP, tier senjata disetel ulang (tabel di bawah) | `systems.BalanceTest` (5 tes) |
| 5 | Nama diminta setiap PLAY | Tidak ada profil | `ProfileManager` + alur menu baru | profileSurvivesRestartAndNameIsNotAskedAgain, MenuFlowTest |
| 6 | Tombol Tutorial membuka layar kosong | Layar kerangka | `TutorialScreen` 10 langkah sungguhan | tutorialStepsCompleteOnlyWhenPlayerReallyDoesTheAction |

## 2. Balancing (angka asli dari kode; HP musuh ×(1+0.035(wave−1)), damage ×(1+0.02(wave−1)))
Jumlah "volley" untuk membunuh musuh wave 1 HARD jika semua peluru mengenai (damage per peluru dikurangi armor, minimal 1):

| Musuh | HP w1 EASY | HP w1 HARD | HP w8 HARD | Armor | Normal | Double | Triple | Plasma |
|---|---|---|---|---|---|---|---|---|
| Scout Fighter | 15 | 25 | 36 | 0 | 3 volley / 0.7s | 2 / 0.4s | 1 / 0.2s | 1 / 0.3s |
| Interceptor | 14 | 22 | 32 | 1 | 3 / 0.7s | 1 / 0.2s | 1 / 0.2s | 1 / 0.3s |
| Bomber | 68 | 112 | 159 | 3 | 16 / 3.5s | 7 / 1.4s | 4 / 0.8s | 1 / 0.3s |
| Phantom | 51 | 84 | 119 | 2 | 11 / 2.4s | 5 / 1.0s | 3 / 0.6s | 1 / 0.3s |
| Heavy Cruiser | 162 | 266 | 378 | 5 | 54 / 11.9s | 19 / 3.8s | 12 / 2.3s | 3 / 0.8s |
| Elite Guardian | 255 | 420 | 596 | 6 | 105 / 23.1s | 35 / 7.0s | 20 / 3.8s | 4 / 1.1s |

Dasar stat (EnemyType): Scout 18 HP/armor 0; Interceptor 16/1 (speed 260); Bomber 80/3 (bom area); Phantom 60/2 (cloak); Heavy Cruiser 190/5; Elite Guardian 300/6. Normal Laser tetap efektif melawan Scout/Interceptor, tetapi nyaris tidak layak melawan Heavy/Elite — pemain didorong menaikkan tier. Catatan: nilai ini berasal dari perhitungan + tes otomatis + simulasi bot, **bukan** dari uji main manusia; perlu masukan Anda.

## 3. Fitur baru / diselesaikan
- **Profil pemain** (`ProfileManager`, `PlayerProfile`, `ProfileScreen`): dibuat sekali, tersimpan di `~/.galaxystriker/profile.properties` dengan checksum, backup `.bak`, file rusak dikarantina; ganti nama, reset statistik (dengan konfirmasi), ganti profil, riwayat 20 permainan, statistik lengkap, tab pencapaian. Fallback lokal (MySQL belum dipakai — Fase 9).
- **Bahasa ID/EN** (`LanguageManager`, `lang/id.properties`, `lang/en.properties`, kunci identik, diuji): bahasa tersimpan; default Indonesia.
- **Settings** 4 tab: Audio (master/musik/SFX/mute), Bahasa, Tampilan (fullscreen/jendela, ukuran jendela; skala UI belum ada), Kenyamanan (kurangi guncangan/kilatan).
- **Alur menu**: PLAY, PROFIL, FLEET COMMAND, PENGATURAN, FIELD MANUAL, KREDIT, KELUAR (dengan konfirmasi). Pemain baru: buat profil → Preparation.
- **Fleet Command Center** (`FleetCommandScreen`, `FleetManager`, `FleetShip` + 5 subkelas, `Formation`, `FleetCommand`, `FormationManager`, `FleetCombat`): grid taktis, kartu kapal 01–05, detail HP/armor/level/status, drag & drop (bertukar tempat bila sel terisi), formasi Offensive/Defensive/Balanced/Custom dengan pratinjau, perintah Attack/Defense/Escort/Spread, prioritas target, rekrut (Scrap Metal), repair individual (Repair Module + Scrap), dashboard status armada. Armada ikut bertempur real-time; F/G/T mengganti perintah/formasi/prioritas tanpa pause; tombol 2 (Fleet Repair) dan 4 (Reinforcement) aktif.
- **Analisis gambar referensi**: dipakai pola grid taktis dengan kotak slot hijau, penanda posisi tempur, strip kartu kapal bernomor 01–0n di kiri-bawah, panel perintah/prioritas di kanan, dan panel detail kapal. Elemen gaya (HUD kompas oranye, teks Mandarin, 3D) tidak ditiru; ikon ditata ulang dengan identitas Galaxy Striker.
- **Field Manual** 10 bab A–J, scroll, dua bahasa. **Galactic Intelligence Database** (Bestiary) 6 musuh, entri terkunci sampai ditemui. **Tutorial** 10 langkah interaktif (lanjut/ulang/lewati, dibuka dari Field Manual).
- **Musik** 8 file WAV orisinal (disintesis, `tools/generate_music.py`): menu 49.2s, preparation 43.6s, gameplay 35.6s, battle_intense 27.8s, boss 25.6s, final_boss 36.0s, victory 18.5s, game_over 25.4s (22.05 kHz mono). `MusicDirector`: satu trek aktif, crossfade 1.2 dtk, intensitas battle, volume/mute terpisah.
- **Prioritas 2/3 yang masuk**: statistik tempur sesi + layar Battle Result di Game Over (akurasi, damage, resource, kapal armada hilang/diperbaiki), Tactical Warning di HUD, Fleet Status Dashboard, 11 Achievement (tersimpan permanen, tidak bisa terbuka dua kali), opsi aksesibilitas, backup/validasi save.

## 4. Class baru
combat: `FleetCombat`. fleet: `FleetCommand, FleetShip, Formation, ShipType` (+ subkelas Wingman, GuardianShip, BomberSupport, CloneShip, Squadron, FormationManager, FleetManager diperluas). game: `Achievement, AchievementManager, PlayerProfile, ProfileManager, SessionStats`. ui: `BestiaryScreen, ConfirmDialog, FieldManualScreen, FleetCommandScreen, ProfileScreen, TutorialScreen`. utils: `LanguageManager, MusicDirector`. tools: `generate_music.py`.
## Class diubah
Ability, BattleWorld, LootManager, Weapon, WeaponTier, GameManager, GamePanel, GameSession, GameState, GameWindow, Bomber, Bullet, EliteGuardian, Enemy, EnemyType, GameObject, HeavyCruiser, Interceptor, Player, PowerUp, ScoutFighter, StageManager, BaseScreen, BattleScreen, CreditsScreen, DifficultyScreen, GameOverPanel, HUD, HoloButton, MainMenu, PlayerSetupScreen, PreparationScreen, Screen, SettingsScreen, GameConfig, GameSettings, SoundIds.

## 5. Hasil pengujian
- Kompilasi: `javac --release 17`, semua sumber, tanpa error.
- **78 tes lulus, 0 gagal** (10 kelas tes): CombatTest, WaveEnemyStageTest, BugRegressionTest, BalanceTest, DifficultyAndSessionTest, MenuFlowTest, ProfileLanguageFleetTest, AchievementTest, AssetLoaderTest, GameSettingsTest.
- **Keterbatasan jujur:** JUnit 5 asli (jupiter) tidak tersedia di sandbox dan Maven Central diblokir, sehingga tes dijalankan dengan runner pengganti ber-API identik. Mohon jalankan lagi di NetBeans (Test Project) dengan JUnit 5 asli. Musik dan SFX **belum pernah saya dengar** (sandbox tanpa perangkat audio): hanya divalidasi sebagai WAV dengan durasi dan pemilihan trek. Fullscreen/skala UI belum dicoba di jendela Windows nyata (hanya render headless). Belum dites main manual oleh manusia.

## 6. Yang BELUM selesai
- Boss (The Destroyer, Galactic Overlord), layar Victory, dan reward 3 pilihan — Fase 4/8; wave 10 dan 15 menampilkan panel "boss belum tersedia", sehingga **kemenangan belum bisa dicapai** dan statistik Victory baru teruji lewat unit test.
- Inventory panel, toko upgrade senjata/perlindungan, MySQL (DAO masih kerangka), rebind tombol, skala UI, hasil tempur Victory.
- Ikon resource di HUD masih teks SM/EC/RM/WC; skin pemain/armada belum diubah — menunggu persetujuan Anda atas preview sebelumnya.

## 7. Petunjuk uji di NetBeans
1. Open Project, Clean and Build, Run (`main.Main`).
2. Pertama kali: Buat profil → Preparation. Tutup game dan buka lagi: nama tetap ada, PLAY langsung ke Preparation.
3. Uji: Settings → Bahasa; Profil → Ubah nama/Reset; Fleet Command → rekrut + seret kapal; Field Manual → Tutorial; main sampai wave 3 dan cek resource antar-wave.
4. Test Project (Alt+F6) dengan Test Libraries JUnit 5.

## 8. Daftar audio
Musik: music/{menu, preparation, gameplay, battle_intense, boss, final_boss, victory, game_over}.wav. SFX (21): ui/{hover,click,open,close,deny,reward}, player/{laser,plasma,damage,ultimate}, effects/{explosion,shield}, enemies/laser, bosses/{attack,arrival}, fleet/{attack,repair}, items/{upgrade,pickup}, results/{victory,game_over}. Semua orisinal, hasil sintesis skrip.

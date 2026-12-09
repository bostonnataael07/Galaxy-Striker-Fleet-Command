# Laporan Fase 2 + 3 — Player/Combat/HUD/Collision + Enemy/Wave

## Yang berfungsi (diverifikasi)
- BattleScreen dapat dimainkan: WASD/panah, Space tembak, 1 Emergency Shield, 3 Weapon Overcharge, Q Ultimate (Plasma Nova), Esc pause, klik slot kemampuan HUD.
- HP 100 + shield 40 (regen), lives, i-frame, urutan damage bubble→shield→hull, respawn dengan turun 1 tier senjata.
- 4 tier senjata (Normal/Double/Triple/Plasma) berbeda damage, jumlah proyektil, kecepatan, efek visual.
- Collision (peluru, kontak, bom area, power-up), loot power-up (Repair/Shield/Energy/Weapon Up) dengan pity, resource dihitung per sesi.
- 6 musuh dengan kelas perilaku berbeda (Scout: sinus; Interceptor: approach/strafe/dive; Bomber: melintas + bom sumbu; Phantom: cloak/teleport, kebal saat cloak; Heavy Cruiser: kipas 5 peluru + orb; Elite Guardian: figure-8 + fase shield + spiral).
- WaveManager: data wave 1–9 dan 11–14; StageManager: INTRO→RUNNING→CLEARED/FAILED; bonus wave; checkpoint wave 1/5/10 (memori); GameOverPanel retry dari checkpoint; PreparationScreen START BATTLE aktif.
- 21 file SFX WAV asli (disintesis dengan tools/generate_audio.py, original, bebas lisensi) + throttle + mute/volume.

## Belum selesai (jujur)
- Wave 10 & 15 (boss) menampilkan panel BOSS_PENDING — Boss System = Fase 4.
- Fleet (kemampuan 2 & 4) terkunci sampai Fase 5/7.
- Musik 7 trek belum dibuat (Fase 10). Hanya SFX yang ada.
- Database/save ke MySQL (Fase 9); checkpoint baru di memori.
- Ikon resource di HUD memakai kode teks SM/EC/RM/WC — menunggu persetujuan pemetaan ikon.
- Skin pemain/armada belum diubah — menunggu persetujuan.
- Audio belum bisa saya dengarkan di sandbox (tanpa perangkat suara); file WAV divalidasi via javax.sound AudioSystem (format & panjang), bukan didengar.
- Balancing awal: simulasi bot menunjukkan HARD sulit tapi bisa ditamatkan sampai wave 9; wave 8–9 ~77 dtk; penyetelan lanjut di Fase 11.

## Class baru
combat: Projectile, WeaponTier, Weapon, Ability, BattleWorld, CollisionManager, LootManager, TargetManager
objects: GameObject, Bullet, Player, Explosion, ShockRing, PowerUp, EnemyType, Enemy, ScoutFighter, Interceptor, HeavyCruiser, Bomber, Phantom, EliteGuardian
systems: ResourceType, ResourceManager, WaveManager, StageManager
ui: HUD, BattleScreen, GameOverPanel
tools: generate_audio.py (+ AUDIO_LISENSI.md)

## Class diubah
game.GameSession, game.GameManager, ui.PreparationScreen, ui.Screen (focusLost), ui.SpaceBackground (setSpeedScale), game.GamePanel (focus listener), utils.AssetLoader (getFlashFit), utils.AudioManager (throttle, preload), utils.SoundIds, tools/process_assets.py (Overlord ungu; kepiting jadi alt).

## Testing
Kompilasi JDK 17 (`--release 17`) tanpa error. 42 tes JUnit-5 lulus (CombatTest, WaveEnemyStageTest, + 4 kelas Fase 1). Catatan: di sandbox tidak ada jar JUnit, jadi tes dijalankan lewat runner stub berAPI sama; di NetBeans gunakan Test Libraries JUnit 5 (Test Project → Run).

## Menjalankan di NetBeans
Open Project → Clean and Build → Run (main.Main). Menu → PLAY → nama → kesulitan → Preparation → START BATTLE.

## Aset digunakan
Gambar: player/*, enemies/*, effects/*, backgrounds/wave_*, ui/*, bosses/galactic_overlord (ungu, keputusan pengguna) dan bosses/galactic_overlord_alt_crab (alternatif, belum dipakai). Audio: ui/{hover,click,open,close,deny,reward}, player/{laser,plasma,damage,ultimate}, effects/{explosion,shield}, enemies/laser, bosses/{attack,arrival}, fleet/{attack,repair}, items/{upgrade,pickup}, results/{victory,game_over}.

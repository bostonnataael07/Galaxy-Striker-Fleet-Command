# Audit Proyek & Laporan Fase 1 - Galaxy Striker

## A. Audit proyek awal (dari GalaxyStriker.zip)
| Item | Temuan | Tindakan |
|---|---|---|
| Source root | `src/` (`src.dir=src`), test root `test/` (belum ada) | dipertahankan |
| Java | `javac.source/target=17`, `platform.active=JDK_17`, tanpa library tambahan | dipertahankan |
| Jumlah file | 47 `.java`: 6 berisi kode awal (Main, GameWindow, GamePanel, GameLoop, GameManager, GameState), 41 kerangka kosong (`// TODO`) | kerangka diisi bertahap per fase |
| **Package tidak konsisten** | 6 file memakai `package src.game` / `src.main` (folder `src/src/...`), 41 file memakai `package combat`, `objects`, dst. yang **terletak di folder `src/src/...`**. Javac NetBeans tetap lolos karena tidak menegakkan kecocokan folder, tetapi `utils.AssetLoader` dan `src.game.GameManager` hidup di "dua dunia". | **Dimigrasi**: folder dipindah `src/src/X` -> `src/X` dan 6 deklarasi `src.` dihapus. Hasil: package = `main, game, objects, fleet, combat, systems, ui, database, utils` persis sesuai Master Prompt. Hanya 6 baris `package` + 2 `import` yang berubah. |
| **`main.class` salah** | `main.class=galaxystriker.GalaxyStriker` (class tidak ada); MANIFEST JAR berisi Main-Class itu -> `java -jar` / Run akan gagal | diperbaiki menjadi `main.Main` |
| Lokasi class | `CollisionManager` berada di `combat/` (bukan `game/` seperti daftar Master Prompt) | dibiarkan di `combat/` (tidak dipindah tanpa alasan kuat) |
| Folder suara | `resources/sounds/...` (subfolder `ui, items, bosses/destroyer, music, ...`) berada di **root proyek**, di luar `src/` -> **tidak masuk classpath/JAR** | struktur subfolder disalin ke `src/resources/sounds/`; folder lama dibiarkan |
| Resource gambar | `src/resources/images/*` sudah ada (hanya `.gitkeep`) | folder `ui/` ditambah; diisi aset |
| Stray | `src/test/game/.gitkeep` (folder test salah tempat) | dihapus; `test/` di root proyek dibuat |
| Build | `build/` & `dist/GalaxyStriker.jar` ada | tidak ikut dikirim; buat ulang dengan Clean and Build |

## B. Fase 1 - Fondasi (selesai)
**Tujuan**: aplikasi yang stabil, game loop, input mouse+keyboard, skala jendela, loader aset, audio aman, dan alur menu sampai Preparation Room.

| Class | Package | Status |
|---|---|---|
| GameConfig | utils | diisi (konstanta, lokasi pengaturan) |
| GameSettings *(baru)* | utils | volume/mute/nama terakhir, disimpan ke `~/.galaxystriker/settings.properties` |
| AssetLoader | utils | diisi: kategori, cache, `get/getFit/getCover/getScaled/getSequence/getFrames`, **tidak pernah melempar exception / mengembalikan null bila aset hilang** |
| AudioManager | utils | diisi: Java Sound, mencari `/resources/sounds/{id}.wav`, diam bila file/perangkat tidak ada |
| Difficulty *(baru)* | game | enum EASY/HARD dengan semua pengali (HP, speed, damage, boss HP, nyawa, loot) |
| GameSession *(baru)* | game | profil + nyawa + wave + skor sesi |
| GameState | game | + PLAYER_SETUP, DIFFICULTY_SELECT, SETTINGS, CREDITS |
| GameManager / GamePanel / GameLoop / GameWindow | game | ditulis ulang: fixed-timestep 60 Hz, skala letterbox, fade antar-layar, jendela dapat di-resize |
| Screen, BaseScreen, Theme, HoloButton, SpaceBackground *(baru)* | ui | kerangka UI bersama (navigasi mouse + W/S/panah/Tab/Enter/Esc) |
| MainMenu, PlayerSetupScreen, DifficultyScreen, PreparationScreen, SettingsScreen, CreditsScreen | ui | layar nyata dengan aset |
| Main | main | tetap (hanya `package`/`import` dirapikan) |

Kelas lain (Player, Enemy, Boss, FleetManager, dst.) tetap kerangka kosong; dikerjakan pada fase terkait.

**Keputusan desain penting**
- Game loop tidak punya konsep "pause": panel Inventory/Fleet kelak hanya overlay UI sehingga pertempuran terus berjalan (aturan #14).
- Database **tidak dipakai sama sekali** di Fase 1; menu berjalan tanpa MySQL (aturan #13).
- Tombol yang belum punya fungsi **dinonaktifkan dan diberi keterangan** (CONTINUE, START BATTLE), bukan dibuat berpura-pura.

## C. Pengujian
Dijalankan di lingkungan saya (JDK 21 dengan `--release 17`, mode headless + Xvfb):
- Kompilasi seluruh file Java (javac --release 17) tanpa error.
- 18 tes (AssetLoaderTest, GameSettingsTest, DifficultyAndSessionTest, MenuFlowTest) **lulus**, termasuk alur klik PLAY -> nama -> HARD -> Preparation, Settings/Credits, tombol nonaktif, dan render seluruh state tanpa exception.
- `java -jar` dengan Xvfb: jendela terbuka dan berjalan 6 detik tanpa exception.
- Waktu render ~8-9 ms/frame pada renderer perangkat lunak server (aman untuk 60 FPS).

**Belum diuji di sini (perlu Anda cek di Windows/NetBeans)**: Clean and Build via Ant, tampilan pada layar Anda, dan audio sungguhan (belum ada file suara).
JUnit 5 sendiri tidak bisa dijalankan di sandbox saya (tanpa jar JUnit); tes saya jalankan dengan pengganti ringan atas `@Test`/`Assertions`. Kode tes memakai API JUnit 5 standar.

## D. Langkah pengujian di NetBeans
1. Tutup NetBeans. Ekstrak ZIP ini ke **folder baru** (jangan menimpa folder lama sebagian-sebagian, karena struktur `src/src` berubah).
2. File -> Open Project -> pilih folder `GalaxyStriker`. Bila diminta platform, pilih JDK 17.
3. Klik kanan proyek -> **Clean and Build** (harus `BUILD SUCCESSFUL`).
4. **Run** (F6): menu utama muncul. Coba PLAY -> ketik nama -> pilih EASY/HARD -> Preparation Room; juga SETTINGS dan CREDITS; ubah ukuran jendela.
5. Menjalankan tes: klik kanan proyek -> Properties -> Libraries -> Test Libraries -> Add Library -> **JUnit 5** (bawaan NetBeans) -> lalu klik kanan proyek -> Test (Alt+F6).
6. Ganti `GameConfig.AUTHOR` dengan nama Anda (tampil di Credits).

MySQL Connector/J **belum diperlukan** sampai Fase 9; pemasangannya akan dipandu saat itu.

## E. Rencana fase berikutnya
Fase 2: Player, Weapon (4 tier), Bullet/Projectile, CollisionManager, GameLoop pertempuran, HUD dasar, pause (Esc) - aktifkan tombol START BATTLE.

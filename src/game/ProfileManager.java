package game;

import utils.GameConfig;
import utils.GameSettings;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import java.util.zip.CRC32;

/**
 * Menyimpan dan memuat profil pemain secara permanen (mode offline / fallback lokal bila MySQL tidak aktif).
 *
 * Perlindungan data:
 *  - checksum CRC32 untuk mendeteksi berkas rusak;
 *  - backup otomatis (.bak) dari save valid sebelumnya;
 *  - berkas rusak dipindah ke .corrupt (tidak ditimpa diam-diam) dan backup dipakai;
 *  - profil kosong/tanpa nama TIDAK PERNAH menimpa save valid;
 *  - penulisan lewat berkas sementara + move agar tidak setengah tertulis.
 * Penyimpanan hanya dipanggil pada peristiwa penting (buat profil, ganti nama, sesi berakhir), tidak tiap frame.
 */
public class ProfileManager {

    public enum Result { VICTORY, DEFEAT, ABANDONED }

    private static ProfileManager instance;

    private final Path file;
    private PlayerProfile profile;
    private boolean loadedFromBackup;

    public ProfileManager(Path file) {
        this.file = file;
    }

    public static synchronized ProfileManager getInstance() {
        if (instance == null) {
            instance = new ProfileManager(GameConfig.dataDir().resolve("profile.properties"));
            instance.load();
        }
        return instance;
    }

    /** Hanya untuk pengujian: mengganti singleton dengan lokasi berkas lain. */
    public static synchronized void useForTesting(ProfileManager pm) {
        instance = pm;
    }

    public boolean hasProfile() { return profile != null; }
    public PlayerProfile getProfile() { return profile; }
    public boolean wasLoadedFromBackup() { return loadedFromBackup; }
    public Path getFile() { return file; }

    private Path backupFile() { return file.resolveSibling(file.getFileName() + ".bak"); }
    private Path corruptFile() { return file.resolveSibling(file.getFileName() + ".corrupt"); }

    // ------------------------------------------------------------------ aksi profil

    /** Membuat profil baru (pertama kali bermain). @return false bila nama tidak valid. */
    public boolean createProfile(String rawName) {
        String clean = GameSettings.sanitizeName(rawName == null ? "" : rawName);
        if (clean.isEmpty()) {
            return false;
        }
        profile = new PlayerProfile(clean, System.currentTimeMillis());
        GameSettings.getInstance().setLastPlayerName(clean);
        save();
        return true;
    }

    public boolean rename(String rawName) {
        String clean = GameSettings.sanitizeName(rawName == null ? "" : rawName);
        if (profile == null || clean.isEmpty()) {
            return false;
        }
        profile.setName(clean);
        GameSettings.getInstance().setLastPlayerName(clean);
        save();
        return true;
    }

    /** Reset statistik (dipanggil UI hanya setelah konfirmasi). Profil dan nama tetap ada. */
    public void resetStats() {
        if (profile != null) {
            profile.resetStats();
            save();
        }
    }

    /** Menghapus profil sepenuhnya (setelah konfirmasi) - untuk "ganti profil". */
    public void deleteProfile() {
        profile = null;
        try {
            Files.deleteIfExists(file);
            Files.deleteIfExists(backupFile());
            Files.deleteIfExists(avatarFile());
            avatarCache = null;
            avatarCacheLoaded = false;
        } catch (IOException e) {
            System.err.println("[Profile] Gagal menghapus profil: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ foto profil

    private java.awt.image.BufferedImage avatarCache;
    private boolean avatarCacheLoaded;

    /** Salinan foto profil (256x256 PNG) di folder data aplikasi, di samping berkas profil. */
    public Path avatarFile() { return file.resolveSibling("avatar.png"); }

    /**
     * Mengganti foto profil dari berkas pilihan pemain: divalidasi, dipotong persegi, disalin ke folder data.
     * Profil tidak berubah bila gagal (foto lama dan semua data lain tetap utuh).
     */
    public utils.AvatarManager.Result setAvatar(Path src) {
        if (profile == null) {
            return utils.AvatarManager.Result.ERROR;
        }
        utils.AvatarManager.Result r = utils.AvatarManager.validate(src);
        if (r != utils.AvatarManager.Result.OK) {
            return r;
        }
        try {
            java.awt.image.BufferedImage img = utils.AvatarManager.loadAndCrop(src);
            return setAvatarImage(img);
        } catch (IOException | RuntimeException e) {
            return utils.AvatarManager.Result.NOT_IMAGE;
        }
    }

    /** Menyimpan gambar siap pakai (dari pratinjau yang sudah disetujui pemain). */
    public utils.AvatarManager.Result setAvatarImage(java.awt.image.BufferedImage img) {
        if (profile == null || img == null) {
            return utils.AvatarManager.Result.ERROR;
        }
        if (!utils.AvatarManager.store(img, avatarFile())) {
            return utils.AvatarManager.Result.ERROR;
        }
        avatarCache = img;
        avatarCacheLoaded = true;
        profile.setAvatarSet(true);
        save();
        return utils.AvatarManager.Result.OK;
    }

    /** Kembali ke avatar bawaan: berkas salinan dihapus. */
    public void clearAvatar() {
        if (profile == null) {
            return;
        }
        try {
            Files.deleteIfExists(avatarFile());
        } catch (IOException e) {
            System.err.println("[Profile] Gagal menghapus foto: " + e.getMessage());
        }
        avatarCache = null;
        avatarCacheLoaded = true;
        profile.setAvatarSet(false);
        save();
    }

    /** Foto profil, atau null bila tidak ada / gagal dimuat (UI lalu memakai avatar bawaan). */
    public java.awt.image.BufferedImage getAvatar() {
        if (profile == null || !profile.hasAvatar()) {
            return null;
        }
        if (!avatarCacheLoaded) {
            avatarCache = utils.AvatarManager.readStored(avatarFile());
            avatarCacheLoaded = true;
        }
        return avatarCache;
    }

    // ------------------------------------------------------------------ pencatatan sesi

    public void recordGameStarted(Difficulty d) {
        if (profile == null) {
            return;
        }
        profile.setGamesStarted(profile.getGamesStarted() + 1);
        profile.setLastDifficulty(d.name());
        save();
    }

    /**
     * Menambahkan SELISIH statistik sesi sejak sinkronisasi terakhir ke profil, sehingga memanggilnya
     * berulang kali (wave clear, game over, keluar) tidak menghitung dua kali.
     */
    public void syncSession(GameSession s) {
        if (profile == null || s == null) {
            return;
        }
        SessionStats st = s.getStats();
        long[] done = s.getSyncedToProfile();
        // urutan: kills, bosses, waves, deaths, scoreEarned, seconds*1000
        long[] now = {st.getEnemiesKilled(), st.getBossesKilled(), st.getWavesCleared(), st.getDeaths(),
                st.getScoreEarned(), (long) (st.getPlaySeconds() * 1000)};
        profile.setEnemiesKilled(profile.getEnemiesKilled() + (int) (now[0] - done[0]));
        profile.setBossesKilled(profile.getBossesKilled() + (int) (now[1] - done[1]));
        profile.setWavesCleared(profile.getWavesCleared() + (int) (now[2] - done[2]));
        profile.setDeaths(profile.getDeaths() + (int) (now[3] - done[3]));
        profile.setTotalScore(profile.getTotalScore() + (now[4] - done[4]));
        profile.setPlaySeconds(profile.getPlaySeconds() + (now[5] - done[5]) / 1000.0);
        profile.setHighScore(Math.max(profile.getHighScore(), s.getScore()));
        System.arraycopy(now, 0, done, 0, now.length);
        int[] doneT = s.getSyncedTypeKills();
        for (objects.EnemyType t : objects.EnemyType.values()) {
            int cur = st.getKills(t);
            int delta = cur - doneT[t.ordinal()];
            if (delta > 0) {
                profile.getKillsByType().merge(t.name(), delta, Integer::sum);
                doneT[t.ordinal()] = cur;
            }
            if (st.getSeen().contains(t)) {
                profile.getDiscovered().add(t.name());
            }
        }
    }

    /** Sinkronkan statistik ke profil, nilai pencapaian, simpan. Aman dipanggil berulang (hanya selisih yang dihitung). */
    public java.util.List<Achievement> syncAndEvaluate(GameSession s) {
        if (profile == null || s == null) {
            return java.util.List.of();
        }
        syncSession(s);
        java.util.List<Achievement> unlocked = AchievementManager.evaluate(profile, s, System.currentTimeMillis());
        s.getUnlocked().addAll(unlocked);
        save();
        return unlocked;
    }

    /** Menutup satu hasil permainan: sinkronkan statistik, hitung menang/kalah, catat riwayat, simpan. */
    public void recordResult(GameSession s, Result result) {
        if (profile == null || s == null) {
            return;
        }
        syncAndEvaluate(s);
        if (result == Result.VICTORY) {
            profile.setWins(profile.getWins() + 1);
        } else if (result == Result.DEFEAT) {
            profile.setLosses(profile.getLosses() + 1);
        }
        if (result != Result.ABANDONED) {
            profile.addHistory(new PlayerProfile.HistoryEntry(System.currentTimeMillis(),
                    s.getDifficulty().name(), s.getStats().getHighestWave(), s.getScore(), result.name(),
                    s.getStats().getEnemiesKilled()));
        }
        save();
    }

    // ------------------------------------------------------------------ disk

    public synchronized boolean save() {
        if (profile == null || profile.getName() == null || profile.getName().isBlank()) {
            return false;   // jangan pernah menimpa save valid dengan data kosong
        }
        Properties p = toProperties(profile);
        String sum = checksum(p);
        p.setProperty("checksum", sum);
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.createDirectories(file.getParent());
            if (Files.isRegularFile(file) && readValid(file) != null) {
                Files.copy(file, backupFile(), StandardCopyOption.REPLACE_EXISTING);
            }
            try (OutputStream out = Files.newOutputStream(tmp)) {
                p.store(new java.io.OutputStreamWriter(out, StandardCharsets.UTF_8), "Galaxy Striker profile");
            }
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            System.err.println("[Profile] Gagal menyimpan profil: " + e.getMessage());
            return false;
        }
    }

    public synchronized void load() {
        loadedFromBackup = false;
        profile = null;
        if (!Files.isRegularFile(file) && !Files.isRegularFile(backupFile())) {
            return;
        }
        PlayerProfile p = Files.isRegularFile(file) ? readValid(file) : null;
        if (p == null && Files.isRegularFile(file)) {
            try {
                Files.move(file, corruptFile(), StandardCopyOption.REPLACE_EXISTING);   // simpan untuk diperiksa
            } catch (IOException ignored) {
                // tidak fatal
            }
        }
        if (p == null) {
            p = Files.isRegularFile(backupFile()) ? readValid(backupFile()) : null;
            loadedFromBackup = p != null;
        }
        profile = p;
        if (profile != null) {
            GameSettings.getInstance().setLastPlayerName(profile.getName());
            if (loadedFromBackup) {
                save();   // pulihkan berkas utama dari backup
            }
        }
    }

    private static PlayerProfile readValid(Path f) {
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(f)) {
            p.load(new java.io.InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException | IllegalArgumentException e) {
            return null;
        }
        String stored = p.getProperty("checksum");
        p.remove("checksum");
        if (stored == null || !stored.equals(checksum(p))) {
            return null;
        }
        return fromProperties(p);
    }

    static String checksum(Properties p) {
        java.util.TreeMap<String, String> sorted = new java.util.TreeMap<>();
        for (String k : p.stringPropertyNames()) {
            sorted.put(k, p.getProperty(k));
        }
        CRC32 crc = new CRC32();
        for (var e : sorted.entrySet()) {
            crc.update((e.getKey() + "=" + e.getValue() + "\n").getBytes(StandardCharsets.UTF_8));
        }
        return Long.toHexString(crc.getValue());
    }

    private static Properties toProperties(PlayerProfile pr) {
        Properties p = new Properties();
        p.setProperty("version", "1");
        p.setProperty("name", pr.getName());
        p.setProperty("created", String.valueOf(pr.getCreatedAtMillis()));
        p.setProperty("playSeconds", String.valueOf(pr.getPlaySeconds()));
        p.setProperty("gamesStarted", String.valueOf(pr.getGamesStarted()));
        p.setProperty("wins", String.valueOf(pr.getWins()));
        p.setProperty("losses", String.valueOf(pr.getLosses()));
        p.setProperty("wavesCleared", String.valueOf(pr.getWavesCleared()));
        p.setProperty("enemiesKilled", String.valueOf(pr.getEnemiesKilled()));
        p.setProperty("bossesKilled", String.valueOf(pr.getBossesKilled()));
        p.setProperty("totalScore", String.valueOf(pr.getTotalScore()));
        p.setProperty("highScore", String.valueOf(pr.getHighScore()));
        p.setProperty("deaths", String.valueOf(pr.getDeaths()));
        p.setProperty("lastDifficulty", pr.getLastDifficulty());
        p.setProperty("fleet.formation", pr.getFleetFormation());
        p.setProperty("fleet.command", pr.getFleetCommand());
        p.setProperty("fleet.priority", pr.getFleetPriority());
        p.setProperty("fleet.custom", pr.getFleetCustom());
        p.setProperty("campaign", pr.getCampaign());
        p.setProperty("avatar", pr.hasAvatar() ? "1" : "0");
        int i = 0;
        for (PlayerProfile.HistoryEntry h : pr.getHistory()) {
            p.setProperty("history." + i++, h.timeMillis() + "|" + h.difficulty() + "|" + h.wave() + "|"
                    + h.score() + "|" + h.result() + "|" + h.kills());
        }
        for (var a : pr.getAchievements().entrySet()) {
            p.setProperty("ach." + a.getKey(), String.valueOf(a.getValue()));
        }
        for (var k : pr.getKillsByType().entrySet()) {
            p.setProperty("kt." + k.getKey(), String.valueOf(k.getValue()));
        }
        p.setProperty("discovered", String.join(",", pr.getDiscovered()));
        return p;
    }

    private static PlayerProfile fromProperties(Properties p) {
        String name = GameSettings.sanitizeName(p.getProperty("name", ""));
        if (name.isEmpty()) {
            return null;
        }
        PlayerProfile pr = new PlayerProfile(name, lng(p, "created", System.currentTimeMillis()));
        pr.setPlaySeconds(dbl(p, "playSeconds"));
        pr.setGamesStarted((int) lng(p, "gamesStarted", 0));
        pr.setWins((int) lng(p, "wins", 0));
        pr.setLosses((int) lng(p, "losses", 0));
        pr.setWavesCleared((int) lng(p, "wavesCleared", 0));
        pr.setEnemiesKilled((int) lng(p, "enemiesKilled", 0));
        pr.setBossesKilled((int) lng(p, "bossesKilled", 0));
        pr.setTotalScore(lng(p, "totalScore", 0));
        pr.setHighScore(lng(p, "highScore", 0));
        pr.setDeaths((int) lng(p, "deaths", 0));
        pr.setLastDifficulty(p.getProperty("lastDifficulty", "EASY"));
        pr.setFleetConfig(p.getProperty("fleet.formation", "BALANCED"), p.getProperty("fleet.command", "ATTACK"),
                p.getProperty("fleet.priority", "NEAREST"), p.getProperty("fleet.custom", ""));
        pr.setCampaign(p.getProperty("campaign", ""));
        pr.setAvatarSet("1".equals(p.getProperty("avatar", "0")));   // data lama tanpa kunci ini = tanpa foto
        for (int i = 0; i < PlayerProfile.MAX_HISTORY; i++) {
            String h = p.getProperty("history." + i);
            if (h == null) {
                break;
            }
            String[] f = h.split("\\|");
            if (f.length == 6) {
                try {
                    pr.getHistory().add(new PlayerProfile.HistoryEntry(Long.parseLong(f[0]), f[1],
                            Integer.parseInt(f[2]), Long.parseLong(f[3]), f[4], Integer.parseInt(f[5])));
                } catch (NumberFormatException ignored) {
                    // baris riwayat rusak dilewati
                }
            }
        }
        for (String d : p.getProperty("discovered", "").split(",")) {
            if (!d.isBlank()) {
                pr.getDiscovered().add(d.trim());
            }
        }
        for (String k : p.stringPropertyNames()) {
            if (k.startsWith("ach.")) {
                pr.getAchievements().put(k.substring(4), lng(p, k, 0));
            } else if (k.startsWith("kt.")) {
                pr.getKillsByType().put(k.substring(3), (int) lng(p, k, 0));
            }
        }
        return pr;
    }

    private static long lng(Properties p, String k, long fb) {
        try {
            return Long.parseLong(p.getProperty(k, String.valueOf(fb)).trim());
        } catch (NumberFormatException e) {
            return fb;
        }
    }

    private static double dbl(Properties p, String k) {
        try {
            return Double.parseDouble(p.getProperty(k, "0").trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}

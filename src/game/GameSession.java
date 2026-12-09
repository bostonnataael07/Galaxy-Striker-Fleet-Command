package game;

import combat.WeaponTier;
import systems.ResourceManager;
import utils.GameConfig;
import utils.GameSettings;

/**
 * Data satu permainan yang sedang berjalan (profil + progres ringan).
 * Disimpan ke database hanya pada checkpoint / stage selesai / game over / victory (Fase 9),
 * tidak pernah per frame.
 */
public class GameSession {

    private final String playerName;
    private final Difficulty difficulty;
    private int lives;
    private int currentWave = 1;
    private long score;
    private final ResourceManager resources;
    private WeaponTier weaponTier = WeaponTier.NORMAL;

    // --- Lapisan data (dipisah jelas):
    // 1) sementara pertempuran: BattleWorld (peluru, efek, bubble, overcharge) -> dibuang tiap wave
    // 2) resource milik pemain: 'resources' (selalu bertahan antar-wave)
    // 3) upgrade permanen sesi: weaponTier, lives, score, ultimate, kondisi hull/shield (shield tidak beregenerasi)
    // 4) profil permanen: game.ProfileManager (disimpan ke disk saat sesi berakhir)
    private final SessionStats stats = new SessionStats();
    private final fleet.FleetManager fleet = new fleet.FleetManager();
    private boolean hasCarry;
    private double carryHull;
    private double carryShield;
    private double carryUlt;
    private int clearedWaves;
    private final long[] syncedToProfile = new long[6];
    private final int[] syncedTypeKills = new int[objects.EnemyType.values().length];
    private final long startedAtMillis = System.currentTimeMillis();

    // checkpoint di awal wave 1, 5, 10 (dalam memori; disimpan ke database pada Fase 9)
    private int checkpointWave = 1;
    private long checkpointScore;
    private WeaponTier checkpointTier = WeaponTier.NORMAL;
    private ResourceManager checkpointResources;
    private String checkpointFleet = "";
    private int checkpointCleared;

    public GameSession(String playerName, Difficulty difficulty) {
        String clean = GameSettings.sanitizeName(playerName == null ? "" : playerName);
        this.playerName = clean.isEmpty() ? GameConfig.DEFAULT_PLAYER_NAME : clean;
        this.difficulty = difficulty == null ? Difficulty.EASY : difficulty;
        this.lives = this.difficulty.getStartingLives();
        this.resources = ResourceManager.startingFor(this.difficulty);
        this.checkpointResources = this.resources.copy();
        this.fleet.setProgressListener(this::savePreparation);
    }

    /**
     * Menyimpan kampanye setelah perubahan di Fleet Command Center (rekrut, latih, repair, upgrade senjata) agar
     * progres armada tidak hilang bila pemain keluar sebelum wave berikutnya selesai. Resource ikut tersimpan
     * pada snapshot yang sama, sehingga tidak ada selisih biaya yang bisa dieksploitasi.
     */
    public void savePreparation() {
        ProfileManager pm = ProfileManager.getInstance();
        if (!pm.hasProfile()) {
            return;
        }
        pm.getProfile().setCampaign(exportCampaign(currentWave));
        pm.save();
    }

    public String getPlayerName() { return playerName; }
    public Difficulty getDifficulty() { return difficulty; }
    public int getLives() { return lives; }
    public int getCurrentWave() { return currentWave; }
    public long getScore() { return score; }

    public void addScore(long points) {
        if (points > 0) {
            score += points;
            stats.addScoreEarned(points);
        }
    }

    public boolean loseLife() {
        lives = Math.max(0, lives - 1);
        return lives > 0;
    }

    public void advanceWave() {
        currentWave = Math.min(GameConfig.TOTAL_WAVES, currentWave + 1);
    }

    public ResourceManager getResources() { return resources; }
    public SessionStats getStats() { return stats; }
    public fleet.FleetManager getFleet() { return fleet; }
    /** Penanda statistik yang sudah dikirim ke profil (dipakai ProfileManager agar tidak menghitung ganda). */
    public long[] getSyncedToProfile() { return syncedToProfile; }
    private final java.util.List<Achievement> unlocked = new java.util.ArrayList<>();
    public java.util.List<Achievement> getUnlocked() { return unlocked; }
    public int[] getSyncedTypeKills() { return syncedTypeKills; }
    public int getClearedWaves() { return clearedWaves; }
    public long getStartedAtMillis() { return startedAtMillis; }

    public void markWaveCleared(int wave) {
        clearedWaves++;
        stats.waveCleared(wave);
        fleet.setClearedWave(wave);
    }

    /** Menyimpan kondisi pemain di akhir wave agar dibawa ke wave berikutnya (tidak di-reset). */
    public void captureFrom(objects.Player p) {
        hasCarry = true;
        carryHull = p.getHp();
        carryShield = p.getShield();
        carryUlt = p.getUltCharge();
    }

    /**
     * Menerapkan kondisi bawaan ke pemain baru. Aturan antar-wave: hull pulih 30 poin, shield DIBAWA apa adanya
     * (tidak pulih otomatis), Ultimate dipertahankan, efek sementara (bubble/overcharge) berakhir.
     */
    public void applyTo(objects.Player p) {
        if (!hasCarry) {
            return;
        }
        double hull = Math.min(objects.Player.MAX_HP, Math.max(1, carryHull) + BETWEEN_WAVE_HULL_REPAIR);
        p.restoreState(hull, carryShield, carryUlt);
    }

    public static final int BETWEEN_WAVE_HULL_REPAIR = 30;

    private boolean defeatRecorded;

    public boolean isDefeatRecorded() { return defeatRecorded; }

    public void setDefeatRecorded(boolean v) { defeatRecorded = v; }

    public boolean hasCarry() { return hasCarry; }
    public WeaponTier getWeaponTier() { return weaponTier; }
    public int getCheckpointWave() { return checkpointWave; }

    public void setWeaponTier(WeaponTier tier) {
        this.weaponTier = tier == null ? WeaponTier.NORMAL : tier;
        fleet.syncPlayerWeapon(this.weaponTier);   // Clone Ship mengikuti level senjata pemain seketika
    }

    public void setLives(int lives) {
        this.lives = Math.max(0, lives);
    }

    public static boolean isCheckpointWave(int wave) {
        return wave == 1 || wave == 5 || wave == 10;
    }

    /** Dipanggil di awal wave: bila wave ini checkpoint, simpan kondisi sesi saat ini. */
    public void saveCheckpointIfDue() {
        if (isCheckpointWave(currentWave)) {
            checkpointWave = currentWave;
            checkpointScore = score;
            checkpointTier = weaponTier;
            checkpointResources = resources.copy();
            checkpointFleet = fleet.exportProgress();
            checkpointCleared = clearedWaves;
        }
    }

    /** Kembali ke checkpoint terakhir dengan nyawa penuh (dipakai setelah Game Over). */
    public void restoreCheckpoint() {
        currentWave = checkpointWave;
        score = checkpointScore;
        weaponTier = checkpointTier;
        fleet.syncPlayerWeapon(weaponTier);
        lives = difficulty.getStartingLives();
        defeatRecorded = false;
        hasCarry = false;     // retry dari checkpoint: hull/shield penuh, Ultimate kosong
        if (!checkpointFleet.isEmpty()) {
            fleet.restoreProgress(checkpointFleet);   // level/EXP kapal kembali ke kondisi checkpoint
        }
        clearedWaves = checkpointCleared;
        ResourceManager snap = checkpointResources.copy();
        for (systems.ResourceType t : systems.ResourceType.values()) {
            int diff = snap.get(t) - resources.get(t);
            if (diff > 0) {
                resources.add(t, diff);
            } else if (diff < 0) {
                resources.spend(t, -diff);
            }
        }
    }

    // ------------------------------------------------------------------ penyimpanan kampanye (profil)

    /**
     * Menyimpan kampanye ke profil: pada stage clear (wave berikutnya) dan saat kalah (checkpoint terakhir).
     * Tidak pernah dipanggil per frame.
     */
    public void saveCampaign(boolean cleared) {
        ProfileManager pm = ProfileManager.getInstance();
        if (!pm.hasProfile()) {
            return;
        }
        pm.getProfile().setCampaign(cleared ? exportCampaign(Math.min(GameConfig.TOTAL_WAVES, currentWave + 1)) : exportCheckpointCampaign());
        pm.save();
    }

    private static String res(ResourceManager r) {
        StringBuilder sb = new StringBuilder();
        for (systems.ResourceType t : systems.ResourceType.values()) {
            sb.append(r.get(t)).append(',');
        }
        return sb.toString();
    }

    /** Snapshot kampanye saat ini sebagai teks: versi|kesulitan|wave|skor|tier|nyawa|resource|dibersihkan|armada. */
    public String exportCampaign(int nextWave) {
        return "1|" + difficulty.name() + "|" + nextWave + "|" + score + "|" + weaponTier.name() + "|" + lives + "|"
                + res(resources) + "|" + clearedWaves + "|" + fleet.exportProgress();
    }

    private String exportCheckpointCampaign() {
        return "1|" + difficulty.name() + "|" + checkpointWave + "|" + checkpointScore + "|" + checkpointTier.name() + "|"
                + difficulty.getStartingLives() + "|" + res(checkpointResources) + "|" + checkpointCleared + "|" + checkpointFleet;
    }

    /** Membuat sesi dari teks kampanye tersimpan; null bila data tidak valid (tidak pernah melempar). */
    public static GameSession fromCampaign(String name, String data) {
        if (data == null || data.isBlank()) {
            return null;
        }
        try {
            String[] p = data.split("\\|", 9);
            if (!"1".equals(p[0]) || p.length < 9) {
                return null;
            }
            GameSession s = new GameSession(name, Difficulty.valueOf(p[1]));
            s.currentWave = Math.max(1, Math.min(GameConfig.TOTAL_WAVES, Integer.parseInt(p[2])));
            s.score = Math.max(0, Long.parseLong(p[3]));
            s.weaponTier = WeaponTier.valueOf(p[4]);
            s.fleet.syncPlayerWeapon(s.weaponTier);
            s.lives = Math.max(1, Integer.parseInt(p[5]));
            String[] rv = p[6].split(",");
            systems.ResourceType[] types = systems.ResourceType.values();
            for (int i = 0; i < types.length && i < rv.length; i++) {
                int want = Math.max(0, Integer.parseInt(rv[i].trim()));
                int diff = want - s.resources.get(types[i]);
                if (diff > 0) s.resources.add(types[i], diff); else if (diff < 0) s.resources.spend(types[i], -diff);
            }
            s.clearedWaves = Math.max(0, Integer.parseInt(p[7]));
            s.fleet.importProgress(p[8]);
            s.checkpointWave = s.currentWave;
            s.checkpointScore = s.score;
            s.checkpointTier = s.weaponTier;
            s.checkpointResources = s.resources.copy();
            s.checkpointFleet = s.fleet.exportProgress();
            s.checkpointCleared = s.clearedWaves;
            return s;
        } catch (RuntimeException e) {
            return null;
        }
    }
}

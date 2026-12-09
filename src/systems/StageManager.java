package systems;

import combat.BattleWorld;
import game.GameSession;
import objects.Player;

import java.util.Random;

/**
 * Mengelola satu wave dari awal sampai selesai: intro -> bertempur -> clear / gagal.
 * Memiliki BattleWorld dan WaveManager, serta memindahkan hasil (skor, nyawa, tier senjata) ke GameSession.
 */
public class StageManager {

    public enum Status { INTRO, RUNNING, CLEARED, FAILED, VICTORY }

    public static final double INTRO_TIME = 2.5;
    public static final double CLEAR_PANEL_DELAY = 2.2;
    public static final double FAIL_PANEL_DELAY = 2.0;

    private final GameSession session;
    private final int wave;
    private final BattleWorld world;
    private final WaveManager waves;
    private Status status = Status.INTRO;
    private double timer;
    private boolean banked;
    private java.util.List<fleet.FleetManager.ExpGain> expGains = new java.util.ArrayList<>();
    private java.util.List<fleet.ShipType> newShips = new java.util.ArrayList<>();
    private final int livesAtStart;
    private long waveBonus;

    private java.util.Map<ResourceType, Integer> reward = new java.util.EnumMap<>(ResourceType.class);
    private int collectedAtStart;

    public StageManager(GameSession session, Random rng) {
        this.session = session;
        this.livesAtStart = session.getLives();
        this.collectedAtStart = session.getStats().getResourcesCollected();
        this.wave = session.getCurrentWave();
        session.saveCheckpointIfDue();
        this.world = new BattleWorld(session.getDifficulty(), wave, session.getLives(),
                session.getWeaponTier(), session.getResources(), rng);
        this.world.setStats(session.getStats());
        this.world.setFleet(session.getFleet());
        session.getStats().reachWave(wave);
        session.applyTo(world.getPlayer());
        this.waves = new WaveManager(wave, session.getDifficulty());
    }

    /** Bonus wave tanpa kehilangan nyawa (selain reward tetap). */
    public static final int FLAWLESS_ENERGY = 1;
    public static final int FLAWLESS_REPAIR = 1;

    /** Reward tetap setelah wave selesai: resource yang LANGSUNG ditambahkan ke inventori sesi. */
    public static java.util.Map<ResourceType, Integer> rewardFor(int wave) {
        java.util.Map<ResourceType, Integer> r = new java.util.EnumMap<>(ResourceType.class);
        // Fase 6 (lihat docs/EKONOMI_FASE6.md): Energy Core, Repair Module dan Weapon Chip dinaikkan karena Fase 5
        // masih terlalu langka; Scrap Metal tetap yang paling umum.
        r.put(ResourceType.SCRAP_METAL, 30 + 8 * wave);
        r.put(ResourceType.WEAPON_CHIP, 1 + (wave % 2 == 0 ? 1 : 0) + (wave % 5 == 0 ? 1 : 0));
        r.put(ResourceType.REPAIR_MODULE, 1 + (wave % 3 == 0 ? 1 : 0));
        r.put(ResourceType.ENERGY_CORE, wave >= 2 ? 1 + (wave % 4 == 0 ? 1 : 0) : 0);
        if (wave == 10) {          // bonus boss The Destroyer
            r.merge(ResourceType.SCRAP_METAL, 80, Integer::sum);
            r.merge(ResourceType.WEAPON_CHIP, 4, Integer::sum);
            r.merge(ResourceType.ENERGY_CORE, 3, Integer::sum);
            r.merge(ResourceType.REPAIR_MODULE, 3, Integer::sum);
        }
        if (wave == 15) {          // bonus penutup kampanye (Galactic Overlord)
            r.merge(ResourceType.SCRAP_METAL, 120, Integer::sum);
            r.merge(ResourceType.WEAPON_CHIP, 5, Integer::sum);
            r.merge(ResourceType.ENERGY_CORE, 4, Integer::sum);
            r.merge(ResourceType.REPAIR_MODULE, 4, Integer::sum);
        }
        r.values().removeIf(v -> v <= 0);
        return r;
    }

    /** Kondisi wave: semua musuh wajib sudah muncul DAN tidak ada yang tersisa (aktif/animasi mati/antrean). */
    /** Musuh yang dijadwalkan tetapi belum muncul. */
    public int getUnspawnedCount() { return waves.getTotalEnemies() - waves.getSpawnedCount(); }

    /** Musuh yang hidup di arena (belum masuk animasi kematian). */
    public int getActiveEnemyCount() {
        int n = 0;
        for (objects.Enemy e : world.getEnemies()) {
            if (e.getLife() == objects.Enemy.Life.ACTIVE) {
                n++;
            }
        }
        return n;
    }

    /** Musuh yang sedang memainkan animasi kematian (masih dihitung sampai benar-benar dihapus). */
    public int getDyingEnemyCount() {
        int n = 0;
        for (objects.Enemy e : world.getEnemies()) {
            if (e.getLife() == objects.Enemy.Life.DYING) {
                n++;
            }
        }
        return n;
    }

    /** Wave baru dianggap selesai bila: semua jadwal muncul, tidak ada musuh aktif/sekarat, antrean spawn kosong. */
    public boolean isWaveResolved() {
        return waves.isFinished() && world.getArenaEnemyCount() == 0 && world.getPendingSpawnCount() == 0;
    }

    public java.util.Map<ResourceType, Integer> getReward() { return reward; }
    public int getResourcesCollectedThisWave() { return world.getStats().getResourcesCollected() - collectedAtStart; }

    public void update(double dt) {
        timer += dt;
        world.update(dt);
        Player p = world.getPlayer();
        switch (status) {
            case INTRO -> {
                if (timer >= INTRO_TIME) {
                    status = Status.RUNNING;
                    timer = 0;
                }
            }
            case RUNNING -> {
                waves.update(dt, world);
                if (p.isDead()) {
                    status = Status.FAILED;
                    session.getStats().addDeath();
                    timer = 0;
                    expGains = session.getFleet().awardWaveExp(wave, false);
                    bank(false);
                } else if (isWaveResolved()) {
                    status = wave >= utils.GameConfig.TOTAL_WAVES ? Status.VICTORY : Status.CLEARED;
                    timer = 0;
                    waveBonus = 500L * wave;
                    reward = rewardFor(wave);
                    if (p.getLives() >= livesAtStart) {      // bonus tanpa kehilangan nyawa
                        reward.merge(ResourceType.ENERGY_CORE, FLAWLESS_ENERGY, Integer::sum);
                        reward.merge(ResourceType.REPAIR_MODULE, FLAWLESS_REPAIR, Integer::sum);
                    }
                    for (var en : reward.entrySet()) {
                        session.getResources().add(en.getKey(), en.getValue());
                        session.getStats().addResources(en.getValue());
                    }
                    session.markWaveCleared(wave);
                    expGains = session.getFleet().awardWaveExp(wave, true);
                    newShips = session.getFleet().newlyUnlockedAt(wave);
                    world.pushWarning("warn.wave.done", 2, null);
                    session.getStats().recordWaveOutcome(p.getLives() < livesAtStart);
                    bank(true);
                    if (status == Status.VICTORY) {
                        session.getStats().setVictory();
                    }
                }
            }
            default -> {
            }
        }
    }

    /** Memindahkan hasil wave ke sesi (sekali saja). */
    private void bank(boolean cleared) {
        if (banked) {
            return;
        }
        banked = true;
        session.addScore(world.getScore() + (cleared ? waveBonus : 0));
        session.setWeaponTier(world.getPlayer().getWeapon().getTier());
        session.setLives(world.getPlayer().getLives());
        session.captureFrom(world.getPlayer());
        session.saveCampaign(cleared);
    }

    public boolean isPanelReady() {
        return switch (status) {
            case CLEARED -> timer >= CLEAR_PANEL_DELAY;
            case FAILED -> timer >= FAIL_PANEL_DELAY;
            case VICTORY -> timer >= 3.0;
            default -> false;
        };
    }

    /** EXP armada yang dibagikan di akhir wave (kosong sebelum wave berakhir). */
    public java.util.List<fleet.FleetManager.ExpGain> getExpGains() { return expGains; }
    /** Kapal yang rekrutmennya terbuka karena wave ini selesai (alasan cerita ada di lore). */
    public java.util.List<fleet.ShipType> getNewShips() { return newShips; }

    public Status getStatus() { return status; }
    public BattleWorld getWorld() { return world; }
    public WaveManager getWaves() { return waves; }
    public int getWave() { return wave; }
    public double getTimer() { return timer; }
    public long getWaveBonus() { return waveBonus; }
    public GameSession getSession() { return session; }
}

package systems;

import combat.BattleWorld;
import combat.WeaponTier;
import game.Difficulty;
import game.GameSession;
import objects.Enemy;
import objects.EnemyType;
import objects.PowerUp;
import org.junit.jupiter.api.Test;
import utils.GameConfig;

import java.util.ArrayList;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** Satu tes (atau lebih) untuk setiap bug yang dilaporkan pada revisi besar. */
class BugRegressionTest {

    private static void run(StageManager st, double seconds) {
        for (int i = 0; i < (int) (seconds * 60); i++) {
            st.update(1.0 / 60);
        }
    }

    /** Memainkan wave dengan membunuh semua musuh begitu muncul sampai CLEARED. */
    private static void clearWave(StageManager st) {
        st.getWorld().setSoundEnabled(false);
        run(st, StageManager.INTRO_TIME + 0.1);
        for (int i = 0; i < 60 * 90 && st.getStatus() == StageManager.Status.RUNNING; i++) {
            st.update(1.0 / 60);
            for (Enemy e : new ArrayList<>(st.getWorld().getEnemies())) {
                if (e.hasEntered() || e.getY() > 10) {
                    st.getWorld().killEnemy(e);
                }
            }
        }
        assertEquals(StageManager.Status.CLEARED, st.getStatus());
    }

    // ---- BUG 1: resource / upgrade / statistik tidak boleh reset antar-wave

    @Test
    void resourcesUpgradesAndStatsSurviveWaveTransition() {
        GameSession s = new GameSession("Tes", Difficulty.EASY);
        StageManager w1 = new StageManager(s, new Random(1));
        w1.getWorld().setSoundEnabled(false);
        run(w1, 3);
        // pemain memungut resource + power-up senjata di tengah wave
        w1.getWorld().collectPowerUp(new PowerUp(PowerUp.Type.RES_SCRAP, 100, 100, 25));
        w1.getWorld().collectPowerUp(new PowerUp(PowerUp.Type.WEAPON_UP, 100, 100, 1));
        int scrapInWave = s.getResources().get(ResourceType.SCRAP_METAL);
        assertTrue(scrapInWave >= 25 + ResourceManager.startingFor(Difficulty.EASY).get(ResourceType.SCRAP_METAL));
        clearWave(w1);
        int scrapAfterClear = s.getResources().get(ResourceType.SCRAP_METAL);
        assertTrue(scrapAfterClear >= scrapInWave, "reward wave menambah, bukan mengurangi");
        assertEquals(WeaponTier.DOUBLE, s.getWeaponTier(), "upgrade senjata harus dibawa");
        int kills = s.getStats().getEnemiesKilled();
        assertTrue(kills > 0);

        s.advanceWave();
        StageManager w2 = new StageManager(s, new Random(2));
        assertEquals(scrapAfterClear, s.getResources().get(ResourceType.SCRAP_METAL), "wave baru tidak me-reset resource");
        assertEquals(WeaponTier.DOUBLE, w2.getWorld().getPlayer().getWeapon().getTier());
        assertEquals(s.getLives(), w2.getWorld().getPlayer().getLives());
        assertEquals(kills, s.getStats().getEnemiesKilled(), "statistik dibawa antar-wave");
        w2.getWorld().setSoundEnabled(false);
        run(w2, 3);
        clearWave(w2);
        assertTrue(s.getStats().getEnemiesKilled() > kills, "statistik terus bertambah");
        assertEquals(2, s.getStats().getWavesCleared());
    }

    @Test
    void rewardIsShownAndBankedExactlyOnce() {
        GameSession s = new GameSession("Tes", Difficulty.EASY);
        StageManager st = new StageManager(s, new Random(3));
        int before = s.getResources().get(ResourceType.SCRAP_METAL);
        clearWave(st);
        assertFalse(st.getReward().isEmpty(), "reward wave harus ada untuk ditampilkan");
        int afterClear = s.getResources().get(ResourceType.SCRAP_METAL);
        int rewardScrap = st.getReward().getOrDefault(ResourceType.SCRAP_METAL, 0);
        run(st, 5);   // update berikutnya tidak boleh menambah reward lagi (pickup loot yang jatuh boleh)
        assertTrue(s.getResources().get(ResourceType.SCRAP_METAL) - afterClear < rewardScrap,
                "reward wave tidak boleh dibayarkan dua kali");
        assertTrue(afterClear > before);
    }

    @Test
    void playerHullCarriesOverWithBetweenWaveRepairOnly() {
        GameSession s = new GameSession("Tes", Difficulty.EASY);
        StageManager w1 = new StageManager(s, new Random(4));
        w1.getWorld().setSoundEnabled(false);
        run(w1, 3);
        w1.getWorld().getPlayer().takeDamage(Objects40());
        double hullAfterHit = w1.getWorld().getPlayer().getHp();
        assertTrue(hullAfterHit < objects.Player.MAX_HP);
        clearWave(w1);
        s.advanceWave();
        StageManager w2 = new StageManager(s, new Random(5));
        double hull = w2.getWorld().getPlayer().getHp();
        assertTrue(hull > hullAfterHit - 0.001, "hull tidak mundur");
        assertEquals(Math.min(objects.Player.MAX_HP, hullAfterHit + GameSession.BETWEEN_WAVE_HULL_REPAIR), hull, 0.5);
    }

    private static int Objects40() { return objects.Player.MAX_SHIELD + 40; }

    // ---- BUG 2: wave tidak boleh selesai selama masih ada musuh

    @Test
    void waveDoesNotClearWhileAnEnemyIsStillAlive() {
        GameSession s = new GameSession("Tes", Difficulty.EASY);
        StageManager st = new StageManager(s, new Random(6));
        BattleWorld w = st.getWorld();
        w.setSoundEnabled(false);
        w.setFleet(null);   // armada tidak boleh menembak 'survivor' selama pengujian ini
        run(st, StageManager.INTRO_TIME + 0.1);
        // habiskan jadwal spawn, sisakan satu musuh hidup
        Enemy survivor = null;
        for (int i = 0; i < 60 * 60 && !(st.getWaves().isFinished()); i++) {
            st.update(1.0 / 60);
            for (Enemy e : new ArrayList<>(w.getEnemies())) {
                if (survivor == null) {
                    survivor = e;
                } else if (e != survivor) {
                    w.killEnemy(e);
                }
            }
        }
        assertTrue(st.getWaves().isFinished());
        assertNotNull(survivor);
        for (int i = 0; i < 60 * 40; i++) {   // 40 dtk: musuh tetap hidup -> wave tetap berjalan
            st.update(1.0 / 60);
            if (st.getStatus() != StageManager.Status.RUNNING) break;
            if (w.getPlayer().isDead()) break;
        }
        if (!w.getPlayer().isDead()) {
            assertEquals(StageManager.Status.RUNNING, st.getStatus());
            assertTrue(survivor.isActive(), "musuh hidup tidak boleh hilang");
            assertFalse(st.isWaveResolved());
        }
    }

    @Test
    void dyingEnemyStillCountsUntilRemoved() {
        GameSession s = new GameSession("Tes", Difficulty.EASY);
        StageManager st = new StageManager(s, new Random(7));
        BattleWorld w = st.getWorld();
        w.setSoundEnabled(false);
        Enemy e = Enemy.create(EnemyType.SCOUT_FIGHTER, 640, 200, Difficulty.EASY, 1);
        w.spawnEnemy(e);
        w.update(1.0 / 60);
        w.killEnemy(e);
        assertEquals(Enemy.Life.DYING, e.getLife());
        assertEquals(1, w.getArenaEnemyCount(), "musuh yang sedang animasi mati masih dihitung");
        for (int i = 0; i < 40; i++) w.update(1.0 / 60);
        assertEquals(Enemy.Life.DEAD, e.getLife());
        assertEquals(0, w.getArenaEnemyCount());
    }

    @Test
    void spawnedAndUnspawnedAreBothCountedBeforeClear() {
        GameSession s = new GameSession("Tes", Difficulty.EASY);
        StageManager st = new StageManager(s, new Random(8));
        assertEquals(st.getWaves().getTotalEnemies(), st.getUnspawnedCount());
        assertFalse(st.isWaveResolved(), "belum ada yang muncul bukan berarti selesai");
    }

    // ---- BUG 3: musuh tidak boleh menghilang / menembus batas arena

    @Test
    void noEnemyTypeEverLeavesTheArenaOrVanishesWhileAlive() {
        for (EnemyType t : EnemyType.values()) {
            if (t.isBoss()) continue;
            BattleWorld w = new BattleWorld(Difficulty.HARD, 9, 999, WeaponTier.NORMAL, new ResourceManager(), new Random(11));
            w.setSoundEnabled(false);
            Enemy e = Enemy.create(t, 400, -60, Difficulty.HARD, 9);
            w.spawnEnemy(e);
            boolean entered = false;
            for (int i = 0; i < 60 * 150; i++) {
                w.update(1.0 / 60);
                if (e.isDead()) {
                    break;   // gugur karena menabrak pemain/ditembak = akhir hidup yang sah, bukan menghilang
                }
                assertTrue(e.isActive(), t + " menghilang saat masih hidup (detik " + i / 60.0 + ")");
                if (e.hasEntered()) entered = true;
                if (entered) {
                    assertTrue(e.getX() >= 0 && e.getX() <= GameConfig.WIDTH, t + " keluar arena (x=" + e.getX() + ")");
                    assertTrue(e.getY() >= 0 && e.getY() <= GameConfig.HEIGHT, t + " keluar arena (y=" + e.getY() + ")");
                }
            }
            assertTrue(entered, t + " harus masuk arena");
        }
    }

    @Test
    void phantomCloakIsDeliberateAndItIsStillKillable() {
        BattleWorld w = new BattleWorld(Difficulty.EASY, 8, 999, WeaponTier.NORMAL, new ResourceManager(), new Random(12));
        w.setSoundEnabled(false);
        Enemy p = Enemy.create(EnemyType.PHANTOM, 640, 200, Difficulty.EASY, 8);
        w.spawnEnemy(p);
        boolean sawCloak = false, killable = false;
        for (int i = 0; i < 60 * 40 && !killable; i++) {
            w.update(1.0 / 60);
            if (!p.isTargetable() && p.isActive()) sawCloak = true;
            if (p.isTargetable()) {
                for (int k = 0; k < 40 && !p.isDead(); k++) p.takeDamage(10);
                killable = p.isDead();
            }
        }
        assertTrue(killable, "Phantom harus tetap bisa dikalahkan");
    }

    @Test
    void playerBulletsAndEnemyBulletsAreRemovedOutsideTheArena() {
        BattleWorld w = new BattleWorld(Difficulty.EASY, 1, 3, WeaponTier.NORMAL, new ResourceManager(), new Random(13));
        w.setSoundEnabled(false);
        w.getPlayer().setFiring(true);
        for (int i = 0; i < 60 * 3; i++) w.update(1.0 / 60);
        w.getPlayer().setFiring(false);
        for (int i = 0; i < 60 * 3; i++) w.update(1.0 / 60);
        assertEquals(0, w.getBullets().size(), "peluru yang keluar arena harus dihapus");
    }
}

package systems;

import combat.BattleWorld;
import combat.WeaponTier;
import game.Difficulty;
import game.GameSession;
import objects.Enemy;
import objects.EnemyType;
import org.junit.jupiter.api.Test;
import utils.SoundIds;

import java.io.InputStream;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class WaveEnemyStageTest {

    @Test
    void sixEnemyTypesHaveDistinctStats() {
        assertEquals(6, EnemyType.regularCount());
        Set<String> sig = new HashSet<>();
        for (EnemyType t : EnemyType.values()) {
            if (t.isBoss()) continue;
            sig.add(t.getBaseHp() + "/" + t.getSpeed() + "/" + t.getContactDamage() + "/" + t.getBulletDamage());
        }
        assertEquals(6, sig.size());
    }

    @Test
    void eachEnemyTypeHasItsOwnBehaviourClass() {
        Set<Class<?>> classes = new HashSet<>();
        for (EnemyType t : EnemyType.values()) {
            if (t.isBoss()) continue;
            classes.add(Enemy.create(t, 600, -50, Difficulty.EASY, 5).getClass());
        }
        assertEquals(6, classes.size());
    }

    @Test
    void enemiesActuallyMoveAndFireOverTime() {
        for (EnemyType t : EnemyType.values()) {
            if (t.isBoss()) continue;
            BattleWorld w = new BattleWorld(Difficulty.HARD, 8, 3, WeaponTier.NORMAL, new ResourceManager(), new Random(7));
            w.setSoundEnabled(false);
            Enemy e = Enemy.create(t, 640, 100, Difficulty.HARD, 8);
            w.spawnEnemy(e);
            double x0 = e.getX(), y0 = e.getY();
            boolean fired = false;
            for (int i = 0; i < 60 * 12 && !fired; i++) {
                w.update(1.0 / 60);
                fired = w.getBullets().stream().anyMatch(b -> b.getOwner() == combat.Projectile.Owner.ENEMY);
            }
            assertTrue(Math.hypot(e.getX() - x0, e.getY() - y0) > 5, t + " harus bergerak");
            assertTrue(fired, t + " harus menembak/menjatuhkan bom");
        }
    }

    @Test
    void hardEnemiesAreTougherThanEasyAndScaleWithWave() {
        Enemy easy = Enemy.create(EnemyType.HEAVY_CRUISER, 0, 0, Difficulty.EASY, 1);
        Enemy hard = Enemy.create(EnemyType.HEAVY_CRUISER, 0, 0, Difficulty.HARD, 1);
        Enemy late = Enemy.create(EnemyType.HEAVY_CRUISER, 0, 0, Difficulty.HARD, 14);
        assertTrue(hard.getMaxHp() > easy.getMaxHp());
        assertTrue(late.getMaxHp() > hard.getMaxHp());
    }

    @Test
    void armorReducesDamageButNeverBelowOne() {
        Enemy h = Enemy.create(EnemyType.ELITE_GUARDIAN, 600, 200, Difficulty.EASY, 1);
        double before = h.getHp();
        assertEquals(1, h.takeDamage(1));
        assertEquals(before - 1, h.getHp(), 0.001);
        assertEquals(10 - h.getArmor(), h.takeDamage(10));
    }

    @Test
    void fifteenWavesExistAndBossWavesAreTen_andFifteen() {
        for (int w = 1; w <= 15; w++) {
            boolean boss = WaveManager.isBossWave(w);
            assertEquals(w == 10 || w == 15, boss, "wave " + w);
            if (!boss) assertFalse(WaveManager.build(w).isEmpty(), "wave " + w + " harus punya musuh");
        }
    }

    @Test
    void phantomAndEliteAppearFromWave7_andDifficultyGrows() {
        for (int w = 1; w <= 6; w++) {
            for (WaveManager.SpawnEvent e : WaveManager.build(w)) {
                assertNotEquals(EnemyType.PHANTOM, e.getType(), "wave " + w);
                assertNotEquals(EnemyType.ELITE_GUARDIAN, e.getType(), "wave " + w);
            }
        }
        boolean phantom = false, elite = false;
        for (int w = 7; w <= 9; w++) {
            for (WaveManager.SpawnEvent e : WaveManager.build(w)) {
                phantom |= e.getType() == EnemyType.PHANTOM;
                elite |= e.getType() == EnemyType.ELITE_GUARDIAN;
            }
        }
        assertTrue(phantom && elite);
        assertTrue(WaveManager.build(14).size() > WaveManager.build(1).size());
    }

    @Test
    void stageFlowIntroRunningCleared() {
        GameSession s = new GameSession("Tes", Difficulty.EASY);
        StageManager st = new StageManager(s, new Random(5));
        st.getWorld().setSoundEnabled(false);
        assertEquals(StageManager.Status.INTRO, st.getStatus());
        for (int i = 0; i < 60 * 3; i++) st.update(1.0 / 60);
        assertEquals(StageManager.Status.RUNNING, st.getStatus());
        // bunuh semua musuh begitu muncul
        for (int i = 0; i < 60 * 60 && st.getStatus() == StageManager.Status.RUNNING; i++) {
            st.update(1.0 / 60);
            for (Enemy e : new java.util.ArrayList<>(st.getWorld().getEnemies())) st.getWorld().killEnemy(e);
        }
        assertEquals(StageManager.Status.CLEARED, st.getStatus());
        assertTrue(st.getWaveBonus() > 0);
    }

    @Test
    void bossWaveRunsInsteadOfPending() {
        GameSession s = new GameSession("Tes", Difficulty.EASY);
        while (s.getCurrentWave() < 10) s.advanceWave();
        StageManager st = new StageManager(s, new Random(5));
        for (int i = 0; i < 60 * 8; i++) st.update(1.0 / 60);
        assertEquals(StageManager.Status.RUNNING, st.getStatus());
        assertTrue(st.getWorld().getEnemies().stream().anyMatch(objects.Enemy::isBoss));
    }

    @Test
    void checkpointsAtWaves1_5_10_restoreState() {
        GameSession s = new GameSession("Tes", Difficulty.EASY);
        while (s.getCurrentWave() < 5) s.advanceWave();
        s.saveCheckpointIfDue();
        assertEquals(5, s.getCheckpointWave());
        s.setWeaponTier(WeaponTier.TRIPLE);
        s.advanceWave();
        s.restoreCheckpoint();
        assertEquals(5, s.getCurrentWave());
    }

    @Test
    void resourceManagerSpendsCapsAndRejectsOverspend() {
        ResourceManager r = new ResourceManager();
        assertFalse(r.spend(ResourceType.SCRAP_METAL, 1));
        r.add(ResourceType.SCRAP_METAL, 5000);
        assertEquals(ResourceManager.CAP, r.get(ResourceType.SCRAP_METAL));
        assertTrue(r.spend(ResourceType.SCRAP_METAL, 100));
        assertEquals(ResourceManager.CAP - 100, r.get(ResourceType.SCRAP_METAL));
        assertTrue(ResourceManager.startingFor(Difficulty.EASY).get(ResourceType.SCRAP_METAL)
                > ResourceManager.startingFor(Difficulty.HARD).get(ResourceType.SCRAP_METAL));
    }

    @Test
    void allSfxFilesExistAndAreValidWav() throws Exception {
        for (String id : SoundIds.ALL_SFX) {
            try (InputStream in = WaveEnemyStageTest.class.getResourceAsStream("/resources/sounds/" + id + ".wav")) {
                assertNotNull(in, "WAV hilang: " + id);
                try (var ais = javax.sound.sampled.AudioSystem.getAudioInputStream(new java.io.BufferedInputStream(in))) {
                    assertTrue(ais.getFrameLength() > 500, id);
                }
            }
        }
    }
}

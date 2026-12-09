package phase4;

import combat.Ability;
import combat.BattleWorld;
import combat.WeaponTier;
import fleet.FleetManager;
import fleet.FleetShip;
import fleet.ShipType;
import game.Difficulty;
import game.GameSession;
import objects.Boss;
import objects.Enemy;
import objects.EnemyType;
import objects.Player;
import org.junit.jupiter.api.Test;
import systems.ResourceManager;
import systems.ResourceType;
import systems.StageManager;
import systems.WaveManager;
import utils.LanguageManager;

import java.util.List;
import java.util.Properties;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** Tes Fase 4: boss, progres armada, shield tanpa regenerasi, skill tanpa cooldown, balancing, lore. */
class Phase4Test {

    private BattleWorld world(Difficulty d, int wave) {
        BattleWorld w = new BattleWorld(d, wave, 3, WeaponTier.NORMAL, ResourceManager.startingFor(d), new Random(1));
        w.setSoundEnabled(false);
        return w;
    }

    private void run(BattleWorld w, double seconds) {
        for (int i = 0; i < (int) (seconds * 60); i++) w.update(1.0 / 60);
    }

    // ------------------------------------------------------------ balancing

    @Test
    void enemyDamageAndFireRateRiseGraduallyFromWave1To9() {
        for (EnemyType t : EnemyType.values()) {
            if (t.isBoss()) continue;
            Enemy w1 = Enemy.create(t, 0, 0, Difficulty.EASY, 1);
            Enemy w5 = Enemy.create(t, 0, 0, Difficulty.EASY, 5);
            Enemy w9 = Enemy.create(t, 0, 0, Difficulty.EASY, 9);
            assertTrue(w1.getBulletDamage() <= w5.getBulletDamage() && w5.getBulletDamage() < w9.getBulletDamage(), t.name());
            assertTrue(w1.getContactDamage() <= w5.getContactDamage(), t.name());
        }
    }

    @Test
    void earlyEnemiesCanReallyHurtAndBiggerOnesHurtMore() {
        Enemy scout = Enemy.create(EnemyType.SCOUT_FIGHTER, 0, 0, Difficulty.EASY, 1);
        Enemy bomber = Enemy.create(EnemyType.BOMBER, 0, 0, Difficulty.EASY, 1);
        Enemy elite = Enemy.create(EnemyType.ELITE_GUARDIAN, 0, 0, Difficulty.EASY, 1);
        assertTrue(scout.getBulletDamage() >= 8, "wave 1 tidak boleh sekadar dekorasi");
        assertTrue(bomber.getBulletDamage() > scout.getBulletDamage());
        assertTrue(elite.getContactDamage() > scout.getContactDamage());
    }

    @Test
    void wavesGetDenserTowardsTheBoss() {
        assertTrue(WaveManager.build(1).size() >= 8);
        assertTrue(WaveManager.build(9).size() > WaveManager.build(1).size() * 2);
    }

    // ------------------------------------------------------------ shield

    @Test
    void shieldNeverRegeneratesByItself() {
        BattleWorld w = world(Difficulty.EASY, 1);
        Player p = w.getPlayer();
        p.takeDamage(25);
        double s = p.getShield();
        assertTrue(s < Player.MAX_SHIELD);
        run(w, 60);
        assertEquals(s, p.getShield(), 0.0001, "shield tidak boleh pulih sendiri");
    }

    @Test
    void shieldPickupRefillsButEmergencyBubbleDoesNot() {
        BattleWorld w = world(Difficulty.EASY, 1);
        Player p = w.getPlayer();
        p.takeDamage(Player.MAX_SHIELD);
        assertEquals(0, p.getShield(), 0.0001);
        assertEquals(Ability.Result.OK, w.useAbility(Ability.EMERGENCY_SHIELD));
        run(w, 2);
        assertEquals(0, p.getShield(), 0.0001, "gelembung tidak mengisi bar shield");
        assertTrue(p.getBubbleHp() > 0);
        p.addShield(15);
        assertEquals(15, p.getShield(), 0.0001);
    }

    @Test
    void shieldStaysEmptyAcrossWaveTransitionAndRespawn() {
        GameSession s = new GameSession("Tes", Difficulty.EASY);
        StageManager st = new StageManager(s, new Random(3));
        st.getWorld().setSoundEnabled(false);
        st.getWorld().getPlayer().takeDamage(Player.MAX_SHIELD);
        s.captureFrom(st.getWorld().getPlayer());
        s.advanceWave();
        StageManager st2 = new StageManager(s, new Random(4));
        assertEquals(0, st2.getWorld().getPlayer().getShield(), 0.0001);
    }

    // ------------------------------------------------------------ skill tanpa cooldown

    @Test
    void noAbilityHasCooldownResult() {
        for (Ability.Result r : Ability.Result.values()) {
            assertFalse(r.name().contains("COOL"), "tidak boleh ada hasil COOLDOWN: " + r);
        }
    }

    @Test
    void emergencyShieldCanBeSpammedOnlyLimitedByResources() {
        BattleWorld w = new BattleWorld(Difficulty.EASY, 1, 3, WeaponTier.NORMAL, new ResourceManager(), new Random(1));
        w.setSoundEnabled(false);
        w.getResources().add(ResourceType.ENERGY_CORE, 2);
        assertEquals(Ability.Result.OK, w.useAbility(Ability.EMERGENCY_SHIELD));
        w.getPlayer().takeDamage(500);   // gelembung dipecahkan
        run(w, 7);                        // gelembung habis waktu
        assertEquals(Ability.Result.OK, w.useAbility(Ability.EMERGENCY_SHIELD), "tanpa menunggu cooldown");
        run(w, 7);
        assertEquals(Ability.Result.NO_RESOURCE, w.useAbility(Ability.EMERGENCY_SHIELD));
    }

    // ------------------------------------------------------------ progres armada

    @Test
    void shipsUnlockGraduallyByWave() {
        FleetManager fm = new FleetManager();
        fm.setPersistence(false);
        assertTrue(fm.isUnlocked(ShipType.FIGHTER_WINGMAN));
        assertFalse(fm.isUnlocked(ShipType.GUARDIAN_SHIP));
        ResourceManager res = new ResourceManager();
        res.add(ResourceType.SCRAP_METAL, 999);
        assertFalse(fm.recruit(ShipType.GUARDIAN_SHIP, res), "terkunci sebelum wave 3");
        fm.setClearedWave(3);
        assertTrue(fm.isUnlocked(ShipType.GUARDIAN_SHIP));
        assertFalse(fm.isUnlocked(ShipType.SQUADRON_SUPPORT));
        assertEquals(List.of(ShipType.GUARDIAN_SHIP), fm.newlyUnlockedAt(3));
    }

    @Test
    void expLevelsUpAndImprovesStatsPerTypePath() {
        FleetManager fm = new FleetManager();
        fm.setPersistence(false);
        fm.setClearedWave(15);
        ResourceManager rr = new ResourceManager();
        rr.add(ResourceType.SCRAP_METAL, 999);
        for (ShipType t : ShipType.values()) fm.recruit(t, rr);
        for (ShipType t : ShipType.values()) {
            FleetShip s = fm.get(t);
            int hp1 = s.getMaxHp(), dmg1 = s.getDamage(), arm1 = s.getArmor();
            double sp1 = s.getSpecialPower();
            s.addExp(10_000);
            assertTrue(s.isMaxLevel(), t.name());
            assertTrue(s.getMaxHp() > hp1 && s.getDamage() > dmg1 && s.getArmor() >= arm1 && s.getSpecialPower() > sp1, t.name());
        }
        FleetShip g = fm.get(ShipType.GUARDIAN_SHIP);
        FleetShip b = fm.get(ShipType.BOMBER_SUPPORT);
        double gHp = (double) g.getMaxHp() / ShipType.GUARDIAN_SHIP.getBaseHp();
        double bHp = (double) b.getMaxHp() / ShipType.BOMBER_SUPPORT.getBaseHp();
        assertTrue(gHp > bHp, "Guardian berkembang ke arah HP/armor, Bomber ke arah damage");
        assertTrue(b.getDamage() / (double) ShipType.BOMBER_SUPPORT.getDamage() > g.getDamage() / (double) ShipType.GUARDIAN_SHIP.getDamage());
    }

    @Test
    void battleContributionBecomesExpAndSurvivesSaveAndLoad() {
        FleetManager fm = new FleetManager();
        fm.setPersistence(false);
        FleetShip w = fm.get(ShipType.FIGHTER_WINGMAN);
        w.addContribution(600);
        fm.awardWaveExp(3, true);
        assertTrue(w.getLevel() > 1 || w.getExp() > 0, "kontribusi menjadi EXP");
        String data = fm.exportProgress();
        FleetManager fm2 = new FleetManager();
        fm2.setPersistence(false);
        fm2.importProgress(data);
        assertEquals(w.getLevel(), fm2.get(ShipType.FIGHTER_WINGMAN).getLevel());
        assertEquals(w.getExp(), fm2.get(ShipType.FIGHTER_WINGMAN).getExp());
    }

    @Test
    void fleetAndLevelsSurviveWaveTransitionAndCampaignContinue() {
        GameSession s = new GameSession("Tes", Difficulty.EASY);
        s.getFleet().get(ShipType.FIGHTER_WINGMAN).addExp(200);
        int lvl = s.getFleet().get(ShipType.FIGHTER_WINGMAN).getLevel();
        assertTrue(lvl > 1);
        s.advanceWave();
        assertEquals(lvl, s.getFleet().get(ShipType.FIGHTER_WINGMAN).getLevel());
        String data = s.exportCampaign(s.getCurrentWave());
        GameSession back = GameSession.fromCampaign("Tes", data);
        assertNotNull(back);
        assertEquals(s.getCurrentWave(), back.getCurrentWave());
        assertEquals(lvl, back.getFleet().get(ShipType.FIGHTER_WINGMAN).getLevel());
    }

    @Test
    void reinforcementCostScalesWithLevelHasNoCooldownAndKeepsLevel() {
        FleetManager fm = new FleetManager();
        fm.setPersistence(false);
        fm.setClearedWave(15);
        ResourceManager res = new ResourceManager();
        res.add(ResourceType.SCRAP_METAL, 999);
        for (ShipType t : ShipType.values()) fm.recruit(t, res);
        FleetShip wing = fm.get(ShipType.FIGHTER_WINGMAN);
        int c1 = fm.reinforceCost(wing);
        wing.addExp(10_000);
        assertTrue(fm.reinforceCost(wing) > c1, "biaya naik mengikuti level");
        int lvl = wing.getLevel();
        wing.takeDamage(100_000);
        assertEquals(FleetShip.Status.DESTROYED, wing.getStatus());
        assertEquals(lvl, wing.getLevel(), "level tidak hilang saat kapal hancur");
        assertNotNull(fm.reinforceCandidate(res));
    }

    @Test
    void reinforcementRejectsWhenPoorAndWorksBackToBackWhenRich() {
        GameSession s = new GameSession("Tes", Difficulty.EASY);
        s.getFleet().setClearedWave(15);
        ResourceManager rich = s.getResources();
        rich.add(ResourceType.SCRAP_METAL, 999);
        for (ShipType t : ShipType.values()) s.getFleet().recruit(t, rich);
        BattleWorld w = new BattleWorld(Difficulty.EASY, 1, 3, WeaponTier.NORMAL, rich, new Random(2));
        w.setSoundEnabled(false);
        w.setFleet(s.getFleet());
        for (ShipType t : new ShipType[]{ShipType.FIGHTER_WINGMAN, ShipType.GUARDIAN_SHIP}) {
            s.getFleet().get(t).takeDamage(100_000);
        }
        run(w, 0.2);
        int before = rich.get(ResourceType.SCRAP_METAL);
        assertEquals(Ability.Result.OK, w.useAbility(Ability.REINFORCEMENT));
        assertEquals(Ability.Result.OK, w.useAbility(Ability.REINFORCEMENT), "langsung dipanggil lagi, tanpa cooldown");
        assertTrue(rich.get(ResourceType.SCRAP_METAL) < before, "biaya terpakai");
        assertEquals(Ability.Result.NOT_NEEDED, w.useAbility(Ability.REINFORCEMENT), "tidak ada kapal hancur lagi");
        // miskin
        ResourceManager poor = new ResourceManager();
        BattleWorld w2 = new BattleWorld(Difficulty.EASY, 1, 3, WeaponTier.NORMAL, poor, new Random(2));
        w2.setSoundEnabled(false);
        w2.setFleet(s.getFleet());
        s.getFleet().get(ShipType.FIGHTER_WINGMAN).takeDamage(100_000);
        assertNotEquals(Ability.Result.OK, w2.useAbility(Ability.REINFORCEMENT));
        assertEquals(0, poor.get(ResourceType.SCRAP_METAL));
    }

    // ------------------------------------------------------------ boss

    @Test
    void bossWavesScheduleTheRightBosses() {
        List<WaveManager.SpawnEvent> w10 = WaveManager.build(10);
        assertEquals(1, w10.size());
        assertEquals(EnemyType.BOSS_DESTROYER, w10.get(0).getType());
        List<WaveManager.SpawnEvent> w15 = WaveManager.build(15);
        assertEquals(2, w15.size());
        assertTrue(w15.stream().anyMatch(e -> e.getType() == EnemyType.BOSS_OVERLORD));
        assertTrue(w15.stream().anyMatch(e -> e.getType() == EnemyType.BOSS_DESTROYER));
    }

    @Test
    void bossesAreMuchTougherThanAnyRegularEnemy() {
        for (EnemyType b : new EnemyType[]{EnemyType.BOSS_DESTROYER, EnemyType.BOSS_OVERLORD}) {
            Enemy boss = Enemy.create(b, 640, -200, Difficulty.EASY, 10);
            assertTrue(boss.isBoss());
            assertTrue(boss.getMaxHp() > 8 * Enemy.create(EnemyType.ELITE_GUARDIAN, 0, 0, Difficulty.EASY, 10).getMaxHp() / 2);
        }
        assertTrue(Enemy.create(EnemyType.BOSS_OVERLORD, 0, 0, Difficulty.EASY, 15).getMaxHp()
                > Enemy.create(EnemyType.BOSS_DESTROYER, 0, 0, Difficulty.EASY, 15).getMaxHp());
    }

    @Test
    void destroyerArrivesThenGoesThroughThreePhasesAndFiresBullets() {
        BattleWorld w = world(Difficulty.EASY, 10);
        Boss boss = (Boss) Enemy.create(EnemyType.BOSS_DESTROYER, 640, -170, Difficulty.EASY, 10);
        w.spawnEnemy(boss);
        run(w, 0.1);
        assertFalse(boss.isTargetable(), "tak bisa ditembak saat masih datang");
        int guard = 0;
        while (!boss.isArrived() && guard++ < 60 * 20) { w.getPlayer().restoreState(100, 40, 0); w.update(1.0 / 60); }
        assertTrue(boss.isArrived());
        assertEquals(1, boss.getPhase());
        int[] seenBullets = {0};
        double maxHp = boss.getMaxHp();
        int lastPhase = 1;
        for (int i = 0; i < 60 * 60 && !boss.isDead(); i++) {
            w.getPlayer().restoreState(100, 40, 0);
            w.update(1.0 / 60);
            seenBullets[0] = Math.max(seenBullets[0], w.getBullets().size());
            if (boss.isTargetable()) boss.takeDamage((int) (maxHp / 400));
            assertTrue(boss.getPhase() >= lastPhase);
            lastPhase = boss.getPhase();
        }
        assertEquals(3, lastPhase, "tiga fase tercapai");
        assertTrue(seenBullets[0] > 5, "boss benar-benar menembak");
    }

    @Test
    void bossIsInvulnerableDuringPhaseTransition() {
        BattleWorld w = world(Difficulty.EASY, 10);
        Boss boss = (Boss) Enemy.create(EnemyType.BOSS_DESTROYER, 640, 150, Difficulty.EASY, 10);
        w.spawnEnemy(boss);
        int g = 0;
        while (!boss.isArrived() && g++ < 3000) w.update(1.0 / 60);
        boss.takeDamage((int) (boss.getMaxHp() * 0.40));
        boolean saw = false;
        for (int i = 0; i < 200; i++) {
            w.update(1.0 / 60);
            if (boss.isInTransition()) {
                saw = true;
                assertFalse(boss.isTargetable());
                break;
            }
        }
        assertTrue(saw, "perpindahan fase memberi jeda kebal");
    }

    @Test
    void wave15NeedsBothBossesDeadBeforeVictory() {
        GameSession s = new GameSession("Tes", Difficulty.EASY);
        while (s.getCurrentWave() < 15) s.advanceWave();
        StageManager st = new StageManager(s, new Random(5));
        st.getWorld().setSoundEnabled(false);
        for (int i = 0; i < 60 * 40; i++) { st.getWorld().getPlayer().restoreState(100, 40, 0); st.update(1.0 / 60); }   // kedua boss sudah muncul
        List<Enemy> bosses = new java.util.ArrayList<>();
        for (Enemy e : st.getWorld().getEnemies()) if (e.isBoss()) bosses.add(e);
        assertEquals(2, bosses.size());
        assertEquals(StageManager.Status.RUNNING, st.getStatus());
        st.getWorld().killEnemy(bosses.get(0));
        for (int i = 0; i < 60 * 5; i++) st.update(1.0 / 60);
        assertEquals(StageManager.Status.RUNNING, st.getStatus(), "satu boss mati belum menang");
        st.getWorld().killEnemy(bosses.get(1));
        for (int i = 0; i < 60 * 5; i++) st.update(1.0 / 60);
        assertEquals(StageManager.Status.VICTORY, st.getStatus());
        assertEquals(2, s.getStats().getBossesKilled());
    }

    @Test
    void wave10DestroyerKillLeadsToNormalClearNotVictory() {
        GameSession s = new GameSession("Tes", Difficulty.EASY);
        while (s.getCurrentWave() < 10) s.advanceWave();
        StageManager st = new StageManager(s, new Random(5));
        st.getWorld().setSoundEnabled(false);
        for (int i = 0; i < 60 * 8; i++) { st.getWorld().getPlayer().restoreState(100, 40, 0); st.update(1.0 / 60); }
        for (Enemy e : new java.util.ArrayList<>(st.getWorld().getEnemies())) st.getWorld().killEnemy(e);
        for (int i = 0; i < 60 * 5; i++) st.update(1.0 / 60);
        assertEquals(StageManager.Status.CLEARED, st.getStatus());
        assertEquals(1, s.getStats().getBossesKilled());
    }

    // ------------------------------------------------------------ lore

    @Test
    void loreChaptersExistInBothLanguagesWithMatchingStructure() {
        for (String lang : new String[]{"id", "en"}) {
            Properties p = load(lang);
            int n = Integer.parseInt(p.getProperty("manual.K.count"));
            assertTrue(n >= 15, lang + " punya cukup paragraf lore: " + n);
            for (int i = 1; i <= n; i++) {
                String v = p.getProperty("manual.K." + i);
                assertNotNull(v, lang + " manual.K." + i);
                assertFalse(v.isBlank());
            }
            for (ShipType t : ShipType.values()) {
                assertNotNull(p.getProperty(t.unlockKey()), lang + " " + t.unlockKey());
            }
        }
        assertEquals(load("id").getProperty("manual.K.count"), load("en").getProperty("manual.K.count"));
    }

    @Test
    void loreCoversTheRequiredTopics() {
        Properties en = load("en");
        StringBuilder all = new StringBuilder();
        for (String k : en.stringPropertyNames()) if (k.startsWith("manual.K.")) all.append(en.getProperty(k).toLowerCase()).append('\n');
        for (String kw : new String[]{"2387", "void", "tenth wave", "fifteenth wave", "destroyer", "overlord", "shield"}) {
            assertTrue(all.indexOf(kw) >= 0, "lore harus membahas: " + kw);
        }
    }

    @Test
    void manualNoLongerClaimsCooldownsOrShieldRegen() {
        for (String lang : new String[]{"id", "en"}) {
            Properties p = load(lang);
            for (String k : p.stringPropertyNames()) {
                if (!k.startsWith("manual.") && !k.startsWith("tutorial.")) continue;
                String v = p.getProperty(k).toLowerCase();
                boolean negated = v.contains("no cooldown") || v.contains("tanpa cooldown") || v.contains("tidak ada skill aktif")
                        || v.contains("has no cooldown") || v.contains("cannot be re-used") || v.contains("tidak dapat dipakai ulang")
                        || v.contains("no active skill") || v.contains("skills have no cooldown") || v.contains("skill tanpa cooldown");
                if (v.contains("cooldown") || v.contains("pendingin")) {
                    assertTrue(negated, lang + " " + k + " menyebut cooldown tanpa menyangkal: " + v);
                }
                assertFalse(v.contains("shield recharges") || v.contains("shield pulih sendiri"), lang + " " + k);
            }
        }
    }

    @Test
    void languageKeysAreIdenticalInIndonesianAndEnglish() {
        assertEquals(load("en").stringPropertyNames(), load("id").stringPropertyNames());
    }

    private static Properties load(String lang) {
        Properties p = new Properties();
        try (var in = new java.io.InputStreamReader(
                Phase4Test.class.getResourceAsStream("/resources/lang/" + lang + ".properties"), java.nio.charset.StandardCharsets.UTF_8)) {
            p.load(in);
        } catch (Exception e) {
            throw new AssertionError(e.toString());
        }
        return p;
    }
}

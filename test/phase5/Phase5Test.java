package phase5;

import combat.Ability;
import combat.BattleWorld;
import combat.WeaponTier;
import fleet.FleetCommand;
import fleet.FleetManager;
import fleet.FleetShip;
import fleet.ShipType;
import fleet.WeaponProfile;
import game.Difficulty;
import game.GameSession;
import objects.Boss;
import objects.Enemy;
import objects.EnemyType;
import org.junit.jupiter.api.Test;
import systems.ResourceManager;
import systems.ResourceType;
import systems.StageManager;
import utils.LanguageManager;

import java.util.Map;
import java.util.Properties;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** Tes Fase 5: armada menembak, upgrade senjata, ekonomi, simpan/muat, lore novel, kompatibilitas data Fase 4. */
class Phase5Test {

    private static ResourceManager rich() {
        ResourceManager r = new ResourceManager();
        for (ResourceType t : ResourceType.values()) r.add(t, 900);
        return r;
    }

    private static FleetManager fullFleet() {
        FleetManager fm = new FleetManager();
        fm.setPersistence(false);
        fm.setClearedWave(15);
        ResourceManager r = rich();
        for (ShipType t : ShipType.values()) fm.recruit(t, r);
        return fm;
    }

    private static BattleWorld world(FleetManager fm, int wave) {
        BattleWorld w = new BattleWorld(Difficulty.EASY, wave, 3, WeaponTier.NORMAL, rich(), new Random(1));
        w.setSoundEnabled(false);
        w.setFleet(fm);
        return w;
    }

    private static void step(BattleWorld w, double seconds, boolean moving) {
        for (int i = 0; i < (int) (seconds * 60); i++) {
            w.getPlayer().restoreState(100, 40, 0);
            if (moving) w.getPlayer().setMoveInput(Math.sin(i / 70.0), 0);
            w.getPlayer().setFiring(false);
            w.update(1.0 / 60);
        }
    }

    // ------------------------------------------------------------ armada benar-benar menembak

    @Test
    void everyFleetShipTypeShootsAndDamagesEnemiesWhilePlayerMoves() {
        for (FleetCommand cmd : FleetCommand.values()) {
            FleetManager fm = fullFleet();
            fm.setCommand(cmd);
            BattleWorld w = world(fm, 10);
            Boss boss = (Boss) Enemy.create(EnemyType.BOSS_DESTROYER, 640, 150, Difficulty.EASY, 10);
            w.spawnEnemy(boss);
            step(w, 18, true);
            for (FleetShip s : fm.getShips()) {
                assertTrue(s.getTotalShots() > 0, cmd + ": " + s.getType() + " harus menembak");
                assertTrue(s.getTotalDamage() > 0, cmd + ": " + s.getType() + " harus memberi damage ke boss");
            }
        }
    }

    @Test
    void fleetKeepsFiringAfterSwitchingTargetsAndDuringRegularWaves() {
        FleetManager fm = fullFleet();
        BattleWorld w = world(fm, 7);
        for (int i = 0; i < 4; i++) {
            w.spawnEnemy(Enemy.create(EnemyType.HEAVY_CRUISER, 300 + i * 220, 140, Difficulty.EASY, 7));
        }
        step(w, 12, true);
        for (FleetShip s : fm.getShips()) {
            assertTrue(s.getTotalShots() > 3, s.getType().name());
        }
    }

    @Test
    void noFleetShipWeaponIsUselessAgainstArmor() {
        // peluru terlemah armada tetap harus memberi damage berarti ke musuh berarmor tebal (Elite Guardian armor 6)
        Enemy elite = Enemy.create(EnemyType.ELITE_GUARDIAN, 640, 200, Difficulty.EASY, 9);
        FleetManager fm = fullFleet();
        for (FleetShip s : fm.getShips()) {
            WeaponProfile wp = s.getWeapon();
            int dealt = elite.damageAfterArmor(wp.damage, wp.armorPierce);
            assertTrue(dealt >= 3, s.getType() + " hanya " + dealt + " damage ke Elite");
        }
    }

    @Test
    void fleetTypesKeepDistinctWeaponCharacter() {
        FleetManager fm = fullFleet();
        java.util.Set<String> signatures = new java.util.HashSet<>();
        for (FleetShip s : fm.getShips()) {
            WeaponProfile wp = s.getWeapon();
            signatures.add(wp.projectile().getSprite() + "/" + wp.shots + "/" + wp.interval + "/" + wp.armorPierce);
        }
        assertEquals(5, signatures.size(), "setiap tipe punya senjata berbeda");
    }

    // ------------------------------------------------------------ upgrade senjata

    @Test
    void weaponUpgradeChangesStatsAndSpendsExactCost() {
        FleetManager fm = fullFleet();
        FleetShip wing = fm.get(ShipType.FIGHTER_WINGMAN);
        wing.addExp(10_000);
        ResourceManager r = rich();
        WeaponProfile before = wing.getWeapon();
        int[] cost = fm.weaponUpgradeCost(wing);
        int sm = r.get(ResourceType.SCRAP_METAL), ec = r.get(ResourceType.ENERGY_CORE), wc = r.get(ResourceType.WEAPON_CHIP);
        assertTrue(fm.upgradeWeapon(wing, r));
        assertEquals(2, wing.getWeaponLevel());
        assertEquals(sm - cost[0], r.get(ResourceType.SCRAP_METAL));
        assertEquals(ec - cost[1], r.get(ResourceType.ENERGY_CORE));
        assertEquals(wc - cost[2], r.get(ResourceType.WEAPON_CHIP));
        WeaponProfile after = wing.getWeapon();
        assertTrue(after.damage >= before.damage && after.interval < before.interval && after.armorPierce > before.armorPierce);
        assertTrue(after.dps() > before.dps());
    }

    @Test
    void everyTypeImprovesAtEveryWeaponLevelInItsOwnWay() {
        FleetManager fm = fullFleet();
        for (FleetShip s : fm.getShips()) {
            double last = 0;
            for (int l = 1; l <= s.getMaxWeaponLevel(); l++) {   // Clone: 4 tier senjata pemain
                double dps = WeaponProfile.atLevel(s, l).dps();
                assertTrue(dps > last, s.getType() + " level " + l);
                last = dps;
            }
        }
        FleetShip g = fm.get(ShipType.GUARDIAN_SHIP);
        assertTrue(WeaponProfile.atLevel(g, 5).absorbBonus > WeaponProfile.atLevel(g, 1).absorbBonus);
        assertTrue(WeaponProfile.atLevel(fm.get(ShipType.SQUADRON_SUPPORT), 5).shots > WeaponProfile.atLevel(fm.get(ShipType.SQUADRON_SUPPORT), 1).shots);
        assertTrue(WeaponProfile.atLevel(fm.get(ShipType.BOMBER_SUPPORT), 5).pierce > WeaponProfile.atLevel(fm.get(ShipType.BOMBER_SUPPORT), 1).pierce);
        assertTrue(WeaponProfile.atLevel(fm.get(ShipType.FIGHTER_WINGMAN), 5).interval < WeaponProfile.atLevel(fm.get(ShipType.FIGHTER_WINGMAN), 1).interval);
    }

    @Test
    void upgradedWeaponReallyFiresMoreAndHitsHarderInBattle() {
        long[] dmg = new long[2];
        int[] shots = new int[2];
        for (int run = 0; run < 2; run++) {
            FleetManager fm = fullFleet();
            ResourceManager r = rich();
            FleetShip wing = fm.get(ShipType.FIGHTER_WINGMAN);
            wing.addExp(10_000);
            if (run == 1) while (!wing.isWeaponMaxed()) assertTrue(fm.upgradeWeapon(wing, r));
            BattleWorld w = world(fm, 10);
            w.spawnEnemy(Enemy.create(EnemyType.BOSS_OVERLORD, 640, 160, Difficulty.EASY, 10));
            step(w, 14, false);
            dmg[run] = wing.getTotalDamage();
            shots[run] = wing.getTotalShots();
        }
        assertTrue(shots[1] > shots[0] * 1.4, "level senjata 5 menembak jauh lebih sering: " + shots[0] + " vs " + shots[1]);
        assertTrue(dmg[1] > dmg[0] * 1.5, "dan jauh lebih sakit: " + dmg[0] + " vs " + dmg[1]);
    }

    @Test
    void upgradeNeedsResourcesAndShipLevelAndHasNoCooldown() {
        FleetManager fm = fullFleet();
        FleetShip wing = fm.get(ShipType.FIGHTER_WINGMAN);
        ResourceManager poor = new ResourceManager();
        wing.addExp(10_000);
        assertFalse(fm.upgradeWeapon(wing, poor), "tanpa resource tidak boleh");
        assertEquals(1, wing.getWeaponLevel());
        assertEquals(0, poor.get(ResourceType.SCRAP_METAL), "tidak ada pengurangan salah");

        FleetManager fm2 = fullFleet();
        FleetShip low = fm2.get(ShipType.BOMBER_SUPPORT);   // level kapal 1
        assertEquals(FleetManager.UpgradeStatus.SHIP_LEVEL_REQUIRED, fm2.weaponUpgradeStatus(low, rich()));
        assertFalse(fm2.upgradeWeapon(low, rich()));

        // tanpa cooldown: empat upgrade beruntun pada frame yang sama
        ResourceManager r = rich();
        for (int i = 0; i < 4; i++) assertTrue(fm.upgradeWeapon(wing, r), "upgrade ke-" + (i + 1));
        assertTrue(wing.isWeaponMaxed());
        assertFalse(fm.upgradeWeapon(wing, r), "level maksimum");
        assertNull(fm.weaponUpgradeCost(wing));
    }

    @Test
    void weaponUpgradesPersistThroughSaveLoadAndCampaign() {
        GameSession s = new GameSession("Tes", Difficulty.EASY);
        FleetManager fm = s.getFleet();
        fm.setPersistence(false);
        FleetShip wing = fm.get(ShipType.FIGHTER_WINGMAN);
        wing.addExp(10_000);
        ResourceManager r = s.getResources();
        for (ResourceType t : ResourceType.values()) r.add(t, 500);
        assertTrue(fm.upgradeWeapon(wing, r));
        assertTrue(fm.upgradeWeapon(wing, r));
        wing.recordShots(40);
        wing.recordDamage(500);
        String data = s.exportCampaign(s.getCurrentWave());
        GameSession back = GameSession.fromCampaign("Tes", data);
        assertNotNull(back);
        FleetShip w2 = back.getFleet().get(ShipType.FIGHTER_WINGMAN);
        assertEquals(3, w2.getWeaponLevel());
        assertEquals(wing.getLevel(), w2.getLevel());
        assertEquals(40, w2.getTotalShots());
        assertEquals(500, w2.getTotalDamage());
        assertEquals(r.get(ResourceType.SCRAP_METAL), back.getResources().get(ResourceType.SCRAP_METAL), "resource ikut tersimpan");
    }

    @Test
    void phase4SaveDataStillLoads() {
        FleetManager fm = new FleetManager();
        fm.setPersistence(false);
        // format Fase 4: rekrut|level|exp|hp (tanpa level senjata)
        fm.importProgress("3;FIGHTER_WINGMAN=1|3|20|55;GUARDIAN_SHIP=1|2|5|100;BOMBER_SUPPORT=0|1|0|80");
        FleetShip w = fm.get(ShipType.FIGHTER_WINGMAN);
        assertEquals(3, w.getLevel());
        assertEquals(20, w.getExp());
        assertEquals(1, w.getWeaponLevel(), "default level senjata 1");
        assertTrue(fm.get(ShipType.GUARDIAN_SHIP).isRecruited());
        assertEquals(3, fm.getClearedWave());
        fm.importProgress("3;FIGHTER_WINGMAN=1|3|20|55|9|-5|oops");   // data rusak tidak merusak
        assertTrue(fm.get(ShipType.FIGHTER_WINGMAN).getWeaponLevel() >= 1);
    }

    @Test
    void fleetCommandCenterChangesNotifyTheSaveListener() {
        FleetManager fm = new FleetManager();
        int[] calls = {0};
        fm.setProgressListener(() -> calls[0]++);
        fm.setClearedWave(15);
        ResourceManager r = rich();
        assertTrue(fm.recruit(ShipType.GUARDIAN_SHIP, r));
        FleetShip g = fm.get(ShipType.GUARDIAN_SHIP);
        g.addExp(10_000);
        assertTrue(fm.upgradeWeapon(g, r));
        assertTrue(fm.train(fm.get(ShipType.FIGHTER_WINGMAN), r));
        assertTrue(calls[0] >= 3, "rekrut, upgrade, latih tersimpan otomatis: " + calls[0]);
    }

    // ------------------------------------------------------------ skill & shield tetap

    @Test
    void skillsStillHaveNoCooldownAndShieldDoesNotRegen() {
        BattleWorld w = world(fullFleet(), 3);
        w.getResources().add(ResourceType.ENERGY_CORE, 5);
        w.getPlayer().takeDamage(30);
        double sh = w.getPlayer().getShield();
        for (int i = 0; i < 60 * 30; i++) w.update(1.0 / 60);
        assertEquals(sh, w.getPlayer().getShield(), 0.0001);
        assertEquals(Ability.Result.OK, w.useAbility(Ability.EMERGENCY_SHIELD));
        for (Ability.Result r : Ability.Result.values()) assertFalse(r.name().contains("COOL"));
    }

    // ------------------------------------------------------------ ekonomi

    @Test
    void waveRewardsGrowAndAlwaysIncludeWeaponChips() {
        int prev = 0;
        for (int wave = 1; wave <= 15; wave++) {
            Map<ResourceType, Integer> r = StageManager.rewardFor(wave);
            if (wave != 11) assertTrue(r.get(ResourceType.SCRAP_METAL) > prev, "scrap naik tiap wave (kecuali setelah bonus boss)");
            prev = r.get(ResourceType.SCRAP_METAL);
            assertTrue(r.get(ResourceType.WEAPON_CHIP) >= 1, "chip dibutuhkan untuk upgrade: wave " + wave);
            assertTrue(r.get(ResourceType.REPAIR_MODULE) >= 1);
        }
        assertTrue(StageManager.rewardFor(10).get(ResourceType.WEAPON_CHIP) > StageManager.rewardFor(9).get(ResourceType.WEAPON_CHIP),
                "hadiah boss wave 10 lebih besar");
    }

    @Test
    void normalProgressionCanAffordKeyPurchasesOnSchedule() {
        // pemain EASY yang hanya mengumpulkan reward wave (tanpa loot) sudah mampu merekrut Guardian (W3) + upgrade pertama (W4)
        ResourceManager r = ResourceManager.startingFor(Difficulty.EASY);
        FleetManager fm = new FleetManager();
        fm.setPersistence(false);
        for (int wave = 1; wave <= 5; wave++) {
            for (var e : StageManager.rewardFor(wave).entrySet()) r.add(e.getKey(), e.getValue());
            fm.setClearedWave(wave);
            fm.awardWaveExp(wave, true);
        }
        assertTrue(fm.recruit(ShipType.GUARDIAN_SHIP, r), "Guardian terbeli setelah wave 3-5");
        assertTrue(fm.recruit(ShipType.BOMBER_SUPPORT, r), "Bomber terbeli di wave 5");
        FleetShip wing = fm.get(ShipType.FIGHTER_WINGMAN);
        wing.addExp(130);
        assertEquals(FleetManager.UpgradeStatus.OK, fm.weaponUpgradeStatus(wing, r));
    }

    @Test
    void upgradeCostsRiseWithLevelAndAreNeverHidden() {
        for (ShipType t : ShipType.values()) {
            int[] c1 = FleetManager.weaponCostAt(t, 1);
            int[] c4 = FleetManager.weaponCostAt(t, 4);
            assertTrue(c4[0] > c1[0] && c4[2] > c1[2], t.name());
        }
        FleetManager fm = fullFleet();
        ResourceManager r = rich();
        FleetShip g = fm.get(ShipType.GUARDIAN_SHIP);
        g.addExp(10_000);
        int[] shown = fm.weaponUpgradeCost(g);
        int sm = r.get(ResourceType.SCRAP_METAL), ec = r.get(ResourceType.ENERGY_CORE), wc = r.get(ResourceType.WEAPON_CHIP);
        fm.upgradeWeapon(g, r);
        assertEquals(sm - shown[0], r.get(ResourceType.SCRAP_METAL), "biaya yang tampil = biaya yang dibayar");
        assertEquals(ec - shown[1], r.get(ResourceType.ENERGY_CORE));
        assertEquals(wc - shown[2], r.get(ResourceType.WEAPON_CHIP));
    }

    @Test
    void repairAndReinforceDoNotChargeWhenNotAffordable() {
        FleetManager fm = fullFleet();
        FleetShip s = fm.get(ShipType.GUARDIAN_SHIP);
        s.takeDamage(10_000);
        ResourceManager poor = new ResourceManager();
        assertFalse(fm.repair(s, poor));
        assertEquals(0, poor.get(ResourceType.REPAIR_MODULE));
        assertFalse(s.isAlive());
    }

    // ------------------------------------------------------------ lore novel

    private static Properties load(String lang) {
        Properties p = new Properties();
        try (var in = new java.io.InputStreamReader(
                Phase5Test.class.getResourceAsStream("/resources/lang/" + lang + ".properties"), java.nio.charset.StandardCharsets.UTF_8)) {
            p.load(in);
        } catch (Exception e) {
            throw new AssertionError(e.toString());
        }
        return p;
    }

    @Test
    void loreIsNovelProseWithoutNumberedChapters() {
        for (String lang : new String[]{"id", "en"}) {
            Properties p = load(lang);
            int n = Integer.parseInt(p.getProperty("manual.K.count"));
            int words = 0;
            for (int i = 1; i <= n; i++) {
                String v = p.getProperty("manual.K." + i);
                assertNotNull(v, lang + " K." + i);
                String low = v.toLowerCase().trim();
                assertFalse(low.matches("^#?\\s*(bab|chapter)\\s*\\d+.*"), lang + " memakai bab bernomor: " + v);
                assertFalse(low.startsWith("- peristiwa") || low.startsWith("- key event") || low.startsWith("- wave terkait") || low.startsWith("- related wave"),
                        lang + " masih bergaya daftar dokumentasi: " + v);
                words += v.split("\\s+").length;
            }
            assertTrue(words > 1300, lang + " narasi cukup panjang: " + words + " kata");
        }
    }

    @Test
    void loreCoversStoryBeatsAndEveryShipUnlockHasItsOwnScene() {
        for (String lang : new String[]{"id", "en"}) {
            Properties p = load(lang);
            StringBuilder all = new StringBuilder();
            for (String k : p.stringPropertyNames()) if (k.startsWith("manual.K.")) all.append(p.getProperty(k).toLowerCase()).append(' ');
            String[] must = lang.equals("en")
                    ? new String[]{"2387", "void", "destroyer", "overlord", "wingman", "guardian", "bomber", "clone", "squadron"}
                    : new String[]{"2387", "void", "destroyer", "overlord", "wingman", "guardian", "bomber", "clone", "squadron"};
            for (String kw : must) assertTrue(all.indexOf(kw) >= 0, lang + " lore harus menyebut: " + kw);
            for (ShipType t : ShipType.values()) {
                if (t.unlockWave() == 0) continue;
                String v = p.getProperty(t.unlockKey());
                assertNotNull(v, t.unlockKey());
                assertTrue(v.split("\\s+").length >= 25, lang + " " + t.unlockKey() + " narasi unlock cukup panjang");
            }
        }
        assertEquals(load("id").getProperty("manual.K.count"), load("en").getProperty("manual.K.count"));
    }

    @Test
    void languageKeysStillIdenticalAndUpgradeUiTextExistsInBoth() {
        Properties id = load("id"), en = load("en");
        assertEquals(en.stringPropertyNames(), id.stringPropertyNames());
        for (ShipType t : ShipType.values()) {
            assertNotNull(id.getProperty(t.weaponNameKey()));
            assertNotNull(en.getProperty(t.weaponDescKey()));
            assertNotNull(id.getProperty("fleet.weapon.extra." + t.name()));
        }
    }
}

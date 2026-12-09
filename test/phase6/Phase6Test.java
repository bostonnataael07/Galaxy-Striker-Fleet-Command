package phase6;

import combat.BattleWorld;
import combat.FleetCombat;
import combat.LootManager;
import combat.WeaponTier;
import fleet.FleetManager;
import fleet.FleetShip;
import fleet.ShipType;
import fleet.WeaponProfile;
import game.Difficulty;
import game.GameSession;
import game.PlayerProfile;
import game.ProfileManager;
import objects.Enemy;
import objects.EnemyType;
import objects.PowerUp;
import org.junit.jupiter.api.Test;
import systems.ResourceManager;
import systems.ResourceType;
import systems.StageManager;
import systems.WaveManager;
import ui.ResourceIcons;
import utils.AssetLoader;
import utils.AvatarManager;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** Tes Fase 6: balancing, ekonomi, ikon resource, foto profil, Clone Ship tersinkron, Squadron Area Bombardment, kompatibilitas data lama. */
class Phase6Test {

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

    private static BattleWorld world(FleetManager fm, WeaponTier tier) {
        BattleWorld w = new BattleWorld(Difficulty.EASY, 9, 3, tier, rich(), new Random(1));
        w.setSoundEnabled(false);
        w.setFleet(fm);
        return w;
    }

    private static Enemy placed(BattleWorld w, EnemyType t, double x, double y) {
        Enemy e = Enemy.create(t, x, y, Difficulty.EASY, 9);
        w.spawnEnemy(e);
        w.update(0.001);          // spawn antrean masuk ke arena
        e.setPosition(x, y);
        return e;
    }

    // ------------------------------------------------------------ Clone Ship

    @Test
    void cloneWeaponLevelAlwaysEqualsPlayerWeaponLevel() {
        FleetManager fm = fullFleet();
        FleetShip clone = fm.get(ShipType.CLONE_SHIP);
        for (WeaponTier t : WeaponTier.values()) {
            fm.syncPlayerWeapon(t);
            assertEquals(t.ordinal() + 1, clone.getWeaponLevel(), "level senjata Clone di tier " + t);
            WeaponProfile w = clone.getWeapon();
            assertEquals(t.getProjectiles(), w.shots, "jumlah peluru " + t);
            assertEquals(t.volleyDamage(), w.volley(), "damage salvo sama dengan pemain di " + t);
            assertEquals(t.getArmorPierce(), w.armorPierce, 0.0001, "armor pierce " + t);
        }
    }

    @Test
    void cloneLevelAtMinMidAndMax() {
        FleetManager fm = fullFleet();
        FleetShip clone = fm.get(ShipType.CLONE_SHIP);
        fm.syncPlayerWeapon(WeaponTier.NORMAL);
        assertEquals(1, clone.getWeaponLevel());
        fm.syncPlayerWeapon(WeaponTier.TRIPLE);
        assertEquals(3, clone.getWeaponLevel());
        fm.syncPlayerWeapon(WeaponTier.PLASMA);
        assertEquals(4, clone.getWeaponLevel());
        assertEquals(clone.getMaxWeaponLevel(), clone.getWeaponLevel(), "max Clone = max senjata pemain");
    }

    @Test
    void cloneUpgradeAppliesImmediatelyThroughSession() {
        GameSession s = new GameSession("T", Difficulty.EASY);
        s.getFleet().setPersistence(false);
        s.getFleet().setClearedWave(15);
        s.getFleet().recruit(ShipType.CLONE_SHIP, rich());
        FleetShip clone = s.getFleet().get(ShipType.CLONE_SHIP);
        assertEquals(1, clone.getWeaponLevel());
        s.setWeaponTier(WeaponTier.DOUBLE);
        assertEquals(2, clone.getWeaponLevel(), "langsung berubah saat senjata pemain naik");
        s.setWeaponTier(WeaponTier.PLASMA);
        assertEquals(4, clone.getWeaponLevel());
    }

    @Test
    void cloneInBattleFollowsPlayerEvenWhenWeaponUpgradesMidWave() {
        FleetManager fm = fullFleet();
        BattleWorld w = world(fm, WeaponTier.NORMAL);
        FleetShip clone = fm.get(ShipType.CLONE_SHIP);
        w.update(1.0 / 60);
        assertEquals(1, clone.getWeaponLevel());
        w.getPlayer().getWeapon().setTier(WeaponTier.TRIPLE);   // seperti memungut power-up
        w.update(1.0 / 60);
        assertEquals(3, clone.getWeaponLevel());
    }

    @Test
    void cloneKeepsItsIdentityAndHasNoSeparateUpgrade() {
        FleetManager fm = fullFleet();
        FleetShip clone = fm.get(ShipType.CLONE_SHIP);
        assertEquals(FleetManager.UpgradeStatus.SYNCED, fm.weaponUpgradeStatus(clone, rich()));
        assertFalse(fm.upgradeWeapon(clone, rich()));
        fm.syncPlayerWeapon(WeaponTier.TRIPLE);
        // identitas: gema sedikit lebih lambat daripada pemain, proyektil sendiri (cermin ungu), HP/armor sendiri
        assertTrue(clone.getWeapon().interval > WeaponTier.TRIPLE.getInterval());
        assertEquals("laser_blue_3", clone.getWeapon().projectile().getSprite());
        assertTrue(clone.getWeapon().projectile() != fm.get(ShipType.FIGHTER_WINGMAN).getWeapon().projectile());
        double iv1 = clone.getWeapon().interval;
        FleetShip c2 = fullFleet().get(ShipType.CLONE_SHIP);
        c2.addExp(5000);
        c2.syncPlayerWeapon(WeaponTier.TRIPLE);
        assertTrue(c2.getWeapon().interval < iv1, "level kapal tinggi = gema lebih rapat");
    }

    @Test
    void cloneSurvivesReinforcementAndSaveLoad() {
        GameSession s = new GameSession("T", Difficulty.EASY);
        s.getFleet().setPersistence(false);
        s.getFleet().setClearedWave(15);
        s.getFleet().recruit(ShipType.CLONE_SHIP, rich());
        s.setWeaponTier(WeaponTier.TRIPLE);
        FleetShip clone = s.getFleet().get(ShipType.CLONE_SHIP);
        clone.takeDamage(10000);
        assertFalse(clone.isAlive());
        clone.heal(0.4);   // Reinforcement
        assertEquals(3, clone.getWeaponLevel(), "Reinforcement tidak mengubah level senjata");
        String data = s.exportCampaign(5);
        GameSession loaded = GameSession.fromCampaign("T", data);
        assertNotNull(loaded);
        assertEquals(3, loaded.getFleet().get(ShipType.CLONE_SHIP).getWeaponLevel(), "setelah muat");
    }

    @Test
    void oldSaveWithUpgradedCloneStillLoadsAndFollowsPlayer() {
        FleetShip c = FleetShip.create(ShipType.CLONE_SHIP);
        c.importProgress("1|3|10|90|5|1000|50");   // format Fase 5: Clone dengan level senjata 5
        assertTrue(c.isRecruited());
        c.syncPlayerWeapon(WeaponTier.DOUBLE);
        assertEquals(2, c.getWeaponLevel());
        FleetShip old = FleetShip.create(ShipType.FIGHTER_WINGMAN);
        old.importProgress("1|2|5|50");   // format Fase 4
        assertEquals(1, old.getWeaponLevel());
    }

    // ------------------------------------------------------------ Squadron Support: Area Bombardment

    @Test
    void squadronIsABomberWithAreaRadiusAndNoLongerHeals() {
        FleetManager fm = fullFleet();
        FleetShip sq = fm.get(ShipType.SQUADRON_SUPPORT);
        WeaponProfile w = sq.getWeapon();
        assertTrue(w.isBomb());
        assertTrue(w.blastRadius >= 70);
        assertFalse(fm.get(ShipType.BOMBER_SUPPORT).getWeapon().isBomb(), "Bomber Support tetap peluru tembus, bukan bom area");
        // tidak ada kemampuan repair: kapal rusak tidak pulih sendiri walau Squadron hidup
        BattleWorld bw = world(fm, WeaponTier.NORMAL);
        FleetShip g = fm.get(ShipType.GUARDIAN_SHIP);
        g.takeDamage(60);
        double hp = g.getHp();
        for (int i = 0; i < 60 * 30; i++) {
            bw.getPlayer().restoreState(100, 40, 0);
            bw.update(1.0 / 60);
        }
        assertEquals(hp, g.getHp(), 0.0001, "tanpa Repair Pulse");
    }

    @Test
    void bombBlastHurtsOnlyEnemiesInsideRadius() {
        FleetManager fm = fullFleet();
        BattleWorld w = world(fm, WeaponTier.NORMAL);
        FleetShip sq = fm.get(ShipType.SQUADRON_SUPPORT);
        double r = sq.getWeapon().blastRadius;
        Enemy near1 = placed(w, EnemyType.HEAVY_CRUISER, 600, 250);
        Enemy near2 = placed(w, EnemyType.HEAVY_CRUISER, 600 + r * 0.6, 250);
        Enemy edge = placed(w, EnemyType.HEAVY_CRUISER, 600 + r + 10, 250);       // di dalam radius+badan
        Enemy far = placed(w, EnemyType.HEAVY_CRUISER, 600 + r + near1.getRadius() + 60, 250);
        for (Enemy e : new Enemy[]{near1, near2, edge, far}) {
            e.setPosition(e.getX(), 250);
        }
        double[] before = {near1.getHp(), near2.getHp(), edge.getHp(), far.getHp()};
        int hit = w.getFleetCombat().detonate(sq, 600, 250, r, 40, 0);
        assertTrue(near1.getHp() < before[0], "pusat terkena");
        assertTrue(near2.getHp() < before[1], "banyak musuh terkena sekaligus");
        assertEquals(before[3], far.getHp(), 0.0001, "di luar radius tidak ada damage");
        assertTrue(hit >= 2 && hit <= 3, "jumlah musuh terkena " + hit);
        assertTrue(near1.getHp() <= near2.getHp() || near1.getHp() - near2.getHp() < 40, "falloff halus");
    }

    @Test
    void bombardmentLaunchesBombThatExplodesAndCreditsTheShip() {
        FleetManager fm = fullFleet();
        BattleWorld w = world(fm, WeaponTier.NORMAL);
        FleetShip sq = fm.get(ShipType.SQUADRON_SUPPORT);
        Enemy a = placed(w, EnemyType.HEAVY_CRUISER, 620, 220);
        Enemy b = placed(w, EnemyType.HEAVY_CRUISER, 660, 240);
        double ha = a.getHp(), hb = b.getHp();
        boolean launched = false;
        for (int i = 0; i < 60 * 10 && sq.getTotalDamage() == 0; i++) {
            w.getPlayer().restoreState(100, 40, 0);
            a.setPosition(620, 220);
            b.setPosition(660, 240);
            w.update(1.0 / 60);
            if (!w.getFleetCombat().getBombs().isEmpty()) launched = true;
        }
        assertTrue(launched, "bom diluncurkan");
        assertTrue(sq.getTotalShots() > 0);
        assertTrue(sq.getTotalDamage() > 0, "bom meledak");
        assertTrue(sq.getTotalDamage() > 0, "damage bom tercatat untuk kapal");
    }

    @Test
    void bombardmentScalesWithWeaponUpgradeAndShipLevelButStaysModest() {
        FleetManager fm = fullFleet();
        FleetShip sq = fm.get(ShipType.SQUADRON_SUPPORT);
        WeaponProfile l1 = sq.getWeapon();
        sq.addExp(100000);   // level kapal maksimum
        for (int i = 1; i < WeaponProfile.MAX_LEVEL; i++) assertTrue(fm.upgradeWeapon(sq, rich()));
        WeaponProfile l5 = sq.getWeapon();
        assertTrue(l5.damage > l1.damage);
        assertTrue(l5.blastRadius > l1.blastRadius);
        assertTrue(l5.shots > l1.shots);
        assertTrue(l5.interval < l1.interval);
        assertTrue(l5.blastRadius <= 170, "radius tetap wajar");
        assertTrue(l5.damage <= 80, "damage per bom tidak berlebihan");
    }

    // ------------------------------------------------------------ balancing damage armada

    @Test
    void fleetBaseDamageIsHigherThanPhase5AndEachShipKeepsCharacter() {
        // Fase 5: Wingman 9, Guardian 7, Bomber 36, Clone 11 (tier+1 peluru), Squadron 11 (peluru biasa)
        assertTrue(ShipType.FIGHTER_WINGMAN.getDamage() > 9);
        assertTrue(ShipType.GUARDIAN_SHIP.getDamage() > 7);
        assertTrue(ShipType.BOMBER_SUPPORT.getDamage() > 36);
        FleetManager fm = fullFleet();
        WeaponProfile wing = fm.get(ShipType.FIGHTER_WINGMAN).getWeapon();
        WeaponProfile bomber = fm.get(ShipType.BOMBER_SUPPORT).getWeapon();
        WeaponProfile guard = fm.get(ShipType.GUARDIAN_SHIP).getWeapon();
        assertTrue(wing.interval < guard.interval && wing.interval < bomber.interval, "Wingman tercepat");
        assertTrue(bomber.damage > 3 * wing.damage, "Bomber damage per peluru terbesar");
        assertTrue(bomber.armorPierce > wing.armorPierce);
        // tidak ada kapal yang melampaui senjata pemain di level maksimum (tidak overpowered)
        FleetShip w = fm.get(ShipType.FIGHTER_WINGMAN);
        w.addExp(100000);
        while (!w.isWeaponMaxed()) assertTrue(fm.upgradeWeapon(w, rich()));
        assertTrue(w.getWeapon().dps() <= WeaponTier.PLASMA.dps() * 1.25);
    }

    @Test
    void enemyThreatGrowsGentlerAndLateWavesAreLessDense() {
        Enemy w1 = Enemy.create(EnemyType.BOMBER, 100, 100, Difficulty.EASY, 1);
        Enemy w9 = Enemy.create(EnemyType.BOMBER, 100, 100, Difficulty.EASY, 9);
        double growth = (double) w9.getBulletDamage() / w1.getBulletDamage();
        assertTrue(growth < 1.62, "kenaikan damage wave 1 ke 9 maksimal ~+52% (sebelumnya +72%), actual " + growth);
        assertTrue(WaveManager.build(14).size() <= 32, "wave 14 tidak lagi 44 musuh: " + WaveManager.build(14).size());
        assertTrue(WaveManager.build(11).size() <= 20);
        for (int wv = 2; wv <= 14; wv++) {
            if (WaveManager.isBossWave(wv)) continue;
            assertTrue(WaveManager.build(wv).size() >= WaveManager.build(wv - 1).size() - 6 || WaveManager.isBossWave(wv - 1),
                    "wave " + wv + " masih naik bertahap");
        }
        // musuh tetap berbeda satu sama lain
        assertTrue(EnemyType.BOMBER.getBulletDamage() > EnemyType.SCOUT_FIGHTER.getBulletDamage());
        assertTrue(EnemyType.ELITE_GUARDIAN.getBaseHp() > EnemyType.HEAVY_CRUISER.getBaseHp());
        assertTrue(EnemyType.BOSS_OVERLORD.getBaseHp() > EnemyType.BOSS_DESTROYER.getBaseHp());
    }

    // ------------------------------------------------------------ ekonomi

    private static int[] dropCounts(EnemyType type, int wave, Difficulty d, int trials) {
        LootManager lm = new LootManager();
        Random rng = new Random(99);
        int[] c = new int[4];
        for (int i = 0; i < trials; i++) {
            Enemy e = Enemy.create(type, 300, 100, d, wave);
            for (PowerUp p : lm.rollResources(e, d, wave, rng)) {
                c[p.getType().toResource().ordinal()]++;
            }
        }
        return c;
    }

    @Test
    void scrapIsCommonAndRareResourcesDropMoreThanBefore() {
        int n = 4000;
        int[] heavy = dropCounts(EnemyType.HEAVY_CRUISER, 8, Difficulty.EASY, n);
        int[] elite = dropCounts(EnemyType.ELITE_GUARDIAN, 8, Difficulty.EASY, n);
        int[] scout = dropCounts(EnemyType.SCOUT_FIGHTER, 3, Difficulty.EASY, n);
        // Fase 5 (per kill, Easy x1.25): Heavy RM 0.45*1.25 (cascade, setelah chip), Elite Chip 0.40*1.25
        assertTrue(elite[ResourceType.WEAPON_CHIP.ordinal()] > n * 0.40, "Elite menjatuhkan Weapon Chip lebih sering");
        assertTrue(elite[ResourceType.ENERGY_CORE.ordinal()] > n * 0.40);
        assertTrue(heavy[ResourceType.REPAIR_MODULE.ordinal()] > n * 0.35);
        assertTrue(scout[ResourceType.SCRAP_METAL.ordinal()] > scout[ResourceType.ENERGY_CORE.ordinal()] * 5, "Scrap tetap paling umum");
        // tidak sama rata: tiap tipe musuh punya profil sendiri
        assertTrue(heavy[ResourceType.REPAIR_MODULE.ordinal()] > heavy[ResourceType.WEAPON_CHIP.ordinal()]);
        assertTrue(elite[ResourceType.WEAPON_CHIP.ordinal()] > scout[ResourceType.WEAPON_CHIP.ordinal()]);
        // difficulty: Hard lebih hemat loot
        int[] eliteHard = dropCounts(EnemyType.ELITE_GUARDIAN, 8, Difficulty.HARD, n);
        assertTrue(eliteHard[ResourceType.WEAPON_CHIP.ordinal()] < elite[ResourceType.WEAPON_CHIP.ordinal()]);
        // satu musuh bisa menjatuhkan lebih dari satu jenis resource
        LootManager lm = new LootManager();
        Random rng = new Random(5);
        boolean multi = false;
        for (int i = 0; i < 300 && !multi; i++) {
            multi = lm.rollResources(Enemy.create(EnemyType.ELITE_GUARDIAN, 1, 1, Difficulty.EASY, 9), Difficulty.EASY, 9, rng).size() >= 2;
        }
        assertTrue(multi);
    }

    @Test
    void pityGuaranteesRareDropsEventually() {
        LootManager lm = new LootManager();
        Random rng = new Random(3);
        int sinceChip = 0, longest = 0;
        for (int i = 0; i < 4000; i++) {
            Enemy e = Enemy.create(EnemyType.SCOUT_FIGHTER, 1, 1, Difficulty.HARD, 1);
            boolean chip = false;
            for (PowerUp p : lm.rollResources(e, Difficulty.HARD, 1, rng)) chip |= p.getType() == PowerUp.Type.RES_CHIP;
            sinceChip = chip ? 0 : sinceChip + 1;
            longest = Math.max(longest, sinceChip);
        }
        assertTrue(longest < 80, "bahkan musuh terlemah di Hard akhirnya menjatuhkan Weapon Chip; terpanjang " + longest);
    }

    @Test
    void waveAndBossBonusesAreHigherAndBossesPayWell() {
        var r1 = StageManager.rewardFor(1);
        var r10 = StageManager.rewardFor(10);
        var r15 = StageManager.rewardFor(15);
        assertTrue(r10.get(ResourceType.WEAPON_CHIP) >= 5);
        assertTrue(r10.get(ResourceType.ENERGY_CORE) >= 4);
        assertTrue(r10.get(ResourceType.REPAIR_MODULE) >= 4);
        assertTrue(r15.get(ResourceType.SCRAP_METAL) > r10.get(ResourceType.SCRAP_METAL));
        assertTrue(r15.get(ResourceType.WEAPON_CHIP) >= 6, "bonus penutup kampanye");
        assertTrue(StageManager.rewardFor(2).get(ResourceType.ENERGY_CORE) >= 1);
        assertTrue(r1.get(ResourceType.SCRAP_METAL) > r1.get(ResourceType.REPAIR_MODULE) * 10, "Scrap tetap umum");
    }

    @Test
    void pricesAreLowerThanPhase5ButStillMeanSomething() {
        FleetManager fm = fullFleet();
        // Fase 5: repair 8 scrap, latih 15/level, reinforce dasar 16, recruit 70/80/120/100, upgrade senjata (30+30w)*mult
        assertTrue(FleetManager.REPAIR_SCRAP < 8 && FleetManager.REPAIR_SCRAP > 0);
        assertTrue(FleetManager.TRAIN_SCRAP_PER_LEVEL < 15 && FleetManager.TRAIN_SCRAP_PER_LEVEL > 0);
        assertTrue(FleetManager.REINFORCE_BASE_SCRAP < 16);
        assertTrue(ShipType.GUARDIAN_SHIP.getRecruitScrap() < 70 && ShipType.CLONE_SHIP.getRecruitScrap() < 120);
        assertTrue(FleetManager.weaponCostAt(ShipType.FIGHTER_WINGMAN, 1)[0] < 60);
        assertTrue(FleetManager.weaponCostAt(ShipType.FIGHTER_WINGMAN, 4)[2] <= 2, "Weapon Chip upgrade tidak lagi 3");
        // strategi tetap: kapal level tinggi tetap lebih mahal untuk di-reinforce
        FleetShip g = fm.get(ShipType.GUARDIAN_SHIP);
        int c1 = fm.reinforceCost(g);
        g.addExp(100000);
        assertTrue(fm.reinforceCost(g) > c1);
        assertTrue(fm.reinforceCost(g) < 200);
        assertTrue(FleetManager.weaponCostAt(ShipType.SQUADRON_SUPPORT, 4)[0] > FleetManager.weaponCostAt(ShipType.SQUADRON_SUPPORT, 1)[0]);
    }

    @Test
    void simulatedPlayerCanAffordNormalProgressionAndRepairCycle() {
        // simulasi ringkas: 14 wave, reward + drop rata-rata, kapal rusak tiap wave -> tidak ada pembelian yang gagal
        Random rng = new Random(11);
        ResourceManager res = ResourceManager.startingFor(Difficulty.HARD);
        FleetManager fm = new FleetManager();
        fm.setPersistence(false);
        int unmet = 0;
        for (int wave = 1; wave <= 14; wave++) {
            for (var en : StageManager.rewardFor(wave).entrySet()) res.add(en.getKey(), en.getValue());
            LootManager lm = new LootManager();
            for (WaveManager.SpawnEvent ev : WaveManager.build(wave)) {
                for (PowerUp p : lm.rollResources(Enemy.create(ev.getType(), 1, 1, Difficulty.HARD, wave), Difficulty.HARD, wave, rng)) {
                    if (rng.nextDouble() < 0.85) res.add(p.getType().toResource(), p.getAmount());
                }
            }
            fm.setClearedWave(wave);
            for (ShipType t : ShipType.values()) if (fm.isUnlocked(t)) fm.recruit(t, res);
            for (FleetShip s : fm.getShips()) {
                if (!s.isRecruited()) continue;
                if ((s.getType().getIndex() + wave) % 3 != 0) continue;   // dua-tiga kapal rusak tiap wave
                s.takeDamage((int) (s.getMaxHp() * 0.5) + s.getArmor());
                if (!fm.repair(s, res)) unmet++;
            }
        }
        assertEquals(0, unmet, "perbaikan tiap wave selalu terbayar di Hard");
    }

    // ------------------------------------------------------------ ikon resource

    @Test
    void resourceIconsMapToTheRequestedOriginalAssets() {
        assertEquals("icon_r1c01", ResourceType.SCRAP_METAL.getIconName());
        assertEquals("icon_r5c05", ResourceType.ENERGY_CORE.getIconName());
        assertEquals("icon_r5c02", ResourceType.REPAIR_MODULE.getIconName());
        assertEquals("icon_r5c01", ResourceType.WEAPON_CHIP.getIconName());
        for (ResourceType t : ResourceType.values()) {
            assertTrue(ResourceIcons.available(t), "berkas ikon ada untuk " + t);
            for (int size : new int[]{16, 24, 34, 64}) {
                BufferedImage img = ResourceIcons.image(t, size);
                assertNotNull(img, t + " @" + size);
                assertTrue(img.getWidth() <= size && img.getHeight() <= size && Math.max(img.getWidth(), img.getHeight()) >= size - 1,
                        "ikon diskalakan proporsional ke " + size);
            }
        }
        // ikon berbeda satu sama lain (bukan satu gambar yang sama)
        assertFalse(sameImage(ResourceIcons.image(ResourceType.SCRAP_METAL, 32), ResourceIcons.image(ResourceType.WEAPON_CHIP, 32)));
    }

    private static boolean sameImage(BufferedImage a, BufferedImage b) {
        if (a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight()) return false;
        for (int y = 0; y < a.getHeight(); y++) for (int x = 0; x < a.getWidth(); x++) if (a.getRGB(x, y) != b.getRGB(x, y)) return false;
        return true;
    }

    @Test
    void iconRowsRenderWithNamesAndMeasureConsistently() {
        BufferedImage canvas = new BufferedImage(600, 120, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();
        g.setFont(ui.Theme.font(java.awt.Font.BOLD, 14));
        int w = ResourceIcons.rowWidth(g, 20, true, ResourceType.SCRAP_METAL, 30, ResourceType.WEAPON_CHIP, 2, ResourceType.ENERGY_CORE, 0);
        int drawn = ResourceIcons.row(g, 10, 30, 20, -1, ResourceType.SCRAP_METAL, 30, ResourceType.WEAPON_CHIP, 2, ResourceType.ENERGY_CORE, 0);
        assertEquals(w, drawn, "jumlah 0 dilewati, lebar terukur = lebar tergambar");
        assertEquals(1, ResourceIcons.rowWrapped(g, 10, 60, 20, -1, 600, 24, ResourceType.SCRAP_METAL, 1));
        assertTrue(ResourceIcons.rowWrapped(g, 10, 60, 20, -1, 100, 24, ResourceType.SCRAP_METAL, 10, ResourceType.WEAPON_CHIP, 2) >= 2,
                "ruang sempit: dipecah menjadi baris, nama tidak dihilangkan");
        ResourceIcons.balance(g, rich(), 590, 100, 18, true);
        g.dispose();
        boolean painted = false;
        for (int x = 0; x < 600 && !painted; x++) painted = (canvas.getRGB(x, 25) >>> 24) != 0;
        assertTrue(painted);
        for (ResourceType t : ResourceType.values()) {
            assertFalse(ResourceIcons.name(t).isEmpty());
        }
    }

    // ------------------------------------------------------------ foto profil

    private static Path tmp() throws Exception {
        return Files.createTempDirectory("gs-avatar");
    }

    private static Path writeImage(Path dir, String name, int w, int h, String fmt) throws Exception {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(200, 40, 40));
        g.fillRect(0, 0, w, h);
        g.setColor(new Color(40, 40, 220));
        g.fillRect(w / 4, h / 4, w / 2, h / 2);
        g.dispose();
        Path f = dir.resolve(name);
        ImageIO.write(img, fmt, f.toFile());
        return f;
    }

    @Test
    void avatarValidationAcceptsPngJpgAndRejectsEverythingElse() throws Exception {
        Path d = tmp();
        assertEquals(AvatarManager.Result.OK, AvatarManager.validate(writeImage(d, "a.png", 300, 200, "png")));
        assertEquals(AvatarManager.Result.OK, AvatarManager.validate(writeImage(d, "b.JPG", 300, 200, "jpg")));
        assertEquals(AvatarManager.Result.OK, AvatarManager.validate(writeImage(d, "c.jpeg", 300, 200, "jpg")));
        assertEquals(AvatarManager.Result.NOT_FOUND, AvatarManager.validate(d.resolve("tidak_ada.png")));
        assertEquals(AvatarManager.Result.NOT_FOUND, AvatarManager.validate(null));
        Path txt = d.resolve("x.txt");
        Files.writeString(txt, "bukan gambar");
        assertEquals(AvatarManager.Result.BAD_TYPE, AvatarManager.validate(txt));
        Path fake = d.resolve("palsu.png");
        Files.writeString(fake, "ini teks yang diberi ekstensi png");
        assertEquals(AvatarManager.Result.NOT_IMAGE, AvatarManager.validate(fake));
        Path gif = writeImage(d, "g.gif", 100, 100, "gif");
        Path renamed = d.resolve("dari_gif.png");
        Files.move(gif, renamed);
        assertEquals(AvatarManager.Result.BAD_TYPE, AvatarManager.validate(renamed), "GIF yang diganti ekstensi ditolak");
        assertEquals(AvatarManager.Result.TOO_SMALL, AvatarManager.validate(writeImage(d, "kecil.png", 16, 16, "png")));
        Path big = d.resolve("besar.png");
        try (var out = Files.newOutputStream(big)) {
            out.write(new byte[(int) AvatarManager.MAX_BYTES + 10]);
        }
        assertEquals(AvatarManager.Result.TOO_LARGE, AvatarManager.validate(big));
        assertEquals(AvatarManager.Result.NOT_FOUND, AvatarManager.validate(d), "folder bukan berkas");
    }

    @Test
    void avatarCropIsSquareCenteredAndFixedSize() throws Exception {
        Path d = tmp();
        BufferedImage out = AvatarManager.loadAndCrop(writeImage(d, "wide.png", 800, 400, "png"));
        assertEquals(AvatarManager.SIZE, out.getWidth());
        assertEquals(AvatarManager.SIZE, out.getHeight());
        // pusat gambar sumber berwarna biru (kotak tengah), tepi atas merah
        Color mid = new Color(out.getRGB(AvatarManager.SIZE / 2, AvatarManager.SIZE / 2));
        assertTrue(mid.getBlue() > 150 && mid.getRed() < 100, "bagian tengah dipertahankan");
        BufferedImage tall = AvatarManager.loadAndCrop(writeImage(d, "tall.jpg", 300, 900, "jpg"));
        assertEquals(AvatarManager.SIZE, tall.getHeight());
    }

    @Test
    void avatarPersistsWithCopyEvenIfSourceIsDeletedAndSurvivesRestart() throws Exception {
        Path d = tmp();
        Path profileFile = d.resolve("data").resolve("profile.properties");
        ProfileManager pm = new ProfileManager(profileFile);
        assertTrue(pm.createProfile("Nova"));
        assertNull(pm.getAvatar(), "default: tanpa foto");
        Path src = writeImage(d, "foto.png", 500, 500, "png");
        assertEquals(AvatarManager.Result.OK, pm.setAvatar(src));
        assertNotNull(pm.getAvatar());
        assertTrue(Files.isRegularFile(pm.avatarFile()), "salinan ada di folder data aplikasi");
        Files.delete(src);                          // berkas asli dihapus
        ProfileManager again = new ProfileManager(profileFile);   // 'restart game'
        again.load();
        assertTrue(again.getProfile().hasAvatar());
        assertNotNull(again.getAvatar(), "foto tetap muncul walau sumber hilang");
        assertEquals("Nova", again.getProfile().getName(), "data profil lain utuh");
    }

    @Test
    void invalidAvatarNeverDamagesProfileOrExistingPhoto() throws Exception {
        Path d = tmp();
        ProfileManager pm = new ProfileManager(d.resolve("profile.properties"));
        pm.createProfile("Nova");
        pm.getProfile().setWins(7);
        pm.getProfile().setHighScore(12345);
        pm.save();
        assertEquals(AvatarManager.Result.OK, pm.setAvatar(writeImage(d, "ok.png", 100, 100, "png")));
        BufferedImage before = pm.getAvatar();
        Path fake = d.resolve("rusak.png");
        Files.writeString(fake, "rusak");
        assertEquals(AvatarManager.Result.NOT_IMAGE, pm.setAvatar(fake));
        assertEquals(AvatarManager.Result.NOT_FOUND, pm.setAvatar(d.resolve("hilang.png")));
        assertSame(before, pm.getAvatar(), "foto lama tidak berubah saat file baru ditolak");
        assertEquals(7, pm.getProfile().getWins());
        assertEquals(12345L, pm.getProfile().getHighScore());
    }

    @Test
    void avatarResetAndFallbackWhenStoredFileIsMissingOrCorrupt() throws Exception {
        Path d = tmp();
        Path pf = d.resolve("profile.properties");
        ProfileManager pm = new ProfileManager(pf);
        pm.createProfile("Nova");
        pm.setAvatar(writeImage(d, "ok.png", 100, 100, "png"));
        // berkas salinan rusak -> fallback ke avatar bawaan (null), tanpa crash dan tanpa merusak profil
        Files.writeString(pm.avatarFile(), "rusak");
        ProfileManager re = new ProfileManager(pf);
        re.load();
        assertNotNull(re.getProfile());
        assertNull(re.getAvatar(), "gagal memuat -> avatar bawaan");
        Files.delete(pm.avatarFile());
        ProfileManager re2 = new ProfileManager(pf);
        re2.load();
        assertNull(re2.getAvatar(), "berkas hilang -> avatar bawaan");
        assertEquals("Nova", re2.getProfile().getName());
        // reset
        re2.setAvatar(writeImage(d, "lagi.png", 100, 100, "png"));
        assertNotNull(re2.getAvatar());
        re2.clearAvatar();
        assertNull(re2.getAvatar());
        assertFalse(Files.exists(re2.avatarFile()));
        assertFalse(re2.getProfile().hasAvatar());
        // ganti kapan saja
        assertEquals(AvatarManager.Result.OK, re2.setAvatar(writeImage(d, "baru.jpg", 120, 80, "jpg")));
        assertTrue(re2.getProfile().hasAvatar());
    }

    @Test
    void oldProfileWithoutAvatarKeyStillLoads() throws Exception {
        Path d = tmp();
        Path pf = d.resolve("profile.properties");
        ProfileManager pm = new ProfileManager(pf);
        pm.createProfile("Lama");
        pm.getProfile().setWins(3);
        pm.save();
        // simulasikan berkas Fase 5: hapus kunci avatar dan hitung ulang checksum
        java.util.Properties p = new java.util.Properties();
        try (var in = Files.newBufferedReader(pf)) { p.load(in); }
        p.remove("avatar");
        p.remove("checksum");
        java.util.TreeMap<String, String> sorted = new java.util.TreeMap<>();
        for (String k : p.stringPropertyNames()) sorted.put(k, p.getProperty(k));
        java.util.zip.CRC32 crc = new java.util.zip.CRC32();
        for (var e : sorted.entrySet()) crc.update((e.getKey() + "=" + e.getValue() + "\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
        p.setProperty("checksum", Long.toHexString(crc.getValue()));
        try (var out = Files.newBufferedWriter(pf)) { p.store(out, "fase5"); }
        ProfileManager re = new ProfileManager(pf);
        re.load();
        assertNotNull(re.getProfile(), "profil Fase 5 tetap terbaca");
        assertEquals(3, re.getProfile().getWins());
        assertFalse(re.getProfile().hasAvatar());
        assertNull(re.getAvatar());
    }

    @Test
    void deletingProfileAlsoRemovesPhotoCopy() throws Exception {
        Path d = tmp();
        ProfileManager pm = new ProfileManager(d.resolve("profile.properties"));
        pm.createProfile("Nova");
        pm.setAvatar(writeImage(d, "ok.png", 100, 100, "png"));
        assertTrue(Files.exists(pm.avatarFile()));
        pm.deleteProfile();
        assertFalse(Files.exists(pm.avatarFile()));
    }

    @Test
    void avatarScreenPreviewDoesNotChangeProfileUntilSaved() throws Exception {
        Path d = tmp();
        ProfileManager pm = new ProfileManager(d.resolve("profile.properties"));
        pm.createProfile("Nova");
        ProfileManager.useForTesting(pm);
        game.GameManager gm = new game.GameManager();
        ui.AvatarScreen sc = new ui.AvatarScreen(gm);
        sc.onEnter();
        assertFalse(sc.selectFile(d.resolve("tidak_ada.png")));
        assertTrue(sc.isError());
        assertTrue(sc.selectFile(writeImage(d, "p.png", 200, 200, "png")));
        assertNotNull(sc.getPreview());
        assertNull(pm.getAvatar(), "pratinjau belum menyimpan apa pun");
        assertTrue(sc.save());
        assertNotNull(pm.getAvatar());
        sc.reset();
        assertNull(pm.getAvatar());
        BufferedImage canvas = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = canvas.createGraphics();
        sc.render(g, 1280, 720);                  // tidak boleh melempar exception
        g.dispose();
    }

    // ------------------------------------------------------------ bahasa

    @Test
    void newTextsExistInBothLanguages() {
        utils.LanguageManager lm = utils.LanguageManager.get();
        String[] keys = {"avatar.title", "avatar.choose", "avatar.save", "avatar.reset", "avatar.err.BAD_TYPE", "avatar.err.TOO_LARGE",
                "profile.photo", "weapon.SQUADRON_SUPPORT.name", "ship.SQUADRON_SUPPORT.special", "fleet.weapon.synced",
                "battle.clear.reward.title", "fleet.reinforce.title"};
        for (String code : utils.LanguageManager.SUPPORTED) {
            lm.setLanguage(code);
            for (String k : keys) {
                assertFalse(utils.LanguageManager.t(k, 5).startsWith("!"), code + " " + k);
                assertFalse(utils.LanguageManager.t(k, 5).isEmpty());
            }
            assertFalse(utils.LanguageManager.t("ship.SQUADRON_SUPPORT.special.desc").toLowerCase().contains("repair"), code + ": Squadron tidak lagi memperbaiki");
        }
        lm.setLanguage("id");
    }
}

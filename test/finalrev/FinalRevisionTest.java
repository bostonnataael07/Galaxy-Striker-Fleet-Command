package finalrev;

import combat.BattleWorld;
import combat.FleetCombat;
import combat.Projectile;
import combat.WeaponTier;
import fleet.FleetManager;
import fleet.FleetShip;
import fleet.ShipType;
import game.Difficulty;
import game.GameManager;
import game.GameSession;
import game.GameState;
import game.ProfileManager;
import objects.Bullet;
import objects.Enemy;
import objects.EnemyType;
import objects.TrainingDummy;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import systems.ResourceManager;
import systems.ResourceType;
import ui.FleetCommandScreen;
import ui.TrainingArenaScreen;
import utils.LanguageManager;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** Revisi final: peluru musuh -> armada, Mode Latihan, Credits, tulisan versi. */
class FinalRevisionTest {

    @BeforeAll
    static void isolate() throws Exception {
        System.setProperty("java.awt.headless", "true");
        System.setProperty("user.home", Files.createTempDirectory("gs-final").toString());
    }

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

    private static BattleWorld world(FleetManager fm) {
        BattleWorld w = new BattleWorld(Difficulty.EASY, 5, 3, WeaponTier.NORMAL, rich(), new Random(3));
        w.setSoundEnabled(false);
        w.setFleet(fm);
        return w;
    }

    private static FleetCombat.Agent agentOf(BattleWorld w, ShipType t) {
        for (FleetCombat.Agent a : w.getFleetCombat().getAgents()) {
            if (a.getShip().getType() == t) return a;
        }
        throw new AssertionError("agen tidak ada: " + t);
    }

    private static Bullet enemyShotAt(BattleWorld w, double x, double y, int dmg) {
        Bullet b = w.spawnEnemyBullet(Projectile.ENEMY_RED, x, y, Math.PI / 2, 0, dmg);
        assertNotNull(b);
        return b;
    }

    // ------------------------------------------------------------ 1. peluru musuh -> armada

    @Test
    void enemyBulletDamagesEveryFleetShipType() {
        for (ShipType t : ShipType.values()) {
            FleetManager fm = fullFleet();
            BattleWorld w = world(fm);
            FleetCombat.Agent a = agentOf(w, t);
            FleetShip s = a.getShip();
            double before = s.getHp();
            int expected = Math.max(1, 20 - s.getArmor());
            Bullet b = enemyShotAt(w, a.x, a.y, 20);
            w.update(0.001);
            assertEquals(before - expected, s.getHp(), 0.001, "HP " + t + " berkurang sebesar damage - armor");
            assertFalse(b.isActive(), "peluru terpakai pada " + t);
            assertEquals(expected, s.getDamageTaken(), "damage tercatat di kapal " + t);
            assertEquals((long) expected, w.getStats().getFleetDamageTaken(), "damage tercatat di statistik " + t);
        }
    }

    @Test
    void armorStillApplies_minimumOneDamage() {
        FleetManager fm = fullFleet();
        BattleWorld w = world(fm);
        FleetCombat.Agent a = agentOf(w, ShipType.GUARDIAN_SHIP);
        double before = a.getShip().getHp();
        enemyShotAt(w, a.x, a.y, 1);          // jauh di bawah armor
        w.update(0.001);
        assertEquals(before - 1, a.getShip().getHp(), 0.001, "minimal 1 damage");
    }

    @Test
    void oneBulletHitsOnlyOnceEvenWhenTwoShipsOverlap() {
        FleetManager fm = fullFleet();
        BattleWorld w = world(fm);
        FleetCombat.Agent a1 = agentOf(w, ShipType.FIGHTER_WINGMAN);
        FleetCombat.Agent a2 = agentOf(w, ShipType.BOMBER_SUPPORT);
        a1.setPosition(400, 300);
        a2.setPosition(430, 300);
        double h1 = a1.getShip().getHp();
        double h2 = a2.getShip().getHp();
        enemyShotAt(w, 415, 300, 30);
        w.update(0.001);
        int damaged = (a1.getShip().getHp() < h1 ? 1 : 0) + (a2.getShip().getHp() < h2 ? 1 : 0);
        assertEquals(1, damaged, "satu peluru hanya melukai satu kapal");
        for (int i = 0; i < 5; i++) w.update(0.016);
        int dmg1 = (int) (h1 - a1.getShip().getHp());
        int dmg2 = (int) (h2 - a2.getShip().getHp());
        assertTrue(dmg1 + dmg2 <= 30, "tidak ada damage ganda dari peluru yang sama");
    }

    @Test
    void statusBecomesDamagedThenDestroyedAndDestroyedShipTakesNoMore() {
        FleetManager fm = fullFleet();
        BattleWorld w = world(fm);
        FleetCombat.Agent a = agentOf(w, ShipType.FIGHTER_WINGMAN);
        FleetShip s = a.getShip();
        assertEquals(FleetShip.Status.ACTIVE, s.getStatus());
        // turunkan HP di bawah 50% lewat peluru sungguhan (tiap peluru melewati jeda kebal singkat kapal)
        int guard = 0;
        while (s.getStatus() == FleetShip.Status.ACTIVE && guard++ < 200) {
            enemyShotAt(w, a.x, a.y, 12);
            w.update(0.2);
            a.setPosition(a.x, a.y);
        }
        assertEquals(FleetShip.Status.DAMAGED, s.getStatus());
        guard = 0;
        while (s.isAlive() && guard++ < 400) {
            enemyShotAt(w, a.x, a.y, 12);
            w.update(0.2);
        }
        assertEquals(FleetShip.Status.DESTROYED, s.getStatus());
        assertEquals(0, s.getHp(), 0.0001);
        int takenAtDeath = s.getDamageTaken();
        long statsAtDeath = w.getStats().getFleetDamageTaken();
        Bullet late = enemyShotAt(w, a.x, a.y, 50);
        w.update(0.2);
        assertEquals(takenAtDeath, s.getDamageTaken(), "kapal hancur tidak menerima damage lagi");
        assertEquals(statsAtDeath, w.getStats().getFleetDamageTaken());
        assertEquals(0, s.getHp(), 0.0001);
        assertTrue(late.isActive(), "peluru melewati kapal yang sudah hancur");
        assertEquals(1, w.getStats().getFleetLost(), "kehancuran dicatat satu kali");
    }

    @Test
    void damageToPlayerUnchangedByFleetPresence() {
        BattleWorld solo = new BattleWorld(Difficulty.EASY, 5, 3, WeaponTier.NORMAL, rich(), new Random(3));
        solo.setSoundEnabled(false);
        double s0 = solo.getPlayer().getHp() + solo.getPlayer().getShield();
        enemyShotAt(solo, solo.getPlayer().getX(), solo.getPlayer().getY(), 17);
        solo.update(0.001);
        double lostSolo = s0 - (solo.getPlayer().getHp() + solo.getPlayer().getShield());

        FleetManager fm = new FleetManager();           // hanya Wingman: tidak ada Guardian yang menyerap
        fm.setPersistence(false);
        BattleWorld withFleet = world(fm);
        double f0 = withFleet.getPlayer().getHp() + withFleet.getPlayer().getShield();
        enemyShotAt(withFleet, withFleet.getPlayer().getX(), withFleet.getPlayer().getY(), 17);
        withFleet.update(0.001);
        double lostFleet = f0 - (withFleet.getPlayer().getHp() + withFleet.getPlayer().getShield());
        assertTrue(lostSolo > 0);
        assertEquals(lostSolo, lostFleet, 0.0001, "damage ke pemain sama dengan sebelum perbaikan");
        assertEquals(0L, withFleet.getStats().getFleetDamageTaken(), "peluru ke pemain tidak dihitung sebagai damage armada");
    }

    @Test
    void enemyBombExplodesOnFleetShipAndDamagesOnce() {
        FleetManager fm = fullFleet();
        BattleWorld w = world(fm);
        FleetCombat.Agent a = agentOf(w, ShipType.CLONE_SHIP);
        double before = a.getShip().getHp();
        w.spawnBomb(a.x, a.y, 0, 0, 40, 5.0, 60);
        w.update(0.001);
        int expected = Math.max(1, 40 - a.getShip().getArmor());
        assertEquals(before - expected, a.getShip().getHp(), 0.001);
        w.update(0.016);
        w.update(0.016);
        assertTrue(a.getShip().getDamageTaken() <= expected * 2, "bom tidak melukai berulang kali di frame berikutnya");
    }

    @Test
    void realEnemyFireReachesTheFleetDuringABattle() {
        FleetManager fm = fullFleet();
        BattleWorld w = world(fm);
        w.getPlayer().setPosition(640, 600);
        Enemy e = Enemy.create(EnemyType.HEAVY_CRUISER, 640, 160, Difficulty.EASY, 5);
        w.spawnEnemy(e);
        for (int i = 0; i < 60 * 25; i++) {
            w.update(1.0 / 60);
            if (w.getStats().getFleetDamageTaken() > 0) {
                break;
            }
        }
        assertTrue(w.getStats().getFleetDamageTaken() > 0 || w.getStats().getDamageTaken() > 0,
                "tembakan musuh nyata melukai pemain atau armada");
        long perShip = 0;
        for (FleetShip s : fm.getShips()) perShip += s.getDamageTaken();
        assertEquals(w.getStats().getFleetDamageTaken(), perShip, "catatan statistik = jumlah catatan per kapal");
    }

    // ------------------------------------------------------------ 2. Mode Latihan

    @Test
    void trainingFleetHasEverythingUnlockedWhileCampaignRecruitmentStaysGradual() {
        FleetManager campaign = new FleetManager();
        campaign.setPersistence(false);
        FleetManager training = FleetManager.createTraining(campaign);
        assertTrue(training.isTraining());
        assertFalse(campaign.isTraining());
        for (ShipType t : ShipType.values()) {
            assertTrue(training.get(t).isRecruited(), "latihan: " + t + " tersedia");
            assertTrue(training.isUnlocked(t), "latihan: " + t + " terbuka");
        }
        // Campaign: aturan lama tetap (Wave 3, 5, 7, 9)
        assertEquals(3, ShipType.GUARDIAN_SHIP.unlockWave());
        assertEquals(5, ShipType.BOMBER_SUPPORT.unlockWave());
        assertEquals(7, ShipType.CLONE_SHIP.unlockWave());
        assertEquals(9, ShipType.SQUADRON_SUPPORT.unlockWave());
        assertEquals(1, campaign.countRecruited());
        for (ShipType t : ShipType.values()) {
            assertEquals(t == ShipType.FIGHTER_WINGMAN, campaign.isUnlocked(t), "campaign awal: " + t);
        }
        campaign.setClearedWave(3);
        assertTrue(campaign.isUnlocked(ShipType.GUARDIAN_SHIP));
        assertFalse(campaign.isUnlocked(ShipType.BOMBER_SUPPORT));
        campaign.setClearedWave(9);
        assertTrue(campaign.isUnlocked(ShipType.SQUADRON_SUPPORT));
        assertEquals(1, campaign.countRecruited(), "membuka armada latihan tidak merekrut apa pun di Campaign");
    }

    @Test
    void trainingPositionsAndFormationNeverTouchCampaignLayout() {
        FleetManager campaign = new FleetManager();
        campaign.setPersistence(false);
        campaign.setFormation(fleet.Formation.OFFENSIVE);
        int[][] cells = new int[5][];
        for (ShipType t : ShipType.values()) {
            cells[t.getIndex()] = new int[]{campaign.get(t).getDx(), campaign.get(t).getDy()};
        }
        FleetManager training = FleetManager.createTraining(campaign);
        // susunan awal disalin
        for (ShipType t : ShipType.values()) {
            assertEquals(cells[t.getIndex()][0], training.get(t).getDx());
            assertEquals(cells[t.getIndex()][1], training.get(t).getDy());
        }
        // atur bebas: pindah dan tukar kapal, ganti formasi, perintah
        FleetShip wing = training.get(ShipType.FIGHTER_WINGMAN);
        assertTrue(training.moveShip(wing, 3, 2));
        assertEquals(fleet.Formation.CUSTOM, training.getFormation());
        assertEquals(3, wing.getDx());
        assertEquals(2, wing.getDy());
        assertFalse(training.moveShip(wing, 9, 9), "sel di luar grid ditolak");
        training.setFormation(fleet.Formation.DEFENSIVE);
        training.setCommand(fleet.FleetCommand.DEFENSE);
        // Campaign tidak berubah sedikit pun
        assertEquals(fleet.Formation.OFFENSIVE, campaign.getFormation());
        assertEquals(fleet.FleetCommand.ATTACK, campaign.getCommand());
        for (ShipType t : ShipType.values()) {
            assertEquals(cells[t.getIndex()][0], campaign.get(t).getDx(), "campaign dx " + t);
            assertEquals(cells[t.getIndex()][1], campaign.get(t).getDy(), "campaign dy " + t);
        }
    }

    @Test
    void trainingDoesNotWriteToTheProfile() throws Exception {
        ProfileManager pm = new ProfileManager(Files.createTempDirectory("gs-tp").resolve("profile.properties"));
        ProfileManager.useForTesting(pm);
        pm.createProfile("Latih");
        String formation = pm.getProfile().getFleetFormation();
        String custom = pm.getProfile().getFleetCustom();
        FleetManager training = FleetManager.createTraining(null);
        training.moveShip(training.get(ShipType.GUARDIAN_SHIP), -3, 2);
        training.setFormation(fleet.Formation.OFFENSIVE);
        training.setPriority(combat.TargetManager.Priority.STRONGEST);
        assertEquals(formation, pm.getProfile().getFleetFormation());
        assertEquals(custom, pm.getProfile().getFleetCustom());
    }

    @Test
    void trainingLevelControlsOnlyWorkOnTrainingFleet() {
        FleetManager campaign = new FleetManager();
        campaign.setPersistence(false);
        FleetManager training = FleetManager.createTraining(campaign);
        FleetShip w = training.get(ShipType.FIGHTER_WINGMAN);
        assertTrue(training.trainingSetLevel(w, 5));
        assertEquals(5, w.getLevel());
        assertTrue(training.trainingSetWeaponLevel(w, 5));
        assertEquals(5, w.getWeaponLevel());
        training.trainingSetLevel(w, 99);
        assertEquals(FleetShip.MAX_LEVEL, w.getLevel(), "dibatasi level maksimum");
        assertFalse(training.trainingSetWeaponLevel(training.get(ShipType.CLONE_SHIP), 3), "Clone mengikuti senjata pemain");
        FleetShip cw = campaign.get(ShipType.FIGHTER_WINGMAN);
        assertFalse(campaign.trainingSetLevel(cw, 5), "armada Campaign menolak kontrol latihan");
        assertEquals(1, cw.getLevel());
        assertFalse(campaign.trainingSetWeaponLevel(cw, 5));
        assertEquals(1, cw.getWeaponLevel());
    }

    private static GameManager freshGame() throws Exception {
        ProfileManager.useForTesting(new ProfileManager(Files.createTempDirectory("gs-fin").resolve("profile.properties")));
        return new GameManager();
    }

    private static void runArena(TrainingArenaScreen arena, double seconds) {
        for (int i = 0; i < (int) (seconds * 60); i++) {
            arena.update(1.0 / 60);
        }
    }

    @Test
    void everyShipFiresIndividuallyInTheTrainingArena() throws Exception {
        GameManager gm = freshGame();
        for (ShipType t : ShipType.values()) {
            gm.getTrainingArena().setTarget(t);
            gm.setCurrentState(GameState.TRAINING_ARENA);
            TrainingArenaScreen arena = gm.getTrainingArena();
            int recruited = 0;
            for (FleetShip s : arena.getTestFleet().getShips()) if (s.isRecruited()) recruited++;
            assertEquals(1, recruited, "uji satu kapal: hanya " + t);
            runArena(arena, 12);
            FleetShip s = arena.getTestFleet().get(t);
            assertTrue(s.getWaveShots() > 0, t + " menembak");
            assertTrue(s.getWaveDamage() > 0, t + " memberi damage ke dummy");
            long dummyDamage = 0;
            for (TrainingDummy d : arena.getDummies()) dummyDamage += d.getTotalDamage();
            assertTrue(dummyDamage >= s.getWaveDamage() * 0.9, "damage dummy sesuai catatan kapal " + t);
            for (TrainingDummy d : arena.getDummies()) {
                assertTrue(d.getHp() > 0 && d.isActive(), "dummy tidak pernah mati");
            }
        }
    }

    @Test
    void wholeFleetTestUsesAllShipsAndShowsCombinedDamage() throws Exception {
        GameManager gm = freshGame();
        gm.getTrainingArena().setTarget(null);
        gm.setCurrentState(GameState.TRAINING_ARENA);
        TrainingArenaScreen arena = gm.getTrainingArena();
        runArena(arena, 15);
        long total = 0;
        for (FleetShip s : arena.getTestFleet().getShips()) {
            assertTrue(s.isRecruited());
            assertTrue(s.getWaveShots() > 0, s.getType() + " menembak dalam uji armada");
            total += s.getWaveDamage();
        }
        assertTrue(total > 0);
        BufferedImage img = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        arena.render(g, 1280, 720);       // panel statistik dan HP dummy digambar tanpa error
        g.dispose();
    }

    @Test
    void trainingDummyShowsHpAndResetsInsteadOfDying() {
        BattleWorld w = new BattleWorld(Difficulty.EASY, 1, 3, WeaponTier.NORMAL, new ResourceManager(), new Random(1));
        w.setSoundEnabled(false);
        TrainingDummy d = new TrainingDummy(640, 200);
        d.attach(w);
        w.getEnemies().add(d);
        int dealt = d.takeDamage(100, 0);
        assertTrue(dealt > 0);
        assertEquals(TrainingDummy.DEFAULT_HP - dealt, d.getHp(), 0.001, "HP berkurang dan terlihat");
        assertEquals(1, d.getHits());
        for (int i = 0; i < 100; i++) d.takeDamage(500, 0);
        assertTrue(d.getHp() > 0, "tidak pernah mati");
        assertTrue(d.getResets() >= 1);
        d.resetStats();
        assertEquals(0, d.getHits());
        assertEquals(TrainingDummy.DEFAULT_HP, d.getHp(), 0.001);
    }

    @Test
    void trainingRunNeverChangesCampaignResourcesOrProgress() throws Exception {
        GameManager gm = freshGame();
        gm.beginSession("Uji", Difficulty.EASY);
        GameSession s = gm.getSession();
        int[] res = new int[ResourceType.values().length];
        for (ResourceType t : ResourceType.values()) res[t.ordinal()] = s.getResources().get(t);
        String fleetExport = s.getFleet().getShips().stream().map(FleetShip::exportProgress).reduce("", (a, b) -> a + ";" + b);
        int cleared = s.getFleet().getClearedWave();
        int wave = s.getCurrentWave();
        long score = s.getScore();
        int lives = s.getLives();
        int recruited = s.getFleet().countRecruited();
        fleet.Formation formation = s.getFleet().getFormation();

        gm.setCurrentState(GameState.FLEET_COMMAND);
        FleetCommandScreen fcs = (FleetCommandScreen) gm.getScreen(GameState.FLEET_COMMAND);
        fcs.setTraining(true);
        FleetShip g = gm.getTrainingFleet().get(ShipType.GUARDIAN_SHIP);
        gm.getTrainingFleet().trainingSetLevel(g, 5);
        gm.getTrainingFleet().moveShip(g, 2, 2);
        gm.getTrainingArena().setTarget(null);
        gm.setCurrentState(GameState.TRAINING_ARENA);
        runArena(gm.getTrainingArena(), 20);
        // pickup/loot dari musuh latihan pun tidak ada; resource arena adalah objek sekali pakai
        gm.setCurrentState(GameState.FLEET_COMMAND);
        fcs.setTraining(false);

        for (ResourceType t : ResourceType.values()) {
            assertEquals(res[t.ordinal()], s.getResources().get(t), "resource " + t + " tidak berubah");
        }
        assertEquals(fleetExport, s.getFleet().getShips().stream().map(FleetShip::exportProgress).reduce("", (a, b) -> a + ";" + b));
        assertEquals(cleared, s.getFleet().getClearedWave());
        assertEquals(wave, s.getCurrentWave());
        assertEquals(score, s.getScore());
        assertEquals(lives, s.getLives());
        assertEquals(recruited, s.getFleet().countRecruited());
        assertEquals(formation, s.getFleet().getFormation());
        assertFalse(s.getFleet().isUnlocked(ShipType.SQUADRON_SUPPORT), "Campaign tetap terkunci sampai Wave 9");
        assertFalse(s.getFleet().get(ShipType.SQUADRON_SUPPORT).isRecruited());
    }

    @Test
    void uiFlowMainMenuFleetCommandToTrainingAndBack() throws Exception {
        GameManager gm = freshGame();
        settle(gm);
        gm.setCurrentState(GameState.FLEET_COMMAND);
        FleetCommandScreen fcs = (FleetCommandScreen) gm.getScreen(GameState.FLEET_COMMAND);
        assertFalse(fcs.isTraining(), "default: Campaign");
        click(gm, 300, 40);                              // tombol MODE LATIHAN
        assertTrue(fcs.isTraining());
        for (ShipType t : ShipType.values()) {
            assertTrue(gm.getTrainingFleet().get(t).isRecruited());
        }
        render(gm);
        // pilih Squadron lewat kartu lalu uji kapal ini
        fcs.select(gm.getTrainingFleet().get(ShipType.SQUADRON_SUPPORT));
        click(gm, 1145, 643);                            // UJI KAPAL INI
        assertEquals(GameState.TRAINING_ARENA, gm.getCurrentState());
        assertEquals(ShipType.SQUADRON_SUPPORT, gm.getTrainingArena().getOnly());
        render(gm);
        gm.handleKeyPressed(java.awt.event.KeyEvent.VK_ESCAPE);
        settle(gm);
        assertEquals(GameState.FLEET_COMMAND, gm.getCurrentState());
        assertTrue(fcs.isTraining(), "kembali dari arena tetap di Mode Latihan");
        click(gm, 1145, 677);                            // UJI SELURUH ARMADA
        assertEquals(GameState.TRAINING_ARENA, gm.getCurrentState());
        assertNull(gm.getTrainingArena().getOnly());
        gm.handleKeyPressed(java.awt.event.KeyEvent.VK_ESCAPE);
        settle(gm);
        click(gm, 300, 40);                              // KEMBALI KE CAMPAIGN
        assertFalse(fcs.isTraining());
    }

    // ------------------------------------------------------------ 3 & 4. Credits dan versi

    @Test
    void creditsShowDeveloperNameAndKeepAttributions() {
        assertEquals("boston siregar", utils.GameConfig.AUTHOR);
        assertFalse(utils.GameConfig.AUTHOR.contains("Nama Pengembang"));
        for (String lang : new String[]{"id", "en"}) {
            LanguageManager.get().setLanguage(lang);
            for (String k : new String[]{"credits.engine.v", "credits.database.v", "credits.visual.v", "credits.audio.v", "credits.project.v"}) {
                assertFalse(LanguageManager.t(k).isEmpty(), "info kredit tetap ada: " + k);
                assertFalse(LanguageManager.t(k).equals(k), "kunci kredit ada: " + k);
            }
        }
        LanguageManager.get().setLanguage("id");
    }

    @Test
    void noVersionTextOnAnyScreen() throws Exception {
        // jejak pembuatan gambar: tidak ada string versi dalam kode UI
        java.nio.file.Path src = java.nio.file.Paths.get("src");
        try (var files = Files.walk(src)) {
            for (java.nio.file.Path p : (Iterable<java.nio.file.Path>) files.filter(f -> f.toString().endsWith(".java"))::iterator) {
                String code = Files.readString(p);
                assertFalse(code.contains("GameConfig.VERSION"), p + " masih memakai VERSION");
                assertFalse(code.contains("v0.6.0"), p + " masih memuat teks versi");
            }
        }
        for (String lang : new String[]{"id", "en"}) {
            String props = Files.readString(java.nio.file.Paths.get("src/resources/lang/" + lang + ".properties"));
            assertFalse(props.contains("v0.6.0"));
            assertFalse(props.contains("Nama Pengembang"));
        }
    }

    // ------------------------------------------------------------ bahasa

    @Test
    void trainingTextsExistInBothLanguages() {
        String[] keys = {"training.enter", "training.exit", "training.msg.on", "training.msg.off", "training.banner.title", "training.banner.text",
                "training.lv.down", "training.lv.up", "training.wl.down", "training.wl.up", "training.test.one", "training.test.all",
                "training.arena.reset", "training.arena.single", "training.arena.all", "training.arena.tier", "training.arena.bullets",
                "training.arena.bomb", "training.arena.fired", "training.arena.dealt", "training.arena.pattern", "training.arena.patternbomb", "training.arena.total",
                "training.arena.keys", "training.arena.note"};
        for (String lang : new String[]{"id", "en"}) {
            LanguageManager.get().setLanguage(lang);
            for (String k : keys) {
                assertFalse(LanguageManager.t(k).equals(k), lang + " kehilangan " + k);
            }
        }
        LanguageManager.get().setLanguage("id");
    }

    @Test
    void trainingArenaTextsAreFormattedNotRaw() {
        for (String lang : new String[]{"id", "en"}) {
            LanguageManager.get().setLanguage(lang);
            String[] out = {
                    LanguageManager.t("training.arena.single", "Wingman"),
                    LanguageManager.t("training.arena.tier", "Plasma"),
                    LanguageManager.t("training.arena.bullets", 3, 12, 40),
                    LanguageManager.t("training.arena.bomb", 22, 2, 90),
                    LanguageManager.t("training.arena.fired", 7),
                    LanguageManager.t("training.arena.dealt", 99),
                    LanguageManager.t("training.arena.pattern", 5, 600, 2),
                    LanguageManager.t("training.arena.total", 1000L, "55", 12L, "18")};
            for (String o : out) {
                assertFalse(o.contains("{") || o.contains("$s") || o.contains("%%"), lang + ": placeholder tidak terisi: " + o);
            }
            assertTrue(out[2].contains("3") && out[2].contains("12") && out[2].contains("40%"));
            assertTrue(out[3].contains("22") && out[3].contains("90"));
        }
        LanguageManager.get().setLanguage("id");
    }

    // ------------------------------------------------------------ util UI

    private static void settle(GameManager gm) {
        for (int i = 0; i < 40; i++) gm.update(1.0 / 60);
    }

    private static void click(GameManager gm, int x, int y) {
        gm.handleMouseMoved(x, y);
        gm.handleMousePressed(x, y, 1);
        gm.handleMouseReleased(x, y, 1);
        settle(gm);
    }

    private static void render(GameManager gm) {
        BufferedImage img = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        gm.render(g, 1280, 720);
        g.dispose();
    }
}

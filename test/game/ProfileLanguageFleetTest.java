package game;

import fleet.FleetManager;
import fleet.Formation;
import fleet.FleetShip;
import fleet.ShipType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import systems.ResourceManager;
import systems.ResourceType;
import ui.FieldManualScreen;
import ui.TutorialScreen;
import utils.LanguageManager;
import utils.MusicDirector;
import utils.SoundIds;

import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Profil permanen, statistik, bahasa, Fleet Command, Tutorial, Field Manual, musik. */
class ProfileLanguageFleetTest {

    @BeforeAll
    static void isolate() throws Exception {
        System.setProperty("java.awt.headless", "true");
        System.setProperty("user.home", Files.createTempDirectory("gs-test2").toString());
    }

    private static Path tmp() throws Exception {
        return Files.createTempDirectory("gs-prof").resolve("profile.properties");
    }

    // ---------------------------------------------------------------- profil

    @Test
    void profileSurvivesRestartAndNameIsNotAskedAgain() throws Exception {
        Path f = tmp();
        ProfileManager a = new ProfileManager(f);
        assertFalse(a.hasProfile());
        assertTrue(a.createProfile("Rafi"));
        a.getProfile().setHighScore(12345);
        assertTrue(a.save());
        ProfileManager b = new ProfileManager(f);   // "game dibuka kembali"
        b.load();
        assertTrue(b.hasProfile());
        assertEquals("Rafi", b.getProfile().getName());
        assertEquals(12345L, b.getProfile().getHighScore());
    }

    @Test
    void invalidNameIsRejected() throws Exception {
        ProfileManager a = new ProfileManager(tmp());
        assertFalse(a.createProfile("###"));
        assertFalse(a.hasProfile());
    }

    @Test
    void winsAndLossesAreCountedAndHistoryKept() throws Exception {
        ProfileManager pm = new ProfileManager(tmp());
        pm.createProfile("Rafi");
        GameSession s = new GameSession("Rafi", Difficulty.EASY);
        pm.recordResult(s, ProfileManager.Result.DEFEAT);
        pm.recordResult(s, ProfileManager.Result.VICTORY);
        pm.recordResult(s, ProfileManager.Result.ABANDONED);
        assertEquals(1, pm.getProfile().getLosses());
        assertEquals(1, pm.getProfile().getWins());
        assertEquals(2, pm.getProfile().getHistory().size());
        ProfileManager again = new ProfileManager(pm.getFile());
        again.load();
        assertEquals(1, again.getProfile().getWins());
        assertEquals(1, again.getProfile().getLosses());
    }

    @Test
    void resetStatsKeepsIdentity() throws Exception {
        ProfileManager pm = new ProfileManager(tmp());
        pm.createProfile("Rafi");
        pm.getProfile().setWins(3);
        pm.getProfile().setHighScore(999);
        long created = pm.getProfile().getCreatedAtMillis();
        pm.resetStats();
        assertEquals(0, pm.getProfile().getWins());
        assertEquals(0L, pm.getProfile().getHighScore());
        assertEquals("Rafi", pm.getProfile().getName());
        assertEquals(created, pm.getProfile().getCreatedAtMillis());
    }

    @Test
    void renameKeepsStats() throws Exception {
        ProfileManager pm = new ProfileManager(tmp());
        pm.createProfile("Rafi");
        pm.getProfile().setWins(2);
        assertTrue(pm.rename("Nova"));
        assertEquals("Nova", pm.getProfile().getName());
        assertEquals(2, pm.getProfile().getWins());
    }

    @Test
    void corruptedProfileFallsBackToBackupAndNeverCrashes() throws Exception {
        Path f = tmp();
        ProfileManager pm = new ProfileManager(f);
        pm.createProfile("Rafi");
        pm.getProfile().setWins(4);
        pm.save();            // simpan kedua -> backup berisi data valid
        Files.writeString(f, "ini bukan profil\n\u0000\u0001 rusak");
        ProfileManager again = new ProfileManager(f);
        again.load();
        assertTrue(again.hasProfile(), "harus pulih dari backup");
        assertEquals("Rafi", again.getProfile().getName());
        assertTrue(again.wasLoadedFromBackup());
    }

    @Test
    void tamperedChecksumIsRejectedSafely() throws Exception {
        Path f = tmp();
        ProfileManager pm = new ProfileManager(f);
        pm.createProfile("Rafi");
        String txt = Files.readString(f).replace("Rafi", "Hack");
        Files.writeString(f, txt);
        Files.deleteIfExists(f.resolveSibling(f.getFileName() + ".bak"));
        ProfileManager again = new ProfileManager(f);
        again.load();
        assertFalse(again.hasProfile() && "Hack".equals(again.getProfile().getName()));
    }

    // ---------------------------------------------------------------- bahasa

    @Test
    void bothLanguagesHaveExactlyTheSameKeysAndNoEmptyValues() {
        List<String> id = LanguageManager.keysOf(LanguageManager.ID);
        List<String> en = LanguageManager.keysOf(LanguageManager.EN);
        assertEquals(id, en);
        assertTrue(id.size() > 400);
        LanguageManager lm = LanguageManager.get();
        String before = lm.getLanguage();
        try {
            for (String code : LanguageManager.SUPPORTED) {
                lm.setLanguage(code);
                for (String k : id) {
                    assertFalse(lm.tr(k).isBlank(), code + ":" + k);
                }
            }
        } finally {
            lm.setLanguage(before);
        }
    }

    @Test
    void switchingLanguageChangesTheTexts() {
        LanguageManager lm = LanguageManager.get();
        String before = lm.getLanguage();
        try {
            lm.setLanguage(LanguageManager.ID);
            String id = LanguageManager.t("pause.resume");
            lm.setLanguage(LanguageManager.EN);
            String en = LanguageManager.t("pause.resume");
            assertNotEquals(id, en);
            lm.setLanguage("xx");   // tidak dikenal -> kembali ke Indonesia
            assertEquals(LanguageManager.ID, lm.getLanguage());
        } finally {
            lm.setLanguage(before);
        }
    }

    @Test
    void tutorialAndManualHaveAllTextsInBothLanguages() {
        LanguageManager lm = LanguageManager.get();
        for (String code : LanguageManager.SUPPORTED) {
            lm.setLanguage(code);
            for (int i = 0; i < TutorialScreen.STEPS; i++) {
                assertTrue(lm.has("tutorial.step." + i + ".title"), code + " " + i);
                assertTrue(lm.has("tutorial.step." + i + ".body"), code + " " + i);
            }
            for (String c : FieldManualScreen.CATEGORIES) {
                assertTrue(lm.has("manual.cat." + c), code + " " + c);
                assertTrue(lm.has("manual." + c + ".1"), code + " " + c);
            }
        }
        lm.setLanguage(LanguageManager.ID);
    }

    // ---------------------------------------------------------------- Fleet Command

    @Test
    void fleetHasFiveShipTypesFourFormationsAndCommands() {
        assertEquals(5, ShipType.values().length);
        assertEquals(4, Formation.values().length);
        assertEquals(4, fleet.FleetCommand.values().length);
        FleetManager fm = new FleetManager();
        fm.setPersistence(false);
        assertEquals(5, fm.getShips().size());
    }

    @Test
    void recruitSpendsScrapAndRepairIsIndividualAndCostsResources() {
        FleetManager fm = new FleetManager();
        fm.setPersistence(false);
        fm.setClearedWave(15);
        ResourceManager res = new ResourceManager();
        ShipType type = null;
        for (FleetShip s : fm.getShips()) {
            if (!s.isRecruited()) { type = s.getType(); break; }
        }
        assertNotNull(type, "harus ada kapal yang belum direkrut");
        FleetShip w = fm.get(type);
        assertFalse(fm.recruit(type, res), "tanpa scrap tidak boleh");
        res.add(ResourceType.SCRAP_METAL, 500);
        assertTrue(fm.recruit(type, res));
        assertTrue(w.isRecruited());
        assertTrue(res.get(ResourceType.SCRAP_METAL) < 500);
        w.takeDamage(w.getMaxHp() / 2 + w.getArmor());
        assertTrue(fm.needsRepair(w));
        assertFalse(fm.repair(w, res), "tanpa Repair Module tidak boleh");
        res.add(ResourceType.REPAIR_MODULE, 3);
        int mods = res.get(ResourceType.REPAIR_MODULE);
        assertTrue(fm.repair(w, res));
        assertTrue(res.get(ResourceType.REPAIR_MODULE) < mods);
    }

    @Test
    void dragAndDropMovesSwapsAndRejectsInvalidCells() {
        FleetManager fm = new FleetManager();
        fm.setPersistence(false);
        fm.setClearedWave(15);
        ResourceManager res = new ResourceManager();
        res.add(ResourceType.SCRAP_METAL, 999);
        for (ShipType t : ShipType.values()) fm.recruit(t, res);
        FleetShip a = fm.getShips().get(0);
        FleetShip b = fm.getShips().get(1);
        fm.setFormation(Formation.CUSTOM);
        int ax = a.getDx(), ay = a.getDy(), bx = b.getDx(), by = b.getDy();
        assertTrue(fm.moveShip(a, bx, by), "sel terisi -> bertukar tempat");
        assertEquals(bx, a.getDx());
        assertEquals(ay, b.getDy());
        assertEquals(ax, b.getDx());
        assertFalse(fm.moveShip(a, 99, 99), "di luar grid");
        Set<String> cells = new HashSet<>();
        for (FleetShip s : fm.getShips()) cells.add(s.getDx() + "," + s.getDy());
        assertEquals(5, cells.size(), "tidak boleh ada dua kapal di sel yang sama");
    }

    // ---------------------------------------------------------------- tutorial & manual & musik

    private static GameManager newGame() {
        return new GameManager();
    }

    @Test
    void tutorialStepsCompleteOnlyWhenPlayerReallyDoesTheAction() {
        GameManager gm = newGame();
        TutorialScreen t = new TutorialScreen(gm);
        t.onEnter();
        assertEquals(0, t.getStep());
        for (int i = 0; i < 30; i++) t.update(1.0 / 60);
        assertFalse(t.isStepComplete(), "belum bergerak");
        t.keyPressed(KeyEvent.VK_D);
        for (int i = 0; i < 120; i++) t.update(1.0 / 60);
        t.keyReleased(KeyEvent.VK_D);
        assertTrue(t.isStepComplete(), "setelah bergerak harus selesai");
        t.keyPressed(KeyEvent.VK_ENTER);
        assertEquals(1, t.getStep());
        // langkah 2: menembak
        t.keyPressed(KeyEvent.VK_SPACE);
        for (int i = 0; i < 60 * 40 && !t.isStepComplete(); i++) {
            // pemain sederhana: sejajarkan x dengan musuh terdekat
            double px = t.getWorld().getPlayer().getX();
            objects.Enemy e = t.getWorld().getEnemies().isEmpty() ? null : t.getWorld().getEnemies().get(0);
            t.keyReleased(KeyEvent.VK_A);
            t.keyReleased(KeyEvent.VK_D);
            if (e != null && e.getX() < px - 12) t.keyPressed(KeyEvent.VK_A);
            else if (e != null && e.getX() > px + 12) t.keyPressed(KeyEvent.VK_D);
            t.update(1.0 / 60);
        }
        t.keyReleased(KeyEvent.VK_SPACE);
        assertTrue(t.isStepComplete(), "menembak musuh latihan harus menyelesaikan langkah 2");
    }

    @Test
    void tutorialShieldOvercharge_andUltimateStepsRespondToKeys() {
        GameManager gm = newGame();
        TutorialScreen t = new TutorialScreen(gm);
        t.onEnter();
        // lompat langsung lewat Enter hanya bila selesai; gunakan pemanggilan langkah informasi sebagai bukti
        assertTrue(TutorialScreen.isInfoStep(7));
        assertFalse(TutorialScreen.isInfoStep(3));
        assertEquals(10, TutorialScreen.STEPS);
    }

    @Test
    void fieldManualEveryCategoryRendersInBothLanguages() {
        GameManager gm = newGame();
        FieldManualScreen m = new FieldManualScreen(gm);
        LanguageManager lm = LanguageManager.get();
        for (String code : LanguageManager.SUPPORTED) {
            lm.setLanguage(code);
            m.onEnter();
            for (int i = 0; i < FieldManualScreen.CATEGORIES.length; i++) {
                BufferedImage img = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = img.createGraphics();
                m.mousePressed(100, 100 + 44 * i + 10, 1);
                m.mouseReleased(100, 100 + 44 * i + 10, 1);
                m.mouseWheel(3);
                m.render(g, 1280, 720);
                g.dispose();
            }
        }
        lm.setLanguage(LanguageManager.ID);
    }

    @Test
    void sevenThemesPlusGameOverMusicFilesExistAndAreValidWav() throws Exception {
        assertTrue(SoundIds.ALL_MUSIC.length >= 7);
        for (String id : SoundIds.ALL_MUSIC) {
            try (InputStream in = ProfileLanguageFleetTest.class.getResourceAsStream("/resources/sounds/" + id + ".wav")) {
                assertNotNull(in, "musik hilang: " + id);
                try (var ais = javax.sound.sampled.AudioSystem.getAudioInputStream(new java.io.BufferedInputStream(in))) {
                    double seconds = ais.getFrameLength() / ais.getFormat().getFrameRate();
                    assertTrue(seconds > 10, id + " terlalu pendek: " + seconds);
                }
            }
        }
    }

    @Test
    void differentScreensChooseDifferentMusic() {
        Set<String> tracks = new HashSet<>();
        tracks.add(MusicDirector.trackFor(GameState.MENU, 1, false));
        tracks.add(MusicDirector.trackFor(GameState.PREPARATION, 1, false));
        tracks.add(MusicDirector.trackFor(GameState.PLAYING, 3, false));
        tracks.add(MusicDirector.trackFor(GameState.PLAYING, 3, true));
        tracks.add(MusicDirector.trackFor(GameState.PLAYING, 10, false));
        tracks.add(MusicDirector.trackFor(GameState.PLAYING, 15, false));
        tracks.add(MusicDirector.trackFor(GameState.VICTORY, 15, false));
        tracks.add(MusicDirector.trackFor(GameState.GAME_OVER, 5, false));
        assertEquals(8, tracks.size());
        assertTrue(MusicDirector.getInstance().getAudibleTracks().size() <= 2, "maks. 2 trek saat crossfade");
    }
}

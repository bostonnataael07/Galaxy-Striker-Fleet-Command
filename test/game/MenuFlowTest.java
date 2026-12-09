package game;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Menjalankan alur menu secara headless lewat input mouse/keyboard yang sama seperti pemain. */
class MenuFlowTest {

    @BeforeAll
    static void isolateSettings() throws Exception {
        System.setProperty("java.awt.headless", "true");
        System.setProperty("user.home", Files.createTempDirectory("gs-test").toString());
    }

    private static void settle(GameManager gm) {
        for (int i = 0; i < 40; i++) {
            gm.update(1.0 / 60);
        }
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

    private static GameManager fresh() throws Exception {
        ProfileManager.useForTesting(new ProfileManager(Files.createTempDirectory("gs-prof").resolve("profile.properties")));
        return new GameManager();
    }

    /** Pemain baru: PLAY -> buat profil -> Preparation Room. Pemain lama: PLAY langsung ke Preparation Room. */
    @Test
    void newPlayerCreatesProfileOnceThenPlayGoesStraightToPreparation() throws Exception {
        GameManager gm = fresh();
        assertEquals(GameState.MENU, gm.getCurrentState());

        click(gm, 275, 317);                                  // PLAY (belum ada profil)
        assertEquals(GameState.PLAYER_SETUP, gm.getCurrentState());
        for (char c : "Nova".toCharArray()) {
            gm.handleKeyTyped(c);
        }
        gm.handleKeyPressed(KeyEvent.VK_ENTER);
        settle(gm);
        assertEquals(GameState.PREPARATION, gm.getCurrentState());
        assertNotNull(gm.getSession());
        assertEquals("Nova", gm.getSession().getPlayerName());
        assertEquals("Nova", ProfileManager.getInstance().getProfile().getName());

        gm.setCurrentState(GameState.MENU);
        gm.clearSession();
        settle(gm);
        click(gm, 275, 317);                                  // PLAY lagi: tidak meminta nama
        assertEquals(GameState.PREPARATION, gm.getCurrentState());
        assertEquals("Nova", gm.getSession().getPlayerName());
    }

    @Test
    void settingsProfileAndCreditsReturnToMenu() throws Exception {
        GameManager gm = fresh();
        int[][] items = {{497, 0}, {617, 0}, {377, 0}, {557, 0}, {437, 0}};
        GameState[] expect = {GameState.SETTINGS, GameState.CREDITS, GameState.PROFILE, GameState.MANUAL, GameState.FLEET_COMMAND};
        for (int i = 0; i < items.length; i++) {
            click(gm, 275, items[i][0]);
            assertEquals(expect[i], gm.getCurrentState());
            gm.handleKeyPressed(KeyEvent.VK_ESCAPE);
            settle(gm);
            assertEquals(GameState.MENU, gm.getCurrentState(), "kembali dari " + expect[i]);
        }
    }

    @Test
    void exitAsksForConfirmationInsteadOfClosing() throws Exception {
        GameManager gm = fresh();
        click(gm, 275, 677);                                  // EXIT -> dialog konfirmasi
        assertEquals(GameState.MENU, gm.getCurrentState());
        render(gm);
    }

    @Test
    void everyScreenRendersWithoutException() {
        GameManager gm = new GameManager();
        for (GameState s : new GameState[]{GameState.MENU, GameState.PLAYER_SETUP, GameState.DIFFICULTY_SELECT,
                GameState.PREPARATION, GameState.SETTINGS, GameState.CREDITS,
                GameState.PLAYING, GameState.VICTORY, GameState.GAME_OVER}) {
            gm.setCurrentState(s);
            settle(gm);
            render(gm);
        }
    }
}

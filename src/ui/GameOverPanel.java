package ui;

import game.GameManager;
import game.GameSession;
import game.GameState;
import game.ProfileManager;
import game.SessionStats;
import utils.AssetLoader;
import utils.AudioManager;
import utils.GameConfig;
import utils.SoundIds;

import java.awt.Font;
import java.awt.Graphics2D;
import java.util.Locale;

import static utils.LanguageManager.t;

/**
 * Layar Game Over / Battle Result: ringkasan skor dan statistik pertempuran sesi, lalu pilihan
 * ulangi dari checkpoint, lihat profil, atau kembali ke menu. Hasil dicatat ke profil tepat satu kali per kekalahan.
 */
public class GameOverPanel extends BaseScreen {

    private final HoloButton retry;

    public GameOverPanel(GameManager game) {
        super(game, AssetLoader.BG_GAME_OVER, 0.55);
        retry = addButton(new HoloButton("@gameover.retry", 380, 600, 330, 56, () -> {
            GameSession s = game.getSession();
            if (s != null) {
                s.restoreCheckpoint();
            }
            game.changeState(GameState.PREPARATION);
        }));
        addButton(new HoloButton("@gameover.profile", 722, 600, 170, 56, () -> game.openOverlayScreen(GameState.PROFILE)));
        HoloButton menu = addButton(new HoloButton("@gameover.menu", 904, 600, 170, 56, () -> {
            game.clearSession();
            game.changeState(GameState.MENU);
        }));
        menu.setAccent(Theme.DANGER);
    }

    @Override
    public void onEnter() {
        super.onEnter();
        GameSession s = game.getSession();
        // mencatat kekalahan hanya saat benar-benar baru masuk dari pertempuran (bukan kembali dari Profil)
        if (s != null && !s.isDefeatRecorded()) {
            s.setDefeatRecorded(true);
            AudioManager.getInstance().playSfx(SoundIds.GAME_OVER);
            ProfileManager.getInstance().recordResult(s, ProfileManager.Result.DEFEAT);
        }
        retry.setSubLabel(s == null ? null : t("gameover.retry.sub", s.getCheckpointWave()));
    }

    @Override
    protected void renderContent(Graphics2D g, int w, int h) {
        GameSession s = game.getSession();
        Theme.drawPanel(g, 250, 40, 780, 540, t("gameover.title"));
        Font big = Theme.font(Font.BOLD, 56);
        g.setFont(big);
        String title = t("gameover.big");
        Theme.drawGlowText(g, title, w / 2 - g.getFontMetrics().stringWidth(title) / 2, 130, big, Theme.DANGER, 5);
        if (s == null) {
            return;
        }
        SessionStats st = s.getStats();
        String[][] left = {
                {t("gameover.commander"), s.getPlayerName()},
                {t("gameover.difficulty"), t("diff.name." + s.getDifficulty().name())},
                {t("gameover.wave"), st.getHighestWave() + " / " + GameConfig.TOTAL_WAVES},
                {t("gameover.score"), String.format(Locale.ROOT, "%,d", s.getScore())},
                {t("gameover.kills"), String.valueOf(st.getEnemiesKilled())},
                {t("gameover.bosses"), String.valueOf(st.getBossesKilled())},
                {t("gameover.resources"), String.valueOf(st.getResourcesCollected())},
                {t("gameover.achievements"), String.valueOf(s.getUnlocked().size())},
        };
        long secs = (long) st.getPlaySeconds();
        String[][] right = {
                {t("gameover.time"), String.format(Locale.ROOT, "%d:%02d", secs / 60, secs % 60)},
                {t("gameover.accuracy"), String.format(Locale.ROOT, "%.0f%%", st.getAccuracy() * 100)},
                {t("gameover.dealt"), String.format(Locale.ROOT, "%,d", st.getDamageDealt())},
                {t("gameover.taken"), String.format(Locale.ROOT, "%,d", st.getDamageTaken())},
                {t("gameover.fleetlost"), String.valueOf(st.getFleetLost())},
                {t("gameover.fleetrepaired"), String.valueOf(st.getFleetRepaired())},
        };
        column(g, left, 290, 190);
        column(g, right, 660, 190);
    }

    private void column(Graphics2D g, String[][] rows, int x, int y) {
        for (String[] r : rows) {
            g.setFont(Theme.font(Font.PLAIN, 17));
            g.setColor(Theme.DIM);
            g.drawString(r[0], x, y);
            g.setFont(Theme.font(Font.BOLD, 18));
            g.setColor(Theme.WHITE);
            g.drawString(r[1], x + 330 - g.getFontMetrics().stringWidth(r[1]), y);
            y += 40;
        }
    }

    @Override
    protected void onBack() {
        // Esc tidak melakukan apa-apa agar pemain tidak keluar tak sengaja
    }
}

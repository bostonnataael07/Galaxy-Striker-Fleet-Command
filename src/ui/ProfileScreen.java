package ui;

import game.Achievement;
import game.GameManager;
import game.GameState;
import game.PlayerProfile;
import game.ProfileManager;
import utils.LanguageManager;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import static utils.LanguageManager.t;

/**
 * Profil pemain bergaya papan statistik kompetitif dengan identitas Galaxy Striker:
 * kartu identitas + pangkat, tile statistik, serta tab Riwayat / Pencapaian.
 * Semua angka dibaca dari PlayerProfile yang tersimpan permanen.
 */
public class ProfileScreen extends BaseScreen {

    private enum Tab { HISTORY, ACHIEVEMENTS }

    private static final int[] RANK_WAVES = {0, 10, 30, 60, 100};
    private Tab tab = Tab.HISTORY;
    private int scroll;

    public ProfileScreen(GameManager game) {
        super(game, "wave_13_14_wreck", 0.55);
        addButton(new HoloButton("@profile.edit", 40, 560, 300, 44, () -> {
            game.setSetupMode(GameManager.SetupMode.EDIT);
            game.changeState(GameState.PLAYER_SETUP);
        }));
        HoloButton reset = addButton(new HoloButton("@profile.reset", 40, 612, 300, 44, () ->
                dialog.show("profile.reset.title", "profile.reset.msg", true, () -> ProfileManager.getInstance().resetStats())));
        reset.setAccent(Theme.WARN);
        HoloButton change = addButton(new HoloButton("@profile.change", 40, 664, 300, 44, () ->
                dialog.show("profile.change.title", "profile.change.msg", true, () -> {
                    ProfileManager.getInstance().deleteProfile();
                    game.clearSession();
                    game.setSetupMode(GameManager.SetupMode.CREATE);
                    game.changeState(GameState.PLAYER_SETUP);
                })));
        change.setAccent(Theme.DANGER);
        addButton(new HoloButton("@profile.photo", 60, 486, 260, 36, () -> game.changeState(GameState.AVATAR)));
        addButton(new HoloButton("@profile.tab.history", 770, 60, 220, 40, () -> setTab(Tab.HISTORY)));
        addButton(new HoloButton("@profile.tab.ach", 1010, 60, 220, 40, () -> setTab(Tab.ACHIEVEMENTS)));
        addButton(new HoloButton("@profile.intel", 940, 664, 300, 44, () -> game.openOverlayScreen(GameState.BESTIARY)));
        addButton(new HoloButton("@common.back", 640, 664, 280, 44, this::onBack));
    }

    private void setTab(Tab t) {
        tab = t;
        scroll = 0;
    }

    @Override
    public void onEnter() {
        super.onEnter();
        scroll = 0;
        if (game.getSession() != null) {
            ProfileManager.getInstance().syncAndEvaluate(game.getSession());
        }
    }

    @Override
    protected void onBack() {
        game.changeState(game.getReturnState());
    }

    // ------------------------------------------------------------------ gambar

    @Override
    protected void renderContent(Graphics2D g, int w, int h) {
        PlayerProfile p = ProfileManager.getInstance().getProfile();
        g.setFont(Theme.font(Font.BOLD, 30));
        g.setColor(Theme.WHITE);
        g.drawString(t("profile.title"), 40, 52);
        if (p == null) {
            g.setFont(Theme.font(Font.PLAIN, 18));
            g.setColor(Theme.DIM);
            Theme.drawCentered(g, t("menu.newplayer"), w / 2, 300);
            return;
        }
        drawIdentity(g, p);
        drawStats(g, p);
        if (tab == Tab.HISTORY) {
            drawHistory(g, p);
        } else {
            drawAchievements(g, p);
        }
    }

    private void drawIdentity(Graphics2D g, PlayerProfile p) {
        Theme.drawPanel(g, 40, 70, 300, 470, t("profile.identity"));
        // foto profil (bingkai lingkaran) atau avatar bawaan bila belum ada / gagal dimuat
        int cx = 190;
        int cy = 168;
        AvatarView.draw(g, ProfileManager.getInstance().getAvatar(), p.getName(), cx, cy, 58, time);
        g.setFont(Theme.font(Font.BOLD, 24));
        g.setColor(Theme.WHITE);
        Theme.drawCentered(g, p.getName(), cx, 262);
        int rank = rankIndex(p);
        g.setFont(Theme.font(Font.BOLD, 14));
        g.setColor(Theme.PURPLE);
        Theme.drawCentered(g, t("profile.rank." + rank), cx, 284);
        // progres ke pangkat berikutnya
        double frac = 1.0;
        if (rank < RANK_WAVES.length - 1) {
            int lo = RANK_WAVES[rank];
            int hi = RANK_WAVES[rank + 1];
            frac = (p.getWavesCleared() - lo) / (double) (hi - lo);
        }
        Theme.drawBar(g, 70, 296, 240, 8, Math.max(0, Math.min(1, frac)), Theme.PURPLE);

        int y = 336;
        y = kv(g, 60, y, t("profile.first"), date(p.getCreatedAtMillis()));
        y = kv(g, 60, y, t("profile.playtime"), duration(p.getPlaySeconds()));
        y = kv(g, 60, y, t("profile.lastdiff"), p.getLastDifficulty());
        y = kv(g, 60, y, t("profile.ach.count"), unlockedCount(p) + " / " + Achievement.values().length);
        kv(g, 60, y, t("profile.discovered"), p.getDiscovered().size() + " / " + objects.EnemyType.regularCount());
    }

    private int kv(Graphics2D g, int x, int y, String k, String v) {
        g.setFont(Theme.font(Font.PLAIN, 14));
        g.setColor(Theme.DIM);
        g.drawString(k, x, y);
        g.setFont(Theme.font(Font.BOLD, 15));
        g.setColor(Theme.WHITE);
        g.drawString(v, 320 - g.getFontMetrics().stringWidth(v), y);
        return y + 30;
    }

    private void drawStats(Graphics2D g, PlayerProfile p) {
        Theme.drawPanel(g, 360, 70, 390, 470, t("profile.stats"));
        long games = p.getGamesStarted();
        String winRate = games == 0 ? "-" : Math.round(100.0 * p.getWins() / Math.max(1, p.getWins() + p.getLosses())) + "%";
        String[][] tiles = {
                {t("profile.st.games"), String.valueOf(games)},
                {t("profile.st.wins"), String.valueOf(p.getWins())},
                {t("profile.st.losses"), String.valueOf(p.getLosses())},
                {t("profile.st.winrate"), p.getWins() + p.getLosses() == 0 ? "-" : winRate},
                {t("profile.st.waves"), String.valueOf(p.getWavesCleared())},
                {t("profile.st.kills"), String.valueOf(p.getEnemiesKilled())},
                {t("profile.st.bosses"), String.valueOf(p.getBossesKilled())},
                {t("profile.st.deaths"), String.valueOf(p.getDeaths())},
                {t("profile.st.total"), String.format(Locale.ROOT, "%,d", p.getTotalScore())},
                {t("profile.st.high"), String.format(Locale.ROOT, "%,d", p.getHighScore())},
        };
        for (int i = 0; i < tiles.length; i++) {
            int col = i % 2;
            int row = i / 2;
            int x = 376 + col * 180;
            int y = 110 + row * 84;
            if (i >= 8) {   // skor: kartu lebar
                x = 376 + col * 180;
            }
            g.setColor(new Color(8, 20, 52, 190));
            g.fillRoundRect(x, y, 170, 74, 12, 12);
            g.setColor(Theme.alpha(i == 9 ? Theme.WARN : Theme.BLUE, 0.5));
            g.drawRoundRect(x, y, 170, 74, 12, 12);
            g.setFont(Theme.font(Font.PLAIN, 12));
            g.setColor(Theme.DIM);
            g.drawString(tiles[i][0], x + 12, y + 22);
            g.setFont(Theme.font(Font.BOLD, i >= 8 ? 22 : 28));
            g.setColor(i == 9 ? Theme.WARN : Theme.WHITE);
            g.drawString(tiles[i][1], x + 12, y + 56);
        }
    }

    private void drawHistory(Graphics2D g, PlayerProfile p) {
        Theme.drawPanel(g, 770, 110, 460, 530, t("profile.history"));
        List<PlayerProfile.HistoryEntry> hist = p.getHistory();
        if (hist.isEmpty()) {
            g.setFont(Theme.font(Font.PLAIN, 15));
            g.setColor(Theme.DIM);
            Theme.drawCentered(g, t("profile.history.empty"), 1000, 360);
            return;
        }
        int y = 168;
        for (int i = scroll; i < hist.size() && y < 620; i++) {
            PlayerProfile.HistoryEntry e = hist.get(i);
            Color c = "VICTORY".equals(e.result()) ? Theme.OK : Theme.DANGER;
            g.setColor(new Color(8, 20, 52, 170));
            g.fillRoundRect(786, y - 22, 428, 44, 10, 10);
            g.setColor(Theme.alpha(c, 0.8));
            g.fillRect(786, y - 22, 5, 44);
            g.setFont(Theme.font(Font.BOLD, 14));
            g.setColor(c);
            g.drawString(t("profile.result." + e.result()), 802, y - 3);
            g.setFont(Theme.font(Font.PLAIN, 12));
            g.setColor(Theme.DIM);
            g.drawString(date(e.timeMillis()) + "  -  " + e.difficulty(), 802, y + 14);
            g.setFont(Theme.font(Font.BOLD, 14));
            g.setColor(Theme.WHITE);
            String r = "W" + e.wave() + "   " + String.format(Locale.ROOT, "%,d", e.score());
            g.drawString(r, 1204 - g.getFontMetrics().stringWidth(r), y - 3);
            g.setFont(Theme.font(Font.PLAIN, 12));
            g.setColor(Theme.DIM);
            String k = t("profile.kills.short", e.kills());
            g.drawString(k, 1204 - g.getFontMetrics().stringWidth(k), y + 14);
            y += 50;
        }
    }

    private void drawAchievements(Graphics2D g, PlayerProfile p) {
        Theme.drawPanel(g, 770, 110, 460, 530, t("profile.ach"));
        Achievement[] all = Achievement.values();
        int y = 160;
        for (int i = scroll; i < all.length && y < 620; i++) {
            Achievement a = all[i];
            boolean open = p.hasAchievement(a.name());
            g.setColor(new Color(8, 20, 52, open ? 200 : 140));
            g.fillRoundRect(786, y - 6, 428, 56, 10, 10);
            g.setColor(Theme.alpha(open ? Theme.WARN : Theme.DISABLED, 0.8));
            g.drawRoundRect(786, y - 6, 428, 56, 10, 10);
            // lencana
            Polygon hex = new Polygon();
            for (int k = 0; k < 6; k++) {
                double ang = Math.toRadians(60 * k - 30);
                hex.addPoint((int) (816 + Math.cos(ang) * 20), (int) (y + 22 + Math.sin(ang) * 20));
            }
            g.setColor(open ? Theme.alpha(Theme.WARN, 0.35) : Theme.alpha(Theme.DISABLED, 0.25));
            g.fillPolygon(hex);
            g.setColor(open ? Theme.WARN : Theme.DISABLED);
            g.drawPolygon(hex);
            g.setFont(Theme.font(Font.BOLD, 15));
            Theme.drawCentered(g, String.valueOf(i + 1), 816, y + 28);

            g.setFont(Theme.font(Font.BOLD, 14));
            g.setColor(open ? Theme.WHITE : Theme.DIM);
            g.drawString(t(a.nameKey()), 846, y + 14);
            g.setFont(Theme.font(Font.PLAIN, 11));
            g.setColor(Theme.DIM);
            g.drawString(t(a.descKey()), 846, y + 30);
            g.setFont(Theme.font(Font.PLAIN, 11));
            String right;
            if (open) {
                right = date(p.getAchievements().get(a.name()));
                g.setColor(Theme.OK);
            } else if (!a.isObtainableNow()) {
                right = t("profile.ach.phase4");
                g.setColor(Theme.alpha(Theme.PURPLE, 0.9));
            } else {
                right = t("common.locked");
                g.setColor(Theme.DISABLED);
            }
            g.drawString(right, 1204 - g.getFontMetrics().stringWidth(right), y + 14);
            if (a.getRewardCode() != null) {
                String rw = "+" + a.getRewardAmount() + " " + a.getRewardCode();
                g.setColor(Theme.alpha(Theme.CYAN, open ? 1 : 0.5));
                g.drawString(rw, 1204 - g.getFontMetrics().stringWidth(rw), y + 30);
            }
            y += 62;
        }
    }

    // ------------------------------------------------------------------ util (dipakai juga oleh tes)

    public static int rankIndex(PlayerProfile p) {
        int r = 0;
        for (int i = 0; i < RANK_WAVES.length; i++) {
            if (p.getWavesCleared() >= RANK_WAVES[i]) {
                r = i;
            }
        }
        return r;
    }

    static int unlockedCount(PlayerProfile p) {
        int n = 0;
        for (Achievement a : Achievement.values()) {
            if (p.hasAchievement(a.name())) {
                n++;
            }
        }
        return n;
    }

    public static String date(long millis) {
        Locale loc = LanguageManager.EN.equals(LanguageManager.get().getLanguage()) ? Locale.ENGLISH : new Locale("id", "ID");
        return DateTimeFormatter.ofPattern("d MMM yyyy", loc).format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()));
    }

    public static String duration(double seconds) {
        long s = (long) seconds;
        return String.format(Locale.ROOT, "%02d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60);
    }

    @Override
    public void mouseWheel(int rotation) {
        scroll = Math.max(0, scroll + rotation);
        int max = tab == Tab.HISTORY ? Math.max(0, ProfileManager.getInstance().hasProfile()
                ? ProfileManager.getInstance().getProfile().getHistory().size() - 8 : 0) : Math.max(0, Achievement.values().length - 8);
        scroll = Math.min(scroll, max);
    }
}

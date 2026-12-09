package ui;

import static utils.LanguageManager.t;
import game.Difficulty;
import game.GameManager;
import game.GameState;
import utils.AudioManager;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.event.KeyEvent;
import java.util.Locale;

/** Pemilihan tingkat kesulitan. Angka yang ditampilkan dibaca langsung dari enum Difficulty (bukan teks palsu). */
public class DifficultyScreen extends BaseScreen {

    private static final Difficulty[] OPTIONS = Difficulty.values();
    private final Rectangle[] cards = {new Rectangle(150, 150, 460, 430), new Rectangle(670, 150, 460, 430)};
    private int selected = 0;
    private int hover = -1;

    public DifficultyScreen(GameManager game) {
        super(game, "wave_07_09_cloud", 0.5);
        addButton(new HoloButton("@common.back", 500, 620, 280, 50, () -> game.changeState(game.getSession() != null ? GameState.PREPARATION : GameState.MENU)));
    }

    @Override
    public void onEnter() {
        super.onEnter();
        selected = 0;
        hover = -1;
    }

    private void choose(int index) {
        Difficulty d = OPTIONS[index];
        game.beginSession(d);
        AudioManager.getInstance().playSfx("ui/click");
        game.changeState(GameState.PREPARATION);
    }

    @Override
    protected void renderContent(Graphics2D g, int w, int h) {
        g.setFont(Theme.font(Font.BOLD, 34));
        g.setColor(Theme.WHITE);
        Theme.drawCentered(g, t("diff.title"), w / 2, 100);
        g.setFont(Theme.font(Font.PLAIN, 14));
        g.setColor(Theme.DIM);
        Theme.drawCentered(g, t("diff.subtitle", game.getProfileName()), w / 2, 128);

        for (int i = 0; i < OPTIONS.length; i++) {
            drawCard(g, cards[i], OPTIONS[i], i == selected, i == hover);
        }
    }

    private void drawCard(Graphics2D g, Rectangle r, Difficulty d, boolean selected, boolean hovered) {
        Color accent = d == Difficulty.EASY ? Theme.CYAN : Theme.DANGER;
        Theme.drawPanel(g, r.x, r.y, r.width, r.height, null);
        if (selected || hovered) {
            Shape s = Theme.chamfer(r.x, r.y, r.width, r.height, 16);
            g.setStroke(new BasicStroke(selected ? 4f : 2.5f));
            g.setColor(Theme.alpha(accent, selected ? 0.95 : 0.6));
            g.draw(s);
            g.setStroke(new BasicStroke(1f));
        }

        g.setFont(Theme.font(Font.BOLD, 54));
        Theme.drawGlowText(g, t("diff.name." + d.name()), r.x + 36, r.y + 85, Theme.font(Font.BOLD, 54), accent, 4);
        g.setFont(Theme.font(Font.PLAIN, 16));
        g.setColor(Theme.DIM);
        g.drawString(t("diff." + d.name().toLowerCase() + ".desc"), r.x + 38, r.y + 118);
        g.setColor(Theme.alpha(accent, 0.5));
        g.drawLine(r.x + 36, r.y + 140, r.x + r.width - 36, r.y + 140);

        String[][] rows = {
                {t("diff.enemyhp"), pct(d.getEnemyHpMultiplier())},
                {t("diff.enemyspeed"), pct(d.getEnemySpeedMultiplier())},
                {t("diff.enemydamage"), pct(d.getEnemyDamageMultiplier())},
                {t("diff.bosshp"), pct(d.getBossHpMultiplier())},
                {t("diff.lives"), String.valueOf(d.getStartingLives())},
                {t("diff.loot"), pct(d.getLootChanceMultiplier())},
        };
        int y = r.y + 178;
        for (String[] row : rows) {
            g.setFont(Theme.font(Font.PLAIN, 19));
            g.setColor(Theme.DIM);
            g.drawString(row[0], r.x + 40, y);
            g.setFont(Theme.font(Font.BOLD, 21));
            g.setColor(Theme.WHITE);
            int vw = g.getFontMetrics().stringWidth(row[1]);
            g.drawString(row[1], r.x + r.width - 40 - vw, y);
            y += 37;
        }
        g.setFont(Theme.font(Font.BOLD, 15));
        g.setColor(Theme.alpha(accent, selected || hovered ? 1.0 : 0.65));
        Theme.drawCentered(g, t("diff.deploy"), r.x + r.width / 2, r.y + r.height - 16);
    }

    private static String pct(double v) {
        return String.format(Locale.ROOT, "%d%%", Math.round(v * 100));
    }

    // ------------------------------------------------------------------ input

    @Override
    public void mouseMoved(int x, int y) {
        super.mouseMoved(x, y);
        hover = -1;
        for (int i = 0; i < cards.length; i++) {
            if (cards[i].contains(x, y)) {
                hover = i;
                selected = i;
            }
        }
    }

    @Override
    public void mouseReleased(int x, int y, int button) {
        super.mouseReleased(x, y, button);
        if (button != java.awt.event.MouseEvent.BUTTON1) {
            return;
        }
        for (int i = 0; i < cards.length; i++) {
            if (cards[i].contains(x, y) && !buttons.get(0).contains(x, y)) {
                choose(i);
                return;
            }
        }
    }

    @Override
    public void keyPressed(int code) {
        switch (code) {
            case KeyEvent.VK_LEFT, KeyEvent.VK_A -> selected = 0;
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> selected = 1;
            case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> choose(selected);
            case KeyEvent.VK_ESCAPE -> game.changeState(GameState.PLAYER_SETUP);
            default -> {
            }
        }
    }

    @Override
    protected void onBack() {
        game.changeState(game.getSession() != null ? GameState.PREPARATION : GameState.MENU);
    }
}

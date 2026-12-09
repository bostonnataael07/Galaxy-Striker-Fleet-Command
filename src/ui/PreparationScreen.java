package ui;

import game.Difficulty;
import game.GameManager;
import game.GameSession;
import game.GameState;
import utils.AssetLoader;
import utils.AssetLoader.Category;
import utils.LanguageManager;
import fleet.FleetShip;

import static utils.LanguageManager.t;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.util.Locale;

/**
 * Preparation Room (hanggar). Fase 1: menampilkan profil, status pesawat utama, dan slot armada pendukung.
 * Rekrut/repair/upgrade/formasi/inventory ditambahkan pada Fase 5-7 di layar ini.
 * Tombol START BATTLE sengaja nonaktif sampai engine pertempuran selesai (Fase 2).
 */
public class PreparationScreen extends BaseScreen {

    public PreparationScreen(GameManager game) {
        super(game, "wave_01_03_blue_field", 0.55);
        addButton(new HoloButton("@prep.back", 40, 646, 200, 46, this::onBack));
        addButton(new HoloButton("@prep.newrun", 250, 646, 230, 46, () -> {
            if (game.getSession() != null && game.getSession().getCurrentWave() > 1) {
                dialog.show("diff.warn.title", "diff.warn.msg", true, () -> game.changeState(GameState.DIFFICULTY_SELECT));
            } else {
                game.changeState(GameState.DIFFICULTY_SELECT);
            }
        }));
        addButton(new HoloButton("@prep.start", 490, 636, 300, 60, () -> game.changeState(GameState.PLAYING)));
        addButton(new HoloButton("@prep.fleetcmd", 800, 646, 230, 46, () -> game.openOverlayScreen(GameState.FLEET_COMMAND)));
        addButton(new HoloButton("@prep.manual", 1040, 646, 200, 46, () -> game.openOverlayScreen(GameState.MANUAL)));
    }

    @Override
    protected void renderContent(Graphics2D g, int w, int h) {
        GameSession s = game.getSession();
        String name = s != null ? s.getPlayerName() : game.getProfileName();
        Difficulty diff = s != null ? s.getDifficulty() : Difficulty.EASY;
        int lives = s != null ? s.getLives() : diff.getStartingLives();

        g.setFont(Theme.font(Font.BOLD, 30));
        g.setColor(Theme.WHITE);
        Theme.drawCentered(g, t("prep.title"), w / 2, 62);
        g.setFont(Theme.font(Font.PLAIN, 14));
        g.setColor(Theme.DIM);
        int wave = s != null ? s.getCurrentWave() : 1;
        Theme.drawCentered(g, t("prep.waveline", wave), w / 2, 86);

        drawHangar(g, w / 2, 365);
        drawCommanderPanel(g, name, diff, lives);
        drawFleetPanel(g);
    }

    private void drawHangar(Graphics2D g, int cx, int cy) {
        // landasan hologram
        for (int i = 0; i < 3; i++) {
            double rw = 330 - i * 70;
            double rh = 70 - i * 14;
            g.setStroke(new BasicStroke(2f));
            g.setColor(Theme.alpha(Theme.BLUE, 0.25 + 0.2 * i));
            g.draw(new Ellipse2D.Double(cx - rw / 2, cy + 150 - rh / 2, rw, rh));
        }
        g.setStroke(new BasicStroke(1f));
        g.setColor(Theme.alpha(Theme.CYAN, 0.10 + 0.04 * Math.sin(time * 2)));
        g.fill(new Ellipse2D.Double(cx - 160, cy + 120, 320, 60));

        double bob = Math.sin(time * 1.4) * 7;
        BufferedImage shield = AssetLoader.getFit(Category.EFFECTS, "shield_sphere", 420, 420);
        if (shield != null) {
            Theme.setAlpha(g, 0.18f);
            g.drawImage(shield, cx - shield.getWidth() / 2, (int) (cy + bob) - shield.getHeight() / 2, null);
            Theme.resetAlpha(g);
        }
        BufferedImage ship = AssetLoader.getFit(Category.PLAYER, "player_ship", 300, 320);
        if (ship != null) {
            g.drawImage(ship, cx - ship.getWidth() / 2, (int) (cy + bob) - ship.getHeight() / 2, null);
        } else {
            Theme.drawShipPlaceholder(g, cx, cy + bob, 240, Theme.BLUE);
        }
    }

    private void drawCommanderPanel(Graphics2D g, String name, Difficulty diff, int lives) {
        int x = 50;
        int y = 120;
        Theme.drawPanel(g, x, y, 340, 480, t("prep.commander"));

        g.setFont(Theme.font(Font.BOLD, 26));
        g.setColor(Theme.WHITE);
        g.drawString(name, x + 24, y + 82);
        g.setFont(Theme.font(Font.BOLD, 14));
        g.setColor(diff == Difficulty.EASY ? Theme.CYAN : Theme.DANGER);
        g.drawString(t("prep.difficulty", t("diff.name." + diff.name())), x + 24, y + 108);

        row(g, x, y + 150, t("prep.lives"), String.valueOf(lives));
        row(g, x, y + 186, t("prep.enemyhp"), pct(diff.getEnemyHpMultiplier()));
        row(g, x, y + 222, t("prep.enemydmg"), pct(diff.getEnemyDamageMultiplier()));
        row(g, x, y + 258, t("prep.bosshp"), pct(diff.getBossHpMultiplier()));
        row(g, x, y + 294, t("prep.loot"), pct(diff.getLootChanceMultiplier()));

        g.setColor(Theme.alpha(Theme.BLUE, 0.5));
        g.drawLine(x + 24, y + 322, x + 316, y + 322);
        g.setFont(Theme.font(Font.BOLD, 14));
        g.setColor(Theme.CYAN);
        g.drawString(t("prep.mainship"), x + 24, y + 350);

        GameSession s = game.getSession();
        combat.WeaponTier tier = s != null ? s.getWeaponTier() : combat.WeaponTier.NORMAL;
        row(g, x, y + 380, t("prep.weapon"), t("weapon." + tier.name()) + "  " + (tier.ordinal() + 1) + "/4");
        row(g, x, y + 414, t("prep.hullshield"), objects.Player.MAX_HP + " / " + objects.Player.MAX_SHIELD);
        if (s != null) {
            g.setFont(Theme.font(Font.BOLD, 12));
            g.setColor(Theme.alpha(Theme.CYAN, 0.9));
            systems.ResourceType[] rts = systems.ResourceType.values();
            for (int i = 0; i < rts.length; i++) {
                ResourceIcons.amountNamed(g, rts[i], s.getResources().get(rts[i]), x + 24 + (i % 2) * 150, y + 448 + (i / 2) * 24, 18);
            }
        }
    }

    private void drawFleetPanel(Graphics2D g) {
        int x = 890;
        int y = 120;
        Theme.drawPanel(g, x, y, 340, 480, t("prep.fleetpanel"));
        int rowY = y + 62;
        GameSession sess = game.getSession();
        java.util.List<FleetShip> ships = sess != null ? sess.getFleet().getShips()
                : new game.GameSession("x", null).getFleet().getShips();
        for (FleetShip f : ships) {
            g.setColor(new Color(8, 20, 52, 170));
            g.fillRoundRect(x + 18, rowY, 304, 70, 14, 14);
            g.setColor(Theme.alpha(Theme.BLUE, 0.35));
            g.drawRoundRect(x + 18, rowY, 304, 70, 14, 14);

            BufferedImage icon = AssetLoader.getFit(Category.FLEET, f.getType().getSprite(), 56, 56);
            Theme.setAlpha(g, f.isRecruited() ? 0.95f : 0.4f);
            if (icon != null) {
                g.drawImage(icon, x + 30 + (56 - icon.getWidth()) / 2, rowY + 7 + (56 - icon.getHeight()) / 2, null);
            } else {
                Theme.drawShipPlaceholder(g, x + 58, rowY + 35, 46, Theme.BLUE);
            }
            Theme.resetAlpha(g);

            g.setFont(Theme.font(Font.BOLD, 15));
            g.setColor(Theme.WHITE);
            g.drawString(t(f.getType().nameKey()).toUpperCase(), x + 100, rowY + 27);
            FleetShip.Status st = f.getStatus();
            Color c = switch (st) {
                case ACTIVE -> Theme.OK;
                case DAMAGED -> Theme.WARN;
                case DESTROYED -> Theme.DANGER;
                default -> Theme.DISABLED;
            };
            g.setFont(Theme.font(Font.PLAIN, 13));
            g.setColor(c);
            g.drawString(t("fleet.status." + st.name()), x + 100, rowY + 46);
            if (f.isRecruited()) {
                Theme.drawBar(g, x + 100, rowY + 54, 150, 6, f.getHp() / Math.max(1.0, f.getMaxHp()), c);
                g.setColor(Theme.DIM);
                g.drawString("Lv" + f.getLevel(), x + 262, rowY + 60);
            }
            rowY += 82;
        }
    }

    private void row(Graphics2D g, int x, int y, String k, String v) {
        g.setFont(Theme.font(Font.PLAIN, 16));
        g.setColor(Theme.DIM);
        g.drawString(k, x + 24, y);
        g.setFont(Theme.font(Font.BOLD, 17));
        g.setColor(Theme.WHITE);
        g.drawString(v, x + 316 - g.getFontMetrics().stringWidth(v), y);
    }

    private static String pct(double v) {
        return String.format(Locale.ROOT, "%d%%", Math.round(v * 100));
    }

    @Override
    protected void onBack() {
        game.changeState(GameState.MENU);
    }
}

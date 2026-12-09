package ui;

import game.GameManager;
import game.GameState;
import utils.AssetLoader;
import utils.AssetLoader.Category;
import utils.GameConfig;

import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Layar menu utama / lobby: logo (Java2D), tombol, kapal pemain, dan musuh yang melayang sebagai dekorasi. */
public class MainMenu extends BaseScreen {

    private static final String[] DECOR = {"scout_fighter", "interceptor", "phantom", "scout_fighter"};
    private static final int[] DECOR_X = {760, 1080, 900, 1190};
    private static final int[] DECOR_SIZE = {64, 78, 104, 54};
    private static final double[] DECOR_SPEED = {26, 38, 18, 30};
    private final double[] decorY = {120, 380, 520, 40};

    public MainMenu(GameManager game) {
        super(game, AssetLoader.BG_MENU, 0.25);

        int x = 110;
        int y = 292;
        int w = 330;
        int h = 50;
        int gap = 10;
        int i = 0;

        addButton(new HoloButton("@menu.play", x, y + i++ * (h + gap), w, h, game::startPlay));
        addButton(new HoloButton("@menu.profile", x, y + i++ * (h + gap), w, h, () -> game.openOverlayScreen(GameState.PROFILE)));
        addButton(new HoloButton("@menu.fleet", x, y + i++ * (h + gap), w, h, () -> game.openOverlayScreen(GameState.FLEET_COMMAND)));
        addButton(new HoloButton("@menu.settings", x, y + i++ * (h + gap), w, h, () -> game.openOverlayScreen(GameState.SETTINGS)));
        addButton(new HoloButton("@menu.manual", x, y + i++ * (h + gap), w, h, () -> game.openOverlayScreen(GameState.MANUAL)));
        addButton(new HoloButton("@menu.credits", x, y + i++ * (h + gap), w, h, () -> game.openOverlayScreen(GameState.CREDITS)));
        HoloButton exit = addButton(new HoloButton("@menu.exit", x, y + i * (h + gap), w, h,
                () -> dialog.show("confirm.exit.title", "confirm.exit.msg", true, game::requestExit)));
        exit.setAccent(Theme.DANGER);
    }

    @Override
    protected void onBack() {
        // Esc di menu utama tidak menutup game; EXIT meminta konfirmasi
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        for (int i = 0; i < decorY.length; i++) {
            decorY[i] += DECOR_SPEED[i] * dt;
            if (decorY[i] > GameConfig.HEIGHT + 120) {
                decorY[i] = -140;
            }
        }
    }

    @Override
    protected void renderContent(Graphics2D g, int w, int h) {
        drawDecor(g);
        drawLogo(g);
        drawHeroShip(g, 940, 430);

        g.setFont(Theme.font(Font.PLAIN, 15));
        g.setColor(Theme.CYAN);
        String hello = game.hasProfile()
                ? utils.LanguageManager.t("menu.welcome", game.getProfileName())
                : utils.LanguageManager.t("menu.newplayer");
        g.drawString(hello, 112, 279);
        g.setFont(Theme.font(Font.PLAIN, 12));
        g.setColor(Theme.alpha(Theme.DIM, 0.6));
        g.drawString("© " + GameConfig.AUTHOR + " - " + utils.LanguageManager.t("menu.footer"), 640, h - 14);
    }

    private void drawDecor(Graphics2D g) {
        for (int i = 0; i < DECOR.length; i++) {
            BufferedImage img = AssetLoader.getFit(Category.ENEMIES, DECOR[i], DECOR_SIZE[i], DECOR_SIZE[i]);
            Theme.setAlpha(g, 0.55f);
            if (img != null) {
                g.drawImage(img, DECOR_X[i] - img.getWidth() / 2, (int) decorY[i], null);
            } else {
                Theme.drawShipPlaceholder(g, DECOR_X[i], decorY[i], DECOR_SIZE[i], Theme.DANGER);
            }
            Theme.resetAlpha(g);
        }
    }

    private void drawLogo(Graphics2D g) {
        int x = 108;
        Font big = Theme.font(Font.BOLD, 78);
        g.setFont(big);
        // lapisan cahaya
        Theme.drawGlowText(g, GameConfig.TITLE, x, 205, big, Theme.alpha(Theme.BLUE, 0.9), 6);
        // isi gradien putih -> biru
        g.setPaint(new GradientPaint(0, 145, Theme.WHITE, 0, 215, new Color(90, 190, 255)));
        g.setFont(big);
        g.drawString(GameConfig.TITLE, x, 205);

        g.setFont(Theme.font(Font.BOLD, 20));
        g.setColor(Theme.PURPLE);
        int sw = Theme.drawSpaced(g, GameConfig.SUBTITLE, x + 4, 245, 5);
        g.setColor(Theme.alpha(Theme.BLUE, 0.7));
        g.drawLine(x + 4, 258, x + 4 + sw, 258);
    }

    private void drawHeroShip(Graphics2D g, int cx, int cy) {
        double bob = Math.sin(time * 1.6) * 9;
        BufferedImage shield = AssetLoader.getFit(Category.EFFECTS, "shield_sphere", 460, 460);
        if (shield != null) {
            Theme.setAlpha(g, (float) (0.22 + 0.06 * Math.sin(time * 2.2)));
            g.drawImage(shield, cx - shield.getWidth() / 2, (int) (cy + bob) - shield.getHeight() / 2, null);
            Theme.resetAlpha(g);
        }
        BufferedImage ship = AssetLoader.getFit(Category.PLAYER, "player_ship", 330, 340);
        if (ship != null) {
            g.drawImage(ship, cx - ship.getWidth() / 2, (int) (cy + bob) - ship.getHeight() / 2, null);
        } else {
            Theme.drawShipPlaceholder(g, cx, cy + bob, 260, Theme.BLUE);
        }
    }
}

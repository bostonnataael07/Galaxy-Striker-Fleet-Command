package ui;

import game.GameManager;
import game.GameState;
import utils.GameConfig;
import utils.GameSettings;
import utils.LanguageManager;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

/** Pembuatan profil: pemain mengetik nama komandan. Nama dibersihkan sebelum dipakai (huruf/angka/spasi/_/-). */
public class PlayerSetupScreen extends BaseScreen {

    private final StringBuilder name = new StringBuilder();
    private final HoloButton next;
    private boolean fresh;   // nama bawaan terisi otomatis: ketikan pertama menggantikannya

    public PlayerSetupScreen(GameManager game) {
        super(game, "wave_04_06_nebula", 0.45);
        addButton(new HoloButton("@common.back", 330, 470, 280, 54, this::onBack));
        next = addButton(new HoloButton("", 670, 470, 280, 54, this::confirm));
    }

    @Override
    public void onEnter() {
        super.onEnter();
        name.setLength(0);
        name.append(game.getSetupMode() == GameManager.SetupMode.EDIT ? game.getProfileName()
                : GameSettings.getInstance().getLastPlayerName());
        fresh = true;
    }

    private void confirm() {
        String clean = GameSettings.sanitizeName(name.toString());
        if (clean.isEmpty()) {
            return;
        }
        game.setPendingPlayerName(clean);
        game.ensureProfile(clean);
        if (game.getSetupMode() == GameManager.SetupMode.EDIT) {
            game.changeState(GameState.PROFILE);
        } else {
            game.startPlay();   // profil baru dibuat -> langsung ke Preparation Room
        }
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        next.setEnabled(!GameSettings.sanitizeName(name.toString()).isEmpty());
        next.setLabel(LanguageManager.t(game.getSetupMode() == GameManager.SetupMode.EDIT
                ? "setup.button.edit" : "setup.button.create"));
    }

    @Override
    protected void renderContent(Graphics2D g, int w, int h) {
        boolean edit = game.getSetupMode() == GameManager.SetupMode.EDIT;
        Theme.drawPanel(g, 290, 150, 700, 400, LanguageManager.t(edit ? "setup.title.edit" : "setup.title.create"));

        g.setFont(Theme.font(Font.BOLD, 34));
        g.setColor(Theme.WHITE);
        Theme.drawCentered(g, LanguageManager.t(edit ? "setup.heading.edit" : "setup.heading.create"), w / 2, 225);

        g.setFont(Theme.font(Font.PLAIN, 14));
        g.setColor(Theme.DIM);
        Theme.drawCentered(g, LanguageManager.t(edit ? "setup.hint.edit" : "setup.hint.create"), w / 2, 255);

        // kotak input
        int bx = 380;
        int by = 300;
        int bw = 520;
        int bh = 70;
        g.setColor(new Color(4, 10, 30, 230));
        g.fill(Theme.chamfer(bx, by, bw, bh, 10));
        g.setStroke(new java.awt.BasicStroke(2f));
        g.setColor(Theme.CYAN);
        g.draw(Theme.chamfer(bx, by, bw, bh, 10));
        g.setStroke(new java.awt.BasicStroke(1f));

        g.setFont(Theme.font(Font.BOLD, 32));
        g.setColor(Theme.WHITE);
        String shown = name.toString();
        g.drawString(shown, bx + 22, by + 47);
        if (((int) (time * 2)) % 2 == 0) {
            int cx = bx + 22 + g.getFontMetrics().stringWidth(shown) + 3;
            g.setColor(Theme.CYAN);
            g.fillRect(cx, by + 16, 3, 40);
        }

        g.setFont(Theme.font(Font.PLAIN, 13));
        g.setColor(Theme.alpha(Theme.DIM, 0.85));
        Theme.drawCentered(g, LanguageManager.t("setup.rules", GameConfig.MAX_NAME_LENGTH), w / 2, 400);
    }

    @Override
    public void keyTyped(char c) {
        boolean valid = Character.isLetterOrDigit(c) || c == ' ' || c == '_' || c == '-';
        if (!valid) {
            return;
        }
        if (fresh) {
            name.setLength(0);
            fresh = false;
        }
        if (name.length() < GameConfig.MAX_NAME_LENGTH) {
            name.append(c);
        }
    }

    @Override
    public void keyPressed(int code) {
        switch (code) {
            case KeyEvent.VK_BACK_SPACE -> {
                fresh = false;
                if (name.length() > 0) {
                    name.setLength(name.length() - 1);
                }
            }
            case KeyEvent.VK_ENTER -> confirm();
            case KeyEvent.VK_ESCAPE -> onBack();
            default -> {
            }
        }
    }

    @Override
    protected void onBack() {
        game.changeState(game.getSetupMode() == GameManager.SetupMode.EDIT ? GameState.PROFILE : GameState.MENU);
    }
}

package ui;

import utils.AudioManager;
import utils.LanguageManager;
import utils.SoundIds;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

/**
 * Dialog konfirmasi YA/TIDAK yang dipakai untuk tindakan berisiko (keluar, reset statistik, hapus profil,
 * kembali ke menu saat bertempur). Saat tampil, dialog menyerap seluruh input layar di bawahnya.
 */
public class ConfirmDialog {

    private boolean visible;
    private String titleKey = "";
    private String messageKey = "";
    private Runnable onYes;
    private boolean danger = true;
    private final HoloButton yes = new HoloButton("@common.yes", 430, 400, 190, 50, this::confirm);
    private final HoloButton no = new HoloButton("@common.no", 660, 400, 190, 50, this::cancel);
    private int focus = 1;   // bawaan: TIDAK (aman)

    public void show(String titleKey, String messageKey, boolean danger, Runnable onYes) {
        this.titleKey = titleKey;
        this.messageKey = messageKey;
        this.onYes = onYes;
        this.danger = danger;
        this.visible = true;
        this.focus = 1;
        yes.setAccent(danger ? Theme.DANGER : Theme.BLUE);
        AudioManager.getInstance().playSfx(SoundIds.UI_OPEN);
    }

    public boolean isVisible() { return visible; }

    public void hide() { visible = false; }

    private void confirm() {
        visible = false;
        if (onYes != null) {
            onYes.run();
        }
    }

    private void cancel() {
        visible = false;
        AudioManager.getInstance().playSfx(SoundIds.UI_CLOSE);
    }

    public void update(double dt) {
        if (!visible) {
            return;
        }
        yes.setFocused(focus == 0);
        no.setFocused(focus == 1);
        yes.update(dt);
        no.update(dt);
    }

    public void render(Graphics2D g, int w, int h) {
        if (!visible) {
            return;
        }
        g.setColor(new Color(0, 3, 14, 190));
        g.fillRect(0, 0, w, h);
        Theme.drawPanel(g, 400, 230, 480, 240, LanguageManager.t(titleKey));
        g.setFont(Theme.font(Font.PLAIN, 17));
        g.setColor(Theme.WHITE);
        int y = 300;
        for (String line : LanguageManager.t(messageKey).split("\n")) {
            Theme.drawCentered(g, line, w / 2, y);
            y += 26;
        }
        yes.draw(g);
        no.draw(g);
    }

    /** @return true bila dialog menyerap kejadian ini. */
    public boolean mouseMoved(int x, int y) {
        if (!visible) {
            return false;
        }
        yes.mouseMoved(x, y);
        no.mouseMoved(x, y);
        return true;
    }

    public boolean mousePressed(int x, int y) {
        if (!visible) {
            return false;
        }
        if (!yes.press(x, y)) {
            no.press(x, y);
        }
        return true;
    }

    public boolean mouseReleased(int x, int y) {
        if (!visible) {
            return false;
        }
        if (!yes.release(x, y)) {
            no.release(x, y);
        }
        return true;
    }

    public boolean keyPressed(int code) {
        if (!visible) {
            return false;
        }
        switch (code) {
            case KeyEvent.VK_LEFT, KeyEvent.VK_A -> focus = 0;
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> focus = 1;
            case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> {
                if (focus == 0) {
                    yes.click();
                } else {
                    no.click();
                }
            }
            case KeyEvent.VK_ESCAPE -> cancel();
            default -> {
            }
        }
        return true;
    }
}

package ui;

import game.GameManager;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Kerangka layar menu: latar, daftar tombol, navigasi mouse + keyboard (atas/bawah/Tab/Enter/Esc).
 * Subclass cukup mengisi {@link #renderContent} dan menambahkan tombol lewat {@link #addButton}.
 */
public abstract class BaseScreen implements Screen {

    protected final GameManager game;
    protected final SpaceBackground background;
    protected final List<HoloButton> buttons = new ArrayList<>();
    protected final ConfirmDialog dialog = new ConfirmDialog();
    protected double time;
    private int focus = -1;

    protected BaseScreen(GameManager game, String backgroundName, double dim) {
        this.game = game;
        this.background = new SpaceBackground(backgroundName, dim);
    }

    protected HoloButton addButton(HoloButton b) {
        buttons.add(b);
        return b;
    }

    @Override
    public void onEnter() {
        time = 0;
        setFocus(-1);
    }

    @Override
    public void update(double dt) {
        time += dt;
        background.update(dt);
        for (HoloButton b : buttons) {
            b.update(dt);
        }
        dialog.update(dt);
    }

    @Override
    public void render(Graphics2D g, int w, int h) {
        background.render(g, w, h);
        renderContent(g, w, h);
        for (HoloButton b : buttons) {
            b.draw(g);
        }
        dialog.render(g, w, h);
    }

    protected abstract void renderContent(Graphics2D g, int w, int h);

    /** Dipanggil saat Esc ditekan. Default: tidak melakukan apa-apa. */
    protected void onBack() {
    }

    // ------------------------------------------------------------------ fokus keyboard

    private void setFocus(int index) {
        focus = index;
        for (int i = 0; i < buttons.size(); i++) {
            buttons.get(i).setFocused(i == focus);
        }
    }

    private void moveFocus(int dir) {
        int n = buttons.size();
        if (n == 0) {
            return;
        }
        int i = focus;
        for (int step = 0; step < n; step++) {
            i = ((i < 0 ? (dir > 0 ? -1 : 0) : i) + dir + n) % n;
            if (buttons.get(i).isEnabled()) {
                setFocus(i);
                return;
            }
        }
    }

    // ------------------------------------------------------------------ input

    @Override
    public void mouseMoved(int x, int y) {
        if (dialog.mouseMoved(x, y)) {
            return;
        }
        for (int i = 0; i < buttons.size(); i++) {
            HoloButton b = buttons.get(i);
            if (b.mouseMoved(x, y) || (b.isHovered() && b.isEnabled())) {
                setFocus(i);
            }
        }
    }

    @Override
    public void mousePressed(int x, int y, int button) {
        if (dialog.mousePressed(x, y)) {
            return;
        }
        if (button != java.awt.event.MouseEvent.BUTTON1) {
            return;
        }
        for (HoloButton b : buttons) {
            if (b.press(x, y)) {
                return;
            }
        }
    }

    @Override
    public void mouseReleased(int x, int y, int button) {
        if (dialog.mouseReleased(x, y)) {
            return;
        }
        if (button != java.awt.event.MouseEvent.BUTTON1) {
            return;
        }
        for (HoloButton b : new ArrayList<>(buttons)) {
            if (b.release(x, y)) {
                return;
            }
        }
    }

    @Override
    public void keyPressed(int code) {
        if (dialog.keyPressed(code)) {
            return;
        }
        switch (code) {
            case KeyEvent.VK_UP, KeyEvent.VK_W -> moveFocus(-1);
            case KeyEvent.VK_DOWN, KeyEvent.VK_S, KeyEvent.VK_TAB -> moveFocus(1);
            case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> {
                if (focus >= 0 && focus < buttons.size()) {
                    buttons.get(focus).activate();
                }
            }
            case KeyEvent.VK_ESCAPE -> onBack();
            default -> {
            }
        }
    }
}

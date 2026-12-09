package ui;

import utils.AudioManager;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Shape;

/** Tombol holografik yang bisa diklik mouse maupun dipilih keyboard. Mengeksekusi aksi nyata (bukan dekorasi). */
public class HoloButton {

    private String label;
    private String subLabel;
    private final int x;
    private final int y;
    private final int w;
    private final int h;
    private final Runnable action;

    private boolean enabled = true;
    private boolean visible = true;
    private boolean hovered;
    private boolean pressed;
    private boolean focused;
    private double glow;
    private Color accent = Theme.BLUE;

    public HoloButton(String label, int x, int y, int w, int h, Runnable action) {
        this.label = label;
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        this.action = action;
    }

    public void setLabel(String label) { this.label = label; }

    /** Label yang tampil: bila diawali "@" dianggap kunci bahasa dan diterjemahkan setiap gambar. */
    private String shown() {
        return label != null && label.startsWith("@") ? utils.LanguageManager.t(label.substring(1)) : label;
    }
    private String shownSub() {
        return subLabel != null && subLabel.startsWith("@") ? utils.LanguageManager.t(subLabel.substring(1)) : subLabel;
    }
    public String getLabel() { return shown(); }
    public int getX() { return x; }
    public int getY() { return y; }
    public int getW() { return w; }
    public int getH() { return h; }
    public void click() { activate(); }
    public void setSubLabel(String subLabel) { this.subLabel = subLabel; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public void setFocused(boolean focused) { this.focused = focused; }
    public void setAccent(Color accent) { this.accent = accent; }
    public void setVisible(boolean v) { visible = v; if (!v) { hovered = false; pressed = false; } }
    public boolean isVisible() { return visible; }
    public boolean isEnabled() { return enabled; }
    public boolean isHovered() { return hovered; }

    public boolean contains(int px, int py) {
        return visible && px >= x && px <= x + w && py >= y && py <= y + h;
    }

    public void update(double dt) {
        double target = enabled && (hovered || focused) ? 1.0 : 0.0;
        glow += (target - glow) * Math.min(1.0, dt * 14);
    }

    /** @return true bila kursor baru saja masuk ke tombol. */
    public boolean mouseMoved(int px, int py) {
        boolean inside = contains(px, py);
        boolean entered = inside && !hovered && enabled;
        hovered = inside;
        if (entered) {
            AudioManager.getInstance().playSfx("ui/hover");
        }
        return entered;
    }

    public boolean press(int px, int py) {
        if (enabled && contains(px, py)) {
            pressed = true;
            return true;
        }
        return false;
    }

    public boolean release(int px, int py) {
        boolean fire = pressed && enabled && contains(px, py);
        pressed = false;
        if (fire) {
            activate();
        }
        return fire;
    }

    public void activate() {
        if (enabled && action != null) {
            AudioManager.getInstance().playSfx("ui/click");
            action.run();
        }
    }

    public void draw(Graphics2D g) {
        if (!visible) {
            return;
        }
        Shape s = Theme.chamfer(x, y, w, h, 12);
        Color base = enabled ? accent : Theme.DISABLED;
        double lift = pressed && enabled ? -0.15 : 0.0;

        Color top = new Color(
                (int) (12 + 30 * glow), (int) (30 + 60 * glow), (int) (80 + 70 * glow), enabled ? 225 : 150);
        Color bottom = new Color(6, 14, 38, enabled ? 235 : 160);
        g.setPaint(new GradientPaint(0, y, top, 0, y + h, bottom));
        g.fill(s);

        if (glow > 0.02) {
            g.setStroke(new BasicStroke(7f));
            g.setColor(Theme.alpha(base, 0.18 * glow));
            g.draw(s);
        }
        g.setStroke(new BasicStroke(1.8f));
        g.setColor(Theme.alpha(glow > 0.5 ? Theme.CYAN : base, enabled ? 0.9 + lift : 0.5));
        g.draw(s);
        g.setStroke(new BasicStroke(1f));

        String label = shown();
        String subLabel = shownSub();
        // ukuran font mengecil otomatis agar label selalu muat di dalam tombol
        int fontSize = 19;
        int spacing = 3;
        Font f = Theme.font(Font.BOLD, fontSize);
        g.setFont(f);
        int textW = Theme.spacedWidth(g, label, spacing);
        while (textW > w - 14 && fontSize > 9) {
            fontSize--;
            spacing = fontSize >= 14 ? 3 : (fontSize >= 11 ? 2 : 1);
            f = Theme.font(Font.BOLD, fontSize);
            g.setFont(f);
            textW = Theme.spacedWidth(g, label, spacing);
        }
        g.setColor(enabled ? Theme.mix(Theme.DIM, Theme.WHITE, glow) : Theme.DISABLED);
        int tx = x + (w - textW) / 2;
        int ty = y + h / 2 + 7 - (subLabel != null ? 6 : 0);
        Theme.drawSpaced(g, label, tx, ty, spacing);

        if (subLabel != null) {
            g.setFont(Theme.font(Font.PLAIN, 11));
            g.setColor(Theme.alpha(Theme.DIM, 0.8));
            Theme.drawCentered(g, subLabel, x + w / 2, y + h - 9);
        }

        if (focused && enabled) {
            g.setColor(Theme.CYAN);
            g.fillPolygon(new int[]{x - 14, x - 14, x - 5}, new int[]{y + h / 2 - 6, y + h / 2 + 6, y + h / 2}, 3);
        }
    }
}

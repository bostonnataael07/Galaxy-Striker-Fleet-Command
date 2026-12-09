package ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.util.Locale;

/**
 * Menggambar foto profil di bingkai lingkaran futuristik (cincin ganda + penanda busur).
 * Bila foto tidak ada / gagal dimuat, digambar avatar bawaan (siluet pilot dengan inisial).
 */
public final class AvatarView {

    private AvatarView() {
    }

    public static void draw(Graphics2D g, BufferedImage photo, String name, int cx, int cy, int r, double time) {
        Object oldAa = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        Object oldIp = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int inner = r - 5;
        Shape oldClip = g.getClip();
        Ellipse2D circle = new Ellipse2D.Double(cx - inner, cy - inner, inner * 2, inner * 2);
        g.setColor(new Color(6, 16, 40));
        g.fill(circle);
        g.setClip(circle);
        if (photo != null) {
            g.drawImage(photo, cx - inner, cy - inner, inner * 2, inner * 2, null);
        } else {
            drawDefault(g, name, cx, cy, inner);
        }
        g.setClip(oldClip);
        // bingkai: cincin luar, cincin dalam, busur bergerak
        g.setStroke(new BasicStroke(3f));
        g.setColor(Theme.CYAN);
        g.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        g.setStroke(new BasicStroke(1f));
        g.setColor(Theme.alpha(Theme.BLUE, 0.8));
        g.draw(new Ellipse2D.Double(cx - r - 6, cy - r - 6, (r + 6) * 2, (r + 6) * 2));
        g.setStroke(new BasicStroke(3f));
        g.setColor(Theme.alpha(Theme.PURPLE, 0.9));
        int start = (int) (time * 60) % 360;
        g.drawArc(cx - r - 6, cy - r - 6, (r + 6) * 2, (r + 6) * 2, start, 50);
        g.drawArc(cx - r - 6, cy - r - 6, (r + 6) * 2, (r + 6) * 2, start + 180, 50);
        g.setStroke(new BasicStroke(1f));
        if (oldAa != null) {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAa);
        }
        if (oldIp != null) {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldIp);
        }
    }

    /** Avatar bawaan: kepala + bahu bergaya hologram dan inisial nama. */
    private static void drawDefault(Graphics2D g, String name, int cx, int cy, int r) {
        g.setColor(Theme.alpha(Theme.BLUE, 0.30));
        g.fillRect(cx - r, cy - r, r * 2, r * 2);
        g.setColor(Theme.alpha(Theme.CYAN, 0.55));
        g.fillOval(cx - r / 3, cy - r / 2, r * 2 / 3, r * 2 / 3);               // kepala
        g.fillOval(cx - r * 2 / 3, cy + r / 5, r * 4 / 3, r * 4 / 3);           // bahu
        String ini = name == null || name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT);
        g.setFont(Theme.font(Font.BOLD, Math.max(14, r * 2 / 5)));
        g.setColor(Theme.WHITE);
        Theme.drawCentered(g, ini, cx, cy - r / 6 + r / 5);
    }
}

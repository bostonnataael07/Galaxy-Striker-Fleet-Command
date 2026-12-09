package ui;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Path2D;

/** Warna, font, dan fungsi gambar bersama agar seluruh panel punya identitas visual yang seragam. */
public final class Theme {

    public static final Color DEEP = new Color(4, 8, 28);
    public static final Color BLUE = new Color(50, 170, 255);
    public static final Color CYAN = new Color(120, 230, 255);
    public static final Color WHITE = new Color(235, 245, 255);
    public static final Color PURPLE = new Color(165, 105, 255);
    public static final Color DIM = new Color(150, 190, 230);
    public static final Color DANGER = new Color(255, 95, 115);
    public static final Color OK = new Color(105, 235, 175);
    public static final Color WARN = new Color(255, 200, 90);
    public static final Color DISABLED = new Color(95, 110, 140);
    public static final Color PANEL_FILL_TOP = new Color(14, 34, 82, 205);
    public static final Color PANEL_FILL_BOTTOM = new Color(6, 12, 34, 220);

    private Theme() {
    }

    public static Font font(int style, int size) {
        return new Font("Segoe UI", style, size);
    }

    public static Shape chamfer(double x, double y, double w, double h, double c) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(x + c, y);
        p.lineTo(x + w - c, y);
        p.lineTo(x + w, y + c);
        p.lineTo(x + w, y + h - c);
        p.lineTo(x + w - c, y + h);
        p.lineTo(x + c, y + h);
        p.lineTo(x, y + h - c);
        p.lineTo(x, y + c);
        p.closePath();
        return p;
    }

    public static Color mix(Color a, Color b, double t) {
        t = Math.max(0, Math.min(1, t));
        return new Color(
                (int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    public static Color alpha(Color c, double a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) Math.max(0, Math.min(255, a * 255)));
    }

    /** Panel holografik: kaca biru gelap, garis tepi neon, aksen sudut, dan judul opsional. */
    public static void drawPanel(Graphics2D g, int x, int y, int w, int h, String title) {
        Shape s = chamfer(x, y, w, h, 16);
        g.setPaint(new GradientPaint(0, y, PANEL_FILL_TOP, 0, y + h, PANEL_FILL_BOTTOM));
        g.fill(s);

        // garis scan halus
        Color old = g.getColor();
        g.setColor(new Color(120, 200, 255, 10));
        for (int yy = y + 4; yy < y + h - 4; yy += 4) {
            g.drawLine(x + 6, yy, x + w - 6, yy);
        }
        g.setColor(old);

        g.setStroke(new BasicStroke(5f));
        g.setColor(new Color(50, 170, 255, 28));
        g.draw(s);
        g.setStroke(new BasicStroke(1.6f));
        g.setColor(new Color(90, 190, 255, 220));
        g.draw(s);

        g.setStroke(new BasicStroke(3f));
        g.setColor(CYAN);
        g.drawLine(x + 16, y, x + 60, y);
        g.drawLine(x + w - 16, y + h, x + w - 60, y + h);
        g.setStroke(new BasicStroke(1f));

        if (title != null) {
            g.setFont(font(Font.BOLD, 15));
            g.setColor(CYAN);
            drawSpaced(g, title, x + 24, y + 30, 3);
            g.setColor(new Color(90, 190, 255, 120));
            g.drawLine(x + 22, y + 40, x + w - 22, y + 40);
        }
    }

    /** Teks dengan jarak antarhuruf (gaya HUD futuristik). Mengembalikan lebar total. */
    public static int drawSpaced(Graphics2D g, String text, int x, int y, int spacing) {
        FontMetrics fm = g.getFontMetrics();
        int cx = x;
        for (int i = 0; i < text.length(); i++) {
            String ch = String.valueOf(text.charAt(i));
            g.drawString(ch, cx, y);
            cx += fm.stringWidth(ch) + spacing;
        }
        return cx - x - spacing;
    }

    public static int spacedWidth(Graphics2D g, String text, int spacing) {
        FontMetrics fm = g.getFontMetrics();
        int w = 0;
        for (int i = 0; i < text.length(); i++) {
            w += fm.charWidth(text.charAt(i)) + spacing;
        }
        return Math.max(0, w - spacing);
    }

    public static void drawCentered(Graphics2D g, String text, int cx, int y) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, cx - fm.stringWidth(text) / 2, y);
    }

    /** Teks bercahaya: lapisan blur murah dengan menggeser teks beberapa kali. */
    public static void drawGlowText(Graphics2D g, String text, int x, int y, Font font, Color color, int glow) {
        g.setFont(font);
        for (int i = glow; i >= 1; i--) {
            g.setColor(alpha(color, 0.05 + 0.03 * (glow - i)));
            for (int dx = -i; dx <= i; dx += i) {
                for (int dy = -i; dy <= i; dy += i) {
                    if (dx != 0 || dy != 0) {
                        g.drawString(text, x + dx, y + dy);
                    }
                }
            }
        }
        g.setColor(color);
        g.drawString(text, x, y);
    }

    public static void drawBar(Graphics2D g, int x, int y, int w, int h, double frac, Color c) {
        frac = Math.max(0, Math.min(1, frac));
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRoundRect(x, y, w, h, h, h);
        if (frac > 0) {
            g.setPaint(new GradientPaint(0, y, c.brighter(), 0, y + h, c.darker()));
            g.fillRoundRect(x, y, Math.max(h, (int) (w * frac)), h, h, h);
        }
        g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 160));
        g.drawRoundRect(x, y, w, h, h, h);
    }

    /** Placeholder Java2D untuk kapal bila gambar tidak tersedia: segitiga bersayap dengan warna tipe. */
    public static void drawShipPlaceholder(Graphics2D g, double cx, double cy, double size, Color color) {
        double s = size / 2;
        Path2D.Double p = new Path2D.Double();
        p.moveTo(cx, cy - s);
        p.lineTo(cx + s * 0.8, cy + s * 0.7);
        p.lineTo(cx + s * 0.25, cy + s * 0.4);
        p.lineTo(cx, cy + s * 0.7);
        p.lineTo(cx - s * 0.25, cy + s * 0.4);
        p.lineTo(cx - s * 0.8, cy + s * 0.7);
        p.closePath();
        g.setPaint(new GradientPaint((float) cx, (float) (cy - s), color.brighter(), (float) cx, (float) (cy + s), color.darker()));
        g.fill(p);
        g.setColor(WHITE);
        g.setStroke(new BasicStroke(1.5f));
        g.draw(p);
        g.setStroke(new BasicStroke(1f));
    }

    public static void setAlpha(Graphics2D g, float a) {
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, a))));
    }

    public static void resetAlpha(Graphics2D g) {
        g.setComposite(AlphaComposite.SrcOver);
    }
}

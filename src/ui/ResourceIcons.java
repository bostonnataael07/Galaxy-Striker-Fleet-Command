package ui;

import systems.ResourceType;
import utils.AssetLoader;
import utils.AssetLoader.Category;
import utils.LanguageManager;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Menggambar ikon resource ASLI (icon_r1c01 Scrap Metal, icon_r5c05 Energy Core, icon_r5c02 Repair Module,
 * icon_r5c01 Weapon Chip) bersama teks nama/jumlah. Satu-satunya tempat pemetaan ikon dipakai UI dan loot,
 * sehingga HUD, Fleet Command Center, panel hadiah dan item drop selalu konsisten.
 * Bila berkas ikon tidak ada, digambar chip kode teks (SM/EC/RM/WC) sebagai cadangan.
 */
public final class ResourceIcons {

    private ResourceIcons() {
    }

    /** Warna aksen per resource (urutan sama dengan {@link ResourceType}). */
    public static Color color(ResourceType t) {
        return switch (t) {
            case SCRAP_METAL -> new Color(190, 200, 215);
            case ENERGY_CORE -> new Color(90, 190, 255);
            case REPAIR_MODULE -> new Color(255, 205, 90);
            case WEAPON_CHIP -> new Color(190, 120, 255);
        };
    }

    /** Apakah berkas ikon asli tersedia. */
    public static boolean available(ResourceType t) {
        return AssetLoader.has(Category.ITEMS, t.getIconName());
    }

    /** Ikon yang sudah diskalakan proporsional (cache AssetLoader), atau null bila tidak ada. */
    public static BufferedImage image(ResourceType t, int size) {
        return AssetLoader.getFit(Category.ITEMS, t.getIconName(), size, size);
    }

    /** Menggambar ikon di kotak size x size yang berpusat di sel (x, y) kiri-atas. */
    public static void icon(Graphics2D g, ResourceType t, int x, int y, int size) {
        BufferedImage img = image(t, size);
        if (img != null) {
            Object old = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(img, x + (size - img.getWidth()) / 2, y + (size - img.getHeight()) / 2, null);
            if (old != null) {
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, old);
            }
            return;
        }
        Color c = color(t);
        g.setColor(Theme.alpha(c, 0.28));
        g.fillRoundRect(x, y, size, size, 8, 8);
        g.setColor(c);
        g.drawRoundRect(x, y, size, size, 8, 8);
        Font f = g.getFont();
        g.setFont(Theme.font(Font.BOLD, Math.max(8, size * 2 / 5)));
        Theme.drawCentered(g, t.getShortCode(), x + size / 2, y + size / 2 + size / 7);
        g.setFont(f);
    }

    /** Ikon + teks pada baseline (ikon sejajar tengah teks). @return lebar total yang dipakai. */
    public static int amount(Graphics2D g, ResourceType t, String text, int x, int baseline, int size) {
        FontMetrics fm = g.getFontMetrics();
        int iy = baseline - fm.getAscent() / 2 - size / 2 + 1;
        icon(g, t, x, iy, size);
        g.drawString(text, x + size + 4, baseline);
        return size + 4 + fm.stringWidth(text);
    }

    /** Lebar yang akan dipakai {@link #amount}. */
    public static int amountWidth(Graphics2D g, String text, int size) {
        return size + 4 + g.getFontMetrics().stringWidth(text);
    }

    /** Teks nama resource sesuai bahasa aktif. */
    public static String name(ResourceType t) {
        return LanguageManager.t(t.nameKey());
    }

    /** "5 Scrap Metal" dengan ikon di depan; nama ikut ditulis agar terbaca tanpa mengenali ikon. */
    public static int amountNamed(Graphics2D g, ResourceType t, int amount, int x, int baseline, int size) {
        return amount(g, t, amount + " " + name(t), x, baseline, size);
    }

    public static int amountNamedWidth(Graphics2D g, ResourceType t, int amount, int size) {
        return amountWidth(g, amount + " " + name(t), size);
    }

    /**
     * Barisan biaya/ganjaran: pasangan (ResourceType, jumlah) bernama, dipisah jarak. Jumlah 0 dilewati.
     * @param align -1 rata kiri di x, 0 tengah di x, 1 rata kanan di x
     */
    public static int row(Graphics2D g, int x, int baseline, int size, int align, Object... pairs) {
        int gap = 12;
        int total = 0;
        int n = 0;
        for (int i = 0; i < pairs.length; i += 2) {
            int a = (Integer) pairs[i + 1];
            if (a <= 0) {
                continue;
            }
            total += amountNamedWidth(g, (ResourceType) pairs[i], a, size) + (n > 0 ? gap : 0);
            n++;
        }
        int cx = align < 0 ? x : align == 0 ? x - total / 2 : x - total;
        for (int i = 0; i < pairs.length; i += 2) {
            int a = (Integer) pairs[i + 1];
            if (a <= 0) {
                continue;
            }
            cx += amountNamed(g, (ResourceType) pairs[i], a, cx, baseline, size) + gap;
        }
        return total;
    }

    /** Lebar total barisan resource bernama (tanpa menggambar). */
    public static int rowWidth(Graphics2D g, int size, boolean named, Object... pairs) {
        int total = 0;
        int n = 0;
        for (int i = 0; i < pairs.length; i += 2) {
            int a = (Integer) pairs[i + 1];
            if (a <= 0) {
                continue;
            }
            String txt = named ? a + " " + name((ResourceType) pairs[i]) : String.valueOf(a);
            total += amountWidth(g, txt, size) + (n > 0 ? 12 : 0);
            n++;
        }
        return total;
    }

    /**
     * Seperti {@link #row} tetapi aman untuk ruang sempit: bila nama resource tidak muat dalam {@code maxW},
     * barisan dipecah menjadi beberapa baris (satu resource per baris, tinggi {@code lineH}) alih-alih menghilangkan nama.
     * @return jumlah baris yang digambar
     */
    public static int rowWrapped(Graphics2D g, int x, int baseline, int size, int align, int maxW, int lineH, Object... pairs) {
        if (rowWidth(g, size, true, pairs) <= maxW) {
            row(g, x, baseline, size, align, pairs);
            return 1;
        }
        int line = 0;
        for (int i = 0; i < pairs.length; i += 2) {
            if ((Integer) pairs[i + 1] <= 0) {
                continue;
            }
            row(g, x, baseline + line * lineH, size, align, pairs[i], pairs[i + 1]);
            line++;
        }
        return line;
    }

    /** Seluruh saldo (termasuk 0) sebagai ikon + nama + jumlah, rata kanan di x. */
    public static int balance(Graphics2D g, systems.ResourceManager res, int x, int baseline, int size, boolean named) {
        int total = 0;
        for (ResourceType t : ResourceType.values()) {
            total += amountWidth(g, named ? res.get(t) + " " + name(t) : String.valueOf(res.get(t)), size) + 14;
        }
        total -= 14;
        int cx = x - total;
        for (ResourceType t : ResourceType.values()) {
            String txt = named ? res.get(t) + " " + name(t) : String.valueOf(res.get(t));
            cx += amount(g, t, txt, cx, baseline, size) + 14;
        }
        return total;
    }
}

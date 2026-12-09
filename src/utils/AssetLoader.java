package utils;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pintu tunggal pemuatan gambar. Aset dipanggil per kategori dan nama (tanpa ekstensi):
 * <pre>AssetLoader.get(Category.ENEMIES, "scout_fighter")</pre>
 * File dicari di /resources/images/{kategori}/{nama}.png lalu .jpg.
 *
 * Aturan keamanan: method di sini TIDAK PERNAH melempar exception dan mengembalikan {@code null}
 * bila gambar belum ada. Pemanggil wajib menyediakan gambar pengganti Java2D (lihat Theme.drawShipPlaceholder),
 * sehingga aset yang belum tersedia tidak menyebabkan NullPointerException atau crash.
 */
public final class AssetLoader {

    public enum Category {
        PLAYER("player"), ENEMIES("enemies"), BOSSES("bosses"), FLEET("fleet"), WEAPONS("weapons"),
        ITEMS("items"), EFFECTS("effects"), BACKGROUNDS("backgrounds"), UI("ui");

        private final String folder;

        Category(String folder) {
            this.folder = folder;
        }

        public String folder() {
            return folder;
        }
    }

    // Nama background yang dipakai di seluruh game (satu tempat agar mudah diganti).
    public static final String BG_MENU = "menu_alien_planet";
    public static final String BG_VICTORY = "victory_ringed_planet";
    public static final String BG_GAME_OVER = "wave_13_14_wreck";

    private static final Map<String, BufferedImage> ORIGINALS = new HashMap<>();
    private static final Map<String, BufferedImage> DERIVED = new HashMap<>();
    private static final Set<String> MISSING = new HashSet<>();

    private AssetLoader() {
    }

    /** Background gameplay untuk wave tertentu (1..15). */
    public static String backgroundForWave(int wave) {
        if (wave <= 3) return "wave_01_03_blue_field";
        if (wave <= 6) return "wave_04_06_nebula";
        if (wave <= 9) return "wave_07_09_cloud";
        if (wave == 10) return "wave_10_burning_asteroid";
        if (wave <= 12) return "wave_11_12_green_asteroids";
        if (wave <= 14) return "wave_13_14_wreck";
        return "wave_15_purple_nebula";
    }

    public static synchronized boolean has(Category category, String name) {
        return get(category, name) != null;
    }

    /** Gambar asli, atau null jika tidak tersedia. */
    public static synchronized BufferedImage get(Category category, String name) {
        String key = category.folder() + "/" + name;
        BufferedImage cached = ORIGINALS.get(key);
        if (cached != null) {
            return cached;
        }
        if (MISSING.contains(key)) {
            return null;
        }
        BufferedImage loaded = tryLoad(key, ".png");
        if (loaded == null) {
            loaded = tryLoad(key, ".jpg");
        }
        if (loaded == null) {
            MISSING.add(key);
            System.err.println("[Assets] Tidak ditemukan (memakai placeholder Java2D): " + key);
            return null;
        }
        ORIGINALS.put(key, loaded);
        return loaded;
    }

    private static BufferedImage tryLoad(String key, String ext) {
        String path = GameConfig.RESOURCE_ROOT + "/images/" + key + ext;
        try (InputStream in = AssetLoader.class.getResourceAsStream(path)) {
            if (in == null) {
                return null;
            }
            BufferedImage raw = ImageIO.read(in);
            if (raw == null) {
                return null;
            }
            int type = raw.getColorModel().hasAlpha() ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;
            BufferedImage copy = new BufferedImage(raw.getWidth(), raw.getHeight(), type);
            Graphics2D g = copy.createGraphics();
            g.drawImage(raw, 0, 0, null);
            g.dispose();
            return copy;
        } catch (IOException | RuntimeException e) {
            System.err.println("[Assets] Gagal membaca " + path + ": " + e.getMessage());
            return null;
        }
    }

    /** Skala ke ukuran persis (bisa mengubah rasio). Hasil di-cache. */
    public static synchronized BufferedImage getScaled(Category category, String name, int w, int h) {
        BufferedImage src = get(category, name);
        if (src == null || w <= 0 || h <= 0) {
            return null;
        }
        String key = "S|" + category.folder() + "/" + name + "|" + w + "x" + h;
        return DERIVED.computeIfAbsent(key, k -> resize(src, w, h));
    }

    /** Skala proporsional agar muat di dalam kotak maxW x maxH (tanpa distorsi). */
    public static synchronized BufferedImage getFit(Category category, String name, int maxW, int maxH) {
        BufferedImage src = get(category, name);
        if (src == null || maxW <= 0 || maxH <= 0) {
            return null;
        }
        double f = Math.min((double) maxW / src.getWidth(), (double) maxH / src.getHeight());
        int w = Math.max(1, (int) Math.round(src.getWidth() * f));
        int h = Math.max(1, (int) Math.round(src.getHeight() * f));
        String key = "F|" + category.folder() + "/" + name + "|" + w + "x" + h;
        return DERIVED.computeIfAbsent(key, k -> resize(src, w, h));
    }

    /** Isi penuh kotak w x h dengan memotong tepi (proporsional, tanpa distorsi) - untuk background. */
    public static synchronized BufferedImage getCover(Category category, String name, int w, int h) {
        BufferedImage src = get(category, name);
        if (src == null || w <= 0 || h <= 0) {
            return null;
        }
        String key = "C|" + category.folder() + "/" + name + "|" + w + "x" + h;
        BufferedImage hit = DERIVED.get(key);
        if (hit != null) {
            return hit;
        }
        double f = Math.max((double) w / src.getWidth(), (double) h / src.getHeight());
        int sw = Math.max(w, (int) Math.ceil(src.getWidth() * f));
        int sh = Math.max(h, (int) Math.ceil(src.getHeight() * f));
        BufferedImage scaled = resize(src, sw, sh);
        BufferedImage out = scaled.getSubimage((sw - w) / 2, (sh - h) / 2, w, h);
        BufferedImage copy = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = copy.createGraphics();
        g.drawImage(out, 0, 0, null);
        g.dispose();
        DERIVED.put(key, copy);
        return copy;
    }

    /** Memuat urutan frame bernomor: prefix_01, prefix_02, ... sampai file tidak ada. */
    public static synchronized BufferedImage[] getSequence(Category category, String prefix) {
        List<BufferedImage> frames = new ArrayList<>();
        for (int i = 1; i < 100; i++) {
            BufferedImage f = get(category, String.format("%s_%02d", prefix, i));
            if (f == null) {
                break;
            }
            frames.add(f);
        }
        return frames.toArray(new BufferedImage[0]);
    }

    /** Memotong sprite sheet bergrid seragam menjadi frame (kiri-ke-kanan, atas-ke-bawah). */
    public static synchronized BufferedImage[] getFrames(Category category, String name, int cols, int rows) {
        BufferedImage sheet = get(category, name);
        if (sheet == null || cols <= 0 || rows <= 0) {
            return new BufferedImage[0];
        }
        int fw = sheet.getWidth() / cols;
        int fh = sheet.getHeight() / rows;
        BufferedImage[] out = new BufferedImage[cols * rows];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                out[r * cols + c] = sheet.getSubimage(c * fw, r * fh, fw, fh);
            }
        }
        return out;
    }

    /** Versi "menyala putih" dari getFit (untuk efek kena tembak). Piksel transparan tetap transparan. */
    public static synchronized BufferedImage getFlashFit(Category category, String name, int maxW, int maxH) {
        BufferedImage fit = getFit(category, name, maxW, maxH);
        if (fit == null) {
            return null;
        }
        String key = "L|" + category.folder() + "/" + name + "|" + fit.getWidth() + "x" + fit.getHeight();
        BufferedImage hit = DERIVED.get(key);
        if (hit != null) {
            return hit;
        }
        BufferedImage out = new BufferedImage(fit.getWidth(), fit.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int yy = 0; yy < fit.getHeight(); yy++) {
            for (int xx = 0; xx < fit.getWidth(); xx++) {
                int argb = fit.getRGB(xx, yy);
                int a = argb >>> 24;
                int r = ((argb >> 16) & 0xFF);
                int gr = ((argb >> 8) & 0xFF);
                int b = (argb & 0xFF);
                r += (255 - r) * 7 / 10;
                gr += (255 - gr) * 7 / 10;
                b += (255 - b) * 7 / 10;
                out.setRGB(xx, yy, (a << 24) | (r << 16) | (gr << 8) | b);
            }
        }
        DERIVED.put(key, out);
        return out;
    }

    /** Skala berkualitas: turun bertahap (halving) lalu bilinear, agar tidak bergerigi. */
    private static BufferedImage resize(BufferedImage src, int w, int h) {
        BufferedImage cur = src;
        int cw = src.getWidth();
        int ch = src.getHeight();
        while (cw / 2 >= w && ch / 2 >= h) {
            cw /= 2;
            ch /= 2;
            cur = drawScaled(cur, cw, ch);
        }
        return drawScaled(cur, w, h);
    }

    private static BufferedImage drawScaled(BufferedImage src, int w, int h) {
        int type = src.getColorModel().hasAlpha() ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;
        BufferedImage out = new BufferedImage(w, h, type);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }
}

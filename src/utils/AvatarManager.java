package utils;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Iterator;
import java.util.Locale;

/**
 * Logika foto profil (tanpa UI, dapat diuji headless): validasi berkas PNG/JPG/JPEG, batas ukuran,
 * pemotongan persegi dari tengah (crop/fit), dan penyimpanan salinan 256x256 di folder data aplikasi.
 * Foto TIDAK pernah dikirim ke mana pun; hanya disalin lokal sehingga tetap ada walau berkas asli dipindah/dihapus.
 */
public final class AvatarManager {

    /** Batas ukuran berkas sumber (5 MB). */
    public static final long MAX_BYTES = 5L * 1024 * 1024;
    /** Sisi gambar tersimpan (px). */
    public static final int SIZE = 256;
    public static final int MIN_DIM = 32;
    public static final int MAX_DIM = 8192;
    private static final long MAX_PIXELS = 40_000_000L;

    public enum Result { OK, NOT_FOUND, BAD_TYPE, TOO_LARGE, NOT_IMAGE, TOO_SMALL, TOO_BIG_DIM, ERROR }

    private AvatarManager() {
    }

    /** Kunci bahasa pesan untuk hasil validasi: avatar.err.NAMA. */
    public static String messageKey(Result r) { return "avatar.err." + r.name(); }

    /** Memeriksa berkas tanpa memuat seluruh gambar: ekstensi, ukuran, isi benar-benar PNG/JPEG, dan dimensi. */
    public static Result validate(Path src) {
        try {
            if (src == null || !Files.isRegularFile(src)) {
                return Result.NOT_FOUND;
            }
            String n = src.getFileName().toString().toLowerCase(Locale.ROOT);
            if (!(n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg"))) {
                return Result.BAD_TYPE;
            }
            if (Files.size(src) > MAX_BYTES) {
                return Result.TOO_LARGE;
            }
            try (ImageInputStream in = ImageIO.createImageInputStream(src.toFile())) {
                if (in == null) {
                    return Result.NOT_IMAGE;
                }
                Iterator<ImageReader> it = ImageIO.getImageReaders(in);
                if (!it.hasNext()) {
                    return Result.NOT_IMAGE;     // isi bukan gambar (mis. teks yang diberi ekstensi .png)
                }
                ImageReader rd = it.next();
                try {
                    String fmt = rd.getFormatName().toLowerCase(Locale.ROOT);
                    if (!(fmt.equals("png") || fmt.equals("jpeg") || fmt.equals("jpg"))) {
                        return Result.BAD_TYPE;  // mis. GIF/BMP yang diganti ekstensinya
                    }
                    rd.setInput(in);
                    int w = rd.getWidth(0);
                    int h = rd.getHeight(0);
                    if (w < MIN_DIM || h < MIN_DIM) {
                        return Result.TOO_SMALL;
                    }
                    if (w > MAX_DIM || h > MAX_DIM || (long) w * h > MAX_PIXELS) {
                        return Result.TOO_BIG_DIM;
                    }
                } finally {
                    rd.dispose();
                }
            }
            return Result.OK;
        } catch (IOException | RuntimeException e) {
            return Result.NOT_IMAGE;
        }
    }

    /** Memuat berkas yang sudah lolos {@link #validate}, lalu memotong persegi dari tengah dan mengecilkannya. */
    public static BufferedImage loadAndCrop(Path src) throws IOException {
        BufferedImage img = ImageIO.read(src.toFile());
        if (img == null) {
            throw new IOException("bukan gambar");
        }
        return cropSquare(img, SIZE);
    }

    /** Potong persegi dari tengah (fit tanpa distorsi) lalu skala ke size x size. */
    public static BufferedImage cropSquare(BufferedImage in, int size) {
        int side = Math.min(in.getWidth(), in.getHeight());
        int sx = (in.getWidth() - side) / 2;
        int sy = (in.getHeight() - side) / 2;
        BufferedImage cur = in.getSubimage(sx, sy, side, side);
        // skala bertahap (bagi dua) agar hasil halus untuk foto besar
        while (side / 2 >= size) {
            int ns = side / 2;
            BufferedImage t = new BufferedImage(ns, ns, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = t.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(cur, 0, 0, ns, ns, null);
            g.dispose();
            cur = t;
            side = ns;
        }
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(cur, 0, 0, size, size, null);
        g.dispose();
        return out;
    }

    /** Menyimpan salinan ke dest secara atomik (tulis sementara lalu pindah). */
    public static boolean store(BufferedImage img, Path dest) {
        Path tmp = dest.resolveSibling(dest.getFileName() + ".tmp");
        try {
            Files.createDirectories(dest.getParent());
            if (!ImageIO.write(img, "png", tmp.toFile())) {
                return false;
            }
            Files.move(tmp, dest, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException | RuntimeException e) {
            try {
                Files.deleteIfExists(tmp);
            } catch (IOException ignored) {
                // tidak fatal
            }
            return false;
        }
    }

    /** Membaca salinan tersimpan; null bila hilang/rusak (pemanggil memakai avatar bawaan). */
    public static BufferedImage readStored(Path dest) {
        try {
            if (dest == null || !Files.isRegularFile(dest)) {
                return null;
            }
            BufferedImage img = ImageIO.read(dest.toFile());
            return img != null && img.getWidth() > 0 ? img : null;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }
}

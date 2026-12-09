package ui;

import utils.AssetLoader;
import utils.AssetLoader.Category;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * Latar luar angkasa: gambar background (bila ada) yang bergeser pelan + bintang bergulir.
 * Jika gambar tidak ditemukan, otomatis memakai gradien Java2D sehingga tidak pernah crash.
 */
public class SpaceBackground {

    private static final int STAR_COUNT = 130;

    private final float[] sx = new float[STAR_COUNT];
    private final float[] sy = new float[STAR_COUNT];
    private final float[] speed = new float[STAR_COUNT];
    private final float[] size = new float[STAR_COUNT];

    private String imageName;
    private final double dim;
    private double time;
    private double speedScale = 1.0;

    public SpaceBackground(String imageName, double dim) {
        this.imageName = imageName;
        this.dim = dim;
        Random r = new Random(42);
        for (int i = 0; i < STAR_COUNT; i++) {
            sx[i] = r.nextFloat() * 1280;
            sy[i] = r.nextFloat() * 720;
            speed[i] = 12 + r.nextFloat() * 50;
            size[i] = 1 + r.nextFloat() * 1.8f;
        }
    }

    /** Pengali kecepatan bintang (pertempuran memakai nilai besar agar terasa melaju). */
    public void setSpeedScale(double scale) {
        this.speedScale = scale;
    }

    public void setImage(String imageName) {
        this.imageName = imageName;
    }

    public void update(double dt) {
        time += dt;
        for (int i = 0; i < STAR_COUNT; i++) {
            sy[i] += speed[i] * speedScale * dt;
            if (sy[i] > 720) {
                sy[i] -= 720;
                sx[i] = (sx[i] * 7919 + 13) % 1280;
            }
        }
    }

    public void render(Graphics2D g, int w, int h) {
        BufferedImage img = imageName == null ? null
                : AssetLoader.getCover(Category.BACKGROUNDS, imageName, (int) (w * 1.08), (int) (h * 1.08));
        if (img != null) {
            double ex = img.getWidth() - w;
            double ey = img.getHeight() - h;
            int ox = (int) (-ex / 2 + Math.sin(time * 0.10) * ex / 2);
            int oy = (int) (-ey / 2 + Math.cos(time * 0.07) * ey / 2);
            g.drawImage(img, ox, oy, null);
        } else {
            g.setPaint(new GradientPaint(0, 0, new Color(4, 8, 28), 0, h, new Color(10, 22, 60)));
            g.fillRect(0, 0, w, h);
        }

        g.setColor(new Color(2, 5, 18, (int) (dim * 255)));
        g.fillRect(0, 0, w, h);
        g.setPaint(new GradientPaint(0, 0, new Color(0, 0, 0, 120), 0, 140, new Color(0, 0, 0, 0)));
        g.fillRect(0, 0, w, 140);
        g.setPaint(new GradientPaint(0, h - 160, new Color(0, 0, 0, 0), 0, h, new Color(0, 0, 0, 170)));
        g.fillRect(0, h - 160, w, 160);

        for (int i = 0; i < STAR_COUNT; i++) {
            int a = 70 + (int) (speed[i] * 2.2);
            g.setColor(new Color(170, 215, 255, Math.min(220, a)));
            g.fillRect((int) sx[i], (int) sy[i], Math.round(size[i]), Math.round(size[i]));
        }
    }
}

package objects;

import utils.AssetLoader;
import utils.AssetLoader.Category;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.image.BufferedImage;

/** Ledakan beranimasi memakai frame explosion_01..06; bila aset tidak ada, memakai bola api Java2D. */
public class Explosion extends GameObject {

    private static final int FRAME_COUNT = 6;

    private final int frames;
    private final double frameTime;
    private final int size;
    private double age;

    /** @param size diameter tampilan (dibulatkan ke kelipatan 16 agar cache gambar tidak membengkak) */
    public Explosion(double x, double y, double size, int frames, double frameTime) {
        super(x, y, size, size);
        this.size = Math.max(16, (int) (Math.round(size / 16.0) * 16));
        this.frames = Math.max(1, Math.min(FRAME_COUNT, frames));
        this.frameTime = frameTime;
    }

    public Explosion(double x, double y, double size) {
        this(x, y, size, FRAME_COUNT, 0.07);
    }

    @Override
    public void update(double dt) {
        age += dt;
        if (age >= frames * frameTime) {
            active = false;
        }
    }

    @Override
    public void render(Graphics2D g) {
        int idx = Math.min(frames - 1, (int) (age / frameTime));
        BufferedImage img = AssetLoader.getFit(Category.EFFECTS, String.format("explosion_%02d", idx + 1), size, size);
        if (img != null) {
            g.drawImage(img, (int) (x - img.getWidth() / 2.0), (int) (y - img.getHeight() / 2.0), null);
            return;
        }
        double t = Math.min(1, age / (frames * frameTime));
        double r = size / 2.0 * (0.4 + 0.6 * t);
        float a = (float) (1 - t);
        g.setPaint(new RadialGradientPaint((float) x, (float) y, (float) Math.max(2, r),
                new float[]{0f, 0.5f, 1f},
                new Color[]{new Color(1f, 1f, 0.8f, a), new Color(1f, 0.5f, 0.1f, a * 0.8f), new Color(0.8f, 0.1f, 0f, 0f)}));
        g.fillOval((int) (x - r), (int) (y - r), (int) (r * 2), (int) (r * 2));
    }
}

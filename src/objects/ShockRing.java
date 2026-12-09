package objects;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;

/** Gelombang kejut melebar (ledakan bom, Ultimate, kemunculan boss). Murni visual. */
public class ShockRing extends GameObject {

    private final double maxRadius;
    private final double duration;
    private final Color color;
    private final boolean filled;
    private double age;

    public ShockRing(double x, double y, double maxRadius, double duration, Color color, boolean filled) {
        super(x, y, maxRadius, maxRadius);
        this.maxRadius = maxRadius;
        this.duration = duration;
        this.color = color;
        this.filled = filled;
    }

    @Override
    public void update(double dt) {
        age += dt;
        if (age >= duration) {
            active = false;
        }
    }

    public double getCurrentRadius() {
        double t = Math.min(1, age / duration);
        return maxRadius * (1 - Math.pow(1 - t, 3));
    }

    @Override
    public void render(Graphics2D g) {
        double t = Math.min(1, age / duration);
        double r = getCurrentRadius();
        int a = (int) (255 * (1 - t));
        if (filled) {
            g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), (int) (a * 0.18)));
            g.fillOval((int) (x - r), (int) (y - r), (int) (r * 2), (int) (r * 2));
        }
        g.setStroke(new BasicStroke((float) (10 * (1 - t) + 2)));
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.max(0, a)));
        g.drawOval((int) (x - r), (int) (y - r), (int) (r * 2), (int) (r * 2));
        g.setStroke(new BasicStroke(1f));
    }
}

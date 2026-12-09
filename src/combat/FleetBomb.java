package combat;

import objects.GameObject;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Bom Area Bombardment milik Squadron Support: meluncur melengkung ke titik sasaran, lalu meledak dan
 * memberi damage ke SEMUA musuh di dalam radius (lihat {@link FleetCombat#detonate}). Selama terbang
 * digambar lingkaran penanda radius ledakan di titik sasaran, sehingga pemain bisa melihat area yang akan terkena.
 */
public final class FleetBomb extends GameObject {

    private final FleetCombat owner;
    private final fleet.FleetShip source;
    private final double sx;
    private final double sy;
    private final double tx;
    private final double ty;
    private final double flight;
    private final int damage;
    private final double blastRadius;
    private final double armorPierce;
    private double age;
    private boolean exploded;

    public FleetBomb(FleetCombat owner, fleet.FleetShip source, double sx, double sy, double tx, double ty,
                     double flight, int damage, double blastRadius, double armorPierce) {
        super(sx, sy, 20, 20);
        this.owner = owner;
        this.source = source;
        this.sx = sx;
        this.sy = sy;
        this.tx = tx;
        this.ty = ty;
        this.flight = Math.max(0.05, flight);
        this.damage = damage;
        this.blastRadius = blastRadius;
        this.armorPierce = armorPierce;
    }

    public double getTargetX() { return tx; }
    public double getTargetY() { return ty; }
    public double getBlastRadius() { return blastRadius; }
    public boolean hasExploded() { return exploded; }

    @Override
    public void update(double dt) {
        if (!active) {
            return;
        }
        age += dt;
        double t = Math.min(1, age / flight);
        x = sx + (tx - sx) * t;
        y = sy + (ty - sy) * t - Math.sin(Math.PI * t) * 36;   // lengkung peluncuran
        if (t >= 1) {
            exploded = true;
            active = false;
            owner.detonate(source, tx, ty, blastRadius, damage, armorPierce);
        }
    }

    @Override
    public void render(Graphics2D g) {
        if (!active) {
            return;
        }
        double t = Math.min(1, age / flight);
        // penanda sasaran: radius ledakan yang akan terkena
        int a = (int) (60 + 90 * t);
        g.setColor(new Color(255, 200, 80, (int) (a * 0.25)));
        g.fillOval((int) (tx - blastRadius), (int) (ty - blastRadius), (int) (blastRadius * 2), (int) (blastRadius * 2));
        g.setColor(new Color(255, 200, 80, a));
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{6f, 6f}, (float) (age * 40)));
        g.drawOval((int) (tx - blastRadius), (int) (ty - blastRadius), (int) (blastRadius * 2), (int) (blastRadius * 2));
        g.setStroke(new BasicStroke(1f));
        // bom: bola menyala dengan ekor
        g.setColor(new Color(255, 170, 60, 90));
        g.fillOval((int) x - 11, (int) y - 11, 22, 22);
        g.setColor(new Color(255, 235, 150));
        g.fillOval((int) x - 6, (int) y - 6, 12, 12);
        g.setColor(new Color(60, 40, 20));
        g.drawOval((int) x - 6, (int) y - 6, 12, 12);
    }
}

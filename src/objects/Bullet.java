package objects;

import combat.Projectile;
import utils.AssetLoader;
import utils.AssetLoader.Category;
import utils.GameConfig;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/** Peluru hidup (instance dari spec {@link Projectile}). Bom meledak sendiri setelah sumbu habis. */
public class Bullet extends GameObject {

    private static final double MARGIN = 80;

    private final Projectile spec;
    private final int damage;
    private final double angle;
    private int pierceLeft;
    private double fuse;
    private double blastRadius;
    private double age;
    private boolean detonated;
    private boolean detonationHandled;
    private double armorPierce;
    private fleet.FleetShip source;   // kapal armada penembak (null = pemain/musuh)
    private final List<GameObject> alreadyHit = new ArrayList<>(4);

    /** @param angle arah gerak dalam radian (0 = kanan, PI/2 = bawah, -PI/2 = atas) */
    public Bullet(Projectile spec, double x, double y, double angle, double speed, int damage) {
        super(x, y, spec.getWidth(), spec.getHeight());
        this.spec = spec;
        this.damage = damage;
        this.angle = angle;
        this.vx = Math.cos(angle) * speed;
        this.vy = Math.sin(angle) * speed;
        this.pierceLeft = spec.getPierce();
        this.radius = Math.max(4, Math.min(width, height) * (spec.getShape() == Projectile.Shape.SPRITE ? 0.45 : 0.5));
        if (spec.getPierce() > 0) {
            this.radius = Math.max(this.radius, width * 0.5);   // plasma lebih lebar
        }
    }

    public void setArmorPierce(double p) { armorPierce = Math.max(0, Math.min(0.9, p)); }
    public double getArmorPierce() { return armorPierce; }

    /** Bom: sumbu (detik) dan radius ledakan. */
    /** Menandai kapal armada penembak agar damage-nya dihitung sebagai kontribusi (EXP). */
    public Bullet withSource(fleet.FleetShip ship) {
        this.source = ship;
        return this;
    }

    public fleet.FleetShip getSource() { return source; }

    /** Mengganti jumlah target tambahan yang bisa ditembus (upgrade senjata Bomber). */
    public Bullet setPierce(int p) {
        this.pierceLeft = Math.max(0, p);
        return this;
    }

    public Bullet withFuse(double seconds, double blastRadius) {
        this.fuse = seconds;
        this.blastRadius = blastRadius;
        return this;
    }

    @Override
    public void update(double dt) {
        age += dt;
        move(dt);
        if (spec.getShape() == Projectile.Shape.BOMB && fuse > 0 && age >= fuse && !detonated) {
            detonated = true;
            active = false;
        }
        if (x < -MARGIN || x > GameConfig.WIDTH + MARGIN || y < -MARGIN - 40 || y > GameConfig.HEIGHT + MARGIN) {
            active = false;
        }
    }

    /**
     * Mencatat tabrakan dengan target. Mengembalikan false bila target ini sudah pernah terkena
     * (peluru tembus tidak boleh memberi damage dua kali ke target yang sama).
     */
    public boolean registerHit(GameObject target) {
        for (GameObject t : alreadyHit) {
            if (t == target) {
                return false;
            }
        }
        alreadyHit.add(target);
        if (pierceLeft > 0) {
            pierceLeft--;
        } else {
            active = false;
        }
        return true;
    }

    @Override
    public void render(Graphics2D g) {
        switch (spec.getShape()) {
            case ORB -> drawOrb(g);
            case BOMB -> drawBomb(g);
            default -> drawSprite(g);
        }
    }

    private void drawSprite(Graphics2D g) {
        BufferedImage img = AssetLoader.getFit(Category.WEAPONS, spec.getSprite(), (int) width, (int) height);
        AffineTransform old = g.getTransform();
        g.translate(x, y);
        g.rotate(angle + Math.PI / 2);
        if (img != null) {
            g.drawImage(img, -img.getWidth() / 2, -img.getHeight() / 2, null);
        } else {
            Color c = spec.getGlow();
            g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 110));
            g.fillRoundRect((int) (-width / 2 - 2), (int) (-height / 2 - 2), (int) width + 4, (int) height + 4, 12, 12);
            g.setColor(Color.WHITE);
            g.fillRoundRect((int) (-width / 4), (int) (-height / 2), (int) (width / 2), (int) height, 8, 8);
        }
        g.setTransform(old);
    }

    private void drawOrb(Graphics2D g) {
        double r = width / 2;
        Color c = spec.getGlow();
        g.setPaint(new RadialGradientPaint((float) x, (float) y, (float) (r * 1.9),
                new float[]{0f, 0.35f, 1f},
                new Color[]{new Color(255, 255, 255, 255), new Color(c.getRed(), c.getGreen(), c.getBlue(), 230),
                        new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)}));
        g.fillOval((int) (x - r * 1.9), (int) (y - r * 1.9), (int) (r * 3.8), (int) (r * 3.8));
    }

    private void drawBomb(Graphics2D g) {
        // lingkaran peringatan area ledakan (berdenyut makin cepat)
        double t = fuse > 0 ? Math.min(1, age / fuse) : 0;
        double pulse = 0.5 + 0.5 * Math.sin(age * (8 + 18 * t));
        g.setColor(new Color(255, 80, 60, (int) (35 + 60 * pulse)));
        g.fillOval((int) (x - blastRadius), (int) (y - blastRadius), (int) (blastRadius * 2), (int) (blastRadius * 2));
        g.setColor(new Color(255, 120, 70, (int) (120 + 110 * pulse)));
        g.setStroke(new java.awt.BasicStroke(2f));
        g.drawOval((int) (x - blastRadius), (int) (y - blastRadius), (int) (blastRadius * 2), (int) (blastRadius * 2));
        g.setStroke(new java.awt.BasicStroke(1f));
        // badan bom
        g.setColor(new Color(40, 30, 30));
        g.fillOval((int) (x - 11), (int) (y - 11), 22, 22);
        g.setColor(new Color(255, (int) (120 + 100 * pulse), 50));
        g.fillOval((int) (x - 6), (int) (y - 6), 12, 12);
    }

    public Projectile getSpec() { return spec; }
    public Projectile.Owner getOwner() { return spec.getOwner(); }
    public int getDamage() { return damage; }
    /** Meledakkan bom sekarang (mis. menyentuh pemain). */
    public void detonateNow() {
        detonated = true;
        active = false;
    }

    /** true tepat satu kali setelah bom meledak - dipakai dunia untuk membuat ledakan. */
    public boolean consumeDetonation() {
        if (detonated && !detonationHandled) {
            detonationHandled = true;
            return true;
        }
        return false;
    }

    public boolean isDetonated() { return detonated; }
    public double getBlastRadius() { return blastRadius; }
    public boolean isBomb() { return spec.getShape() == Projectile.Shape.BOMB; }
    public double getAngle() { return angle; }
}

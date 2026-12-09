package objects;

import combat.Projectile;
import game.Difficulty;
import ui.Theme;
import utils.AssetLoader;
import utils.AssetLoader.Category;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Elite Guardian: tank elit. Bergerak pelan membentuk angka 8 di atas layar.
 * Setiap 7 detik ia mengaktifkan perisai energi (KEBAL selama 2.2 detik) dan menyemburkan peluru spiral
 * ke segala arah; di luar fase perisai ia menembakkan tiga peluru terbidik. Armor tinggi memaksa pemain
 * memakai senjata yang lebih kuat.
 */
public class EliteGuardian extends Enemy {

    private static final double SHIELD_PERIOD = 7.0;
    private static final double SHIELD_DURATION = 2.2;

    private final double centerX;
    private boolean shielded;
    private double cycleTime;
    private double spin;
    private double spiralTimer;
    private boolean entered;

    public EliteGuardian(double x, double y, Difficulty d, int wave) {
        super(EnemyType.ELITE_GUARDIAN, x, y, d, wave);
        this.centerX = x;
        this.vy = 75 * speedMul;
        this.fireTimer = 1.5;
    }

    @Override
    protected void updateMovement(double dt) {
        if (!entered) {
            y += vy * dt;
            if (y >= 170) {
                entered = true;
                cycleTime = 3.0;   // perisai pertama muncul agak cepat setelah masuk
            }
            return;
        }
        double t = age * 0.55;
        x = Math.max(120, Math.min(1160, centerX + Math.sin(t) * 300));
        y = 170 + Math.sin(t * 2) * 34;
    }

    @Override
    protected void updateAttack(double dt) {
        if (!entered) {
            return;
        }
        cycleTime += dt;
        double phase = cycleTime % SHIELD_PERIOD;
        shielded = phase > SHIELD_PERIOD - SHIELD_DURATION;

        if (shielded) {
            spiralTimer -= dt;
            if (spiralTimer <= 0) {
                spiralTimer = 0.17;
                spin += 0.55;
                for (int k = 0; k < 2; k++) {
                    fire(Projectile.ENEMY_PURPLE, x, y + 20, spin + k * Math.PI, 250, bulletDamage);
                }
            }
        } else {
            fireTimer -= dt;
            if (fireTimer <= 0) {
                double a = aimAngleToPlayer();
                for (int i = -1; i <= 1; i++) {
                    fire(Projectile.ENEMY_RED, x, y + 50, a + Math.toRadians(i * 12), 330, bulletDamage);
                }
                fireTimer = 1.7;
            }
        }
    }

    @Override
    public boolean isTargetable() {
        return super.isTargetable() && !shielded;
    }

    @Override
    protected void renderOverlay(Graphics2D g) {
        if (!shielded) {
            return;
        }
        int s = 210;
        BufferedImage img = AssetLoader.getFit(Category.EFFECTS, "shield_sphere", s, s);
        Theme.setAlpha(g, (float) (0.55 + 0.2 * Math.sin(age * 10)));
        if (img != null) {
            g.drawImage(img, (int) (x - img.getWidth() / 2.0), (int) (y - img.getHeight() / 2.0), null);
        } else {
            g.setColor(new Color(160, 110, 255, 120));
            g.fillOval((int) (x - 100), (int) (y - 100), 200, 200);
        }
        Theme.resetAlpha(g);
    }

    @Override
    public String getBehaviorState() {
        return shielded ? "SHIELDED" : (entered ? "ATTACK" : "ENTER");
    }
}

package objects;

import combat.Projectile;
import game.Difficulty;

/**
 * Heavy Cruiser: lambat, berarmor, dan bertahan di zona atas layar sambil berpatroli ke kiri-kanan.
 * Menembakkan kipas 5 peluru; setiap siklus ketiga ditambah dua tembakan terbidik yang lebih kuat.
 * Mundur setelah 50 detik agar wave tidak macet.
 */
public class HeavyCruiser extends Enemy {

    private double dir = 1;
    private int cycle;

    public HeavyCruiser(double x, double y, Difficulty d, int wave) {
        super(EnemyType.HEAVY_CRUISER, x, y, d, wave);
        this.vy = 62 * speedMul;
        this.dir = x < 640 ? 1 : -1;
        this.fireTimer = 1.6;
    }

    @Override
    protected void updateMovement(double dt) {
        if (y < 140) {
            vy = 62 * speedMul;
        } else {
            vy = (140 + Math.sin(age * 0.8) * 22 - y) * 1.5;
            vx = dir * 48 * speedMul;
            if (x > 1120) {
                dir = -1;
            } else if (x < 160) {
                dir = 1;
            }
        }
        move(dt);
    }

    @Override
    protected void updateAttack(double dt) {
        if (y < 40) {
            return;
        }
        fireTimer -= dt;
        if (fireTimer > 0) {
            return;
        }
        fireTimer = 2.6;
        cycle++;
        for (int i = -2; i <= 2; i++) {
            fire(Projectile.ENEMY_RED, x + i * 14, y + 55, Math.PI / 2 + Math.toRadians(i * 15), 250, bulletDamage);
        }
        if (cycle % 3 == 0) {
            double a = aimAngleToPlayer();
            fire(Projectile.ENEMY_ORB, x - 42, y + 40, a, 300, (int) Math.round(bulletDamage * 1.3));
            fire(Projectile.ENEMY_ORB, x + 42, y + 40, a, 300, (int) Math.round(bulletDamage * 1.3));
        }
    }

    @Override
    public String getBehaviorState() {
        return enraged ? "ENRAGED" : "PATROL";
    }
}

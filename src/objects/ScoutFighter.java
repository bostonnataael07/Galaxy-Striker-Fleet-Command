package objects;

import combat.Projectile;
import game.Difficulty;
import utils.GameConfig;

/**
 * Scout Fighter: musuh dasar. Meluncur turun sambil meliuk (gelombang sinus) dan menembakkan
 * satu peluru lurus ke bawah. Lemah, mudah dikenali, berbahaya hanya bila datang bergerombol.
 */
public class ScoutFighter extends Enemy {

    private double baseX;
    private final double phase;
    private final double holdY;
    private double holdStart = -1;

    public ScoutFighter(double x, double y, Difficulty d, int wave) {
        super(EnemyType.SCOUT_FIGHTER, x, y, d, wave);
        this.baseX = x;
        this.phase = (x * 0.013) % (Math.PI * 2);
        this.vy = type.getSpeed() * speedMul;
        this.fireTimer = 0.9 + (x % 7) * 0.12;
        this.holdY = 120 + (Math.abs(x * 7.3) % 170);
    }

    @Override
    protected void updateMovement(double dt) {
        if (holdStart < 0) {
            // turun masuk arena sampai ketinggian patroli
            y += vy * dt;
            x = Math.max(30, Math.min(GameConfig.WIDTH - 30, baseX + Math.sin(age * 2.1 + phase) * 85));
            if (y >= holdY) {
                holdStart = age;
            }
        } else {
            // patroli di dalam arena: menyapu horizontal dan naik-turun pelan (tidak pernah keluar layar)
            double t = age - holdStart;
            y = holdY + 90 * (1 - Math.cos(t * 0.55));
            x = Math.max(30, Math.min(GameConfig.WIDTH - 30, baseX + Math.sin(age * 1.3 + phase) * 240));
        }
    }

    @Override
    protected void updateAttack(double dt) {
        fireTimer -= dt;
        if (fireTimer <= 0 && y > 20 && y < GameConfig.HEIGHT - 200) {
            fire(Projectile.ENEMY_RED, x, y + 28, Math.PI / 2, 290, bulletDamage);
            fireTimer = 1.7 + world.getRng().nextDouble() * 0.8;
        }
    }
}

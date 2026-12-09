package objects;

import combat.Projectile;
import game.Difficulty;
import utils.GameConfig;

/**
 * Interceptor: cepat dan agresif. Tiga tahap: APPROACH (menukik masuk), STRAFE (mengejar posisi X pemain
 * sambil menembak dua peluru beruntun), lalu DIVE (menabrak lurus ke bawah dan keluar layar).
 */
public class Interceptor extends Enemy {

    private enum Phase { APPROACH, STRAFE, DIVE, RECOVER }

    private Phase phase = Phase.APPROACH;
    private double phaseTime;
    private int burstLeft;
    private double burstTimer;

    public Interceptor(double x, double y, Difficulty d, int wave) {
        super(EnemyType.INTERCEPTOR, x, y, d, wave);
        this.vy = 300 * speedMul;
        this.fireTimer = 1.0;
    }

    @Override
    protected void updateMovement(double dt) {
        phaseTime += dt;
        double sm = speedMul;
        switch (phase) {
            case APPROACH -> {
                vx *= Math.max(0, 1 - dt * 4);
                if (y >= 150) {
                    phase = Phase.STRAFE;
                    phaseTime = 0;
                }
            }
            case STRAFE -> {
                double px = world != null ? world.getPlayer().getX() : x;
                double desired = Math.max(-320 * sm, Math.min(320 * sm, (px - x) * 3.2));
                vx += (desired - vx) * Math.min(1, dt * 3.5);
                vy = Math.sin(age * 2.2) * 28;
                if (phaseTime > 6.0) {
                    phase = Phase.DIVE;
                    phaseTime = 0;
                    double px2 = world != null ? world.getPlayer().getX() : x;
                    vx = Math.max(-260, Math.min(260, (px2 - x) * 0.7));
                    vy = 430 * sm;
                }
            }
            case DIVE -> {
                // lurus ke bawah dengan kecepatan tinggi, lalu menarik naik sebelum keluar arena
                if (y >= GameConfig.HEIGHT - 190) {
                    phase = Phase.RECOVER;
                    phaseTime = 0;
                }
            }
            case RECOVER -> {
                vx *= Math.max(0, 1 - dt * 2);
                vy = -380 * sm;
                if (y <= 170) {
                    phase = Phase.STRAFE;
                    phaseTime = 0;
                    vy = 0;
                    fireTimer = 1.0;
                }
            }
        }
        move(dt);
    }

    @Override
    protected void updateAttack(double dt) {
        if (phase != Phase.STRAFE) {
            return;
        }
        if (burstLeft > 0) {
            burstTimer -= dt;
            if (burstTimer <= 0) {
                fire(Projectile.ENEMY_RED, x, y + 28, Math.PI / 2, 390, bulletDamage);
                burstLeft--;
                burstTimer = 0.12;
            }
            return;
        }
        fireTimer -= dt;
        if (fireTimer <= 0) {
            burstLeft = 2;
            burstTimer = 0;
            fireTimer = 2.0 + world.getRng().nextDouble() * 0.6;
        }
    }

    @Override
    public String getBehaviorState() {
        return phase.name();
    }
}

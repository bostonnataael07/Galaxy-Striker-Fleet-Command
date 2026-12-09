package objects;

import combat.Projectile;
import game.Difficulty;
import utils.GameConfig;

import java.util.Random;

/**
 * Phantom: makhluk siluman. Siklus VISIBLE -> FADING -> CLOAKED -> APPEAR.
 * Saat transparan ia KEBAL dan tidak bisa menabrak; ia berteleportasi ke dekat pemain lalu
 * menembakkan tiga peluru terbidik. Pemain harus menembak ketika ia terlihat.
 */
public class Phantom extends Enemy {

    private enum Phase { VISIBLE, FADING, CLOAKED, APPEAR }

    private Phase phase = Phase.VISIBLE;
    private double phaseTime;
    private int burstLeft;
    private double burstTimer;
    private double alpha = 1;

    public Phantom(double x, double y, Difficulty d, int wave) {
        super(EnemyType.PHANTOM, x, y, d, wave);
        this.vy = 150;
        this.fireTimer = 1.4;
    }

    @Override
    protected void updateMovement(double dt) {
        phaseTime += dt;
        Random rng = world != null ? world.getRng() : new Random(1);
        double px = world != null ? world.getPlayer().getX() : x;
        switch (phase) {
            case VISIBLE -> {
                alpha = Math.min(1, alpha + dt * 4);
                if (y < 150) {
                    vy = 150;
                } else {
                    vy = (170 + Math.sin(age * 1.3) * 25 - y) * 2;
                }
                vx += (Math.max(-140, Math.min(140, (px - x) * 1.0)) - vx) * Math.min(1, dt * 3);
                if (phaseTime > 3.4 && y > 120) {
                    phase = Phase.FADING;
                    phaseTime = 0;
                }
            }
            case FADING -> {
                alpha = Math.max(0.1, 1 - phaseTime / 0.5);
                if (phaseTime >= 0.5) {
                    phase = Phase.CLOAKED;
                    phaseTime = 0;
                }
            }
            case CLOAKED -> {
                alpha = 0.1;
                vx = 0;
                vy = 0;
                if (phaseTime >= 1.4) {
                    // teleportasi ke dekat pemain, di bagian atas layar
                    x = Math.max(70, Math.min(GameConfig.WIDTH - 70, px + (rng.nextDouble() - 0.5) * 480));
                    y = 110 + rng.nextDouble() * 200;
                    phase = Phase.APPEAR;
                    phaseTime = 0;
                    burstLeft = 3;
                    burstTimer = 0.25;
                }
            }
            case APPEAR -> {
                alpha = Math.min(1, phaseTime / 0.3 + 0.1);
                vx = 0;
                vy = 0;
                if (phaseTime >= 0.9) {
                    phase = Phase.VISIBLE;
                    phaseTime = 0;
                    fireTimer = 2.4;
                }
            }
        }
        move(dt);
        x = Math.max(40, Math.min(GameConfig.WIDTH - 40, x));
    }

    @Override
    protected void updateAttack(double dt) {
        if (phase == Phase.APPEAR && burstLeft > 0) {
            burstTimer -= dt;
            if (burstTimer <= 0) {
                fire(Projectile.ENEMY_PURPLE, x, y + 30, aimAngleToPlayer(), 430, bulletDamage);
                burstLeft--;
                burstTimer = 0.14;
            }
        } else if (phase == Phase.VISIBLE && y > 100) {
            fireTimer -= dt;
            if (fireTimer <= 0) {
                fire(Projectile.ENEMY_PURPLE, x, y + 30, aimAngleToPlayer(), 380, bulletDamage);
                fireTimer = 2.4;
            }
        }
    }

    @Override
    public boolean isTargetable() {
        return super.isTargetable() && (phase == Phase.VISIBLE || phase == Phase.APPEAR);
    }

    @Override
    protected float renderAlpha() {
        return (float) alpha;
    }

    @Override
    public String getBehaviorState() {
        return phase.name();
    }
}

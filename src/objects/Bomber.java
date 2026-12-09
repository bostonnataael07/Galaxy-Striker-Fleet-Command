package objects;

import combat.Projectile;
import game.Difficulty;
import utils.GameConfig;

/**
 * Bomber: terbang melintasi layar dari satu sisi ke sisi lain dan menjatuhkan bom berfuse.
 * Bom meledak sendiri setelah sumbu habis dengan area ledakan (diberi peringatan lingkaran merah),
 * sehingga pemain harus MENJAUH dari area, bukan sekadar menghindari peluru.
 */
public class Bomber extends Enemy {

    private static final double FUSE = 1.25;
    private static final double BLAST_RADIUS = 88;

    private double dir;
    private double rowDir = 1;

    /** Posisi x di bawah tengah layar = masuk dari kiri, selain itu dari kanan (x diabaikan, hanya dipakai sebagai sisi). */
    public Bomber(double x, double y, Difficulty d, int wave) {
        super(EnemyType.BOMBER, x < GameConfig.WIDTH / 2.0 ? -70 : GameConfig.WIDTH + 70, y, d, wave);
        this.dir = x < GameConfig.WIDTH / 2.0 ? 1 : -1;
        this.vx = dir * type.getSpeed() * speedMul;
        this.vy = 14;
        this.fireTimer = 1.0;
    }

    @Override
    protected void updateMovement(double dt) {
        move(dt);
        if (!entered) {
            return;
        }
        vy = 0;   // setelah masuk, hanya berpindah baris di tepi arena (tidak hanyut turun)
        y = Math.max(90, Math.min(330, y));
        // sampai tepi arena: balik arah dan geser baris (naik-turun antara y=90..330), tidak pernah keluar
        if ((dir > 0 && x >= GameConfig.WIDTH - 60) || (dir < 0 && x <= 60)) {
            dir = -dir;
            vx = dir * type.getSpeed() * speedMul;
            y += 55 * rowDir;
            if (y > 330) rowDir = -1;
            if (y < 100) rowDir = 1;
        }
    }

    @Override
    protected void updateAttack(double dt) {
        if (x < 60 || x > GameConfig.WIDTH - 60) {
            return;
        }
        fireTimer -= dt;
        if (fireTimer <= 0) {
            world.spawnBomb(x, y + 34, vx * 0.25, 150, bulletDamage, FUSE, BLAST_RADIUS);
            fireTimer = 1.9;
        }
    }

    @Override
    public boolean isTargetable() {
        return active && hp > 0 && y > 8 && x > -60 && x < GameConfig.WIDTH + 60;
    }
}

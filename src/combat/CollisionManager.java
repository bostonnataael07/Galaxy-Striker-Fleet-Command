package combat;

import objects.Bullet;
import objects.Enemy;
import objects.PowerUp;
import objects.Player;

import java.util.List;

/**
 * Seluruh aturan tabrakan pertempuran (lingkaran vs lingkaran):
 * peluru pemain/armada -> musuh, peluru musuh -> pemain, badan musuh -> pemain, item -> pemain.
 * Hasil tabrakan dieksekusi lewat BattleWorld agar efek, skor, dan loot tertangani satu tempat.
 */
public class CollisionManager {

    private static final int RAM_DAMAGE_TO_ENEMY = 40;
    private static final double PICKUP_EXTRA_RADIUS = 14;

    /** Peluru musuh -> kapal armada. Setiap peluru melukai paling banyak satu kapal, satu kali. */
    private void resolveFleet(BattleWorld world) {
        FleetCombat fc = world.getFleetCombat();
        if (fc == null) {
            return;
        }
        for (Bullet b : world.getBullets()) {
            if (b.isActive() && b.getOwner() == Projectile.Owner.ENEMY) {
                fc.enemyBulletHit(b);
            }
        }
    }

    public void resolve(BattleWorld world) {
        Player player = world.getPlayer();
        List<Enemy> enemies = world.getEnemies();

        // 1. peluru pemain & armada -> musuh
        for (Bullet b : world.getBullets()) {
            if (!b.isActive() || b.getOwner() == Projectile.Owner.ENEMY) {
                continue;
            }
            for (Enemy e : enemies) {
                if (!b.isActive()) {
                    break;
                }
                if (!e.isTargetable() || Math.abs(e.getY() - b.getY()) > 220) {
                    continue;
                }
                if (b.overlaps(e) && b.registerHit(e)) {
                    world.hitEnemy(e, b);
                }
            }
        }

        if (player.isDead()) {
            resolveFleet(world);
            return;
        }

        // 2. peluru musuh -> pemain (pemain kebal: peluru lewat tanpa terpakai)
        if (!player.isInvulnerable()) {
            for (Bullet b : world.getBullets()) {
                if (!b.isActive() || b.getOwner() != Projectile.Owner.ENEMY || !b.overlaps(player)) {
                    continue;
                }
                if (b.isBomb()) {
                    b.detonateNow();
                    if (b.consumeDetonation()) {
                        world.explodeBomb(b);
                    }
                } else {
                    b.destroy();
                    world.damagePlayer(b.getDamage());
                }
                if (player.isInvulnerable()) {
                    break;
                }
            }
        }

        // 2b. peluru musuh yang tidak mengenai pemain -> kapal armada aktif (peluru yang sudah terpakai dilewati)
        resolveFleet(world);

        // 3. badan musuh menabrak pemain: pemain rugi, musuh ikut rusak
        if (!player.isInvulnerable()) {
            for (Enemy e : enemies) {
                if (e.isTargetable() && e.overlaps(player)) {
                    if (world.damagePlayer(e.getContactDamage())) {
                        if (e.takeDamage(RAM_DAMAGE_TO_ENEMY) > 0 && e.isDead()) {
                            world.killEnemy(e);
                        }
                    }
                    break;
                }
            }
        }

        // 4. ambil item
        for (PowerUp p : world.getPowerUps()) {
            if (p.isActive() && p.overlaps(player, PICKUP_EXTRA_RADIUS)) {
                world.collectPowerUp(p);
            }
        }
    }
}

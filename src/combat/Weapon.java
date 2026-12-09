package combat;

import objects.Bullet;

import java.util.ArrayList;
import java.util.List;

/**
 * Senjata pemain. Setiap tier punya pola tembakan, damage, kecepatan, dan tampilan berbeda.
 * Weapon hanya MEMBUAT peluru; BattleWorld yang memasukkannya ke dunia pertempuran.
 */
public class Weapon {

    private WeaponTier tier;
    private double cooldown;
    private double damageMultiplier = 1.0;   // diisi sistem upgrade senjata (Fase 7)

    public Weapon(WeaponTier tier) {
        this.tier = tier;
    }

    public WeaponTier getTier() { return tier; }

    public void setTier(WeaponTier tier) {
        this.tier = tier;
    }

    public double getDamageMultiplier() { return damageMultiplier; }

    public void setDamageMultiplier(double m) {
        this.damageMultiplier = Math.max(0.1, m);
    }

    public void update(double dt) {
        cooldown = Math.max(0, cooldown - dt);
    }

    public boolean isReady() {
        return cooldown <= 0;
    }

    /**
     * Menembak bila sudah siap.
     * @param effective tier yang dipakai (bisa lebih tinggi dari tier asli saat Weapon Overcharge)
     * @param rateMultiplier pengali kecepatan tembak (1.0 = normal)
     * @return peluru baru, atau list kosong bila masih cooldown
     */
    public List<Bullet> fire(double x, double y, WeaponTier effective, double rateMultiplier) {
        List<Bullet> out = new ArrayList<>(3);
        if (cooldown > 0) {
            return out;
        }
        cooldown = effective.getInterval() / Math.max(0.1, rateMultiplier);
        double up = -Math.PI / 2;
        double speed = effective.getSpeed();
        int dmg = scaled(effective.getDamage());
        switch (effective) {
            case NORMAL -> out.add(new Bullet(Projectile.LASER_1, x, y - 30, up, speed, dmg));
            case DOUBLE -> {
                out.add(new Bullet(Projectile.LASER_2, x - 13, y - 22, up, speed, dmg));
                out.add(new Bullet(Projectile.LASER_2, x + 13, y - 22, up, speed, dmg));
            }
            case TRIPLE -> {
                out.add(new Bullet(Projectile.LASER_3, x, y - 32, up, speed, dmg));
                out.add(new Bullet(Projectile.LASER_3, x - 16, y - 20, up - Math.toRadians(9), speed, dmg));
                out.add(new Bullet(Projectile.LASER_3, x + 16, y - 20, up + Math.toRadians(9), speed, dmg));
            }
            case PLASMA -> {
                out.add(new Bullet(Projectile.PLASMA, x, y - 42, up, speed, dmg));
                out.add(new Bullet(Projectile.LASER_2, x - 24, y - 16, up - Math.toRadians(4), speed + 120, scaled(9)));
                out.add(new Bullet(Projectile.LASER_2, x + 24, y - 16, up + Math.toRadians(4), speed + 120, scaled(9)));
            }
        }
        for (Bullet b : out) {
            b.setArmorPierce(effective.getArmorPierce());
        }
        return out;
    }

    private int scaled(int base) {
        return Math.max(1, (int) Math.round(base * damageMultiplier));
    }
}

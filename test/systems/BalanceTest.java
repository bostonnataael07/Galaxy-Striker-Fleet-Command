package systems;

import combat.WeaponTier;
import game.Difficulty;
import objects.Enemy;
import objects.EnemyType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Balancing enam musuh x empat tier senjata. Nilai sama dengan tabel di docs/BALANCING.md. */
class BalanceTest {

    /** Detik yang dibutuhkan satu tier menghabiskan HP satu musuh (semua peluru utama mengenai). */
    static double ttk(EnemyType type, int wave, Difficulty d, WeaponTier tier) {
        Enemy e = Enemy.create(type, 640, 300, d, wave);
        double perVolley;
        if (tier == WeaponTier.PLASMA) {   // 1 bola plasma utama + 2 peluru samping 9 damage
            perVolley = e.damageAfterArmor(tier.getDamage(), tier.getArmorPierce())
                    + 2 * e.damageAfterArmor(9, 0);
        } else {
            perVolley = e.damageAfterArmor(tier.getDamage(), tier.getArmorPierce()) * tier.getProjectiles();
        }
        assertTrue(perVolley > 0);
        double perSecond = perVolley / tier.getInterval();
        return e.getMaxHp() / perSecond;
    }

    @Test
    void enemiesGetProgressivelyTougherInTheDocumentedOrder() {
        for (int wave : new int[]{1, 8}) {
            double scout = ttk(EnemyType.SCOUT_FIGHTER, wave, Difficulty.EASY, WeaponTier.NORMAL);
            double inter = ttk(EnemyType.INTERCEPTOR, wave, Difficulty.EASY, WeaponTier.NORMAL);
            double heavy = ttk(EnemyType.HEAVY_CRUISER, wave, Difficulty.EASY, WeaponTier.NORMAL);
            double elite = ttk(EnemyType.ELITE_GUARDIAN, wave, Difficulty.EASY, WeaponTier.NORMAL);
            assertTrue(scout < 1.6, "Scout harus mudah: " + scout);
            assertTrue(inter >= scout * 0.8, "Interceptor tidak lebih mudah dari Scout");
            assertTrue(heavy > inter * 5, "Heavy Cruiser jauh lebih tahan: " + heavy + " vs " + inter);
            assertTrue(elite > heavy, "Elite Guardian musuh reguler terkuat");
        }
    }

    @Test
    void normalLaserIsUsefulButWeakAgainstArmoredTargets() {
        assertTrue(ttk(EnemyType.SCOUT_FIGHTER, 1, Difficulty.EASY, WeaponTier.NORMAL) < 2.0);
        double heavyNormal = ttk(EnemyType.HEAVY_CRUISER, 8, Difficulty.EASY, WeaponTier.NORMAL);
        assertTrue(heavyNormal > 8, "Normal Laser terlalu kuat melawan Heavy Cruiser wave 8: " + heavyNormal + " dtk");
        double eliteNormal = ttk(EnemyType.ELITE_GUARDIAN, 8, Difficulty.EASY, WeaponTier.NORMAL);
        assertTrue(eliteNormal > 14, "Normal Laser terlalu kuat melawan Elite Guardian: " + eliteNormal + " dtk");
    }

    @Test
    void everyHigherTierIsRealImprovementAgainstArmor() {
        for (EnemyType t : new EnemyType[]{EnemyType.HEAVY_CRUISER, EnemyType.ELITE_GUARDIAN, EnemyType.BOMBER}) {
            double n = ttk(t, 8, Difficulty.EASY, WeaponTier.NORMAL);
            double d = ttk(t, 8, Difficulty.EASY, WeaponTier.DOUBLE);
            double tr = ttk(t, 8, Difficulty.EASY, WeaponTier.TRIPLE);
            double p = ttk(t, 8, Difficulty.EASY, WeaponTier.PLASMA);
            assertTrue(d < n * 0.75, t + " Double harus >=25% lebih cepat: " + d + " vs " + n);
            assertTrue(tr < d * 0.85, t + " Triple lebih baik dari Double");
            assertTrue(p < tr * 0.95, t + " Plasma lebih baik dari Triple");
        }
    }

    @Test
    void hardIsHarderAndHpGrowsWithWaveWithoutBecomingAbsurd() {
        for (EnemyType t : EnemyType.values()) {
            if (t.isBoss()) continue;
            Enemy easy = Enemy.create(t, 0, 0, Difficulty.EASY, 5);
            Enemy hard = Enemy.create(t, 0, 0, Difficulty.HARD, 5);
            assertTrue(hard.getMaxHp() > easy.getMaxHp());
            Enemy w1 = Enemy.create(t, 0, 0, Difficulty.EASY, 1);
            Enemy w14 = Enemy.create(t, 0, 0, Difficulty.EASY, 14);
            double ratio = w14.getMaxHp() / w1.getMaxHp();
            assertTrue(ratio > 1.5 && ratio < 2.2, t + " rasio HP wave14/wave1 = " + ratio);
        }
    }

    @Test
    void armorHasAFloorSoNoEnemyIsImmune() {
        Enemy elite = Enemy.create(EnemyType.ELITE_GUARDIAN, 640, 300, Difficulty.HARD, 14);
        assertTrue(elite.takeDamage(10) >= 2);
        assertTrue(elite.takeDamage(1) >= 1);
    }
}

package combat;

import game.Difficulty;
import objects.Enemy;
import objects.Player;
import objects.PowerUp;

import java.util.Random;

/**
 * Menentukan drop musuh. Fase 3: power-up pertempuran (repair, shield, ultimate charge, weapon upgrade).
 * Drop resource berating rarity (Common..Legendary) ditambahkan pada Fase 6 di kelas ini.
 */
public class LootManager {

    private int killsSinceUpgrade;

    /** @return power-up yang jatuh, atau null. */
    public PowerUp rollDrop(Enemy e, Difficulty d, Player player, Random rng) {
        killsSinceUpgrade++;
        double chance = Math.min(0.95, e.getType().getLootChance() * d.getLootChanceMultiplier());
        if (rng.nextDouble() >= chance) {
            return null;
        }
        PowerUp.Type type = pickType(player, rng);
        if (type == PowerUp.Type.WEAPON_UP) {
            killsSinceUpgrade = 0;
        }
        return new PowerUp(type, e.getX(), e.getY());
    }

    // Peluang drop per jenis musuh: {scrap%, jumlah scrap, EnergyCore%, RepairModule%, WeaponChip%}.
    // Fase 6: tiap resource dilempar TERPISAH (satu musuh bisa menjatuhkan lebih dari satu jenis), sehingga
    // Energy Core / Repair Module / Weapon Chip bisa dituning sendiri-sendiri dan tidak lagi saling menyingkirkan.
    static double[] table(objects.EnemyType t) {
        return switch (t) {
            case ELITE_GUARDIAN -> new double[]{0.95, 16, 0.45, 0.25, 0.45};
            case HEAVY_CRUISER -> new double[]{0.90, 12, 0.20, 0.35, 0.25};
            case BOMBER -> new double[]{0.70, 9, 0.08, 0.22, 0.08};
            case PHANTOM -> new double[]{0.72, 7, 0.40, 0.10, 0.10};
            case INTERCEPTOR -> new double[]{0.55, 6, 0.14, 0.04, 0.01};
            case SCOUT_FIGHTER -> new double[]{0.45, 4, 0.01, 0.01, 0.0};
            default -> new double[]{1.0, 60, 1.0, 1.0, 1.0};   // boss: ditangani bonus wave/boss
        };
    }

    /** Naik 2,5% per wave (maks +30%): musuh di akhir permainan lebih kaya, mengimbangi biaya yang naik. */
    static double waveFactor(int wave) {
        return 1 + Math.min(0.30, 0.025 * Math.max(0, wave - 1));
    }

    private int sinceEnergy;
    private int sinceRepair;
    private int sinceChip;

    /**
     * Drop resource (terpisah dari power-up pertempuran). Resource LANGSUNG masuk ke ResourceManager sesi
     * saat diambil, sehingga tidak ikut hilang ketika wave berganti. Peluang dipengaruhi tipe musuh, wave dan
     * difficulty, ditambah "pity": makin lama tanpa drop langka, makin besar peluangnya (di-reset begitu jatuh).
     */
    public java.util.List<PowerUp> rollResources(Enemy e, Difficulty d, int wave, Random rng) {
        java.util.List<PowerUp> out = new java.util.ArrayList<>(2);
        double[] t = table(e.getType());
        double mult = d.getLootChanceMultiplier() * waveFactor(wave);
        double x = e.getX();
        double y = e.getY();
        sinceEnergy++;
        sinceRepair++;
        sinceChip++;
        if (rng.nextDouble() < Math.min(0.97, t[0] * Math.min(1.2, mult))) {
            out.add(new PowerUp(PowerUp.Type.RES_SCRAP, x + (rng.nextDouble() - 0.5) * 30, y, (int) t[1]));
        }
        if (rng.nextDouble() < Math.min(0.85, t[2] * mult + pity(sinceEnergy, 14))) {
            out.add(new PowerUp(PowerUp.Type.RES_ENERGY, x + (rng.nextDouble() - 0.5) * 40, y, 1));
            sinceEnergy = 0;
        }
        if (rng.nextDouble() < Math.min(0.85, t[3] * mult + pity(sinceRepair, 16))) {
            out.add(new PowerUp(PowerUp.Type.RES_REPAIR, x + (rng.nextDouble() - 0.5) * 40, y, 1));
            sinceRepair = 0;
        }
        if (rng.nextDouble() < Math.min(0.80, t[4] * mult + pity(sinceChip, 18))) {
            out.add(new PowerUp(PowerUp.Type.RES_CHIP, x + (rng.nextDouble() - 0.5) * 40, y, 1));
            sinceChip = 0;
        }
        return out;
    }

    /** Pity: 0 sampai {@code after} kill, lalu +4% per kill berikutnya. */
    static double pity(int kills, int after) {
        return kills <= after ? 0 : Math.min(0.30, 0.04 * (kills - after));
    }

    /** Versi lama (satu hasil): dipertahankan untuk kompatibilitas alat simulasi. */
    public PowerUp rollResource(Enemy e, Difficulty d, Random rng) {
        java.util.List<PowerUp> l = rollResources(e, d, 1, rng);
        return l.isEmpty() ? null : l.get(l.size() - 1);
    }

    PowerUp.Type pickType(Player player, Random rng) {
        double wRepair = player.getHp() < 50 ? 0.45 : 0.25;
        // shield tidak beregenerasi: peluang pickup Shield naik saat shield habis/rendah
        double wShield = player.getShield() <= 0 ? 0.55 : player.getShield() < Player.MAX_SHIELD * 0.5 ? 0.38 : 0.20;
        double wEnergy = 0.25;
        // peluang upgrade naik seiring kill tanpa upgrade ("pity"), dan nol bila sudah tier tertinggi
        double wWeapon = player.getWeapon().getTier() == WeaponTier.PLASMA ? 0 : 0.15 + Math.min(0.3, killsSinceUpgrade * 0.012);
        double total = wRepair + wShield + wEnergy + wWeapon;
        double r = rng.nextDouble() * total;
        if ((r -= wRepair) < 0) return PowerUp.Type.REPAIR;
        if ((r -= wShield) < 0) return PowerUp.Type.SHIELD;
        if ((r -= wEnergy) < 0) return PowerUp.Type.ENERGY;
        return PowerUp.Type.WEAPON_UP;
    }
}

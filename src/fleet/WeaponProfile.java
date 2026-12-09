package fleet;

import combat.Projectile;
import combat.WeaponTier;

/**
 * Profil senjata nyata sebuah kapal armada: dihitung dari jenis kapal, LEVEL KAPAL (statistik dasar)
 * dan LEVEL SENJATA (upgrade). FleetCombat menembak persis dengan angka-angka ini, dan Fleet Command Center
 * menampilkan angka yang sama (sebelum/sesudah upgrade), sehingga tidak ada angka "hanya tampilan".
 *
 * Level senjata 1..{@link #MAX_LEVEL}. Setiap jenis kapal mengembangkan senjatanya sesuai peran:
 * Wingman = laju tembak dan peluru ganda, Guardian = busur aegis (banyak peluru) + serapan lebih besar,
 * Bomber = damage besar yang menembus armor dan banyak target (garis lurus), Clone = SALINAN senjata pemain
 * (level senjata Clone SELALU sama dengan level senjata pemain, tanpa upgrade sendiri),
 * Squadron = Area Bombardment: bom lontar berdaya ledak area (radius), bukan peluru lurus dan bukan penyembuh.
 */
public final class WeaponProfile {

    public static final int MAX_LEVEL = 5;

    public final ShipType type;
    public final int weaponLevel;
    /** Damage per peluru (sebelum armor musuh). */
    public final int damage;
    /** Jeda antar salvo (detik). */
    public final double interval;
    /** Jumlah peluru per salvo (untuk Clone: jumlah dasar tanpa tier pemain). */
    public final int shots;
    /** Sudut antar peluru dalam salvo (derajat). */
    public final double spreadDeg;
    /** Bagian armor musuh yang diabaikan (0..0.9). */
    public final double armorPierce;
    /** Jumlah target tambahan yang ditembus (hanya peluru ordnance). */
    public final int pierce;
    public final double speed;
    /** Bonus serapan Guardian (pecahan damage pemain). */
    public final double absorbBonus;
    /** Radius ledakan bom (px); 0 untuk senjata peluru biasa. Hanya Squadron (Area Bombardment). */
    public final double blastRadius;
    /** Damage tiap peluru dalam satu salvo (panjang = shots). Untuk kapal biasa semuanya sama dengan damage. */
    private final int[] shotDamages;

    private WeaponProfile(ShipType type, int weaponLevel, int damage, double interval, int shots, double spreadDeg,
                          double armorPierce, int pierce, double speed, double absorbBonus, double blastRadius, int[] shotDamages) {
        this.type = type;
        this.weaponLevel = weaponLevel;
        this.damage = damage;
        this.interval = interval;
        this.shots = shots;
        this.spreadDeg = spreadDeg;
        this.armorPierce = Math.max(0, Math.min(0.9, armorPierce));
        this.pierce = pierce;
        this.speed = speed;
        this.absorbBonus = absorbBonus;
        this.blastRadius = blastRadius;
        if (shotDamages == null) {
            shotDamages = new int[Math.max(1, shots)];
            java.util.Arrays.fill(shotDamages, damage);
        }
        this.shotDamages = shotDamages;
    }

    /** Damage peluru ke-i dalam salvo. */
    public int damageOf(int i) { return shotDamages[Math.max(0, Math.min(shotDamages.length - 1, i))]; }

    /** Total damage satu salvo terhadap satu target (tanpa armor). */
    public int volley() {
        int t = 0;
        for (int d : shotDamages) {
            t += d;
        }
        return t;
    }

    public boolean isBomb() { return blastRadius > 0; }

    public Projectile projectile() {
        return switch (type) {
            case FIGHTER_WINGMAN -> Projectile.FLEET_PULSE;
            case GUARDIAN_SHIP -> Projectile.FLEET_AEGIS;
            case BOMBER_SUPPORT -> Projectile.FLEET_ORDNANCE;
            case CLONE_SHIP -> Projectile.FLEET_MIRROR;
            case SQUADRON_SUPPORT -> Projectile.FLEET_WING;
        };
    }

    /** Jumlah peluru (atau bom) nyata per salvo. */
    public int shotsFor() { return shots; }

    /** Damage per detik kasar (satu target, tanpa armor) untuk perbandingan sebelum/sesudah upgrade. */
    public double dps() {
        return volley() / interval;
    }

    public static WeaponProfile of(FleetShip s) {
        return of(s.getType(), s.getWeaponLevel(), s.getDamage(), s.getSpecialPower(), s.getLevel());
    }

    /** Profil hipotetis pada level senjata tertentu (untuk menampilkan hasil upgrade berikutnya). */
    public static WeaponProfile atLevel(FleetShip s, int weaponLevel) {
        return of(s.getType(), weaponLevel, s.getDamage(), s.getSpecialPower(), s.getLevel());
    }

    /** Pola tembakan salinan: damage tiap peluru per level senjata pemain (1..4). */
    private static WeaponProfile cloneOf(int w, int shipLevel) {
        WeaponTier tier = WeaponTier.values()[Math.max(1, Math.min(WeaponTier.values().length, w)) - 1];
        int d = tier.getDamage();
        int[] dm;
        double spread;
        switch (tier) {
            case NORMAL -> { dm = new int[]{d}; spread = 0; }
            case DOUBLE -> { dm = new int[]{d, d}; spread = 5; }
            case TRIPLE -> { dm = new int[]{d, d, d}; spread = 9; }
            default -> { dm = new int[]{9, d, 9}; spread = 4; }   // PLASMA: tembakan utama di tengah, dua sayap
        }
        // identitas Clone: gema senjata pemain yang sedikit tertinggal; makin tinggi level kapal makin rapat.
        double echo = Math.max(1.10, 1.30 - 0.05 * (shipLevel - 1));
        return new WeaponProfile(ShipType.CLONE_SHIP, w, d, tier.getInterval() * echo, dm.length, spread,
                tier.getArmorPierce(), 0, tier.getSpeed(), 0, 0, dm);
    }

    static WeaponProfile of(ShipType t, int w, int shipDamage, double specialPower, int shipLevel) {
        int l = Math.max(1, Math.min(MAX_LEVEL, w)) - 1;
        switch (t) {
            case FIGHTER_WINGMAN: {
                int dmg = (int) Math.round(shipDamage * (1 + 0.08 * l));
                double iv = 0.30 * Math.pow(0.92, l);
                return new WeaponProfile(t, l + 1, dmg, iv, l >= 4 ? 2 : 1, 3.5, 0.10 + 0.05 * l, 0, 780, 0, 0, null);
            }
            case GUARDIAN_SHIP: {
                int dmg = (int) Math.round(shipDamage * (1 + 0.18 * l));
                double iv = 0.65 * Math.pow(0.93, l);
                int shots = l >= 3 ? 3 : (l >= 2 ? 2 : 1);
                return new WeaponProfile(t, l + 1, dmg, iv, shots, 11, 0.25 + 0.05 * l, 0, 700, 0.03 * l, 0, null);
            }
            case BOMBER_SUPPORT: {
                int dmg = (int) Math.round(shipDamage * (1 + 0.16 * l));
                double iv = 1.5 / Math.sqrt(specialPower) * Math.pow(0.92, l);
                return new WeaponProfile(t, l + 1, dmg, iv, l >= 4 ? 2 : 1, 7, 0.45 + 0.05 * l, l >= 2 ? 4 : 3, 520, 0, 0, null);
            }
            case CLONE_SHIP:
                return cloneOf(w, shipLevel);
            default: {   // SQUADRON_SUPPORT: Area Bombardment
                int dmg = (int) Math.round(shipDamage * (1 + 0.14 * l));
                double iv = 2.6 * Math.pow(0.94, l);
                int bombs = l >= 4 ? 3 : (l >= 2 ? 2 : 1);
                double radius = (78 + 7 * l) * Math.min(1.25, specialPower);
                return new WeaponProfile(t, l + 1, dmg, iv, bombs, 0, 0.10 + 0.04 * l, 0, 0, 0, radius, null);
            }
        }
    }
}

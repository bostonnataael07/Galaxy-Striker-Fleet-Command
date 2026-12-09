package combat;

/** Empat tingkat senjata pemain. Angka di sini menjadi acuan balancing tunggal. */
public enum WeaponTier {

    // label, peluru, damage/peluru, jeda, kecepatan, armor-pierce (bagian armor musuh yang diabaikan)
    NORMAL("Normal Laser", 1, 10, 0.22, 780, 0.00),
    DOUBLE("Double Laser", 2, 12, 0.20, 820, 0.10),
    TRIPLE("Triple Laser", 3, 13, 0.19, 860, 0.20),
    PLASMA("Plasma Cannon", 3, 44, 0.28, 720, 0.60);

    private final String label;
    private final int projectiles;
    private final int damage;
    private final double interval;
    private final double speed;
    private final double armorPierce;

    WeaponTier(String label, int projectiles, int damage, double interval, double speed, double armorPierce) {
        this.armorPierce = armorPierce;
        this.label = label;
        this.projectiles = projectiles;
        this.damage = damage;
        this.interval = interval;
        this.speed = speed;
    }

    public String getLabel() { return label; }
    public int getProjectiles() { return projectiles; }
    /** Damage satu peluru utama. */
    public int getDamage() { return damage; }
    /** Jeda antartembakan (detik). */
    public double getInterval() { return interval; }
    public double getSpeed() { return speed; }
    /** Bagian armor musuh yang diabaikan peluru tier ini (0..1). */
    public double getArmorPierce() { return armorPierce; }

    public WeaponTier next() {
        return this == PLASMA ? PLASMA : values()[ordinal() + 1];
    }

    public WeaponTier previous() {
        return this == NORMAL ? NORMAL : values()[ordinal() - 1];
    }

    /** Total damage satu salvo (tanpa menghitung daya tembus). */
    public int volleyDamage() {
        return switch (this) {
            case NORMAL -> damage;
            case DOUBLE -> damage * 2;
            case TRIPLE -> damage * 3;
            case PLASMA -> damage + 2 * 9;
        };
    }

    /** Damage per detik terhadap satu target. */
    public double dps() {
        return volleyDamage() / interval;
    }
}

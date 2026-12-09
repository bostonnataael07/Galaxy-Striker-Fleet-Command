package objects;

/**
 * Data dasar enam jenis musuh (sebelum dikali pengali difficulty dan wave).
 * Perbedaan musuh BUKAN hanya angka: setiap tipe punya subclass Enemy dengan pola gerak dan serang sendiri.
 */
public enum EnemyType {

    //            nama               sprite             HP   armor kontak peluru speed skor  loot  ukuran tingkat
    SCOUT_FIGHTER("Scout Fighter",  "scout_fighter",   18,  0,   14,   11,   110,  100, 0.10, 58,  1),
    INTERCEPTOR("Interceptor",      "interceptor",     16,  1,   18,   13,   260,  140, 0.12, 66,  2),
    BOMBER("Bomber",                "bomber",          80,  3,   25,   30,  140,  250, 0.25, 112, 3),
    PHANTOM("Phantom",              "phantom",         60,  2,   20,   15,  180,  320, 0.30, 104, 3),
    HEAVY_CRUISER("Heavy Cruiser",  "heavy_cruiser",   190, 5,   28,   14,   55,   400, 0.40, 140, 4),
    ELITE_GUARDIAN("Elite Guardian", "elite_guardian", 300, 6,   36,   16,  70,   700, 0.60, 150, 5),
    // boss (ditangani class Boss; sprite diambil dari kategori BOSSES)
    BOSS_DESTROYER("The Destroyer", "the_destroyer",   2400, 6,  40,   16,  60,  5000, 1.0, 270, 6),
    BOSS_OVERLORD("Galactic Overlord", "galactic_overlord", 4200, 8, 55, 24, 45, 10000, 1.0, 360, 7);

    private final String displayName;
    private final String sprite;
    private final int baseHp;
    private final int armor;
    private final int contactDamage;
    private final int bulletDamage;
    private final double speed;
    private final int score;
    private final double lootChance;
    private final int size;
    private final int threat;

    EnemyType(String displayName, String sprite, int baseHp, int armor, int contactDamage, int bulletDamage,
              double speed, int score, double lootChance, int size, int threat) {
        this.displayName = displayName;
        this.sprite = sprite;
        this.baseHp = baseHp;
        this.armor = armor;
        this.contactDamage = contactDamage;
        this.bulletDamage = bulletDamage;
        this.speed = speed;
        this.score = score;
        this.lootChance = lootChance;
        this.size = size;
        this.threat = threat;
    }

    public String getDisplayName() { return displayName; }
    public String getSprite() { return sprite; }
    public int getBaseHp() { return baseHp; }
    public int getArmor() { return armor; }
    public int getContactDamage() { return contactDamage; }
    public int getBulletDamage() { return bulletDamage; }
    public double getSpeed() { return speed; }
    public int getScore() { return score; }
    public double getLootChance() { return lootChance; }
    public int getSize() { return size; }
    /** Tingkat ancaman 1 (mudah) - 5 (sulit); dipakai sebagai bobot saat menyusun wave. */
    public int getThreat() { return threat; }
    public boolean isBoss() { return this == BOSS_DESTROYER || this == BOSS_OVERLORD; }
    /** Jumlah tipe musuh reguler (tanpa boss). */
    public static int regularCount() { return values().length - 2; }
}

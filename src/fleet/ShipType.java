package fleet;

import systems.ResourceType;

/** Lima jenis kapal pendukung beserta statistik dasar level 1 (satu kapal per jenis). */
public enum ShipType {

    FIGHTER_WINGMAN("fighter_wingman", 60, 1, 11, 0, 0, 0, 0),
    GUARDIAN_SHIP("guardian_ship", 140, 4, 10, 55, 0, 0, 1),
    BOMBER_SUPPORT("bomber_support", 80, 2, 46, 65, 0, 0, 2),
    CLONE_SHIP("clone_ship", 90, 2, 10, 95, 0, 0, 3),
    SQUADRON_SUPPORT("squadron_support", 70, 1, 22, 85, 0, 0, 4);

    private final String sprite;
    private final int baseHp;
    private final int armor;
    private final int damage;
    private final int recruitScrap;
    private final int a;
    private final int b;
    private final int index;

    ShipType(String sprite, int baseHp, int armor, int damage, int recruitScrap, int a, int b, int index) {
        this.sprite = sprite;
        this.baseHp = baseHp;
        this.armor = armor;
        this.damage = damage;
        this.recruitScrap = recruitScrap;
        this.a = a;
        this.b = b;
        this.index = index;
    }

    public String getSprite() { return sprite; }
    public int getBaseHp() { return baseHp; }
    public int getArmor() { return armor; }
    public int getDamage() { return damage; }
    /** Biaya rekrut dalam Scrap Metal (0 = sudah dimiliki di awal). */
    public int getRecruitScrap() { return recruitScrap; }
    public ResourceType getRecruitResource() { return ResourceType.SCRAP_METAL; }
    public int getIndex() { return index; }

    /** Wave yang harus SUDAH diselesaikan sebelum kapal ini dapat direkrut (0 = tersedia sejak awal). */
    public int unlockWave() {
        return switch (this) {
            case FIGHTER_WINGMAN -> 0;
            case GUARDIAN_SHIP -> 3;
            case BOMBER_SUPPORT -> 5;
            case CLONE_SHIP -> 7;
            case SQUADRON_SUPPORT -> 9;
        };
    }

    /** Kunci bahasa: alasan cerita pembukaan rekrutmen (lihat bab lore Field Manual). */
    public String unlockKey() { return "lore.unlock." + name(); }

    // --- jalur perkembangan per level (sesuai peran kapal)
    /** Pertumbuhan HP per level. */
    public double hpGrowth() {
        return switch (this) {
            case FIGHTER_WINGMAN -> 0.12;
            case GUARDIAN_SHIP -> 0.28;
            case BOMBER_SUPPORT -> 0.12;
            case CLONE_SHIP -> 0.15;
            case SQUADRON_SUPPORT -> 0.18;
        };
    }

    /** Pertumbuhan damage per level. */
    public double damageGrowth() {
        return switch (this) {
            case FIGHTER_WINGMAN -> 0.18;
            case GUARDIAN_SHIP -> 0.12;
            case BOMBER_SUPPORT -> 0.20;
            case CLONE_SHIP -> 0.18;
            case SQUADRON_SUPPORT -> 0.15;
        };
    }

    /** Tambahan armor per level (pecahan; dibulatkan ke bawah dari total). */
    public double armorGrowth() {
        return switch (this) {
            case FIGHTER_WINGMAN -> 0.25;
            case GUARDIAN_SHIP -> 0.75;
            case BOMBER_SUPPORT -> 0.25;
            case CLONE_SHIP -> 0.5;
            case SQUADRON_SUPPORT -> 0.5;
        };
    }

    /** Pertumbuhan kekuatan kemampuan khusus per level (Focus Fire, serapan Guardian, radius bom, radius bom Squadron). */
    public double specialGrowth() {
        return switch (this) {
            case FIGHTER_WINGMAN -> 0.15;
            case GUARDIAN_SHIP -> 0.12;
            case BOMBER_SUPPORT -> 0.08;
            case CLONE_SHIP -> 0.10;
            case SQUADRON_SUPPORT -> 0.15;
        };
    }

    /** Kunci bahasa nama senjata unik kapal ini: weapon.NAME.name / .desc. */
    public String weaponNameKey() { return "weapon." + name() + ".name"; }
    public String weaponDescKey() { return "weapon." + name() + ".desc"; }

    /** Kunci bahasa: ship.NAME.name / .role / .special. */
    public String nameKey() { return "ship." + name() + ".name"; }
    public String roleKey() { return "ship." + name() + ".role"; }
    public String specialKey() { return "ship." + name() + ".special"; }
}

package fleet;

/**
 * Satu kapal armada pendukung. Posisi (dx, dy) adalah sel relatif terhadap pesawat pemain
 * (0,0) pada grid formasi: dx -3..3 (kiri-kanan), dy -2..2 (negatif = di depan pemain).
 */
public class FleetShip {

    public enum Status { RESERVE, ACTIVE, DAMAGED, DESTROYED }

    public static final int MAX_LEVEL = 5;

    /** EXP yang dibutuhkan untuk naik dari level {@code level} ke level berikutnya. */
    public static int expForNext(int level) {
        return 50 * level + 10 * level * level;
    }

    private final ShipType type;
    private boolean recruited;
    private int level = 1;
    private int exp;
    private double contribution;   // kontribusi pertempuran wave ini (damage + serapan), diubah menjadi EXP saat wave berakhir
    private double hp;
    private int dx;
    private int dy;
    private double abilityCooldown;
    private int weaponLevel = 1;      // level upgrade senjata (1..WeaponProfile.MAX_LEVEL)
    private int syncedLevel = 1;      // hanya Clone: level senjata pemain saat ini (tidak disimpan; selalu diambil dari pemain)
    private long totalDamage;         // riwayat: damage total yang pernah dilakukan kapal ini
    private int totalShots;           // riwayat: jumlah peluru yang pernah ditembakkan
    private int waveShots;            // statistik wave ini (tidak disimpan)
    private int damageTaken;          // damage nyata yang diterima kapal ini pada sesi/pertempuran berjalan (tidak disimpan)
    private int waveDamage;

    public FleetShip(ShipType type) {
        this.type = type;
        this.hp = getMaxHp();
    }

    /** Pabrik: mengembalikan subkelas khusus sesuai jenis kapal. */
    public static FleetShip create(ShipType type) {
        return switch (type) {
            case FIGHTER_WINGMAN -> new Wingman();
            case GUARDIAN_SHIP -> new GuardianShip();
            case BOMBER_SUPPORT -> new BomberSupport();
            case CLONE_SHIP -> new CloneShip();
            case SQUADRON_SUPPORT -> new Squadron();
        };
    }

    public ShipType getType() { return type; }
    public boolean isRecruited() { return recruited; }
    public int getLevel() { return level; }
    public double getHp() { return hp; }
    public int getDx() { return dx; }
    public int getDy() { return dy; }
    public double getAbilityCooldown() { return abilityCooldown; }
    public int getExp() { return exp; }
    public double getContribution() { return contribution; }
    public int getArmor() { return type.getArmor() + (int) Math.floor(type.armorGrowth() * (level - 1)); }
    public int getMaxHp() { return (int) Math.round(type.getBaseHp() * (1 + type.hpGrowth() * (level - 1))); }
    public int getDamage() { return (int) Math.round(type.getDamage() * (1 + type.damageGrowth() * (level - 1))); }
    /** Pengali kekuatan kemampuan khusus (1.0 pada level 1). */
    public double getSpecialPower() { return 1 + type.specialGrowth() * (level - 1); }
    public boolean isMaxLevel() { return level >= MAX_LEVEL; }

    // --- senjata
    /** Level senjata. Clone: SELALU sama dengan level senjata pemain (1..4), bukan upgrade sendiri. */
    public int getWeaponLevel() { return type == ShipType.CLONE_SHIP ? syncedLevel : weaponLevel; }
    /** Hanya Clone yang disinkronkan dengan senjata pemain (tidak punya upgrade senjata sendiri). */
    public boolean isWeaponSynced() { return type == ShipType.CLONE_SHIP; }
    /** Level senjata maksimum kapal ini (Clone mengikuti pemain: 4 tier; lainnya {@link WeaponProfile#MAX_LEVEL}). */
    public int getMaxWeaponLevel() { return type == ShipType.CLONE_SHIP ? combat.WeaponTier.values().length : WeaponProfile.MAX_LEVEL; }
    public boolean isWeaponMaxed() { return isWeaponSynced() || weaponLevel >= WeaponProfile.MAX_LEVEL; }
    /** Menyamakan level senjata Clone dengan senjata pemain; berlaku seketika. Kapal lain mengabaikannya. */
    public void syncPlayerWeapon(combat.WeaponTier tier) {
        if (type == ShipType.CLONE_SHIP) {
            syncedLevel = (tier == null ? combat.WeaponTier.NORMAL : tier).ordinal() + 1;
        }
    }
    public WeaponProfile getWeapon() { return WeaponProfile.of(this); }
    public long getTotalDamage() { return totalDamage; }
    public int getTotalShots() { return totalShots; }
    public int getWaveShots() { return waveShots; }
    public int getWaveDamage() { return waveDamage; }
    /** Total damage nyata yang diterima kapal ini (setelah armor), sejak pertempuran/sesi dimulai. */
    public int getDamageTaken() { return damageTaken; }
    public void resetDamageTaken() { damageTaken = 0; }
    /** Dipanggil FleetCombat setiap salvo ditembakkan. */
    public void recordShots(int n) { if (n > 0) { totalShots += n; waveShots += n; } }
    /** Dipanggil saat peluru kapal ini benar-benar mengenai musuh. */
    public void recordDamage(int d) { if (d > 0) { totalDamage += d; waveDamage += d; } }
    public void resetWaveStats() { waveShots = 0; waveDamage = 0; }
    /** Menaikkan level senjata satu tingkat (biaya/syarat diperiksa FleetManager). */
    void upgradeWeaponLevel() { if (weaponLevel < WeaponProfile.MAX_LEVEL) weaponLevel++; }
    public int expToNext() { return isMaxLevel() ? 0 : expForNext(level); }

    /** Menambah kontribusi pertempuran (damage dilakukan / damage diserap). */
    public void addContribution(double amount) {
        if (recruited && amount > 0) {
            contribution += amount;
        }
    }

    /**
     * Menambah EXP. Level naik otomatis (bisa beberapa kali); HP maksimum bertambah dan HP naik sebesar selisihnya
     * (kapal yang hancur tidak dihidupkan oleh EXP). Di level maksimum EXP tidak bertambah.
     * @return jumlah level yang naik
     */
    public int addExp(int amount) {
        if (!recruited || amount <= 0 || isMaxLevel()) {
            return 0;
        }
        int gained = 0;
        exp += amount;
        while (!isMaxLevel() && exp >= expForNext(level)) {
            exp -= expForNext(level);
            int oldMax = getMaxHp();
            level++;
            gained++;
            if (hp > 0) {
                hp = Math.min(getMaxHp(), hp + (getMaxHp() - oldMax));
            }
        }
        if (isMaxLevel()) {
            exp = 0;
        }
        return gained;
    }

    /** Menutup wave: kontribusi menjadi EXP (kontribusi/6, dibulatkan) dan dikosongkan. @return EXP yang dihasilkan. */
    int consumeContribution() {
        int e = (int) Math.round(contribution / 6.0);
        contribution = 0;
        return e;
    }

    /** Serialisasi progres kapal: rekrut|level|exp|hp. */
    public String exportProgress() {
        return (recruited ? 1 : 0) + "|" + level + "|" + exp + "|" + (int) Math.round(hp)
                + "|" + weaponLevel + "|" + totalDamage + "|" + totalShots;
    }

    /** Memuat progres; nilai rusak diabaikan dengan aman. */
    public void importProgress(String data) {
        try {
            String[] p = data.split("\\|");
            boolean rec = "1".equals(p[0]);
            int lv = Math.max(1, Math.min(MAX_LEVEL, Integer.parseInt(p[1])));
            int ex = Math.max(0, Integer.parseInt(p[2]));
            int h = Integer.parseInt(p[3]);
            // field 5..7 (level senjata, riwayat) opsional: data Fase 4 (4 field) tetap bisa dimuat
            weaponLevel = 1;
            totalDamage = 0;
            totalShots = 0;
            if (p.length >= 5) {
                weaponLevel = Math.max(1, Math.min(WeaponProfile.MAX_LEVEL, Integer.parseInt(p[4])));
            }
            if (p.length >= 7) {
                totalDamage = Math.max(0, Long.parseLong(p[5]));
                totalShots = Math.max(0, Integer.parseInt(p[6]));
            }
            recruited = rec;
            level = lv;
            exp = lv >= MAX_LEVEL ? 0 : Math.min(ex, expForNext(lv) - 1);
            hp = Math.max(0, Math.min(getMaxHp(), h));
        } catch (RuntimeException ignored) {
            // data rusak: kapal tetap pada kondisi awal
        }
    }
    /** Dipakai kelas turunan: kemampuan khusus (nama kunci bahasa). */
    public String getSpecialKey() { return type.specialKey(); }
    /** Jeda kemampuan khusus dalam detik. */
    public double getSpecialCooldown() { return 12; }

    void setRecruited(boolean v) { recruited = v; }
    /** Hanya dipakai armada Mode Latihan (lihat FleetManager.createTraining). */
    void setWeaponLevel(int w) { weaponLevel = Math.max(1, Math.min(WeaponProfile.MAX_LEVEL, w)); }
    void setCell(int dx, int dy) { this.dx = dx; this.dy = dy; }
    void setLevel(int l) { level = Math.max(1, Math.min(MAX_LEVEL, l)); hp = Math.min(hp, getMaxHp()); if (level >= MAX_LEVEL) exp = 0; }

    public Status getStatus() {
        if (!recruited) {
            return Status.RESERVE;
        }
        if (hp <= 0) {
            return Status.DESTROYED;
        }
        return hp < getMaxHp() * 0.5 ? Status.DAMAGED : Status.ACTIVE;
    }

    public boolean isCritical() {
        return recruited && hp > 0 && hp < getMaxHp() * 0.25;
    }

    public boolean isAlive() { return recruited && hp > 0; }

    public double hpFraction() { return getMaxHp() == 0 ? 0 : Math.max(0, Math.min(1, hp / getMaxHp())); }

    /** Menerima serangan; armor mengurangi tiap pukulan (minimal 1). Mengembalikan damage nyata. */
    public int takeDamage(int raw) {
        if (!isAlive() || raw <= 0) {
            return 0;
        }
        int dmg = Math.max(1, raw - getArmor());
        int real = (int) Math.min(dmg, Math.ceil(hp));   // kapal yang hampir hancur hanya mencatat sisa HP-nya
        hp = Math.max(0, hp - dmg);
        damageTaken += real;
        return real;
    }

    /** Memulihkan HP sejumlah fraksi dari HP maksimum; mengembalikan HP yang benar-benar pulih. */
    public double heal(double fraction) {
        if (!recruited) {
            return 0;
        }
        double before = hp;
        hp = Math.min(getMaxHp(), hp + getMaxHp() * fraction);
        return hp - before;
    }

    void restoreFull() { hp = getMaxHp(); }

    /** Mengembalikan ke kondisi awal sebelum memuat snapshot. */
    void resetProgress() { recruited = false; level = 1; exp = 0; contribution = 0; hp = getMaxHp(); weaponLevel = 1; totalDamage = 0; totalShots = 0; waveShots = 0; waveDamage = 0; }

    public void update(double dt) {
        if (abilityCooldown > 0) {
            abilityCooldown = Math.max(0, abilityCooldown - dt);
        }
    }

    public void startAbilityCooldown() { abilityCooldown = getSpecialCooldown(); }
}

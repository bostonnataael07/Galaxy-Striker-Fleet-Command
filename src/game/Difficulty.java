package game;

/**
 * Tingkat kesulitan. Pengali ini dibaca oleh sistem musuh, boss, loot, dan nyawa pada fase berikutnya,
 * sehingga seluruh penyeimbangan terpusat di satu tempat.
 */
public enum Difficulty {

    EASY("EASY", "Untuk mempelajari sistem armada.",
            0.85, 0.90, 0.80, 0.80, 5, 1.25),
    HARD("HARD", "Musuh kuat, agresif, dan hemat loot.",
            1.40, 1.20, 1.30, 1.35, 3, 0.80);

    private final String label;
    private final String description;
    private final double enemyHpMultiplier;
    private final double enemySpeedMultiplier;
    private final double enemyDamageMultiplier;
    private final double bossHpMultiplier;
    private final int startingLives;
    private final double lootChanceMultiplier;

    Difficulty(String label, String description, double enemyHp, double enemySpeed,
               double enemyDamage, double bossHp, int startingLives, double lootChance) {
        this.label = label;
        this.description = description;
        this.enemyHpMultiplier = enemyHp;
        this.enemySpeedMultiplier = enemySpeed;
        this.enemyDamageMultiplier = enemyDamage;
        this.bossHpMultiplier = bossHp;
        this.startingLives = startingLives;
        this.lootChanceMultiplier = lootChance;
    }

    public String getLabel() { return label; }
    public String getDescription() { return description; }
    public double getEnemyHpMultiplier() { return enemyHpMultiplier; }
    public double getEnemySpeedMultiplier() { return enemySpeedMultiplier; }
    public double getEnemyDamageMultiplier() { return enemyDamageMultiplier; }
    public double getBossHpMultiplier() { return bossHpMultiplier; }
    public int getStartingLives() { return startingLives; }
    public double getLootChanceMultiplier() { return lootChanceMultiplier; }
}

package game;

import objects.EnemyType;

import java.util.function.BiPredicate;

/**
 * Daftar pencapaian. Setiap pencapaian dinilai dari data NYATA (profil + sesi) dan hanya dapat terbuka satu kali:
 * AchievementManager mencatat waktu buka di profil, sehingga pengulangan event tidak membukanya lagi.
 * Pencapaian yang bergantung pada fitur Fase 4 (boss/Victory) tetap terdaftar tetapi baru bisa terbuka setelah boss ada.
 */
public enum Achievement {

    FIRST_BLOOD("◆", (p, s) -> p.getEnemiesKilled() >= 1, 0, null),
    SCOUT_HUNTER("✦", (p, s) -> p.getKills(EnemyType.SCOUT_FIGHTER.name()) >= 50, 2, "SM"),
    CLEAN_SWEEP("✚", (p, s) -> s != null && s.getStats().getBestCleanWaveStreak() >= 3, 2, "EC"),
    TIER1_HEAVY("▲", (p, s) -> s != null && s.getStats().isHeavyKilledWithTier1(), 2, "WC"),
    FLEET_RESCUE("♥", (p, s) -> s != null && s.getStats().isFleetRescue(), 2, "RM"),
    HALFWAY("★", (p, s) -> p.getWavesCleared() >= 5, 3, "SM"),
    DEEP_SPACE("☆", (p, s) -> s != null && s.getStats().getHighestWave() >= 9 && s.getClearedWaves() >= 8, 3, "WC"),
    SALVAGER("■", (p, s) -> s != null && s.getStats().getResourcesCollected() >= 100, 2, "SM"),
    DESTROYER_SLAYER("✖", (p, s) -> p.getBossesKilled() >= 1 && s != null && s.getStats().getBossesKilled() >= 1, 5, "WC"),
    OVERLORD_SLAYER("♛", (p, s) -> s != null && s.getStats().getBossesKilled() >= 2, 8, "WC"),
    HARD_VICTORY("⚔", (p, s) -> p.getWins() >= 1 && "HARD".equals(p.getLastDifficulty()), 10, "WC");

    private final String icon;
    private final BiPredicate<PlayerProfile, GameSession> condition;
    private final int rewardAmount;
    private final String rewardCode;

    Achievement(String icon, BiPredicate<PlayerProfile, GameSession> condition, int rewardAmount, String rewardCode) {
        this.icon = icon;
        this.condition = condition;
        this.rewardAmount = rewardAmount;
        this.rewardCode = rewardCode;
    }

    public String getIcon() { return icon; }
    public int getRewardAmount() { return rewardAmount; }
    public String getRewardCode() { return rewardCode; }
    public String nameKey() { return "ach." + name() + ".name"; }
    public String descKey() { return "ach." + name() + ".desc"; }
    /** true bila fitur yang dibutuhkan sudah ada di build ini (boss/Victory = Fase 4). */
    public boolean isObtainableNow() {
        return this != DESTROYER_SLAYER && this != OVERLORD_SLAYER && this != HARD_VICTORY;
    }
    public boolean isMet(PlayerProfile p, GameSession s) {
        return condition.test(p, s);
    }
}

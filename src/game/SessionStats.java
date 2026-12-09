package game;

import objects.EnemyType;

import java.util.EnumMap;
import java.util.Map;

/**
 * Statistik SATU sesi permainan (berbeda dari statistik profil seumur hidup).
 * Dikumpulkan selama pertempuran dan dibawa antar-wave; saat sesi berakhir digabung ke profil.
 */
public class SessionStats {

    private long damageDealt;
    private long damageTaken;
    private long fleetDamageTaken;   // damage yang diterima kapal armada (setelah armor)
    private int shotsFired;
    private int shotsHit;
    private int enemiesKilled;
    private int bossesKilled;
    private int resourcesCollected;
    private int fleetLost;
    private int fleetRepaired;
    private int wavesCleared;
    private int highestWave = 1;
    private int deaths;
    private long scoreEarned;
    private double playSeconds;
    private final Map<EnemyType, Integer> killsByType = new EnumMap<>(EnemyType.class);
    private final java.util.Set<EnemyType> seen = java.util.EnumSet.noneOf(EnemyType.class);
    private boolean heavyKilledWithTier1;
    private boolean fleetRescue;
    private int cleanWaveStreak;
    private int bestCleanWaveStreak;
    private boolean hardCleared;

    public void recordKill(EnemyType type) {
        enemiesKilled++;
        killsByType.merge(type, 1, Integer::sum);
    }

    public void markSeen(EnemyType t) { seen.add(t); }
    public java.util.Set<EnemyType> getSeen() { return seen; }
    public void markHeavyKilledWithTier1() { heavyKilledWithTier1 = true; }
    public boolean isHeavyKilledWithTier1() { return heavyKilledWithTier1; }
    public void markFleetRescue() { fleetRescue = true; }
    public boolean isFleetRescue() { return fleetRescue; }
    public void recordWaveOutcome(boolean lostLife) {
        cleanWaveStreak = lostLife ? 0 : cleanWaveStreak + 1;
        bestCleanWaveStreak = Math.max(bestCleanWaveStreak, cleanWaveStreak);
    }
    public int getBestCleanWaveStreak() { return bestCleanWaveStreak; }
    public void addScoreEarned(long n) { if (n > 0) scoreEarned += n; }
    public long getScoreEarned() { return scoreEarned; }
    public void recordBossKill() { bossesKilled++; }
    private boolean victory;
    public void setVictory() { victory = true; }
    public boolean isVictory() { return victory; }
    public void addDamageDealt(int amount) { if (amount > 0) damageDealt += amount; }
    public void addDamageTaken(int amount) { if (amount > 0) damageTaken += amount; }
    public void addShots(int n) { if (n > 0) shotsFired += n; }
    public void addHit() { shotsHit++; }
    public void addResources(int n) { if (n > 0) resourcesCollected += n; }
    public void addFleetLost() { fleetLost++; }
    public void addFleetDamageTaken(int amount) { if (amount > 0) fleetDamageTaken += amount; }
    public long getFleetDamageTaken() { return fleetDamageTaken; }
    public void addFleetRepaired() { fleetRepaired++; }
    public void addDeath() { deaths++; }
    public void addTime(double dt) { if (dt > 0) playSeconds += dt; }

    public void waveCleared(int wave) {
        wavesCleared++;
        highestWave = Math.max(highestWave, wave);
    }

    public void reachWave(int wave) { highestWave = Math.max(highestWave, wave); }

    /** Akurasi 0..1 (peluru yang mengenai / peluru ditembakkan). */
    public double getAccuracy() {
        return shotsFired == 0 ? 0 : Math.min(1.0, shotsHit / (double) shotsFired);
    }

    public long getDamageDealt() { return damageDealt; }
    public long getDamageTaken() { return damageTaken; }
    public int getShotsFired() { return shotsFired; }
    public int getShotsHit() { return shotsHit; }
    public int getEnemiesKilled() { return enemiesKilled; }
    public int getBossesKilled() { return bossesKilled; }
    public int getResourcesCollected() { return resourcesCollected; }
    public int getFleetLost() { return fleetLost; }
    public int getFleetRepaired() { return fleetRepaired; }
    public int getWavesCleared() { return wavesCleared; }
    public int getHighestWave() { return highestWave; }
    public int getDeaths() { return deaths; }
    public double getPlaySeconds() { return playSeconds; }
    public int getKills(EnemyType t) { return killsByType.getOrDefault(t, 0); }
}

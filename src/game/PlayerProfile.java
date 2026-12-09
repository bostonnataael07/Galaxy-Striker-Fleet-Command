package game;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Data profil pemain yang disimpan permanen (lapisan data nomor 4). */
public class PlayerProfile {

    public static final int MAX_HISTORY = 20;

    /** Satu baris riwayat permainan. */
    public record HistoryEntry(long timeMillis, String difficulty, int wave, long score, String result, int kills) {
    }

    private String name;
    private long createdAtMillis;
    private double playSeconds;
    private int gamesStarted;
    private int wins;
    private int losses;
    private int wavesCleared;
    private int enemiesKilled;
    private int bossesKilled;
    private long totalScore;
    private long highScore;
    private int deaths;
    private String lastDifficulty = "EASY";
    private final List<HistoryEntry> history = new ArrayList<>();
    private final Map<String, Long> achievements = new LinkedHashMap<>();
    private final Map<String, Integer> killsByType = new LinkedHashMap<>();
    private final java.util.Set<String> discovered = new java.util.LinkedHashSet<>();
    private int tutorialStep;
    // konfigurasi Fleet Command Center (disimpan agar susunan armada tidak hilang)
    private String fleetFormation = "BALANCED";
    private String fleetCommand = "ATTACK";
    private String fleetPriority = "NEAREST";
    private String fleetCustom = "";
    private boolean avatarSet;      // true bila ada foto profil tersimpan (salinan di folder data aplikasi)
    private String campaign = "";   // kampanye tersimpan (wave, resource, senjata, level/EXP armada); kosong = tidak ada

    public PlayerProfile(String name, long createdAtMillis) {
        this.name = name;
        this.createdAtMillis = createdAtMillis;
    }

    /** Menghapus seluruh statistik (nama, tanggal dibuat, dan konfigurasi armada dipertahankan). */
    public void resetStats() {
        playSeconds = 0;
        gamesStarted = wins = losses = wavesCleared = enemiesKilled = bossesKilled = deaths = 0;
        totalScore = highScore = 0;
        history.clear();
        achievements.clear();
        killsByType.clear();
        discovered.clear();
    }

    public void addHistory(HistoryEntry e) {
        history.add(0, e);
        while (history.size() > MAX_HISTORY) {
            history.remove(history.size() - 1);
        }
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public long getCreatedAtMillis() { return createdAtMillis; }
    public void setCreatedAtMillis(long v) { createdAtMillis = v; }
    public double getPlaySeconds() { return playSeconds; }
    public void setPlaySeconds(double v) { playSeconds = Math.max(0, v); }
    public int getGamesStarted() { return gamesStarted; }
    public void setGamesStarted(int v) { gamesStarted = Math.max(0, v); }
    public int getWins() { return wins; }
    public void setWins(int v) { wins = Math.max(0, v); }
    public int getLosses() { return losses; }
    public void setLosses(int v) { losses = Math.max(0, v); }
    public int getWavesCleared() { return wavesCleared; }
    public void setWavesCleared(int v) { wavesCleared = Math.max(0, v); }
    public int getEnemiesKilled() { return enemiesKilled; }
    public void setEnemiesKilled(int v) { enemiesKilled = Math.max(0, v); }
    public int getBossesKilled() { return bossesKilled; }
    public void setBossesKilled(int v) { bossesKilled = Math.max(0, v); }
    public long getTotalScore() { return totalScore; }
    public void setTotalScore(long v) { totalScore = Math.max(0, v); }
    public long getHighScore() { return highScore; }
    public void setHighScore(long v) { highScore = Math.max(0, v); }
    public int getDeaths() { return deaths; }
    public void setDeaths(int v) { deaths = Math.max(0, v); }
    public String getLastDifficulty() { return lastDifficulty; }
    public void setLastDifficulty(String d) { lastDifficulty = "HARD".equals(d) ? "HARD" : "EASY"; }
    public List<HistoryEntry> getHistory() { return history; }
    public Map<String, Integer> getKillsByType() { return killsByType; }
    public java.util.Set<String> getDiscovered() { return discovered; }
    public int getKills(String type) { return killsByType.getOrDefault(type, 0); }
    public boolean hasAchievement(String id) { return achievements.containsKey(id); }
    public Map<String, Long> getAchievements() { return achievements; }
    public String getFleetFormation() { return fleetFormation; }
    public String getFleetCommand() { return fleetCommand; }
    public String getFleetPriority() { return fleetPriority; }
    public String getFleetCustom() { return fleetCustom; }
    public boolean hasAvatar() { return avatarSet; }
    public void setAvatarSet(boolean v) { avatarSet = v; }
    public String getCampaign() { return campaign; }
    public void setCampaign(String c) { campaign = c == null ? "" : c; }
    public boolean hasCampaign() { return !campaign.isEmpty(); }

    public void setFleetConfig(String formation, String command, String priority, String custom) {
        this.fleetFormation = formation;
        this.fleetCommand = command;
        this.fleetPriority = priority;
        this.fleetCustom = custom == null ? "" : custom;
    }
}

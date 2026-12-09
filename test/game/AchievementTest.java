package game;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AchievementTest {

    @Test
    void nothingUnlocksOnAFreshProfile() {
        PlayerProfile p = new PlayerProfile("Rafi", System.currentTimeMillis());
        assertTrue(AchievementManager.evaluate(p, null, System.currentTimeMillis()).isEmpty());
        assertTrue(p.getAchievements().isEmpty());
    }

    @Test
    void achievementUnlocksOnceOnlyAndKeepsItsDate() {
        PlayerProfile p = new PlayerProfile("Rafi", 1L);
        p.setEnemiesKilled(1);
        List<Achievement> first = AchievementManager.evaluate(p, null, 1000L);
        assertTrue(first.contains(Achievement.FIRST_BLOOD));
        long date = p.getAchievements().get(Achievement.FIRST_BLOOD.name());
        List<Achievement> second = AchievementManager.evaluate(p, null, 9999L);
        assertFalse(second.contains(Achievement.FIRST_BLOOD), "tidak boleh terbuka dua kali");
        assertEquals(date, (long) p.getAchievements().get(Achievement.FIRST_BLOOD.name()));
    }

    @Test
    void bossAndHardVictoryAchievementsNeedRealProgress() {
        PlayerProfile p = new PlayerProfile("Rafi", 1L);
        p.setEnemiesKilled(500);
        AchievementManager.evaluate(p, null, 5L);
        assertFalse(p.hasAchievement(Achievement.DESTROYER_SLAYER.name()));
        assertFalse(p.hasAchievement(Achievement.OVERLORD_SLAYER.name()));
        assertFalse(p.hasAchievement(Achievement.HARD_VICTORY.name()));
    }

    @Test
    void resettingStatsDoesNotLeaveAchievementsUnlockedByStaleData() {
        PlayerProfile p = new PlayerProfile("Rafi", 1L);
        p.setEnemiesKilled(3);
        AchievementManager.evaluate(p, null, 5L);
        p.resetStats();
        assertEquals(0, p.getEnemiesKilled());
        assertTrue(AchievementManager.evaluate(p, null, 6L).isEmpty());
    }
}

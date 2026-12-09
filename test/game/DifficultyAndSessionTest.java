package game;

import org.junit.jupiter.api.Test;
import utils.GameConfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DifficultyAndSessionTest {

    @Test
    void hardIsStrictlyHarderThanEasy() {
        Difficulty e = Difficulty.EASY;
        Difficulty h = Difficulty.HARD;
        assertTrue(h.getEnemyHpMultiplier() > e.getEnemyHpMultiplier());
        assertTrue(h.getEnemySpeedMultiplier() > e.getEnemySpeedMultiplier());
        assertTrue(h.getEnemyDamageMultiplier() > e.getEnemyDamageMultiplier());
        assertTrue(h.getBossHpMultiplier() > e.getBossHpMultiplier());
        assertTrue(h.getStartingLives() < e.getStartingLives());
        assertTrue(h.getLootChanceMultiplier() < e.getLootChanceMultiplier());
    }

    @Test
    void sessionStartsWithDifficultyLivesAndSanitizedName() {
        GameSession s = new GameSession("  Rafi<>  ", Difficulty.HARD);
        assertEquals("Rafi", s.getPlayerName());
        assertEquals(Difficulty.HARD.getStartingLives(), s.getLives());
        assertEquals(1, s.getCurrentWave());
    }

    @Test
    void emptyNameFallsBackToDefault() {
        assertEquals(GameConfig.DEFAULT_PLAYER_NAME, new GameSession("###", null).getPlayerName());
    }

    @Test
    void livesNeverGoNegativeAndWaveIsCapped() {
        GameSession s = new GameSession("A", Difficulty.HARD);
        boolean alive = true;
        for (int i = 0; i < 10; i++) {
            alive = s.loseLife();
        }
        assertEquals(0, s.getLives());
        assertFalse(alive);
        for (int i = 0; i < 40; i++) {
            s.advanceWave();
        }
        assertEquals(GameConfig.TOTAL_WAVES, s.getCurrentWave());
        s.addScore(-50);
        assertEquals(0, s.getScore());
    }
}

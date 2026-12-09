package utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameSettingsTest {

    @Test
    void sanitizeNameKeepsOnlyAllowedCharactersAndLength() {
        assertEquals("Rafi_01", GameSettings.sanitizeName("Ra<fi>_01;"));
        assertEquals(GameConfig.MAX_NAME_LENGTH, GameSettings.sanitizeName("ABCDEFGHIJKLMNOPQRSTUVWXYZ").length());
        assertEquals("", GameSettings.sanitizeName("@#$%"));
    }

    @Test
    void volumesAreClamped() {
        GameSettings s = GameSettings.getInstance();
        s.setMasterVolume(5f);
        assertEquals(1f, s.getMasterVolume());
        s.setMasterVolume(-3f);
        assertEquals(0f, s.getMasterVolume());
        s.setMasterVolume(0.8f);
    }

    @Test
    void audioManagerNeverFailsWithoutSoundFiles() {
        AudioManager a = AudioManager.getInstance();
        a.playSfx("ui/tidak_ada");
        a.playMusic("music/tidak_ada");
        a.stopMusic();
        assertTrue(a.effectiveVolume(AudioManager.Channel.SFX) >= 0f);
    }
}

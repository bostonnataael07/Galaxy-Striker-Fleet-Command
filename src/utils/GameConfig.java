package utils;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Konstanta global Galaxy Striker. Seluruh koordinat UI memakai ruang logis WIDTH x HEIGHT;
 * GamePanel yang menskalakannya ke ukuran jendela sebenarnya (letterbox, tanpa distorsi).
 */
public final class GameConfig {

    private GameConfig() {
    }

    public static final String TITLE = "GALAXY STRIKER";
    public static final String SUBTITLE = "FLEET COMMAND: THE LAST STAND";
    /** Nama pengembang; tampil di layar Credits dan footer menu utama. */
    public static final String AUTHOR = "boston siregar";

    public static final int WIDTH = 1280;
    public static final int HEIGHT = 720;
    public static final int MIN_WINDOW_WIDTH = 960;
    public static final int MIN_WINDOW_HEIGHT = 540;

    /** Pembaruan logika memakai langkah tetap agar perilaku sama di laptop cepat maupun lambat. */
    public static final double FIXED_STEP = 1.0 / 60.0;
    public static final int MAX_STEPS_PER_FRAME = 5;
    public static final int TIMER_DELAY_MS = 8;

    public static final int TOTAL_WAVES = 15;
    public static final int MAX_NAME_LENGTH = 14;
    public static final String DEFAULT_PLAYER_NAME = "COMMANDER";

    public static final String RESOURCE_ROOT = "/resources";

    /** Folder data pemain: ~/.galaxystriker */
    public static Path dataDir() {
        return Paths.get(System.getProperty("user.home", "."), ".galaxystriker");
    }

    /** Lokasi file pengaturan pemain: ~/.galaxystriker/settings.properties */
    public static Path settingsFile() {
        return Paths.get(System.getProperty("user.home", "."), ".galaxystriker", "settings.properties");
    }
}

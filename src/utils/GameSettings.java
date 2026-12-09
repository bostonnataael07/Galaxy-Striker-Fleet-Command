package utils;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Pengaturan pemain yang disimpan di disk (bukan di database, sehingga menu tetap jalan tanpa MySQL).
 * Semua operasi file aman: kegagalan hanya menghasilkan nilai bawaan.
 */
public final class GameSettings {

    private static final GameSettings INSTANCE = new GameSettings();

    private float masterVolume = 0.8f;
    private float musicVolume = 0.7f;
    private float sfxVolume = 0.8f;
    private float ambientVolume = 0.5f;
    private boolean muted = false;
    private String lastPlayerName = GameConfig.DEFAULT_PLAYER_NAME;
    private String language = LanguageManager.ID;
    private boolean reduceShake;
    private boolean reduceFlash;
    private boolean fullscreen;
    private int windowSizeIndex;   // 0=1280x720, 1=1600x900, 2=1920x1080
    private boolean tutorialSeen;

    private GameSettings() {
    }

    public static GameSettings getInstance() {
        return INSTANCE;
    }

    public synchronized void load() {
        Path file = GameConfig.settingsFile();
        if (!Files.isRegularFile(file)) {
            return;
        }
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            p.load(in);
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("[Settings] Gagal membaca pengaturan, memakai bawaan: " + e.getMessage());
            return;
        }
        masterVolume = parse(p.getProperty("master"), masterVolume);
        musicVolume = parse(p.getProperty("music"), musicVolume);
        sfxVolume = parse(p.getProperty("sfx"), sfxVolume);
        ambientVolume = parse(p.getProperty("ambient"), ambientVolume);
        muted = Boolean.parseBoolean(p.getProperty("muted", "false"));
        String lang = p.getProperty("language", LanguageManager.ID);
        language = LanguageManager.EN.equals(lang) ? LanguageManager.EN : LanguageManager.ID;
        reduceShake = Boolean.parseBoolean(p.getProperty("reduceShake", "false"));
        reduceFlash = Boolean.parseBoolean(p.getProperty("reduceFlash", "false"));
        fullscreen = Boolean.parseBoolean(p.getProperty("fullscreen", "false"));
        try {
            windowSizeIndex = Math.max(0, Math.min(2, Integer.parseInt(p.getProperty("windowSize", "0").trim())));
        } catch (NumberFormatException e) {
            windowSizeIndex = 0;
        }
        tutorialSeen = Boolean.parseBoolean(p.getProperty("tutorialSeen", "false"));
        LanguageManager.get().setLanguage(language);
        String name = p.getProperty("lastPlayerName");
        if (name != null && !name.isBlank()) {
            lastPlayerName = sanitizeName(name);
        }
    }

    public synchronized void save() {
        Path file = GameConfig.settingsFile();
        Properties p = new Properties();
        p.setProperty("master", String.valueOf(masterVolume));
        p.setProperty("music", String.valueOf(musicVolume));
        p.setProperty("sfx", String.valueOf(sfxVolume));
        p.setProperty("ambient", String.valueOf(ambientVolume));
        p.setProperty("muted", String.valueOf(muted));
        p.setProperty("lastPlayerName", lastPlayerName);
        p.setProperty("language", language);
        p.setProperty("reduceShake", String.valueOf(reduceShake));
        p.setProperty("reduceFlash", String.valueOf(reduceFlash));
        p.setProperty("fullscreen", String.valueOf(fullscreen));
        p.setProperty("windowSize", String.valueOf(windowSizeIndex));
        p.setProperty("tutorialSeen", String.valueOf(tutorialSeen));
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream out = Files.newOutputStream(file)) {
                p.store(out, "Galaxy Striker settings");
            }
        } catch (IOException e) {
            System.err.println("[Settings] Gagal menyimpan pengaturan: " + e.getMessage());
        }
    }

    private static float parse(String v, float fallback) {
        if (v == null) {
            return fallback;
        }
        try {
            return clamp(Float.parseFloat(v.trim()));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    /** Hanya huruf, angka, spasi, '_' dan '-'; dipotong sesuai batas panjang nama. */
    public static String sanitizeName(String raw) {
        StringBuilder sb = new StringBuilder();
        for (char c : raw.toCharArray()) {
            if (Character.isLetterOrDigit(c) || c == ' ' || c == '_' || c == '-') {
                sb.append(c);
            }
            if (sb.length() >= GameConfig.MAX_NAME_LENGTH) {
                break;
            }
        }
        return sb.toString().strip();
    }

    public synchronized float getMasterVolume() { return masterVolume; }
    public synchronized float getMusicVolume() { return musicVolume; }
    public synchronized float getSfxVolume() { return sfxVolume; }
    public synchronized float getAmbientVolume() { return ambientVolume; }
    public synchronized boolean isMuted() { return muted; }
    public synchronized String getLastPlayerName() { return lastPlayerName; }

    public synchronized String getLanguage() { return language; }
    public synchronized boolean isReduceShake() { return reduceShake; }
    public synchronized boolean isReduceFlash() { return reduceFlash; }
    public synchronized boolean isFullscreen() { return fullscreen; }
    public synchronized int getWindowSizeIndex() { return windowSizeIndex; }
    public synchronized boolean isTutorialSeen() { return tutorialSeen; }

    /** Mengganti bahasa aktif sekaligus menerapkannya ke LanguageManager. */
    public synchronized void setLanguage(String code) {
        language = LanguageManager.EN.equals(code) ? LanguageManager.EN : LanguageManager.ID;
        LanguageManager.get().setLanguage(language);
    }
    public synchronized void setReduceShake(boolean v) { reduceShake = v; }
    public synchronized void setReduceFlash(boolean v) { reduceFlash = v; }
    public synchronized void setFullscreen(boolean v) { fullscreen = v; }
    public synchronized void setWindowSizeIndex(int i) { windowSizeIndex = Math.max(0, Math.min(2, i)); }
    public synchronized void setTutorialSeen(boolean v) { tutorialSeen = v; }

    public synchronized void setMasterVolume(float v) { masterVolume = clamp(v); }
    public synchronized void setMusicVolume(float v) { musicVolume = clamp(v); }
    public synchronized void setSfxVolume(float v) { sfxVolume = clamp(v); }
    public synchronized void setAmbientVolume(float v) { ambientVolume = clamp(v); }
    public synchronized void setMuted(boolean m) { muted = m; }

    public synchronized void setLastPlayerName(String name) {
        String clean = sanitizeName(name == null ? "" : name);
        lastPlayerName = clean.isEmpty() ? GameConfig.DEFAULT_PLAYER_NAME : clean;
    }
}

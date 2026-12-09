package utils;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

/**
 * Sistem bahasa terpusat. Seluruh teks antarmuka diambil lewat {@link #tr(String)} dari berkas
 * /resources/lang/{kode}.properties (UTF-8), sehingga menambah bahasa baru cukup menambah satu berkas.
 * Bahasa awal pemain baru: Indonesia ("id"). Pilihan disimpan di GameSettings.
 */
public final class LanguageManager {

    public static final String ID = "id";
    public static final String EN = "en";
    public static final String[] SUPPORTED = {ID, EN};

    private static final LanguageManager INSTANCE = new LanguageManager();

    private String language = ID;
    private Properties current = new Properties();
    private Properties fallback = new Properties();

    private LanguageManager() {
        fallback = load(EN);
        current = load(language);
    }

    public static LanguageManager get() {
        return INSTANCE;
    }

    /** Pintasan: terjemahan untuk kunci. */
    public static String t(String key) {
        return INSTANCE.tr(key);
    }

    public static String t(String key, Object... args) {
        return INSTANCE.tr(key, args);
    }

    public synchronized String tr(String key) {
        String v = current.getProperty(key);
        if (v == null) {
            v = fallback.getProperty(key);
        }
        return v == null ? key : v;
    }

    public String tr(String key, Object... args) {
        try {
            return String.format(Locale.ROOT, tr(key), args);
        } catch (java.util.IllegalFormatException e) {
            return tr(key);
        }
    }

    public synchronized boolean has(String key) {
        return current.getProperty(key) != null;
    }

    public synchronized void setLanguage(String code) {
        String c = ID.equals(code) || EN.equals(code) ? code : ID;
        language = c;
        current = load(c);
    }

    public synchronized String getLanguage() {
        return language;
    }

    /** Nama bahasa untuk tombol pilihan. */
    public static String displayName(String code) {
        return EN.equals(code) ? "English" : "Bahasa Indonesia";
    }

    /** Semua kunci pada bahasa tertentu (untuk pengujian kelengkapan terjemahan). */
    public static List<String> keysOf(String code) {
        List<String> keys = new ArrayList<>();
        for (Object k : load(code).keySet()) {
            keys.add(String.valueOf(k));
        }
        java.util.Collections.sort(keys);
        return keys;
    }

    private static Properties load(String code) {
        Properties p = new Properties();
        try (InputStream in = LanguageManager.class.getResourceAsStream(GameConfig.RESOURCE_ROOT + "/lang/" + code + ".properties")) {
            if (in != null) {
                p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            } else {
                System.err.println("[Lang] Berkas bahasa tidak ditemukan: " + code);
            }
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("[Lang] Gagal membaca bahasa " + code + ": " + e.getMessage());
        }
        return p;
    }
}

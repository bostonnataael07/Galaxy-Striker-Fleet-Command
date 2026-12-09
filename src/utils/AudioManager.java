package utils;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Pemutar audio berbasis Java Sound API.
 * File dicari di classpath: /resources/sounds/{id}.wav (contoh id: "ui/click", "music/menu").
 * Jika file belum ada, perangkat audio tidak tersedia, atau format tidak didukung, game tetap
 * berjalan tanpa suara (tidak pernah melempar exception ke pemanggil).
 * Format yang didukung Java Sound: WAV PCM, AU, AIFF (MP3/OGG tidak didukung tanpa library tambahan).
 */
public final class AudioManager {

    public enum Channel { MUSIC, SFX, AMBIENT }

    private static final AudioManager INSTANCE = new AudioManager();

    private final Map<String, Clip> clips = new HashMap<>();
    private final Set<String> missing = new HashSet<>();
    private Clip currentMusic;
    private String currentMusicId;
    private boolean audioDisabled;
    private final Map<String, Long> lastPlayNanos = new HashMap<>();

    private AudioManager() {
    }

    public static AudioManager getInstance() {
        return INSTANCE;
    }

    /** Jeda minimum antar pemutaran id yang sama (ms) agar suara tidak menumpuk / memberatkan loop. */
    static long minIntervalMs(String id) {
        return switch (id) {
            case SoundIds.PLAYER_LASER, SoundIds.PLAYER_PLASMA -> 70;
            case SoundIds.ENEMY_LASER -> 90;
            case SoundIds.EXPLOSION -> 55;
            case SoundIds.UI_HOVER -> 40;
            default -> 30;
        };
    }

    public synchronized void playSfx(String id) {
        if (audioDisabled) {
            return;
        }
        long now = System.nanoTime();
        Long last = lastPlayNanos.get(id);
        if (last != null && (now - last) / 1_000_000 < minIntervalMs(id)) {
            return;
        }
        lastPlayNanos.put(id, now);
        play(id, Channel.SFX, false);
    }

    /** Memuat efek suara di thread latar agar pemutaran pertama tidak menimbulkan jeda di game loop. */
    public void preloadAsync(String... ids) {
        Thread t = new Thread(() -> {
            for (String id : ids) {
                preloadOne(id);
            }
        }, "audio-preload");
        t.setDaemon(true);
        t.start();
    }

    private synchronized void preloadOne(String id) {
        if (audioDisabled || clips.containsKey(id) || missing.contains(id)) {
            return;
        }
        try {
            Clip c = load(id);
            if (c == null) {
                missing.add(id);
            } else {
                clips.put(id, c);
            }
        } catch (Throwable t) {
            audioDisabled = true;
        }
    }

    /** Untuk pengujian: apakah id sudah ditemukan sebagai file di classpath. */
    public static boolean resourceExists(String id) {
        return AudioManager.class.getResource(GameConfig.RESOURCE_ROOT + "/sounds/" + id + ".wav") != null;
    }

    public synchronized void playAmbient(String id) {
        play(id, Channel.AMBIENT, true);
    }

    public synchronized void playMusic(String id) {
        if (id.equals(currentMusicId) && currentMusic != null && currentMusic.isRunning()) {
            return;
        }
        stopMusic();
        Clip clip = play(id, Channel.MUSIC, true);
        if (clip != null) {
            currentMusic = clip;
            currentMusicId = id;
        }
    }

    public synchronized void stopMusic() {
        if (currentMusic != null) {
            currentMusic.stop();
        }
        currentMusic = null;
        currentMusicId = null;
    }

    /** Dipanggil saat pemain menggeser slider agar musik yang sedang berjalan langsung mengikuti. */
    public synchronized void refreshVolumes() {
        if (currentMusic != null) {
            applyVolume(currentMusic, Channel.MUSIC);
        }
    }

    public float effectiveVolume(Channel channel) {
        GameSettings s = GameSettings.getInstance();
        if (s.isMuted()) {
            return 0f;
        }
        float ch = switch (channel) {
            case MUSIC -> s.getMusicVolume();
            case SFX -> s.getSfxVolume();
            case AMBIENT -> s.getAmbientVolume();
        };
        return s.getMasterVolume() * ch;
    }

    private Clip play(String id, Channel channel, boolean loop) {
        if (audioDisabled || missing.contains(id)) {
            return null;
        }
        try {
            Clip clip = clips.get(id);
            if (clip == null) {
                clip = load(id);
                if (clip == null) {
                    missing.add(id);
                    return null;
                }
                clips.put(id, clip);
            }
            clip.stop();
            clip.setFramePosition(0);
            applyVolume(clip, channel);
            if (effectiveVolume(channel) <= 0f) {
                return clip;
            }
            if (loop) {
                clip.loop(Clip.LOOP_CONTINUOUSLY);
            } else {
                clip.start();
            }
            return clip;
        } catch (Throwable t) {
            // Mixer tidak ada (headless / driver bermasalah): matikan audio untuk sisa sesi.
            audioDisabled = true;
            System.err.println("[Audio] Audio dinonaktifkan: " + t);
            return null;
        }
    }

    private Clip load(String id) throws Exception {
        String path = GameConfig.RESOURCE_ROOT + "/sounds/" + id + ".wav";
        try (InputStream raw = AudioManager.class.getResourceAsStream(path)) {
            if (raw == null) {
                return null;
            }
            try (AudioInputStream in = AudioSystem.getAudioInputStream(new BufferedInputStream(raw))) {
                Clip clip = AudioSystem.getClip();
                clip.open(in);
                return clip;
            }
        }
    }

    private void applyVolume(Clip clip, Channel channel) {
        try {
            if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                float v = effectiveVolume(channel);
                float db = v <= 0.0001f ? gain.getMinimum() : (float) (20.0 * Math.log10(v));
                gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db)));
            }
        } catch (RuntimeException ignored) {
            // kontrol volume tidak tersedia pada perangkat ini
        }
    }
}

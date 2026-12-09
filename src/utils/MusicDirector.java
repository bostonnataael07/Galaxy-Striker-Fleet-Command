package utils;

import game.GameState;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Sutradara musik: memilih satu trek sesuai layar/wave dan melakukan crossfade antar-trek.
 * - Hanya SATU trek yang menjadi target pada satu waktu; trek lama memudar keluar selama FADE_SECONDS lalu berhenti.
 * - Berjalan di thread daemon sendiri (tick 40 ms) sehingga pemuatan WAV dan fade tidak membebani GameLoop.
 * - Volume = master x music dan Mute dibaca dari GameSettings pada setiap tick, jadi slider/mute berlaku langsung.
 * - Trek kemenangan dan Game Over diputar sekali; sisanya loop.
 * Bila perangkat audio tidak ada (mis. server tanpa suara) pemilihan trek tetap berjalan tetapi tidak ada suara.
 */
public final class MusicDirector {

    public static final double FADE_SECONDS = 1.2;
    private static final long TICK_MS = 40;
    private static final MusicDirector INSTANCE = new MusicDirector();

    private static final class Slot {
        final String id;
        Clip clip;
        double level;
        double target;
        boolean finishedOnce;
        boolean started;

        Slot(String id) {
            this.id = id;
        }
    }

    private final Map<String, Clip> cache = new HashMap<>();
    private final Set<String> missing = new HashSet<>();
    private final List<Slot> slots = new ArrayList<>();
    private String desired;
    private boolean intense;
    private GameState lastState = GameState.MENU;
    private int lastWave = 1;
    private boolean audioDisabled;
    private boolean enabled = true;
    private Thread thread;
    private volatile boolean running = true;

    private MusicDirector() {
    }

    public static MusicDirector getInstance() {
        return INSTANCE;
    }

    /** Pemetaan layar/wave -> trek. Murni (tanpa efek samping) agar mudah diuji. */
    public static String trackFor(GameState state, int wave, boolean intense) {
        if (state == null) {
            return SoundIds.MUSIC_MENU;
        }
        return switch (state) {
            case PREPARATION, FLEET_COMMAND -> SoundIds.MUSIC_PREPARATION;
            case TUTORIAL, TRAINING_ARENA -> SoundIds.MUSIC_GAMEPLAY;
            case PLAYING, PAUSED, STAGE_CLEAR -> {
                if (wave >= 15) {
                    yield SoundIds.MUSIC_FINAL_BOSS;
                }
                if (wave == 10) {
                    yield SoundIds.MUSIC_BOSS;
                }
                yield intense ? SoundIds.MUSIC_INTENSE : SoundIds.MUSIC_GAMEPLAY;
            }
            case FINAL_BOSS -> SoundIds.MUSIC_FINAL_BOSS;
            case VICTORY -> SoundIds.MUSIC_VICTORY;
            case GAME_OVER -> SoundIds.MUSIC_GAME_OVER;
            default -> SoundIds.MUSIC_MENU;
        };
    }

    public static boolean isOneShot(String id) {
        return SoundIds.MUSIC_VICTORY.equals(id) || SoundIds.MUSIC_GAME_OVER.equals(id);
    }

    /** Dipanggil GameManager setiap pergantian state. */
    public synchronized void onState(GameState state, int wave) {
        lastState = state;
        lastWave = wave;
        if (state != GameState.PLAYING) {
            intense = false;
        }
        select(trackFor(state, wave, intense));
    }

    /** Dipanggil BattleScreen (dengan histeresis) saat pertempuran memanas / mereda. */
    public synchronized void setIntensity(boolean value) {
        if (intense != value) {
            intense = value;
            select(trackFor(lastState, lastWave, intense));
        }
    }

    private void select(String id) {
        if (id.equals(desired)) {
            return;
        }
        desired = id;
        ensureThread();
    }

    public synchronized String getDesiredTrack() {
        return desired;
    }

    /** Trek yang saat ini benar-benar terdengar / sedang dimainkan (kosong bila tidak ada audio). */
    public synchronized List<String> getAudibleTracks() {
        List<String> r = new ArrayList<>();
        for (Slot s : slots) {
            if (s.clip != null && s.clip.isRunning() && s.level > 0.001) {
                r.add(s.id);
            }
        }
        return r;
    }

    public synchronized boolean isIntense() {
        return intense;
    }

    /** Untuk pengujian / mode tanpa audio: matikan thread tanpa memutus pemilihan trek. */
    public synchronized void setEnabled(boolean value) {
        enabled = value;
        if (!value) {
            stopAll();
        }
    }

    public synchronized void shutdown() {
        running = false;
        stopAll();
    }

    private void stopAll() {
        for (Slot s : slots) {
            if (s.clip != null) {
                s.clip.stop();
            }
        }
        slots.clear();
    }

    private void ensureThread() {
        if (thread != null || !enabled || audioDisabled) {
            return;
        }
        running = true;
        thread = new Thread(this::loop, "music-director");
        thread.setDaemon(true);
        thread.start();
    }

    private void loop() {
        while (running) {
            try {
                Thread.sleep(TICK_MS);
            } catch (InterruptedException e) {
                return;
            }
            try {
                synchronized (this) {
                    if (enabled && !audioDisabled) {
                        tick(TICK_MS / 1000.0);
                    }
                }
            } catch (Throwable t) {
                audioDisabled = true;
                System.err.println("[Music] Musik dinonaktifkan: " + t);
                return;
            }
        }
    }

    private void tick(double dt) {
        // 1. pastikan ada slot untuk trek yang diinginkan; slot lain memudar keluar
        Slot active = null;
        for (Slot s : slots) {
            if (s.id.equals(desired)) {
                active = s;
            }
        }
        if (desired != null && active == null) {
            active = new Slot(desired);
            active.clip = clipFor(desired);
            slots.add(active);
        }
        for (Slot s : slots) {
            s.target = s == active ? 1.0 : 0.0;
        }

        // 2. fade + volume + start/stop
        float vol = AudioManager.getInstance().effectiveVolume(AudioManager.Channel.MUSIC);
        for (Slot s : new ArrayList<>(slots)) {
            double step = dt / FADE_SECONDS;
            if (s.level < s.target) {
                s.level = Math.min(s.target, s.level + step);
            } else if (s.level > s.target) {
                s.level = Math.max(s.target, s.level - step);
            }
            if (s.clip == null) {
                if (s.target == 0 && s.level == 0) {
                    slots.remove(s);
                }
                continue;
            }
            setGain(s.clip, vol * s.level);
            boolean audible = vol * s.level > 0.0005;
            if (s.target == 0 && s.level == 0) {
                s.clip.stop();
                slots.remove(s);
                continue;
            }
            if (audible && !s.clip.isRunning() && !s.finishedOnce) {
                if (isOneShot(s.id)) {
                    if (s.started) {
                        s.finishedOnce = true;
                    } else {
                        s.clip.setFramePosition(0);
                        s.clip.start();
                        s.started = true;
                    }
                } else {
                    s.clip.loop(Clip.LOOP_CONTINUOUSLY);
                    s.started = true;
                }
            } else if (!audible && s.clip.isRunning()) {
                s.clip.stop();          // mute / volume 0: berhenti; dilanjutkan otomatis saat suara kembali
            }
        }
    }

    private static void setGain(Clip clip, double linear) {
        try {
            if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl c = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                double db = 20.0 * Math.log10(Math.max(linear, 0.0001));
                c.setValue((float) Math.max(c.getMinimum(), Math.min(c.getMaximum(), db)));
            }
        } catch (IllegalArgumentException ignored) {
            // kontrol tidak tersedia pada mixer ini
        }
    }

    private Clip clipFor(String id) {
        if (missing.contains(id)) {
            return null;
        }
        Clip c = cache.get(id);
        if (c != null) {
            return c;
        }
        String path = GameConfig.RESOURCE_ROOT + "/sounds/" + id + ".wav";
        try (InputStream raw = MusicDirector.class.getResourceAsStream(path)) {
            if (raw == null) {
                missing.add(id);
                System.err.println("[Music] Trek tidak ditemukan: " + id);
                return null;
            }
            try (AudioInputStream in = AudioSystem.getAudioInputStream(new BufferedInputStream(raw))) {
                Clip clip = AudioSystem.getClip();
                clip.open(in);
                cache.put(id, clip);
                return clip;
            }
        } catch (Throwable t) {
            audioDisabled = true;
            System.err.println("[Music] Audio tidak tersedia: " + t);
            return null;
        }
    }
}

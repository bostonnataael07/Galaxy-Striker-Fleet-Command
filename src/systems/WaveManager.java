package systems;

import combat.BattleWorld;
import game.Difficulty;
import objects.Enemy;
import objects.EnemyType;
import utils.GameConfig;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Menyusun dan menjalankan jadwal kemunculan musuh untuk satu wave.
 * Wave 1-9 dan 11-14 disusun di sini; wave 10 dan 15 adalah wave boss (ditangani sistem boss, Fase 4).
 * Tata letak memakai Random berbenih tetap (nomor wave) sehingga setiap wave konsisten dan dapat diuji.
 */
public class WaveManager {

    /** Satu kejadian spawn. */
    public static final class SpawnEvent {
        private final double time;
        private final EnemyType type;
        private final double x;
        private final double y;

        SpawnEvent(double time, EnemyType type, double x, double y) {
            this.time = time;
            this.type = type;
            this.x = x;
            this.y = y;
        }

        public double getTime() { return time; }
        public EnemyType getType() { return type; }
        public double getX() { return x; }
        public double getY() { return y; }
    }

    private static final double TOP = -55;

    private final int wave;
    private final Difficulty difficulty;
    private final List<SpawnEvent> events;
    private int next;
    private double clock;

    public WaveManager(int wave, Difficulty difficulty) {
        this.wave = wave;
        this.difficulty = difficulty;
        this.events = build(wave);
    }

    public static boolean isBossWave(int wave) {
        return wave == 10 || wave == 15;
    }

    public void update(double dt, BattleWorld world) {
        clock += dt;
        while (next < events.size() && events.get(next).time <= clock) {
            SpawnEvent e = events.get(next++);
            world.spawnEnemy(Enemy.create(e.type, e.x, e.y, difficulty, wave));
        }
    }

    public boolean isFinished() { return next >= events.size(); }
    public int getTotalEnemies() { return events.size(); }
    public int getSpawnedCount() { return next; }
    public List<SpawnEvent> getEvents() { return events; }

    // ------------------------------------------------------------------ definisi wave

    /** Jadwal spawn untuk wave tertentu (kosong untuk wave boss). */
    public static List<SpawnEvent> build(int wave) {
        List<SpawnEvent> ev = new ArrayList<>();
        Random rng = new Random(wave * 7919L);
        if (wave == 10) {
            ev.add(new SpawnEvent(2.0, EnemyType.BOSS_DESTROYER, 640, -170));
            return ev;
        }
        if (wave == 15) {
            ev.add(new SpawnEvent(1.5, EnemyType.BOSS_OVERLORD, 640, -230));
            ev.add(new SpawnEvent(14.0, EnemyType.BOSS_DESTROYER, 640, -170));
            return ev;
        }
        EnemyType S = EnemyType.SCOUT_FIGHTER;
        EnemyType I = EnemyType.INTERCEPTOR;
        EnemyType H = EnemyType.HEAVY_CRUISER;
        EnemyType B = EnemyType.BOMBER;
        EnemyType P = EnemyType.PHANTOM;
        EnemyType E = EnemyType.ELITE_GUARDIAN;

        switch (wave) {
            case 1 -> {
                line(ev, S, 4, 1.5);
                stream(ev, rng, S, 6, 8, 1.1);
            }
            case 2 -> {
                line(ev, S, 5, 1.0);
                stream(ev, rng, S, 6, 7, 0.9);
                stream(ev, rng, I, 3, 13, 1.4);
            }
            case 3 -> {
                vee(ev, S, 5, 1.0);
                stream(ev, rng, I, 5, 7, 1.0);
                line(ev, S, 6, 14);
                stream(ev, rng, S, 4, 20, 0.9);
            }
            case 4 -> {
                stream(ev, rng, S, 8, 1.0, 0.8);
                stream(ev, rng, I, 5, 7, 0.9);
                single(ev, H, 10, 640);
                vee(ev, S, 5, 18);
            }
            case 5 -> {
                sides(ev, rng, B, 3, 2, 3.5);
                line(ev, S, 6, 8);
                single(ev, H, 12, 400);
                single(ev, H, 15, 880);
                stream(ev, rng, I, 6, 20, 0.9);
            }
            case 6 -> {
                single(ev, H, 1, 300);
                single(ev, H, 3, 980);
                sides(ev, rng, B, 3, 7, 3.2);
                stream(ev, rng, I, 7, 12, 0.9);
                line(ev, S, 7, 22);
            }
            case 7 -> {
                stream(ev, rng, P, 4, 1, 2.2);
                line(ev, S, 7, 9);
                stream(ev, rng, I, 6, 13, 0.9);
                sides(ev, rng, B, 3, 18, 3.0);
                single(ev, H, 20, 640);
            }
            case 8 -> {
                single(ev, E, 1, 640);
                stream(ev, rng, P, 4, 6, 2.0);
                stream(ev, rng, I, 7, 12, 0.8);
                single(ev, H, 18, 300);
                single(ev, H, 21, 980);
                sides(ev, rng, B, 2, 24, 3.0);
            }
            case 9 -> {
                single(ev, E, 1, 350);
                single(ev, E, 3, 930);
                stream(ev, rng, P, 5, 7, 1.8);
                single(ev, H, 14, 640);
                sides(ev, rng, B, 3, 18, 3.0);
                stream(ev, rng, I, 7, 22, 0.8);
                line(ev, S, 6, 30);
            }
            default -> {   // 11..14: invasi lanjutan, semua tipe musuh
                int n = Math.max(1, wave - 10);
                // Fase 6: kepadatan diturunkan (wave 11: 22 -> 18 musuh, wave 14: 44 -> 30)
                stream(ev, rng, S, 5 + n, 1, 0.8);
                stream(ev, rng, I, 3 + (n * 3 + 1) / 2, 6, 0.9);
                for (int k = 0; k < 1 + (n + 1) / 2; k++) {
                    single(ev, H, 10 + k * 7, 200 + rng.nextInt(880));
                }
                stream(ev, rng, P, 2 + (n + 1) / 2, 14, 2.2);
                sides(ev, rng, B, 1 + (n + 1) / 2, 18, 3.4);
                for (int k = 0; k < (n + 1) / 2; k++) {
                    single(ev, E, 12 + k * 9, 320 + k * 480);
                }
            }
        }
        ev.sort(Comparator.comparingDouble(SpawnEvent::getTime));
        return ev;
    }

    // ------------------------------------------------------------------ pola formasi

    private static void line(List<SpawnEvent> ev, EnemyType t, int count, double t0) {
        for (int i = 0; i < count; i++) {
            double fx = count == 1 ? 0.5 : (double) i / (count - 1);
            ev.add(new SpawnEvent(t0 + i * 0.12, t, 180 + fx * (GameConfig.WIDTH - 360), TOP));
        }
    }

    private static void vee(List<SpawnEvent> ev, EnemyType t, int count, double t0) {
        for (int i = 0; i < count; i++) {
            double off = i - (count - 1) / 2.0;
            ev.add(new SpawnEvent(t0 + Math.abs(off) * 0.35, t, GameConfig.WIDTH / 2.0 + off * 120, TOP));
        }
    }

    private static void stream(List<SpawnEvent> ev, Random rng, EnemyType t, int count, double t0, double interval) {
        for (int i = 0; i < count; i++) {
            ev.add(new SpawnEvent(t0 + i * interval, t, 160 + rng.nextInt(GameConfig.WIDTH - 320), TOP));
        }
    }

    private static void sides(List<SpawnEvent> ev, Random rng, EnemyType t, int count, double t0, double interval) {
        for (int i = 0; i < count; i++) {
            ev.add(new SpawnEvent(t0 + i * interval, t, i % 2 == 0 ? 100 : GameConfig.WIDTH - 100, 110 + rng.nextInt(140)));
        }
    }

    private static void single(List<SpawnEvent> ev, EnemyType t, double time, double x) {
        ev.add(new SpawnEvent(time, t, x, TOP));
    }
}

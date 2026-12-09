package objects;

import combat.Projectile;
import game.Difficulty;
import ui.Theme;
import utils.AssetLoader;
import utils.AssetLoader.Category;
import utils.GameConfig;
import utils.SoundIds;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Boss: The Destroyer (wave 10) dan Galactic Overlord (wave 15, bersama The Destroyer).
 * Memakai siklus hidup Enemy (kematian, loot, hitung wave) sehingga wave boss selesai hanya bila SEMUA boss mati.
 * Tiga fase berdasarkan sisa HP (>66%, >33%, sisanya). Pergantian fase memberi jeda kebal singkat + gelombang kejut,
 * dan pola serang berubah. Selama tiba (arrival) boss kebal dan tidak menembak.
 */
public class Boss extends Enemy {

    public static final double TRANSITION_TIME = 1.6;
    private static final double[] PHASE_AT = {0.66, 0.33};

    private final boolean overlord;
    private final double arriveY;
    private int phase = 1;
    private double transition;
    private boolean arrived;
    private double timerA;
    private double timerB;
    private double spin;
    private double homeX;
    private boolean summoned;
    private double introAge;

    public Boss(EnemyType type, double x, double y, Difficulty d, int wave) {
        super(type, x, y, d, wave);
        this.overlord = type == EnemyType.BOSS_OVERLORD;
        this.arriveY = overlord ? 170 : 150;
        this.maxHp = Math.max(1, Math.round(maxHp * d.getBossHpMultiplier()));
        this.hp = maxHp;
        this.homeX = x;
        this.vy = 70;
        this.fireTimer = 1.5;
    }

    @Override public boolean isBoss() { return true; }
    public boolean isOverlord() { return overlord; }
    public int getPhase() { return phase; }
    public boolean isArrived() { return arrived; }
    public boolean isInTransition() { return transition > 0; }
    public String bossKey() { return overlord ? "GALACTIC_OVERLORD" : "THE_DESTROYER"; }

    @Override protected double deathTime() { return 1.8; }
    @Override protected double enrageTime() { return 1e9; }   // boss tidak "enrage" waktu; fasenya yang menaikkan tekanan

    /** Kebal saat tiba dan saat pergantian fase. */
    @Override
    public boolean isTargetable() {
        return arrived && transition <= 0 && active && life == Life.ACTIVE && hp > 0;
    }

    @Override
    protected void confineToArena() {
        // boss bergerak lewat polanya sendiri
    }

    @Override
    public void beginDeath() {
        if (life != Life.ACTIVE) return;
        super.beginDeath();
        if (world != null) {
            world.addShake(24);
            world.sfx(SoundIds.EXPLOSION);
            for (int i = 0; i < 9; i++) {
                double a = i * Math.PI * 2 / 9;
                world.addEffect(new Explosion(x + Math.cos(a) * type.getSize() * 0.3, y + Math.sin(a) * type.getSize() * 0.25,
                        type.getSize() * 0.55, 8, 0.05 + 0.02 * (i % 3)));
            }
            world.addEffect(new ShockRing(x, y, type.getSize() * 1.6, 1.0, new Color(255, 200, 120), false));
        }
    }

    @Override
    protected void updateMovement(double dt) {
        introAge += dt;
        spin += dt;
        if (!arrived) {
            y += 70 * dt;
            if (y >= arriveY) {
                y = arriveY;
                arrived = true;
                if (world != null) {
                    world.addShake(14);
                    world.sfx(SoundIds.BOSS_ARRIVAL);
                    world.addEffect(new ShockRing(x, y, 420, 0.9, new Color(255, 120, 90), false));
                    world.pushWarning(overlord ? "warn.boss.overlord" : "warn.boss.destroyer", 4, null);
                }
            }
            return;
        }
        double sway = overlord ? 330 : 380;
        double speed = (overlord ? 0.35 : 0.5) * (1 + 0.25 * (phase - 1));
        x = homeX + Math.sin(age * speed) * sway;
        y = arriveY + Math.sin(age * 0.9) * 14;
        if (transition > 0) {
            transition -= dt;
        } else {
            double frac = hp / maxHp;
            if (phase <= PHASE_AT.length && frac <= PHASE_AT[phase - 1]) {
                phase++;
                transition = TRANSITION_TIME;
                summoned = false;
                if (world != null) {
                    world.addShake(18);
                    world.sfx(SoundIds.BOSS_ARRIVAL);
                    world.addEffect(new ShockRing(x, y, 520, 1.0, new Color(255, 80, 80), true));
                    world.pushWarning("warn.boss.phase", 4, String.valueOf(phase));
                }
            }
        }
    }

    @Override
    protected void updateAttack(double dt) {
        if (!arrived || transition > 0) {
            return;
        }
        timerA -= dt;
        timerB -= dt;
        if (!summoned && phase >= 2) {
            summoned = true;
            summonEscort();
        }
        if (overlord) {
            overlordPattern();
        } else {
            destroyerPattern();
        }
    }

    private int dmg(double mul) {
        return Math.max(1, (int) Math.round(bulletDamage * mul));
    }

    private void burst(String sfx) {
        if (world != null) {
            world.sfx(sfx);
        }
    }

    private void destroyerPattern() {
        // A: tembakan terbidik 3 peluru (semua fase), makin rapat tiap fase
        if (timerA <= 0) {
            timerA = 1.7 - 0.3 * (phase - 1);
            double a = aimAngleToPlayer();
            int n = 2 + phase;
            for (int i = 0; i < n; i++) {
                double off = (i - (n - 1) / 2.0) * Math.toRadians(9);
                fire(Projectile.ENEMY_RED, x, y + 90, a + off, 300, dmg(1.0));
            }
            burst(SoundIds.BOSS_ATTACK);
        }
        // B: fase 1 kipas ke bawah dari meriam samping, fase 2 spiral, fase 3 bom + spiral
        if (timerB <= 0) {
            if (phase == 1) {
                timerB = 3.0;
                for (int i = -3; i <= 3; i++) {
                    fire(Projectile.ENEMY_ORB, x + i * 30, y + 80, Math.PI / 2 + Math.toRadians(i * 11), 230, dmg(0.8));
                }
            } else {
                timerB = phase == 2 ? 0.28 : 0.22;
                for (int k = 0; k < 2; k++) {
                    double a = spin * 2.4 + k * Math.PI;
                    fire(Projectile.ENEMY_PURPLE, x, y + 40, a, 240, dmg(0.7));
                }
                if (phase == 3 && ((int) (age * 10)) % 40 == 0 && world != null) {
                    double ang = aimAngleToPlayer();
                    world.spawnBomb(x, y + 80, Math.cos(ang) * 190, Math.sin(ang) * 190, dmg(1.6), 1.6, 110);
                }
            }
        }
    }

    private void overlordPattern() {
        // A: cincin peluru (jumlah naik per fase); celah bergeser agar bisa dilewati
        if (timerA <= 0) {
            timerA = 2.8 - 0.4 * (phase - 1);
            int n = 14 + 4 * phase;
            double gap = spin * 1.3;
            for (int i = 0; i < n; i++) {
                double a = gap + i * Math.PI * 2 / n;
                if (i % 7 == 0) continue;   // celah
                fire(Projectile.ENEMY_ORB, x, y + 60, a, 200 + 20 * phase, dmg(0.9));
            }
            burst(SoundIds.BOSS_ATTACK);
        }
        // B: dua tembakan terbidik berat; fase 2+ aliran rotasi rapat
        if (timerB <= 0) {
            if (phase == 1) {
                timerB = 1.9;
                double a = aimAngleToPlayer();
                fire(Projectile.ENEMY_PURPLE, x - 70, y + 80, a, 330, dmg(1.2));
                fire(Projectile.ENEMY_PURPLE, x + 70, y + 80, a, 330, dmg(1.2));
            } else {
                timerB = phase == 2 ? 0.20 : 0.15;
                double a = Math.PI / 2 + Math.sin(spin * 1.7) * 0.9;
                fire(Projectile.ENEMY_PURPLE, x - 90, y + 70, a, 300, dmg(0.7));
                fire(Projectile.ENEMY_PURPLE, x + 90, y + 70, Math.PI - a, 300, dmg(0.7));
                if (phase == 3 && ((int) (age * 10)) % 35 == 0 && world != null) {
                    double ang = aimAngleToPlayer();
                    world.spawnBomb(x, y + 100, Math.cos(ang) * 200, Math.sin(ang) * 200, dmg(1.7), 1.5, 120);
                }
            }
        }
    }

    private void summonEscort() {
        if (world == null) return;
        EnemyType t = overlord ? EnemyType.PHANTOM : EnemyType.INTERCEPTOR;
        int n = phase == 2 ? 2 : 3;
        for (int i = 0; i < n; i++) {
            Enemy e = Enemy.create(t, 340 + i * 300, -40 - i * 40, world.getDifficulty(), waveNo);
            world.spawnEnemy(e);
        }
    }

    @Override
    public String getBehaviorState() {
        return !arrived ? "ARRIVING" : transition > 0 ? "TRANSITION" : "PHASE" + phase;
    }

    @Override
    public void render(Graphics2D g) {
        int s = type.getSize();
        BufferedImage img = AssetLoader.getFit(Category.BOSSES, type.getSprite(), s, s);
        float a = life == Life.DYING ? (float) Math.max(0, dyingTimer / deathTime()) : 1f;
        if (a < 1f) Theme.setAlpha(g, a);
        if (img != null) {
            g.drawImage(img, (int) (x - img.getWidth() / 2.0), (int) (y - img.getHeight() / 2.0), null);
        } else {
            Theme.drawShipPlaceholder(g, x, y, s * 0.9, overlord ? new Color(170, 80, 230) : new Color(220, 70, 70));
        }
        if (flash > 0 && img != null) {
            Theme.setAlpha(g, 0.35f * a);
            g.setColor(Color.WHITE);
            g.fillOval((int) (x - s * 0.3), (int) (y - s * 0.3), (int) (s * 0.6), (int) (s * 0.6));
            Theme.setAlpha(g, a);
        }
        if (transition > 0) {   // aura kebal saat berganti fase / tiba
            double p = 0.5 + 0.5 * Math.sin(age * 18);
            g.setColor(new Color(255, 90, 90, (int) (60 + 70 * p)));
            g.setStroke(new java.awt.BasicStroke(4f));
            g.drawOval((int) (x - s * 0.5), (int) (y - s * 0.42), s, (int) (s * 0.84));
            g.setStroke(new java.awt.BasicStroke(1f));
        }
        if (a < 1f) Theme.resetAlpha(g);
    }

    /** Batas HP tiap fase (untuk HUD). */
    public static double[] phaseMarks() { return PHASE_AT.clone(); }

    /** Posisi arena kosong agar tes dapat memastikan boss tidak keluar layar. */
    public boolean insideArena() {
        return x > 0 && x < GameConfig.WIDTH && y > 0 && y < GameConfig.HEIGHT;
    }
}

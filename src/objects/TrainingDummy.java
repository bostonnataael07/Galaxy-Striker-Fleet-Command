package objects;

import game.Difficulty;
import ui.Theme;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

/**
 * Target latihan (Mode Latihan): diam, tidak menembak, tidak menabrak, HP besar dan terlihat. Bila HP habis,
 * dummy langsung pulih penuh (hitungan "reset" naik) sehingga pengamatan damage tidak terputus.
 * Hanya dibuat oleh layar latihan; tidak pernah muncul di Campaign.
 */
public class TrainingDummy extends Enemy {

    public static final int DEFAULT_HP = 4000;

    private long totalDamage;
    private int hits;
    private int resets;
    private int lastHit;
    private double lastHitTimer;

    public TrainingDummy(double x, double y) {
        super(EnemyType.HEAVY_CRUISER, x, y, Difficulty.EASY, 1);
        this.maxHp = DEFAULT_HP;
        this.hp = DEFAULT_HP;
        this.entered = true;
    }

    @Override
    protected void updateMovement(double dt) {
        // diam
    }

    @Override
    protected void updateAttack(double dt) {
        // tidak menembak
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        lastHitTimer = Math.max(0, lastHitTimer - dt);
    }

    @Override
    public int takeDamage(int raw, double armorPierce) {
        int dealt = super.takeDamage(raw, armorPierce);
        if (dealt > 0) {
            totalDamage += dealt;
            hits++;
            lastHit = dealt;
            lastHitTimer = 0.8;
            if (hp <= 0) {
                hp = maxHp;      // dummy tidak pernah mati
                resets++;
            }
        }
        return dealt;
    }

    public long getTotalDamage() { return totalDamage; }
    public int getHits() { return hits; }
    public int getResets() { return resets; }
    public int getLastHit() { return lastHit; }

    /** Mengosongkan statistik dan memulihkan HP. */
    public void resetStats() {
        totalDamage = 0;
        hits = 0;
        resets = 0;
        lastHit = 0;
        hp = maxHp;
    }

    @Override
    public void render(Graphics2D g) {
        double realMax = maxHp;
        maxHp = hp;               // bar kecil bawaan Enemy tidak ikut digambar; dummy memakai bar besar sendiri
        super.render(g);
        maxHp = realMax;
        int s = type.getSize();
        int bw = (int) (s * 1.1);
        int bx = (int) (x - bw / 2.0);
        int by = (int) (y - s / 2.0 - 22);
        Theme.drawBar(g, bx, by, bw, 9, hp / maxHp, Theme.DANGER);
        g.setFont(Theme.font(Font.BOLD, 11));
        g.setColor(Theme.WHITE);
        String t = (int) Math.ceil(hp) + " / " + (int) maxHp;
        g.drawString(t, (int) (x - g.getFontMetrics().stringWidth(t) / 2.0), by - 3);
        g.setColor(Theme.DIM);
        String a = "ARMOR " + armor;
        g.drawString(a, (int) (x - g.getFontMetrics().stringWidth(a) / 2.0), (int) (y + s / 2.0 + 14));
        if (lastHitTimer > 0) {
            g.setColor(new Color(255, 235, 120, (int) (255 * Math.min(1, lastHitTimer / 0.4))));
            g.setFont(Theme.font(Font.BOLD, 15));
            String d = "-" + lastHit;
            g.drawString(d, (int) (x - g.getFontMetrics().stringWidth(d) / 2.0), (int) (y - s / 2.0 - 40 - (0.8 - lastHitTimer) * 16));
        }
    }
}

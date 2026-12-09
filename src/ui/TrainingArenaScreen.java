package ui;

import combat.BattleWorld;
import combat.FleetCombat;
import combat.WeaponTier;
import fleet.FleetManager;
import fleet.FleetShip;
import fleet.ShipType;
import fleet.WeaponProfile;
import game.Difficulty;
import game.GameManager;
import game.GameState;
import objects.Bullet;
import objects.Enemy;
import objects.TrainingDummy;
import systems.ResourceManager;
import utils.AssetLoader;
import utils.GameConfig;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static utils.LanguageManager.t;

/**
 * Arena Mode Latihan: menguji satu kapal atau seluruh armada terhadap target latihan (dummy) dengan HP terlihat.
 * Seluruh dunia pertempuran ini MANDIRI: armada adalah salinan armada latihan, resource adalah ResourceManager
 * kosong sekali pakai, statistik adalah SessionStats sendiri. Tidak menyentuh GameSession, profil, save, atau
 * progres Campaign.
 */
public class TrainingArenaScreen implements Screen {

    private final GameManager game;
    private final SpaceBackground background = new SpaceBackground(AssetLoader.backgroundForWave(1), 0.30);
    private final Set<Integer> keys = new HashSet<>();
    private final List<HoloButton> buttons = new ArrayList<>();
    private final List<TrainingDummy> dummies = new ArrayList<>();

    private BattleWorld world;
    private FleetManager testFleet;
    private ShipType only;            // null = seluruh armada
    private double statTime;
    private double time;
    private final java.util.Random shakeRng = new Random();

    public TrainingArenaScreen(GameManager game) {
        this.game = game;
        buttons.add(new HoloButton("@training.arena.reset", 1000, 14, 140, 34, this::resetStats));
        buttons.add(new HoloButton("@common.back", 1150, 14, 120, 34, this::leave));
    }

    /** Dipanggil layar Fleet Command sebelum pindah state: kapal yang diuji (null = seluruh armada). */
    public void setTarget(ShipType only) {
        this.only = only;
    }

    public BattleWorld getWorld() { return world; }
    public FleetManager getTestFleet() { return testFleet; }
    public List<TrainingDummy> getDummies() { return dummies; }
    public ShipType getOnly() { return only; }
    public double getStatTime() { return statTime; }

    @Override
    public void onEnter() {
        keys.clear();
        time = 0;
        build();
    }

    /** Membangun dunia uji dari armada latihan (salinan; armada latihan asli dan Campaign tidak berubah). */
    void build() {
        testFleet = game.getTrainingFleet().copyForTest(only);
        // resource sekali pakai: apa pun yang "terambil" di arena ini tidak pernah masuk ke Campaign
        world = new BattleWorld(Difficulty.EASY, 1, 99, WeaponTier.NORMAL, new ResourceManager(), new Random(7));
        world.getPlayer().setPosition(930, GameConfig.HEIGHT - 150);   // di kanan agar panel statistik (kiri) tidak menutupi armada
        world.setFleet(testFleet);
        dummies.clear();
        double[] xs = {300, 640, 980};
        for (double x : xs) {
            TrainingDummy d = new TrainingDummy(x, 175);
            d.attach(world);
            world.getEnemies().add(d);
            dummies.add(d);
        }
        statTime = 0;
    }

    /** Statistik 0 dan HP dummy penuh; kapal uji tidak diulang dari awal. */
    public void resetStats() {
        for (TrainingDummy d : dummies) {
            d.resetStats();
        }
        for (FleetShip s : testFleet.getShips()) {
            s.resetWaveStats();
        }
        statTime = 0;
    }

    private void leave() {
        game.changeState(GameState.FLEET_COMMAND);
    }

    @Override
    public void update(double dt) {
        time += dt;
        for (HoloButton b : buttons) {
            b.update(dt);
        }
        if (world == null) {
            return;
        }
        background.update(dt);
        double ix = 0;
        double iy = 0;
        if (keys.contains(KeyEvent.VK_A) || keys.contains(KeyEvent.VK_LEFT)) ix -= 1;
        if (keys.contains(KeyEvent.VK_D) || keys.contains(KeyEvent.VK_RIGHT)) ix += 1;
        if (keys.contains(KeyEvent.VK_W) || keys.contains(KeyEvent.VK_UP)) iy -= 1;
        if (keys.contains(KeyEvent.VK_S) || keys.contains(KeyEvent.VK_DOWN)) iy += 1;
        world.getPlayer().setMoveInput(ix, iy);
        world.getPlayer().setFiring(keys.contains(KeyEvent.VK_SPACE));
        world.update(dt);
        statTime += dt;
    }

    // ------------------------------------------------------------------ render

    @Override
    public void render(Graphics2D g, int w, int h) {
        background.render(g, w, h);
        if (world == null) {
            return;
        }
        for (Enemy e : world.getEnemies()) e.render(g);
        for (Bullet b : world.getBullets()) b.render(g);
        if (world.getFleetCombat() != null) world.getFleetCombat().render(g);
        world.getPlayer().render(g);
        for (objects.GameObject fx : world.getEffects()) fx.render(g);

        drawStats(g);
        for (HoloButton b : buttons) {
            b.draw(g);
        }
    }

    private void drawStats(Graphics2D g) {
        List<FleetShip> rows = new ArrayList<>();
        for (FleetShip s : testFleet.getShips()) {
            if (s.isRecruited()) {
                rows.add(s);
            }
        }
        boolean single = only != null;
        int pw = 590;
        int ph = single ? 226 : 66 + rows.size() * 40 + 40;
        Theme.drawPanel(g, 10, 258, pw, ph, null);
        int x = 26;
        int y = 282;
        g.setFont(Theme.font(Font.BOLD, 14));
        g.setColor(Theme.CYAN);
        g.drawString(single ? t("training.arena.single", t(only.nameKey())) : t("training.arena.all"), x, y);
        g.setFont(Theme.font(Font.PLAIN, 12));
        g.setColor(Theme.DIM);
        String tier = t("training.arena.tier", world.getPlayer().getEffectiveTier().getLabel());
        g.drawString(tier, x + 590 - 36 - g.getFontMetrics().stringWidth(tier), y);
        y += 20;
        double secs = Math.max(0.001, statTime);
        long total = 0;
        for (FleetShip s : rows) {
            WeaponProfile wp = s.getWeapon();
            total += s.getWaveDamage();
            g.setFont(Theme.font(Font.BOLD, 13));
            g.setColor(Theme.WHITE);
            g.drawString(t(s.getType().nameKey()) + "  Lv" + s.getLevel() + "  -  " + t(s.getType().weaponNameKey())
                    + " (" + t("fleet.weapon.level", s.getWeaponLevel(), s.getMaxWeaponLevel()) + ")", x, y);
            y += 16;
            g.setFont(Theme.font(Font.PLAIN, 12));
            g.setColor(Theme.DIM);
            String dmg = wp.isBomb() ? t("training.arena.bomb", wp.damageOf(0), wp.shotsFor(), Math.round(wp.blastRadius))
                    : t("training.arena.bullets", wp.shotsFor(), wp.damageOf(0), Math.round(wp.armorPierce * 100));
            g.drawString(dmg + "  |  " + String.format("%.2f", 1.0 / wp.interval) + "/s  |  "
                    + t("training.arena.fired", s.getWaveShots()) + "  |  "
                    + t("training.arena.dealt", s.getWaveDamage()) + "  |  DPS " + String.format("%.0f", s.getWaveDamage() / secs), x, y);
            y += 18;
            if (single) {
                g.setColor(Theme.PURPLE);
                g.drawString(wp.isBomb() ? t("training.arena.patternbomb")
                        : t("training.arena.pattern", Math.round(wp.spreadDeg), Math.round(wp.speed), wp.pierce), x, y);
                y += 16;
                g.setColor(Theme.DIM);
                String d = t(s.getType().weaponDescKey());
                int cut = d.length() > 92 ? d.lastIndexOf(' ', 92) : -1;
                if (cut > 0) {
                    g.drawString(d.substring(0, cut), x, y);
                    y += 15;
                    String rest = d.substring(cut + 1);
                    g.drawString(rest.length() > 100 ? rest.substring(0, 97) + "..." : rest, x, y);
                } else {
                    g.drawString(d, x, y);
                }
                y += 16;
            }
            y += 4;
        }
        g.setFont(Theme.font(Font.BOLD, 13));
        g.setColor(Theme.OK);
        long hits = 0;
        for (TrainingDummy d : dummies) {
            hits += d.getHits();
        }
        g.drawString(t("training.arena.total", total, String.format("%.0f", total / secs), hits, String.format("%.0f", statTime)), x, y + 2);

        // petunjuk kontrol
        g.setFont(Theme.font(Font.PLAIN, 12));
        g.setColor(Theme.alpha(Theme.DIM, 0.9));
        g.drawString(t("training.arena.keys"), 14, 700);
        g.setColor(Theme.alpha(Theme.WARN, 0.9));
        g.drawString(t("training.arena.note"), 14, 716);
    }

    // ------------------------------------------------------------------ input

    @Override
    public void keyPressed(int code) {
        boolean first = keys.add(code);
        if (!first) {
            return;
        }
        if (code == KeyEvent.VK_ESCAPE) {
            leave();
        } else if (code == KeyEvent.VK_R) {
            resetStats();
        } else if (code >= KeyEvent.VK_1 && code <= KeyEvent.VK_4 && world != null) {
            world.getPlayer().getWeapon().setTier(WeaponTier.values()[code - KeyEvent.VK_1]);
        } else if (code == KeyEvent.VK_F && testFleet != null) {
            fleet.FleetCommand[] c = fleet.FleetCommand.values();
            testFleet.setCommand(c[(testFleet.getCommand().ordinal() + 1) % c.length]);
        } else if (code == KeyEvent.VK_G && testFleet != null) {
            fleet.Formation[] f = fleet.Formation.values();
            testFleet.setFormation(f[(testFleet.getFormation().ordinal() + 1) % f.length]);
        }
    }

    @Override
    public void keyReleased(int code) {
        keys.remove(code);
    }

    @Override
    public void mouseMoved(int x, int y) {
        for (HoloButton b : buttons) {
            b.mouseMoved(x, y);
        }
    }

    @Override
    public void mousePressed(int x, int y, int button) {
        if (button != MouseEvent.BUTTON1) {
            return;
        }
        for (HoloButton b : buttons) {
            if (b.press(x, y)) {
                return;
            }
        }
    }

    @Override
    public void mouseReleased(int x, int y, int button) {
        if (button != MouseEvent.BUTTON1) {
            return;
        }
        for (HoloButton b : new ArrayList<>(buttons)) {
            if (b.release(x, y)) {
                return;
            }
        }
    }

    @Override
    public void focusLost() {
        keys.clear();
    }
}

package ui;

import static utils.LanguageManager.t;

import combat.Ability;
import combat.BattleWorld;
import combat.WeaponTier;
import game.Difficulty;
import game.GameManager;
import game.GameSession;
import game.GameState;
import objects.Bullet;
import objects.Enemy;
import objects.EnemyType;
import objects.GameObject;
import objects.Player;
import objects.PowerUp;
import systems.ResourceManager;
import utils.AssetLoader;
import utils.GameSettings;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Tutorial interaktif 10 langkah di arena latihan (BattleWorld sungguhan, tanpa wave). Langkah 1-7 selesai
 * saat pemain benar-benar melakukan aksinya; langkah 8-10 (armada, formasi, repair) berupa penjelasan dengan
 * tombol menuju Fleet Command Center. Pemain dapat melanjutkan, mengulang langkah, atau melewati seluruh tutorial.
 */
public class TutorialScreen implements Screen {

    public static final int STEPS = 10;

    private final GameManager game;
    private final SpaceBackground background = new SpaceBackground(AssetLoader.backgroundForWave(1), 0.35);
    private final HUD hud = new HUD();
    private final Set<Integer> keys = new HashSet<>();
    private final List<HoloButton> buttons = new ArrayList<>();
    private final HoloButton next;
    private final HoloButton repeat;
    private final HoloButton fleet;

    private BattleWorld world;
    private GameSession sandbox;
    private int step;
    private boolean done;
    private boolean stepComplete;
    private double time;
    private double travelled;
    private double lastX;
    private double lastY;
    private int killsAtStart;
    private double doneTimer;

    public TutorialScreen(GameManager game) {
        this.game = game;
        background.setSpeedScale(4.0);
        next = add(new HoloButton("@common.next", 720, 326, 140, 44, this::advance));
        repeat = add(new HoloButton("@tutorial.repeat", 300, 326, 200, 44, this::restartStep));
        add(new HoloButton("@tutorial.skip", 870, 326, 110, 44, this::finish));
        fleet = add(new HoloButton("@tutorial.openfleet", 510, 326, 200, 44, () -> {
            game.changeState(GameState.FLEET_COMMAND);
        }));
    }

    private HoloButton add(HoloButton b) {
        buttons.add(b);
        return b;
    }

    // ------------------------------------------------------------------ logika (publik agar dapat diuji)

    @Override
    public void onEnter() {
        sandbox = new GameSession("Tutorial", Difficulty.EASY);
        step = 0;
        done = false;
        time = 0;
        doneTimer = 0;
        keys.clear();
        resetWorld();
        beginStep();
    }

    private void resetWorld() {
        ResourceManager res = ResourceManager.startingFor(Difficulty.EASY);
        world = new BattleWorld(Difficulty.EASY, 1, 3, WeaponTier.NORMAL, res, new Random(11));
        world.setSoundEnabled(true);
        world.setFleet(null);
        lastX = world.getPlayer().getX();
        lastY = world.getPlayer().getY();
        travelled = 0;
    }

    private void beginStep() {
        stepComplete = false;
        doneTimer = 0;
        Player p = world.getPlayer();
        killsAtStart = world.getKills();
        travelled = 0;
        lastX = p.getX();
        lastY = p.getY();
        switch (step) {
            case 1, 2 -> spawnDummy();
            case 5 -> p.addUltCharge(Player.MAX_ULT);
            case 6 -> world.getPowerUps().add(new PowerUp(PowerUp.Type.REPAIR, p.getX(), p.getY() - 220));
            default -> { }
        }
        if (step == 2) {
            p.getWeapon().setTier(WeaponTier.TRIPLE);
        }
    }

    private void spawnDummy() {
        Enemy e = Enemy.create(EnemyType.SCOUT_FIGHTER, 640, 160, Difficulty.EASY, 1);
        world.spawnEnemy(e);
    }

    public int getStep() { return step; }
    public boolean isDone() { return done; }
    public boolean isStepComplete() { return stepComplete; }
    public BattleWorld getWorld() { return world; }

    /** Langkah 8-10 hanya penjelasan: selalu dianggap selesai. */
    public static boolean isInfoStep(int step) {
        return step >= 7;
    }

    private void checkGoal() {
        if (stepComplete || done) {
            return;
        }
        Player p = world.getPlayer();
        boolean ok = switch (step) {
            case 0 -> travelled > 450;
            case 1 -> world.getKills() > killsAtStart;
            case 2 -> world.getKills() > killsAtStart && p.getWeapon().getTier() == WeaponTier.TRIPLE;
            case 3 -> p.getBubbleTimer() > 0;
            case 4 -> p.getOverchargeTimer() > 0;
            case 5 -> p.getUltCharge() < Player.MAX_ULT * 0.5;
            case 6 -> world.getPowerUps().isEmpty();
            default -> true;
        };
        if (ok) {
            stepComplete = true;
        }
    }

    private void advance() {
        if (!stepComplete && !isInfoStep(step)) {
            return;
        }
        if (step >= STEPS - 1) {
            finish();
            return;
        }
        step++;
        beginStep();
    }

    private void restartStep() {
        world.getEnemies().clear();
        world.getPowerUps().clear();
        world.getBullets().clear();
        beginStep();
    }

    private void finish() {
        done = true;
        GameSettings s = GameSettings.getInstance();
        s.setTutorialSeen(true);
        s.save();
        GameState back = game.getReturnState();
        game.changeState(back == null || back == GameState.TUTORIAL ? GameState.MANUAL : back);
    }

    // ------------------------------------------------------------------ update/render

    @Override
    public void update(double dt) {
        time += dt;
        background.update(dt);
        for (HoloButton b : buttons) {
            b.update(dt);
        }
        if (world == null) {
            return;
        }
        Player p = world.getPlayer();
        double ix = 0, iy = 0;
        if (keys.contains(KeyEvent.VK_A) || keys.contains(KeyEvent.VK_LEFT)) ix -= 1;
        if (keys.contains(KeyEvent.VK_D) || keys.contains(KeyEvent.VK_RIGHT)) ix += 1;
        if (keys.contains(KeyEvent.VK_W) || keys.contains(KeyEvent.VK_UP)) iy -= 1;
        if (keys.contains(KeyEvent.VK_S) || keys.contains(KeyEvent.VK_DOWN)) iy += 1;
        p.setMoveInput(ix, iy);
        p.setFiring(keys.contains(KeyEvent.VK_SPACE));
        world.update(dt);
        // arena latihan: pemain tidak bisa kalah, target latihan muncul lagi bila hancur
        if (p.getHp() < 40) {
            p.heal(60);
        }
        if ((step == 1 || step == 2) && world.getEnemies().isEmpty() && !stepComplete) {
            spawnDummy();
        }
        travelled += Math.hypot(p.getX() - lastX, p.getY() - lastY);
        lastX = p.getX();
        lastY = p.getY();
        checkGoal();
        next.setEnabled(stepComplete || isInfoStep(step));
        fleet.setEnabled(step >= 7);
    }

    @Override
    public void render(Graphics2D g, int w, int h) {
        background.render(g, w, h);
        if (world == null) {
            return;
        }
        for (PowerUp p : world.getPowerUps()) p.render(g);
        for (Enemy e : world.getEnemies()) e.render(g);
        for (Bullet b : world.getBullets()) b.render(g);
        world.getPlayer().render(g);
        for (GameObject fx : world.getEffects()) fx.render(g);
        hud.render(g, world, sandbox, 1, 0, time);

        Theme.drawPanel(g, 300, 120, 680, 190, t("tutorial.title", step + 1, STEPS));
        g.setFont(Theme.font(Font.BOLD, 26));
        g.setColor(Theme.CYAN);
        g.drawString(t("tutorial.step." + step + ".title"), 330, 190);
        g.setFont(Theme.font(Font.PLAIN, 16));
        g.setColor(Theme.WHITE);
        drawWrapped(g, t("tutorial.step." + step + ".body"), 330, 220, 620, 22);
        g.setFont(Theme.font(Font.BOLD, 15));
        boolean ok = stepComplete || isInfoStep(step);
        g.setColor(ok ? Theme.OK : Theme.WARN);
        String goal = ok ? t("tutorial.done") : t("tutorial.goal", t("tutorial.step." + step + ".goal"));
        g.drawString(goal, 330, 290);
        // indikator langkah
        for (int i = 0; i < STEPS; i++) {
            g.setColor(i < step ? Theme.OK : i == step ? Theme.CYAN : Theme.alpha(Theme.DIM, 0.35));
            g.fillRoundRect(300 + i * 68, 384, 60, 7, 6, 6);
        }
        for (HoloButton b : buttons) {
            if (b == fleet && step < 7) {
                continue;
            }
            b.draw(g);
        }
    }

    private void drawWrapped(Graphics2D g, String text, int x, int y, int width, int lineH) {
        java.awt.FontMetrics fm = g.getFontMetrics();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String trial = line.length() == 0 ? word : line + " " + word;
            if (fm.stringWidth(trial) > width) {
                g.drawString(line.toString(), x, y);
                y += lineH;
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(trial);
            }
        }
        if (line.length() > 0) {
            g.drawString(line.toString(), x, y);
        }
    }

    // ------------------------------------------------------------------ input

    @Override
    public void keyPressed(int code) {
        boolean first = keys.add(code);
        if (!first || world == null) {
            return;
        }
        if (code == KeyEvent.VK_ESCAPE) {
            finish();
            return;
        }
        if (code == KeyEvent.VK_ENTER && (stepComplete || isInfoStep(step))) {
            advance();
            return;
        }
        if (code == KeyEvent.VK_Q) {
            world.activateUltimate();
            return;
        }
        Ability a = Ability.fromKey(code);
        if (a != null && (a == Ability.EMERGENCY_SHIELD || a == Ability.WEAPON_OVERCHARGE)) {
            world.useAbility(a);
        }
    }

    @Override
    public void keyReleased(int code) {
        keys.remove(code);
    }

    @Override
    public void focusLost() {
        keys.clear();
    }

    @Override
    public void mouseMoved(int x, int y) {
        for (HoloButton b : buttons) b.mouseMoved(x, y);
    }

    @Override
    public void mousePressed(int x, int y, int button) {
        for (HoloButton b : new ArrayList<>(buttons)) if (b.press(x, y)) return;
    }

    @Override
    public void mouseReleased(int x, int y, int button) {
        for (HoloButton b : new ArrayList<>(buttons)) if (b.release(x, y)) return;
    }
}

package ui;

import static utils.LanguageManager.t;
import combat.Ability;
import combat.BattleWorld;
import game.GameManager;
import game.GameSession;
import game.GameState;
import game.Difficulty;
import objects.Bullet;
import objects.Enemy;
import objects.GameObject;
import objects.PowerUp;
import systems.StageManager;
import systems.StageManager.Status;
import systems.WaveManager;
import utils.AssetLoader;
import utils.AudioManager;
import utils.GameConfig;
import utils.GameSettings;
import utils.SoundIds;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * Layar pertempuran. Input -> Player, menggambar BattleWorld + HUD, dan menampilkan overlay
 * (intro wave, pause, stage clear). Hanya Pause yang membekukan dunia; overlay lain tidak.
 */
public class BattleScreen implements Screen {

    private final GameManager game;
    private final HUD hud = new HUD();
    private final SpaceBackground background = new SpaceBackground(AssetLoader.backgroundForWave(1), 0.30);
    private final Set<Integer> keys = new HashSet<>();
    private final Random random = new Random();

    private StageManager stage;
    private boolean paused;
    private boolean leftForGameOver;
    private double time;

    private final List<HoloButton> pauseButtons = new ArrayList<>();
    private final List<HoloButton> endButtons = new ArrayList<>();
    private HoloButton soundButton;
    private StageManager builtFor;

    public BattleScreen(GameManager game) {
        this.game = game;
        background.setSpeedScale(6.0);
    }

    // ------------------------------------------------------------------ siklus

    @Override
    public void onEnter() {
        GameSession session = game.getSession();
        if (session == null) {
            game.beginSession(game.getPendingPlayerName(), Difficulty.EASY);
            session = game.getSession();
        }
        stage = new StageManager(session, random);
        background.setImage(AssetLoader.backgroundForWave(session.getCurrentWave()));
        keys.clear();
        paused = false;
        leftForGameOver = false;
        time = 0;
        buildPauseButtons();
        endButtons.clear();
        builtFor = null;
    }

    private void buildPauseButtons() {
        pauseButtons.clear();
        int x = 500;
        pauseButtons.add(new HoloButton("@pause.resume", x, 290, 280, 52, () -> setPaused(false)));
        soundButton = new HoloButton("", x, 356, 280, 52, () -> {
            GameSettings s = GameSettings.getInstance();
            s.setMuted(!s.isMuted());
            AudioManager.getInstance().refreshVolumes();
            s.save();
        });
        pauseButtons.add(soundButton);
        HoloButton quit = new HoloButton("@pause.quit", x, 422, 280, 52, () -> {
            game.clearSession();
            game.changeState(GameState.MENU);
        });
        quit.setAccent(Theme.DANGER);
        pauseButtons.add(quit);
    }

    private void setPaused(boolean p) {
        if (p == paused || stage == null) {
            return;
        }
        Status st = stage.getStatus();
        if (p && (st == Status.CLEARED || st == Status.FAILED || st == Status.VICTORY)) {
            return;   // tidak perlu pause saat panel hasil tampil
        }
        paused = p;
        keys.clear();
        stage.getWorld().getPlayer().setFiring(false);
        stage.getWorld().getPlayer().setMoveInput(0, 0);
        AudioManager.getInstance().playSfx(p ? SoundIds.UI_OPEN : SoundIds.UI_CLOSE);
    }

    @Override
    public void update(double dt) {
        time += dt;
        for (HoloButton b : pauseButtons) {
            b.update(dt);
        }
        for (HoloButton b : endButtons) {
            b.update(dt);
        }
        if (stage == null) {
            return;
        }
        if (soundButton != null) {
            soundButton.setLabel(GameSettings.getInstance().isMuted() ? "SOUND: OFF" : "SOUND: ON");
        }
        if (paused) {
            return;
        }
        background.update(dt);
        applyInput();
        stage.update(dt);

        if (stage.isPanelReady()) {
            if (stage.getStatus() == Status.VICTORY && !leftForGameOver) {
                leftForGameOver = true;
                game.changeState(GameState.VICTORY);
            } else if (stage.getStatus() == Status.FAILED && !leftForGameOver) {
                leftForGameOver = true;
                game.changeState(GameState.GAME_OVER);
            } else if (builtFor != stage && stage.getStatus() != Status.FAILED && stage.getStatus() != Status.VICTORY) {
                buildEndButtons();
                builtFor = stage;
            }
        }
    }

    private void applyInput() {
        double ix = 0;
        double iy = 0;
        if (keys.contains(KeyEvent.VK_A) || keys.contains(KeyEvent.VK_LEFT)) ix -= 1;
        if (keys.contains(KeyEvent.VK_D) || keys.contains(KeyEvent.VK_RIGHT)) ix += 1;
        if (keys.contains(KeyEvent.VK_W) || keys.contains(KeyEvent.VK_UP)) iy -= 1;
        if (keys.contains(KeyEvent.VK_S) || keys.contains(KeyEvent.VK_DOWN)) iy += 1;
        stage.getWorld().getPlayer().setMoveInput(ix, iy);
        stage.getWorld().getPlayer().setFiring(keys.contains(KeyEvent.VK_SPACE));
    }

    private void buildEndButtons() {
        endButtons.clear();
        if (stage.getStatus() == Status.CLEARED) {
            endButtons.add(new HoloButton("@battle.clear.next", 500, 656, 280, 44, () -> {
                game.getSession().advanceWave();
                game.changeState(GameState.PREPARATION);
            }));
        }
    }

    @Override
    public void focusLost() {
        setPaused(true);
    }

    // ------------------------------------------------------------------ render

    @Override
    public void render(Graphics2D g, int w, int h) {
        background.render(g, w, h);
        if (stage == null) {
            return;
        }
        BattleWorld world = stage.getWorld();

        // goyangan layar
        double sh = world.getShake();
        java.awt.geom.AffineTransform saved = g.getTransform();
        if (sh > 0.2 && !paused) {
            g.translate((random.nextDouble() - 0.5) * sh, (random.nextDouble() - 0.5) * sh);
        }
        for (PowerUp p : world.getPowerUps()) p.render(g);
        for (Enemy e : world.getEnemies()) e.render(g);
        for (Bullet b : world.getBullets()) b.render(g);
        if (world.getFleetCombat() != null) world.getFleetCombat().render(g);
        world.getPlayer().render(g);
        for (GameObject fx : world.getEffects()) fx.render(g);
        g.setTransform(saved);

        GameSession session = game.getSession();
        hud.drawDamageVignette(g, world.getDamageFlash());
        hud.render(g, world, session, stage.getWave(), session.getScore(), time);
        renderStatusOverlay(g, w, h);

        if (paused) {
            renderPause(g, w, h);
        }
    }

    private void renderStatusOverlay(Graphics2D g, int w, int h) {
        Status st = stage.getStatus();
        if (st == Status.INTRO) {
            double t = stage.getTimer();
            float a = (float) Math.max(0, Math.min(1, Math.min(t / 0.4, (StageManager.INTRO_TIME - t) / 0.5)));
            Font big = Theme.font(Font.BOLD, 64);
            g.setFont(big);
            String title = t("battle.wave", stage.getWave());
            int tw = Theme.spacedWidth(g, title, 8);
            Theme.setAlpha(g, a);
            g.setColor(Theme.CYAN);
            Theme.drawSpaced(g, title, w / 2 - tw / 2, 330, 8);
            g.setFont(Theme.font(Font.BOLD, 18));
            g.setColor(Theme.WHITE);
            String sub = WaveManager.isBossWave(stage.getWave()) ? t("battle.boss.sub") : t("battle.incoming");
            Theme.drawCentered(g, sub, w / 2, 370);
            Theme.resetAlpha(g);
        } else if (st == Status.CLEARED && stage.isPanelReady()) {
            dim(g, w, h, 150);
            Theme.drawPanel(g, 320, 96, 640, 612, t("battle.clear.title"));
            g.setFont(Theme.font(Font.BOLD, 40));
            Theme.drawGlowText(g, t("battle.clear.title"), w / 2 - g.getFontMetrics().stringWidth(t("battle.clear.title")) / 2, 172,
                    Theme.font(Font.BOLD, 40), Theme.CYAN, 4);
            long total = game.getSession().getScore();
            String[][] rows = {
                    {t("battle.clear.wave"), stage.getWave() + " / " + GameConfig.TOTAL_WAVES},
                    {t("battle.clear.kills"), String.valueOf(stage.getWorld().getKills())},
                    {t("battle.clear.bonus"), "+" + stage.getWaveBonus()},
                    {t("battle.clear.score"), String.format(Locale.ROOT, "%,d", total)},
                    {t("battle.clear.lives"), String.valueOf(game.getSession().getLives())},
            };
            int y = 216;
            for (String[] r : rows) {
                g.setFont(Theme.font(Font.PLAIN, 17));
                g.setColor(Theme.DIM);
                g.drawString(r[0], 360, y);
                g.setFont(Theme.font(Font.BOLD, 18));
                g.setColor(Theme.WHITE);
                g.drawString(r[1], 920 - g.getFontMetrics().stringWidth(r[1]), y);
                y += 24;
            }
            // hadiah wave: ikon resource ASLI + nama + jumlah
            g.setFont(Theme.font(Font.BOLD, 14));
            g.setColor(Theme.OK);
            g.drawString(t("battle.clear.reward.title"), 360, 350);
            g.setFont(Theme.font(Font.BOLD, 14));
            g.setColor(Theme.WHITE);
            java.util.List<Object> pairs = new java.util.ArrayList<>();
            for (var en : stage.getReward().entrySet()) {
                pairs.add(en.getKey());
                pairs.add(en.getValue());
            }
            ResourceIcons.rowWrapped(g, 360, 374, 22, -1, 560, 26, pairs.toArray());
            // EXP armada (sistem progres kapal)
            g.setFont(Theme.font(Font.BOLD, 14));
            g.setColor(Theme.PURPLE);
            g.drawString(t("battle.clear.exp.title"), 360, 436);
            y = 456;
            int shown = 0;
            for (fleet.FleetManager.ExpGain gain : stage.getExpGains()) {
                if (shown++ >= 5) {
                    break;
                }
                g.setFont(Theme.font(Font.PLAIN, 15));
                g.setColor(Theme.WHITE);
                g.drawString(t(gain.ship.getType().nameKey()) + "  Lv" + gain.ship.getLevel(), 360, y);
                g.setFont(Theme.font(Font.BOLD, 15));
                g.setColor(gain.levelsGained > 0 ? Theme.OK : Theme.CYAN);
                String line = gain.ship.isMaxLevel() ? t("fleet.exp.max") : "+" + gain.exp + " EXP"
                        + (gain.levelsGained > 0 ? "   " + t("battle.clear.levelup") : "");
                g.drawString(line, 920 - g.getFontMetrics().stringWidth(line), y);
                y += 21;
            }
            if (stage.getExpGains().isEmpty()) {
                g.setFont(Theme.font(Font.PLAIN, 14));
                g.setColor(Theme.DIM);
                g.drawString(t("battle.clear.exp.none"), 360, y);
            }
            for (fleet.ShipType nt : stage.getNewShips()) {
                g.setFont(Theme.font(Font.BOLD, 14));
                g.setColor(Theme.WARN);
                g.drawString(t("battle.clear.newship", t(nt.nameKey())), 360, 580);
                g.setFont(Theme.font(Font.PLAIN, 13));
                g.setColor(Theme.WHITE);
                java.awt.FontMetrics fm = g.getFontMetrics();
                String[] words = t(nt.unlockKey()).split(" ");
                StringBuilder ln = new StringBuilder();
                int ly = 598;
                for (String wd : words) {
                    String trial = ln.length() == 0 ? wd : ln + " " + wd;
                    if (fm.stringWidth(trial) > 560 && ly < 632) {
                        g.drawString(ln.toString(), 360, ly);
                        ly += 17;
                        ln = new StringBuilder(wd);
                    } else {
                        ln = new StringBuilder(trial);
                    }
                }
                g.drawString(ln.toString(), 360, ly);
            }
            drawEndButtons(g);
        } else if (st == Status.VICTORY) {
            float va = (float) Math.min(0.6, stage.getTimer() / 4.0);
            g.setColor(new Color(255, 255, 255, (int) (255 * va * 0.4)));
            g.fillRect(0, 0, w, h);
            Font vf = Theme.font(Font.BOLD, 60);
            String vt = t("victory.big");
            Theme.drawGlowText(g, vt, w / 2 - g.getFontMetrics(vf).stringWidth(vt) / 2, 330, vf, Theme.OK, 5);
        }
    }

    private void drawEndButtons(Graphics2D g) {
        for (HoloButton b : endButtons) {
            b.draw(g);
        }
    }

    private void dim(Graphics2D g, int w, int h, int alpha) {
        g.setColor(new Color(0, 4, 16, alpha));
        g.fillRect(0, 0, w, h);
    }

    private void renderPause(Graphics2D g, int w, int h) {
        dim(g, w, h, 170);
        Theme.drawPanel(g, 460, 190, 360, 310, t("pause.title"));
        g.setFont(Theme.font(Font.BOLD, 34));
        g.setColor(Theme.WHITE);
        Theme.drawCentered(g, t("pause.heading"), w / 2, 262);
        for (HoloButton b : pauseButtons) {
            b.draw(g);
        }
    }

    // ------------------------------------------------------------------ input

    @Override
    public void keyPressed(int code) {
        if (stage == null) {
            return;
        }
        boolean firstPress = keys.add(code);
        if (code == KeyEvent.VK_ESCAPE || code == KeyEvent.VK_P) {
            if (firstPress) {
                setPaused(!paused);
            }
            return;
        }
        if (paused || !firstPress) {
            return;
        }
        if (code == KeyEvent.VK_Q) {
            stage.getWorld().activateUltimate();
            return;
        }
        fleet.FleetManager fm = game.getSession().getFleet();
        if (code == KeyEvent.VK_F) {
            fleet.FleetCommand[] c = fleet.FleetCommand.values();
            fm.setCommand(c[(fm.getCommand().ordinal() + 1) % c.length]);
            stage.getWorld().toast(t("fleet.msg.command", t("fleet.cmd." + fm.getCommand().name())));
            return;
        }
        if (code == KeyEvent.VK_G) {
            fleet.Formation[] f = fleet.Formation.values();
            fm.setFormation(f[(fm.getFormation().ordinal() + 1) % f.length]);
            stage.getWorld().toast(t("fleet.msg.formation", t("fleet.formation." + fm.getFormation().name())));
            return;
        }
        if (code == KeyEvent.VK_T) {
            combat.TargetManager.Priority[] pr = combat.TargetManager.Priority.values();
            fm.setPriority(pr[(fm.getPriority().ordinal() + 1) % pr.length]);
            stage.getWorld().toast(t("fleet.msg.priority", t("fleet.priority." + fm.getPriority().name())));
            return;
        }
        Ability a = Ability.fromKey(code);
        if (a != null) {
            stage.getWorld().useAbility(a);
        }
    }

    @Override
    public void keyReleased(int code) {
        keys.remove(code);
    }

    @Override
    public void mouseMoved(int x, int y) {
        List<HoloButton> active = paused ? pauseButtons : endButtons;
        for (HoloButton b : active) {
            b.mouseMoved(x, y);
        }
    }

    @Override
    public void mousePressed(int x, int y, int button) {
        if (button != MouseEvent.BUTTON1 || stage == null) {
            return;
        }
        List<HoloButton> active = paused ? pauseButtons : endButtons;
        for (HoloButton b : active) {
            if (b.press(x, y)) {
                return;
            }
        }
        if (!paused) {
            Ability a = hud.abilityAt(x, y);
            if (a != null) {
                stage.getWorld().useAbility(a);
            } else if (hud.isUltimateAt(x, y)) {
                stage.getWorld().activateUltimate();
            }
        }
    }

    @Override
    public void mouseReleased(int x, int y, int button) {
        if (button != MouseEvent.BUTTON1) {
            return;
        }
        List<HoloButton> active = new ArrayList<>(paused ? pauseButtons : endButtons);
        for (HoloButton b : active) {
            if (b.release(x, y)) {
                return;
            }
        }
    }

    public StageManager getStage() { return stage; }
    public boolean isPaused() { return paused; }
}

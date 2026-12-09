package ui;

import static utils.LanguageManager.t;
import combat.Ability;
import combat.BattleWorld;
import game.GameSession;
import objects.Enemy;
import objects.Player;
import systems.ResourceType;
import utils.AssetLoader;
import utils.AssetLoader.Category;
import utils.GameConfig;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RadialGradientPaint;
import java.awt.image.BufferedImage;
import java.util.Locale;

/**
 * HUD pertempuran: hull, shield, nyawa, skor, wave, senjata, Ultimate, slot kemampuan (dapat diklik),
 * resource, dan bar boss. Hanya MENGGAMBAR dan melakukan hit-test; tidak mengubah state game.
 */
public class HUD {

    private static final int SLOT = 76;
    private static final int SLOT_GAP = 12;
    private static final int SLOT_Y = GameConfig.HEIGHT - SLOT - 18;
    private static final Color[] RES_COLORS = {
            new Color(190, 200, 215), new Color(90, 190, 255), new Color(255, 205, 90), new Color(190, 120, 255)};

    private final Rectangle[] slotRects = new Rectangle[Ability.values().length];
    private final Rectangle ultRect = new Rectangle(GameConfig.WIDTH - 232, 60, 216, 40);

    public HUD() {
        int total = Ability.values().length * SLOT + (Ability.values().length - 1) * SLOT_GAP;
        int x0 = (GameConfig.WIDTH - total) / 2;
        for (int i = 0; i < slotRects.length; i++) {
            slotRects[i] = new Rectangle(x0 + i * (SLOT + SLOT_GAP), SLOT_Y, SLOT, SLOT);
        }
    }

    /** Kemampuan pada koordinat layar tertentu, atau null. */
    public Ability abilityAt(int x, int y) {
        for (int i = 0; i < slotRects.length; i++) {
            if (slotRects[i].contains(x, y)) {
                return Ability.values()[i];
            }
        }
        return null;
    }

    public boolean isUltimateAt(int x, int y) {
        return ultRect.contains(x, y);
    }

    public void render(Graphics2D g, BattleWorld world, GameSession session, int waveNumber, long totalScore, double time) {
        Player p = world.getPlayer();
        drawStatus(g, p, session);
        drawCenter(g, world, waveNumber, totalScore);
        drawWeapon(g, p, time);
        drawResources(g, session);
        drawAbilities(g, p, world, time);
        drawBossBars(g, world);
        drawFleetDashboard(g, world, time);
        drawWarning(g, world, time);
        drawToast(g, world);
    }

    /** Dashboard armada: nama, HP, status, level; kapal kritis berkedip. Data langsung dari FleetShip/FleetManager. */
    private void drawFleetDashboard(Graphics2D g, BattleWorld world, double time) {
        combat.FleetCombat fc = world.getFleetCombat();
        if (fc == null) {
            return;
        }
        java.util.List<fleet.FleetShip> ships = new java.util.ArrayList<>();
        for (fleet.FleetShip s : fc.getFleet().getShips()) {
            if (s.isRecruited()) {
                ships.add(s);
            }
        }
        if (ships.isEmpty()) {
            return;
        }
        int x = 14, y = 108, w = 214, rowH = 30;
        int h = 28 + ships.size() * rowH + 22;
        panel(g, x, y, w, h);
        g.setFont(Theme.font(Font.BOLD, 11));
        g.setColor(Theme.CYAN);
        g.drawString(t("hud.fleet"), x + 12, y + 18);
        int ry = y + 28;
        for (fleet.FleetShip s : ships) {
            fleet.FleetShip.Status st = s.getStatus();
            boolean crit = s.isCritical();
            Color c = switch (st) {
                case DESTROYED -> Theme.DANGER;
                case DAMAGED -> crit ? Theme.DANGER : Theme.WARN;
                default -> Theme.OK;
            };
            if (crit && ((int) (time * 4) % 2 == 0)) {
                g.setColor(new Color(255, 80, 100, 50));
                g.fillRect(x + 6, ry - 2, w - 12, rowH - 2);
            }
            BufferedImage icon = AssetLoader.getFit(Category.FLEET, s.getType().getSprite(), 24, 24);
            if (icon != null) {
                Theme.setAlpha(g, st == fleet.FleetShip.Status.DESTROYED ? 0.35f : 1f);
                g.drawImage(icon, x + 10, ry, null);
                Theme.resetAlpha(g);
            }
            g.setFont(Theme.font(Font.PLAIN, 11));
            g.setColor(Theme.WHITE);
            String nm = t(s.getType().nameKey());
            g.drawString(nm.length() > 16 ? nm.substring(0, 16) : nm, x + 40, ry + 10);
            g.setColor(Theme.DIM);
            g.drawString("Lv" + s.getLevel(), x + w - 34, ry + 10);
            Theme.drawBar(g, x + 40, ry + 15, w - 60, 6, s.getHp() / Math.max(1.0, s.getMaxHp()), c);
            ry += rowH;
        }
        g.setFont(Theme.font(Font.PLAIN, 10));
        g.setColor(Theme.alpha(Theme.DIM, 0.85));
        g.drawString("[F] " + t("fleet.cmd." + fc.getFleet().getCommand().name()) + "  [G] "
                + t("fleet.formation." + fc.getFleet().getFormation().name()), x + 10, y + h - 8);
    }

    /** Peringatan taktis bertingkat: hanya satu banner (prioritas tertinggi), di bawah skor, tidak menutupi arena. */
    private void drawWarning(Graphics2D g, BattleWorld world, double time) {
        BattleWorld.Warning wn = world.topWarning();
        if (wn == null) {
            return;
        }
        Color c = wn.priority >= 3 ? Theme.DANGER : wn.priority == 2 ? Theme.WARN : Theme.CYAN;
        String text = wn.arg == null ? t(wn.key) : t(wn.key, t(wn.arg));
        float a = (float) Math.max(0, Math.min(1, wn.timer / 0.5));
        float pulse = wn.priority >= 3 ? (float) (0.75 + 0.25 * Math.sin(time * 12)) : 1f;
        g.setFont(Theme.font(Font.BOLD, 16));
        int w = Theme.spacedWidth(g, text, 2) + 60;
        int x = GameConfig.WIDTH / 2 - w / 2;
        g.setColor(new Color(0, 0, 0, (int) (150 * a)));
        g.fillRoundRect(x, 76, w, 32, 12, 12);
        g.setColor(Theme.alpha(c, a * pulse));
        g.drawRoundRect(x, 76, w, 32, 12, 12);
        Theme.setAlpha(g, a);
        g.setColor(c);
        Theme.drawSpaced(g, text, x + 30, 98, 2);
        Theme.resetAlpha(g);
    }

    // ------------------------------------------------------------------ bagian-bagian

    private void panel(Graphics2D g, int x, int y, int w, int h) {
        g.setPaint(new GradientPaint(0, y, new Color(10, 26, 66, 190), 0, y + h, new Color(4, 10, 30, 200)));
        g.fill(Theme.chamfer(x, y, w, h, 10));
        g.setColor(new Color(90, 190, 255, 170));
        g.setStroke(new BasicStroke(1.4f));
        g.draw(Theme.chamfer(x, y, w, h, 10));
        g.setStroke(new BasicStroke(1f));
    }

    private void drawStatus(Graphics2D g, Player p, GameSession session) {
        panel(g, 14, 12, 330, 88);
        g.setFont(Theme.font(Font.BOLD, 12));
        g.setColor(Theme.DIM);
        g.drawString(t("hud.hull"), 28, 37);
        g.drawString(t("hud.shield"), 28, 62);
        double hpFrac = p.getHp() / Player.MAX_HP;
        Color hpColor = hpFrac < 0.3 ? Theme.DANGER : hpFrac < 0.6 ? Theme.WARN : Theme.OK;
        Theme.drawBar(g, 86, 26, 170, 14, hpFrac, hpColor);
        Theme.drawBar(g, 86, 51, 170, 14, p.getShield() / Player.MAX_SHIELD, Theme.BLUE);
        g.setFont(Theme.font(Font.BOLD, 12));
        g.setColor(Theme.WHITE);
        g.drawString(String.valueOf((int) Math.ceil(p.getHp())), 264, 38);
        g.drawString(String.valueOf((int) Math.ceil(p.getShield())), 264, 63);
        if (p.getShield() <= 0.5) {
            // shield habis: TIDAK pulih sendiri; hanya pickup Shield yang mengisinya
            boolean blink = ((int) (System.nanoTime() / 300_000_000L) & 1) == 0;
            g.setFont(Theme.font(Font.BOLD, 11));
            g.setColor(blink ? Theme.DANGER : Theme.alpha(Theme.DANGER, 0.55));
            Theme.drawCentered(g, t("hud.shield.empty"), 171, 62);
        }
        if (p.getBubbleTimer() > 0) {
            // bubble Emergency Shield aktif: bar tipis di bawah shield + bingkai cyan
            g.setColor(Theme.CYAN);
            g.setStroke(new BasicStroke(2f));
            g.drawRect(85, 50, 172, 16);
            g.setStroke(new BasicStroke(1f));
            Theme.drawBar(g, 86, 68, 170, 4, Math.min(1, p.getBubbleHp() / 60.0), Theme.CYAN);
        }

        // nyawa
        BufferedImage icon = AssetLoader.getFit(Category.PLAYER, "player_ship", 22, 22);
        int lx = 28;
        for (int i = 0; i < p.getLives(); i++) {
            if (icon != null) {
                g.drawImage(icon, lx + i * 24, 74, null);
            } else {
                g.setColor(Theme.BLUE);
                g.fillRect(lx + i * 24, 76, 18, 18);
            }
        }
        g.setFont(Theme.font(Font.PLAIN, 11));
        g.setColor(Theme.alpha(Theme.DIM, 0.8));
        g.drawString(t("hud.lives"), 28 + Math.max(1, p.getLives()) * 24 + 4, 90);
        if (p.getBubbleTimer() > 0) {
            g.setColor(Theme.CYAN);
            g.drawString(t("hud.bubble", (int) Math.ceil(p.getBubbleTimer())), 262, 90);
        }
    }

    private void drawCenter(Graphics2D g, BattleWorld world, int wave, long totalScore) {
        long shown = totalScore + world.getScore();
        g.setFont(Theme.font(Font.BOLD, 26));
        g.setColor(Theme.WHITE);
        Theme.drawCentered(g, String.format(Locale.ROOT, "%08d", shown), GameConfig.WIDTH / 2, 38);
        g.setFont(Theme.font(Font.BOLD, 13));
        g.setColor(Theme.CYAN);
        int w = Theme.spacedWidth(g, t("battle.wave", wave).toUpperCase() + " / " + GameConfig.TOTAL_WAVES, 3);
        Theme.drawSpaced(g, t("battle.wave", wave).toUpperCase() + " / " + GameConfig.TOTAL_WAVES, GameConfig.WIDTH / 2 - w / 2, 60, 3);
    }

    private void drawWeapon(Graphics2D g, Player p, double time) {
        int x = GameConfig.WIDTH - 246;
        panel(g, x, 12, 232, 96);
        g.setFont(Theme.font(Font.BOLD, 12));
        g.setColor(Theme.DIM);
        g.drawString(t("hud.weapon"), x + 14, 32);
        g.setFont(Theme.font(Font.BOLD, 15));
        g.setColor(p.getOverchargeTimer() > 0 ? Theme.WARN : Theme.WHITE);
        g.drawString(t("weapon." + p.getEffectiveTier().name()), x + 76, 32);
        int tierIdx = p.getEffectiveTier().ordinal();
        for (int i = 0; i < 4; i++) {
            g.setColor(i <= tierIdx ? (p.getOverchargeTimer() > 0 ? Theme.WARN : Theme.CYAN) : new Color(40, 60, 100));
            g.fillRoundRect(x + 14 + i * 52, 40, 46, 7, 7, 7);
        }
        // Ultimate
        boolean ready = p.isUltReady();
        g.setFont(Theme.font(Font.BOLD, 12));
        g.setColor(ready ? Theme.WARN : Theme.DIM);
        g.drawString(ready ? t("hud.ult.ready") : t("hud.ultimate"), x + 14, 70);
        Theme.drawBar(g, x + 14, 78, 204, 12, p.getUltCharge() / Player.MAX_ULT,
                ready ? new Color(255, 210, 90) : new Color(150, 110, 255));
        if (ready) {
            g.setColor(new Color(255, 220, 120, (int) (90 + 80 * Math.sin(time * 8))));
            g.setStroke(new BasicStroke(2f));
            g.draw(Theme.chamfer(x - 1, 11, 234, 98, 10));
            g.setStroke(new BasicStroke(1f));
        }
    }

    /** Panel resource: ikon ASLI + nama + jumlah, satu resource per baris agar nama tetap terbaca di semua resolusi. */
    private void drawResources(Graphics2D g, GameSession session) {
        ResourceType[] types = ResourceType.values();
        int rowH = 27;
        int pw = 212;
        int ph = 12 + rowH * types.length;
        int py = GameConfig.HEIGHT - ph - 14;
        panel(g, 14, py, pw, ph);
        for (int i = 0; i < types.length; i++) {
            int y = py + 8 + i * rowH;
            ui.ResourceIcons.icon(g, types[i], 24, y, 24);
            g.setFont(Theme.font(Font.PLAIN, 12));
            g.setColor(Theme.DIM);
            g.drawString(ui.ResourceIcons.name(types[i]), 54, y + 17);
            g.setFont(Theme.font(Font.BOLD, 17));
            g.setColor(Theme.WHITE);
            String v = String.valueOf(session.getResources().get(types[i]));
            g.drawString(v, 14 + pw - 12 - g.getFontMetrics().stringWidth(v), y + 18);
        }
    }

    private void drawAbilities(Graphics2D g, Player p, BattleWorld world, double time) {
        Ability[] abilities = Ability.values();
        for (int i = 0; i < abilities.length; i++) {
            Ability a = abilities[i];
            Rectangle r = slotRects[i];
            boolean locked = !a.isImplemented();
            int costAmount = a.getCostAmount();
            if (a == Ability.REINFORCEMENT) {
                int c = world.reinforceCostNow();
                costAmount = c > 0 ? c : costAmount;   // biaya kapal hancur yang akan dipanggil
            }
            boolean applicable = a == Ability.FLEET_REPAIR ? world.getFleetCombat() != null && world.getFleetCombat().anyDamaged()
                    : a == Ability.REINFORCEMENT ? world.getFleetCombat() != null && world.getFleetCombat().anyDestroyed()
                    : true;
            boolean afford = world.getResources().canAfford(a.getCostType(), costAmount);
            boolean active = (a == Ability.EMERGENCY_SHIELD && p.getBubbleTimer() > 0)
                    || (a == Ability.WEAPON_OVERCHARGE && p.getOverchargeTimer() > 0);

            panel(g, r.x, r.y, r.width, r.height);
            Color accent = locked ? Theme.DISABLED : active ? Theme.WARN : (afford && applicable ? Theme.CYAN : Theme.DIM);
            drawGlyph(g, a, r.x + r.width / 2, r.y + 34, accent);

            g.setFont(Theme.font(Font.BOLD, 13));
            g.setColor(Theme.WHITE);
            g.drawString(a.getKeyLabel(), r.x + 8, r.y + 17);
            if (!locked && afford && applicable && !active) {
                g.setFont(Theme.font(Font.BOLD, 9));
                g.setColor(Theme.OK);
                g.drawString(t("hud.ready"), r.x + r.width - 8 - g.getFontMetrics().stringWidth(t("hud.ready")), r.y + 15);
            }
            g.setFont(Theme.font(Font.PLAIN, 10));
            g.setColor(locked ? Theme.DISABLED : afford ? Theme.DIM : Theme.DANGER);
            if (locked) {
                Theme.drawCentered(g, t("hud.fleet"), r.x + r.width / 2, r.y + r.height - 8);
            } else {
                String cost = "x" + costAmount;
                int cw = ui.ResourceIcons.amountWidth(g, cost, 16);
                ui.ResourceIcons.amount(g, a.getCostType(), cost, r.x + (r.width - cw) / 2, r.y + r.height - 8, 16);
            }

            if (active) {
                g.setColor(new Color(255, 210, 90, (int) (120 + 80 * Math.sin(time * 10))));
                g.setStroke(new BasicStroke(2f));
                g.draw(Theme.chamfer(r.x, r.y, r.width, r.height, 10));
                g.setStroke(new BasicStroke(1f));
            }
        }
    }

    /** Ikon sederhana Java2D per kemampuan (ikon resource final menunggu keputusan pemetaan aset). */
    private void drawGlyph(Graphics2D g, Ability a, int cx, int cy, Color c) {
        g.setColor(c);
        g.setStroke(new BasicStroke(2.4f));
        switch (a) {
            case EMERGENCY_SHIELD -> {
                g.drawOval(cx - 14, cy - 14, 28, 28);
                g.drawArc(cx - 8, cy - 8, 16, 16, 30, 120);
            }
            case FLEET_REPAIR -> {
                g.drawLine(cx - 12, cy, cx + 12, cy);
                g.drawLine(cx, cy - 12, cx, cy + 12);
            }
            case WEAPON_OVERCHARGE -> {
                int[] xs = {cx + 4, cx - 10, cx - 1, cx - 6, cx + 11, cx + 1};
                int[] ys = {cy - 15, cy + 1, cy + 1, cy + 15, cy - 3, cy - 3};
                g.fillPolygon(xs, ys, 6);
            }
            case REINFORCEMENT -> {
                g.drawPolygon(new int[]{cx, cx - 13, cx + 13}, new int[]{cy - 13, cy + 11, cy + 11}, 3);
                g.drawPolygon(new int[]{cx, cx - 6, cx + 6}, new int[]{cy - 3, cy + 6, cy + 6}, 3);
            }
        }
        g.setStroke(new BasicStroke(1f));
    }

    private void drawBossBars(Graphics2D g, BattleWorld world) {
        int y = 118;
        for (Enemy e : world.getEnemies()) {
            if (!e.isBoss() || !e.isActive()) {
                continue;
            }
            int w = 640;
            int x = (GameConfig.WIDTH - w) / 2;
            g.setFont(Theme.font(Font.BOLD, 14));
            g.setColor(Theme.DANGER);
            Theme.drawCentered(g, e.getType().getDisplayName().toUpperCase(), GameConfig.WIDTH / 2, y);
            Theme.drawBar(g, x, y + 6, w, 16, e.getHp() / e.getMaxHp(), Theme.DANGER);
            y += 40;
        }
    }

    private void drawToast(Graphics2D g, BattleWorld world) {
        String t = world.getToast();
        if (t.isEmpty()) {
            return;
        }
        float a = (float) Math.min(1.0, world.getToastTimer() / 0.5);
        g.setFont(Theme.font(Font.BOLD, 20));
        int w = Theme.spacedWidth(g, t, 3);
        ResourceType rt = world.getToastResource();
        int iconW = rt != null ? 34 : 0;   // ikon resource asli di depan teks
        int total = w + iconW;
        int left = GameConfig.WIDTH / 2 - total / 2;
        g.setColor(new Color(0, 0, 0, (int) (120 * a)));
        g.fillRoundRect(left - 20, 150, total + 40, 38, 14, 14);
        if (rt != null) {
            Theme.setAlpha(g, a);
            ui.ResourceIcons.icon(g, rt, left, 155, 28);
            Theme.resetAlpha(g);
        }
        g.setColor(Theme.alpha(Theme.WHITE, a));
        Theme.drawSpaced(g, t, left + iconW, 176, 3);
    }

    /** Vignette merah saat pemain terkena damage. */
    public void drawDamageVignette(Graphics2D g, double amount) {
        if (amount <= 0.01) {
            return;
        }
        float a = (float) Math.min(0.55, amount);
        g.setPaint(new RadialGradientPaint(GameConfig.WIDTH / 2f, GameConfig.HEIGHT / 2f, GameConfig.WIDTH * 0.62f,
                new float[]{0.55f, 1f}, new Color[]{new Color(255, 0, 0, 0), new Color(255, 20, 30, (int) (255 * a))}));
        g.fillRect(0, 0, GameConfig.WIDTH, GameConfig.HEIGHT);
    }
}

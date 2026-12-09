package ui;

import combat.FleetCombat;
import combat.TargetManager;
import fleet.Formation;
import fleet.FleetCommand;
import fleet.FleetManager;
import fleet.FleetShip;
import fleet.FormationManager;
import fleet.ShipType;
import fleet.WeaponProfile;
import game.GameManager;
import systems.ResourceManager;
import systems.ResourceType;
import utils.AssetLoader;
import utils.AssetLoader.Category;
import utils.LanguageManager;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.Map;

/**
 * FLEET COMMAND CENTER. Tata letak mengikuti referensi desain strategi:
 *  - tengah  : grid taktis dengan bingkai hijau per kapal, cincin jangkauan di sekitar pesawat utama
 *  - kiri-bawah: kartu kapal bernomor 01-05 dengan bar HP (merah) dan armor (kuning)
 *  - kanan   : daftar perintah, formasi, dan prioritas target
 *  - kanan-bawah: detail kapal terpilih + rekrut/perbaiki
 * Ship dapat diseret (drag and drop) ke sel lain; formasi otomatis menjadi CUSTOM.
 */
public class FleetCommandScreen extends BaseScreen {

    public static final int GRID_X = 330;
    public static final int GRID_Y = 118;
    public static final int CELL = 80;
    private static final int COLS = 2 * FormationManager.MAX_DX + 1;
    private static final int ROWS = 2 * FormationManager.MAX_DY + 1;

    private static final int CARD_X = 20;
    private static final int CARD_Y = 548;
    private static final int CARD_W = 118;
    private static final int CARD_H = 150;

    private FleetShip selected;
    private FleetShip dragging;
    private int dragX;
    private int dragY;
    private int hoverFormation = -1;
    private String message = "";
    private double messageTimer;
    private final Map<ShipType, double[]> animPos = new EnumMap<>(ShipType.class);

    private final HoloButton[] cmdButtons = new HoloButton[FleetCommand.values().length];
    private final HoloButton[] formButtons = new HoloButton[Formation.values().length];
    private final HoloButton[] prioButtons = new HoloButton[TargetManager.Priority.values().length];
    private HoloButton actionButton;

    public FleetCommandScreen(GameManager game) {
        super(game, "wave_01_03_blue_field", 0.62);
        addButton(new HoloButton("@common.back", 20, 20, 150, 40, this::onBack));

        FleetCommand[] cmds = FleetCommand.values();
        for (int i = 0; i < cmds.length; i++) {
            final FleetCommand c = cmds[i];
            HoloButton b = new HoloButton("@" + c.labelKey(), 930 + (i % 2) * 160, 146 + (i / 2) * 58, 152, 50, () -> {
                fleet().setCommand(c);
                say(LanguageManager.t("fleet.msg.command", LanguageManager.t(c.labelKey())));
            });
            b.setSubLabel("@" + c.descKey());
            cmdButtons[i] = addButton(b);
        }
        Formation[] fs = Formation.values();
        for (int i = 0; i < fs.length; i++) {
            final Formation f = fs[i];
            HoloButton b = new HoloButton("@" + f.labelKey(), 930 + (i % 2) * 160, 316 + (i / 2) * 40, 152, 34, () -> {
                fleet().setFormation(f);
                say(LanguageManager.t("fleet.msg.formation", LanguageManager.t(f.labelKey())));
            });
            formButtons[i] = addButton(b);
        }
        TargetManager.Priority[] ps = TargetManager.Priority.values();
        for (int i = 0; i < ps.length; i++) {
            final TargetManager.Priority p = ps[i];
            HoloButton b = new HoloButton("@fleet.priority." + p.name(), 930 + (i % 2) * 160, 450 + (i / 2) * 40, 152, 34, () -> {
                fleet().setPriority(p);
                say(LanguageManager.t("fleet.msg.priority", LanguageManager.t("fleet.priority." + p.name())));
            });
            prioButtons[i] = addButton(b);
        }
        actionButton = addButton(new HoloButton("@fleet.recruit", 1040, 570, 210, 30, this::doAction));
        trainButton = addButton(new HoloButton("@fleet.train", 1040, 640, 210, 30, this::doTrain));
        tabShipButton = addButton(new HoloButton("@fleet.tab.ship", 812, 553, 84, 22, () -> tab = 0));
        tabWeaponButton = addButton(new HoloButton("@fleet.tab.weapon", 900, 553, 84, 22, () -> tab = 1));
        upgradeButton = addButton(new HoloButton("@fleet.weapon.upgrade", 1040, 570, 210, 32, this::doUpgradeWeapon));
        modeButton = addButton(new HoloButton("@training.enter", 180, 20, 240, 40, () -> setTraining(!training)));
        modeButton.setAccent(Theme.PURPLE);
        lvDownButton = addButton(new HoloButton("@training.lv.down", 1040, 560, 102, 28, () -> trainingLevel(-1)));
        lvUpButton = addButton(new HoloButton("@training.lv.up", 1148, 560, 102, 28, () -> trainingLevel(1)));
        wlDownButton = addButton(new HoloButton("@training.wl.down", 1040, 592, 102, 28, () -> trainingWeaponLevel(-1)));
        wlUpButton = addButton(new HoloButton("@training.wl.up", 1148, 592, 102, 28, () -> trainingWeaponLevel(1)));
        testOneButton = addButton(new HoloButton("@training.test.one", 1040, 628, 210, 30, () -> startTest(selected == null ? null : selected.getType())));
        testAllButton = addButton(new HoloButton("@training.test.all", 1040, 662, 210, 30, () -> startTest(null)));
        for (HoloButton b : new HoloButton[]{lvDownButton, lvUpButton, wlDownButton, wlUpButton, testOneButton, testAllButton}) {
            b.setVisible(false);
        }
    }

    // ------------------------------------------------------------------ akses untuk pengujian

    private HoloButton trainButton;
    private HoloButton tabShipButton;
    private HoloButton tabWeaponButton;
    private HoloButton upgradeButton;
    private int tab;   // 0 = kapal, 1 = senjata

    public FleetShip getSelected() { return selected; }

    public void select(FleetShip s) { selected = s; }

    /** Mode Latihan: memakai armada latihan terpisah (semua kapal terbuka); null di luar mode ini. */
    private boolean training;
    private HoloButton modeButton;
    private HoloButton lvDownButton;
    private HoloButton lvUpButton;
    private HoloButton wlDownButton;
    private HoloButton wlUpButton;
    private HoloButton testOneButton;
    private HoloButton testAllButton;

    public boolean isTraining() { return training; }

    /** Masuk/keluar Mode Latihan. Armada, resource, dan progres Campaign tidak disentuh. */
    public void setTraining(boolean on) {
        if (training == on) {
            return;
        }
        ShipType keep = selected == null ? ShipType.FIGHTER_WINGMAN : selected.getType();
        training = on;
        dragging = null;
        animPos.clear();
        selected = fleet().get(keep);
        say(LanguageManager.t(on ? "training.msg.on" : "training.msg.off"));
    }

    private FleetManager fleet() { return training ? game.getTrainingFleet() : game.getFleet(); }

    private ResourceManager resources() { return training ? null : game.getResourcesOrNull(); }

    private void trainingLevel(int delta) {
        if (!training || selected == null) {
            return;
        }
        fleet().trainingSetLevel(selected, selected.getLevel() + delta);
    }

    private void trainingWeaponLevel(int delta) {
        if (!training || selected == null) {
            return;
        }
        if (!fleet().trainingSetWeaponLevel(selected, selected.getWeaponLevel() + delta)) {
            say(LanguageManager.t("fleet.weapon.msg.synced"));
        }
    }

    private void startTest(ShipType only) {
        if (training) {
            game.startTrainingArena(only);
        }
    }

    private void say(String m) {
        message = m;
        messageTimer = 3.0;
    }

    /** Pusat sel (koordinat logis) untuk posisi grid. */
    public static int cellCenterX(int dx) { return GRID_X + (dx + FormationManager.MAX_DX) * CELL + CELL / 2; }

    public static int cellCenterY(int dy) { return GRID_Y + (dy + FormationManager.MAX_DY) * CELL + CELL / 2; }

    /** Sel grid di bawah titik (px,py) atau null. */
    public static int[] cellAt(int px, int py) {
        int cx = Math.floorDiv(px - GRID_X, CELL);
        int cy = Math.floorDiv(py - GRID_Y, CELL);
        if (cx < 0 || cy < 0 || cx >= COLS || cy >= ROWS) {
            return null;
        }
        return new int[]{cx - FormationManager.MAX_DX, cy - FormationManager.MAX_DY};
    }

    private Rectangle cardRect(int i) {
        return new Rectangle(CARD_X + i * (CARD_W + 6), CARD_Y, CARD_W, CARD_H);
    }

    // ------------------------------------------------------------------ aksi

    private void doAction() {
        if (selected == null) {
            return;
        }
        if (selected.isRecruited()) {
            doRepair();
        } else {
            doRecruit();
        }
    }

    private void doTrain() {
        ResourceManager res = resources();
        if (selected == null || res == null) {
            return;
        }
        int before = selected.getLevel();
        if (fleet().train(selected, res)) {
            say(LanguageManager.t(selected.getLevel() > before ? "fleet.msg.levelup" : "fleet.msg.trained",
                    LanguageManager.t(selected.getType().nameKey()), selected.getLevel()));
            utils.AudioManager.getInstance().playSfx(utils.SoundIds.WEAPON_UPGRADE);
        } else {
            say(LanguageManager.t(selected.isMaxLevel() ? "fleet.msg.maxlevel" : "fleet.msg.noresource"));
            utils.AudioManager.getInstance().playSfx(utils.SoundIds.UI_DENY);
        }
    }

    /** Upgrade senjata kapal terpilih (tanpa cooldown; dibatasi biaya dan level kapal). */
    private void doUpgradeWeapon() {
        ResourceManager res = resources();
        if (selected == null || res == null) {
            return;
        }
        FleetManager fm = fleet();
        FleetManager.UpgradeStatus st = fm.weaponUpgradeStatus(selected, res);
        if (st == FleetManager.UpgradeStatus.OK && fm.upgradeWeapon(selected, res)) {
            say(LanguageManager.t("fleet.weapon.msg.upgraded", LanguageManager.t(selected.getType().weaponNameKey()), selected.getWeaponLevel()));
            utils.AudioManager.getInstance().playSfx(utils.SoundIds.WEAPON_UPGRADE);
        } else {
            say(LanguageManager.t(switch (st) {
                case MAX_LEVEL -> "fleet.weapon.msg.max";
                case SYNCED -> "fleet.weapon.msg.synced";
                case SHIP_LEVEL_REQUIRED -> "fleet.weapon.msg.needlevel";
                case NOT_RECRUITED -> "fleet.weapon.msg.notrecruited";
                default -> "fleet.msg.noresource";
            }, fm.weaponUpgradeShipLevelNeeded(selected)));
            utils.AudioManager.getInstance().playSfx(utils.SoundIds.UI_DENY);
        }
    }

    public void setTab(int t) { tab = t == 1 ? 1 : 0; }

    private void doRecruit() {
        ResourceManager res = resources();
        if (selected == null || res == null) {
            return;
        }
        if (!fleet().isUnlocked(selected.getType())) {
            say(LanguageManager.t("fleet.msg.locked", selected.getType().unlockWave()));
            utils.AudioManager.getInstance().playSfx(utils.SoundIds.UI_DENY);
            return;
        }
        if (fleet().recruit(selected.getType(), res)) {
            say(LanguageManager.t("fleet.msg.recruited", LanguageManager.t(selected.getType().nameKey())));
            utils.AudioManager.getInstance().playSfx(utils.SoundIds.UI_REWARD);
        } else {
            say(LanguageManager.t("fleet.msg.noresource"));
            utils.AudioManager.getInstance().playSfx(utils.SoundIds.UI_DENY);
        }
    }

    private void doRepair() {
        ResourceManager res = resources();
        if (selected == null || res == null) {
            return;
        }
        if (fleet().repair(selected, res)) {
            say(LanguageManager.t("fleet.msg.repaired", LanguageManager.t(selected.getType().nameKey())));
            utils.AudioManager.getInstance().playSfx(utils.SoundIds.FLEET_REPAIR);
        } else {
            say(LanguageManager.t("fleet.msg.noresource"));
            utils.AudioManager.getInstance().playSfx(utils.SoundIds.UI_DENY);
        }
    }

    // ------------------------------------------------------------------ siklus

    @Override
    public void onEnter() {
        super.onEnter();
        dragging = null;
        message = "";
        // pilihan selalu dipetakan ke armada yang sedang dipakai (sesi baru / Mode Latihan membuat objek kapal baru)
        selected = fleet().get(selected == null ? ShipType.FIGHTER_WINGMAN : selected.getType());
        animPos.clear();
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        if (messageTimer > 0) {
            messageTimer -= dt;
        }
        FleetManager fm = fleet();
        for (int i = 0; i < cmdButtons.length; i++) {
            cmdButtons[i].setAccent(fm.getCommand() == FleetCommand.values()[i] ? Theme.CYAN : Theme.BLUE);
        }
        hoverFormation = -1;
        for (int i = 0; i < formButtons.length; i++) {
            formButtons[i].setAccent(fm.getFormation() == Formation.values()[i] ? Theme.CYAN : Theme.BLUE);
            if (formButtons[i].isHovered()) {
                hoverFormation = i;
            }
        }
        for (int i = 0; i < prioButtons.length; i++) {
            prioButtons[i].setAccent(fm.getPriority() == TargetManager.Priority.values()[i] ? Theme.CYAN : Theme.BLUE);
        }
        ResourceManager res = resources();
        boolean has = selected != null && res != null;
        if (selected != null && selected.isRecruited()) {
            actionButton.setLabel(fm.needsRepair(selected) ? "@fleet.repair" : "@fleet.repair.full");
            actionButton.setEnabled(has && fm.canRepair(selected, res));
        } else {
            actionButton.setLabel("@fleet.recruit");
            actionButton.setEnabled(has && selected != null && fm.canRecruit(selected, res));
        }
        trainButton.setEnabled(has && selected.isRecruited() && fm.canTrain(selected, res));
        actionButton.setVisible(tab == 0 && !training);
        trainButton.setVisible(tab == 0 && !training);
        upgradeButton.setVisible(tab == 1 && !training);
        modeButton.setLabel(training ? "@training.exit" : "@training.enter");
        modeButton.setAccent(training ? Theme.WARN : Theme.PURPLE);
        for (HoloButton b : new HoloButton[]{lvDownButton, lvUpButton, wlDownButton, wlUpButton, testOneButton, testAllButton}) {
            b.setVisible(training);
        }
        if (training && selected != null) {
            lvDownButton.setEnabled(selected.getLevel() > 1);
            lvUpButton.setEnabled(!selected.isMaxLevel());
            boolean synced = selected.isWeaponSynced();
            wlDownButton.setEnabled(!synced && selected.getWeaponLevel() > 1);
            wlUpButton.setEnabled(!synced && !selected.isWeaponMaxed());
        }
        tabShipButton.setAccent(tab == 0 ? Theme.CYAN : Theme.BLUE);
        tabWeaponButton.setAccent(tab == 1 ? Theme.CYAN : Theme.BLUE);
        upgradeButton.setEnabled(has && fm.weaponUpgradeStatus(selected, res) == FleetManager.UpgradeStatus.OK);
        for (FleetShip s : fm.getShips()) {
            double[] p = animPos.computeIfAbsent(s.getType(), t -> new double[]{cellCenterX(s.getDx()), cellCenterY(s.getDy())});
            double k = 1 - Math.exp(-14 * dt);
            p[0] += (cellCenterX(s.getDx()) - p[0]) * k;
            p[1] += (cellCenterY(s.getDy()) - p[1]) * k;
        }
    }

    // ------------------------------------------------------------------ render

    @Override
    protected void renderContent(Graphics2D g, int w, int h) {
        FleetManager fm = fleet();
        g.setFont(Theme.font(Font.BOLD, 28));
        g.setColor(Theme.WHITE);
        Theme.drawCentered(g, LanguageManager.t("fleet.title"), w / 2 + 40, 48);
        if (training) {
            g.setFont(Theme.font(Font.BOLD, 14));
            g.setColor(Theme.WARN);
            g.drawString(LanguageManager.t("training.banner.title"), 960, 44);
            g.setFont(Theme.font(Font.PLAIN, 11));
            g.setColor(Theme.DIM);
            wrappedMax(g, LanguageManager.t("training.banner.text"), 960, 62, 300, 3);
        } else {
            drawBalance(g);
        }
        g.setFont(Theme.font(Font.PLAIN, 13));
        g.setColor(Theme.DIM);
        Theme.drawCentered(g, LanguageManager.t("fleet.subtitle"), w / 2 + 40, 70);

        drawSummary(g, fm);
        if (tab == 1 && selected != null) {
            drawWeaponPanel(g, fm);
        } else {
            drawArena(g, fm);
        }
        drawCards(g, fm);
        drawDetail(g, fm);

        Theme.drawPanel(g, 918, 100, 342, 160, LanguageManager.t("fleet.orders"));
        Theme.drawPanel(g, 918, 268, 342, 126, LanguageManager.t("fleet.formation"));
        Theme.drawPanel(g, 918, 402, 342, 126, LanguageManager.t("fleet.priority"));
        // tombol digambar BaseScreen setelah panel; pesan status di bawah arena
        if (messageTimer > 0 && !message.isEmpty()) {
            g.setFont(Theme.font(Font.BOLD, 14));
            g.setColor(Theme.alpha(Theme.OK, Math.min(1, messageTimer)));
            Theme.drawCentered(g, message, GRID_X + COLS * CELL / 2, GRID_Y + ROWS * CELL + 24);
        }
    }

    @Override
    public void render(Graphics2D g, int w, int h) {
        background.render(g, w, h);
        renderContentPanelsFirst(g, w, h);
        for (HoloButton b : buttons) {
            b.draw(g);
        }
        drawDraggedShip(g, fleet());
        dialog.render(g, w, h);
    }

    private void renderContentPanelsFirst(Graphics2D g, int w, int h) {
        renderContent(g, w, h);
    }

    private void drawSummary(Graphics2D g, FleetManager fm) {
        Theme.drawPanel(g, 20, 100, 296, 200, LanguageManager.t("fleet.status.title"));
        FleetShip.Status[] order = {FleetShip.Status.ACTIVE, FleetShip.Status.DAMAGED, FleetShip.Status.DESTROYED, FleetShip.Status.RESERVE};
        String[] keys = {"fleet.count.active", "fleet.count.damaged", "fleet.count.destroyed", "fleet.count.reserve"};
        Color[] cols = {Theme.OK, Theme.WARN, Theme.DANGER, Theme.DISABLED};
        int y = 168;
        for (int i = 0; i < 4; i++) {
            g.setColor(cols[i]);
            g.fillOval(40, y - 12, 12, 12);
            g.setFont(Theme.font(Font.PLAIN, 16));
            g.setColor(Theme.DIM);
            g.drawString(LanguageManager.t(keys[i]), 62, y);
            g.setFont(Theme.font(Font.BOLD, 20));
            g.setColor(Theme.WHITE);
            String n = String.valueOf(fm.countByStatus(order[i]));
            g.drawString(n, 296 - g.getFontMetrics().stringWidth(n), y);
            y += 34;
        }
        java.util.List<FleetShip> crit = fm.criticalShips();
        if (!crit.isEmpty() && ((int) (time * 2)) % 2 == 0) {
            g.setFont(Theme.font(Font.BOLD, 13));
            g.setColor(Theme.DANGER);
            g.drawString(LanguageManager.t("fleet.critical", LanguageManager.t(crit.get(0).getType().nameKey())), 40, y + 2);
        }

        // petunjuk dan legenda
        int hy = 346;
        Theme.drawPanel(g, 20, 308, 296, 232, LanguageManager.t("fleet.hint.title"));
        g.setFont(Theme.font(Font.PLAIN, 12));
        g.setColor(Theme.DIM);
        for (String k : new String[]{"fleet.hint.1", "fleet.hint.2", "fleet.hint.3"}) {
            hy = wrapped(g, LanguageManager.t(k), 36, hy + 16, 264);
        }
        g.setColor(Theme.OK);
        g.drawRect(36, hy + 8, 14, 14);
        g.setColor(Theme.DIM);
        hy = wrapped(g, LanguageManager.t("fleet.legend.slot"), 58, hy + 20, 244);
        g.setColor(Theme.CYAN);
        g.fillOval(38, hy + 8, 10, 10);
        g.setColor(Theme.DIM);
        wrapped(g, LanguageManager.t("fleet.legend.combat"), 58, hy + 18, 244);
    }

    /** Menggambar teks dengan pemotongan baris sederhana; mengembalikan y baris terakhir. */
    /** Saldo resource di pojok kanan atas: ikon asli + nama + jumlah, 2 x 2. */
    private void drawBalance(Graphics2D g) {
        ResourceManager res = resources();
        if (res == null) {
            return;
        }
        g.setFont(Theme.font(Font.BOLD, 13));
        g.setColor(Theme.CYAN);
        ResourceType[] ts = ResourceType.values();
        for (int i = 0; i < ts.length; i++) {
            ResourceIcons.amountNamed(g, ts[i], res.get(ts[i]), 960 + (i % 2) * 150, 36 + (i / 2) * 26, 20);
        }
    }

    /** Seperti wrapped tetapi maksimal {@code maxLines} baris (baris terakhir dipotong dengan "..."). */
    private int wrappedMax(Graphics2D g, String text, int x, int y, int maxW, int maxLines) {
        java.util.List<String> lines = new java.util.ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String trial = line.length() == 0 ? word : line + " " + word;
            if (g.getFontMetrics().stringWidth(trial) > maxW && line.length() > 0) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(trial);
            }
        }
        lines.add(line.toString());
        for (int i = 0; i < lines.size() && i < maxLines; i++) {
            String t = lines.get(i);
            if (i == maxLines - 1 && lines.size() > maxLines) {
                while (t.length() > 1 && g.getFontMetrics().stringWidth(t + "...") > maxW) {
                    t = t.substring(0, t.length() - 1);
                }
                t += "...";
            }
            g.drawString(t, x, y + i * 15);
        }
        return y + (Math.min(lines.size(), maxLines) - 1) * 15;
    }

    private int wrapped(Graphics2D g, String text, int x, int y, int maxW) {
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String trial = line.length() == 0 ? word : line + " " + word;
            if (g.getFontMetrics().stringWidth(trial) > maxW && line.length() > 0) {
                g.drawString(line.toString(), x, y);
                y += 15;
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(trial);
            }
        }
        g.drawString(line.toString(), x, y);
        return y;
    }

    private void drawArena(Graphics2D g, FleetManager fm) {
        int gw = COLS * CELL;
        int gh = ROWS * CELL;
        Theme.drawPanel(g, GRID_X - 12, GRID_Y - 12, gw + 24, gh + 24, null);
        // garis grid
        g.setStroke(new BasicStroke(1f));
        for (int c = 0; c <= COLS; c++) {
            g.setColor(Theme.alpha(Theme.CYAN, c == COLS / 2 || c == COLS / 2 + 1 ? 0.28 : 0.12));
            g.drawLine(GRID_X + c * CELL, GRID_Y, GRID_X + c * CELL, GRID_Y + gh);
        }
        for (int r = 0; r <= ROWS; r++) {
            g.setColor(Theme.alpha(Theme.CYAN, 0.12));
            g.drawLine(GRID_X, GRID_Y + r * CELL, GRID_X + gw, GRID_Y + r * CELL);
        }
        // cincin jangkauan di sekitar pesawat utama
        int px = cellCenterX(0);
        int py = cellCenterY(0);
        for (int i = 1; i <= 3; i++) {
            int r = i * 90;
            g.setStroke(new BasicStroke(2f));
            g.setColor(Theme.alpha(new Color(255, 140, 60), 0.30 - 0.05 * i));
            g.draw(new Arc2D.Double(px - r, py - r, 2 * r, 2 * r, 20 + time * 8 * i % 360, 150, Arc2D.OPEN));
            g.draw(new Arc2D.Double(px - r, py - r, 2 * r, 2 * r, 200 + time * 8 * i % 360, 150, Arc2D.OPEN));
        }
        g.setStroke(new BasicStroke(1f));
        // penanda baris: DEPAN / BELAKANG
        g.setFont(Theme.font(Font.PLAIN, 11));
        g.setColor(Theme.alpha(Theme.DIM, 0.7));
        g.drawString("dy -2", GRID_X + 4, GRID_Y + 14);
        g.drawString("dy +2", GRID_X + 4, GRID_Y + gh - 6);

        // pesawat utama
        BufferedImage me = AssetLoader.getFit(Category.PLAYER, "player_ship", 62, 62);
        if (me != null) {
            g.drawImage(me, px - me.getWidth() / 2, py - me.getHeight() / 2, null);
        } else {
            Theme.drawShipPlaceholder(g, px, py, 50, Theme.BLUE);
        }
        g.setColor(Theme.alpha(Theme.CYAN, 0.8));
        g.drawOval(px - 36, py - 36, 72, 72);

        // pratinjau formasi saat kursor di tombol formasi
        if (hoverFormation >= 0 && Formation.values()[hoverFormation] != Formation.CUSTOM) {
            Formation f = Formation.values()[hoverFormation];
            for (FleetShip s : fm.getShips()) {
                if (!s.isRecruited()) {
                    continue;
                }
                int[] c = FormationManager.presetSlot(f, s.getType());
                g.setColor(Theme.alpha(Theme.WARN, 0.8));
                g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{5f, 4f}, 0f));
                g.drawRect(cellCenterX(c[0]) - 32, cellCenterY(c[1]) - 32, 64, 64);
                g.setStroke(new BasicStroke(1f));
            }
            g.setFont(Theme.font(Font.BOLD, 13));
            g.setColor(Theme.WARN);
            Theme.drawCentered(g, LanguageManager.t(f.descKey()), GRID_X + gw / 2, GRID_Y + gh - 10);
        }
        // sel target drag
        if (dragging != null) {
            int[] c = cellAt(dragX, dragY);
            if (c != null && FormationManager.isValidCell(c[0], c[1])) {
                g.setColor(Theme.alpha(Theme.OK, 0.25));
                g.fillRect(cellCenterX(c[0]) - CELL / 2 + 2, cellCenterY(c[1]) - CELL / 2 + 2, CELL - 4, CELL - 4);
            }
        }
        // kapal
        for (FleetShip s : fm.getShips()) {
            if (!s.isRecruited() || s == dragging) {
                continue;
            }
            double[] ap = animPos.get(s.getType());
            int x = ap == null ? cellCenterX(s.getDx()) : (int) ap[0];
            int y = ap == null ? cellCenterY(s.getDy()) : (int) ap[1];
            drawShipFrame(g, s, x, y);
            int[] e = fm.effectiveCell(s);
            if (e[0] != s.getDx() || e[1] != s.getDy()) {
                int ex = cellCenterX(e[0]);
                int ey = cellCenterY(e[1]);
                g.setColor(Theme.alpha(Theme.CYAN, 0.45));
                g.drawLine(x, y, ex, ey);
            }
            int[] e2 = fm.effectiveCell(s);
            g.setColor(Theme.CYAN);
            g.fillOval(cellCenterX(e2[0]) - 5, cellCenterY(e2[1]) - 5, 10, 10);
        }
    }

    private void drawShipFrame(Graphics2D g, FleetShip s, int cx, int cy) {
        boolean sel = s == selected;
        Color frame = s.getStatus() == FleetShip.Status.DESTROYED ? Theme.DANGER
                : s.getStatus() == FleetShip.Status.DAMAGED ? Theme.WARN : Theme.OK;
        g.setColor(Theme.alpha(frame, 0.12));
        g.fillRect(cx - 32, cy - 32, 64, 64);
        g.setStroke(new BasicStroke(sel ? 2.6f : 1.6f));
        g.setColor(sel ? Theme.WHITE : frame);
        g.drawRect(cx - 32, cy - 32, 64, 64);
        g.setStroke(new BasicStroke(1f));
        BufferedImage img = AssetLoader.getFit(Category.FLEET, s.getType().getSprite(), 52, 52);
        Theme.setAlpha(g, s.isAlive() ? 1f : 0.35f);
        if (img != null) {
            g.drawImage(img, cx - img.getWidth() / 2, cy - img.getHeight() / 2, null);
        } else {
            Theme.drawShipPlaceholder(g, cx, cy, 40, Theme.BLUE);
        }
        Theme.resetAlpha(g);
        g.setFont(Theme.font(Font.BOLD, 11));
        g.setColor(Theme.WHITE);
        g.drawString(String.format("%02d", s.getType().getIndex() + 1), cx - 29, cy - 20);
        Theme.drawBar(g, cx - 30, cy + 25, 60, 4, s.hpFraction(), s.isCritical() ? Theme.DANGER : Theme.OK);
    }

    private void drawDraggedShip(Graphics2D g, FleetManager fm) {
        if (dragging != null) {
            drawShipFrame(g, dragging, dragX, dragY);
        }
    }

    private void drawCards(Graphics2D g, FleetManager fm) {
        ResourceManager res = resources();
        for (FleetShip s : fm.getShips()) {
            Rectangle r = cardRect(s.getType().getIndex());
            boolean sel = s == selected;
            boolean reserve = !s.isRecruited();
            g.setColor(new Color(6, 20, 14, reserve ? 120 : 190));
            g.fillRect(r.x, r.y, r.width, r.height);
            g.setStroke(new BasicStroke(sel ? 2.4f : 1.4f));
            g.setColor(reserve ? Theme.DISABLED : (sel ? Theme.WHITE : Theme.OK));
            g.drawRect(r.x, r.y, r.width, r.height);
            g.setStroke(new BasicStroke(1f));
            g.setFont(Theme.font(Font.BOLD, 14));
            g.setColor(reserve ? Theme.DISABLED : Theme.WHITE);
            g.drawString(String.format("%02d", s.getType().getIndex() + 1), r.x + 8, r.y + 18);
            g.setFont(Theme.font(Font.BOLD, 11));
            g.setColor(Theme.DIM);
            String lv = "LV " + s.getLevel();
            g.drawString(lv, r.x + r.width - 8 - g.getFontMetrics().stringWidth(lv), r.y + 18);

            BufferedImage img = AssetLoader.getFit(Category.FLEET, s.getType().getSprite(), 64, 56);
            Theme.setAlpha(g, reserve ? 0.35f : (s.isAlive() ? 1f : 0.4f));
            if (img != null) {
                g.drawImage(img, r.x + (r.width - img.getWidth()) / 2, r.y + 24 + (56 - img.getHeight()) / 2, null);
            }
            Theme.resetAlpha(g);
            // bar segmen seperti referensi: HP merah, armor kuning
            segments(g, r.x + 8, r.y + 90, r.width - 16, 10, s.hpFraction(), s.isRecruited() ? new Color(235, 50, 50) : Theme.DISABLED);
            int armorSeg = Math.min(8, s.getArmor());
            g.setColor(reserve ? Theme.DISABLED : new Color(245, 205, 40));
            for (int i = 0; i < armorSeg; i++) {
                g.fillRect(r.x + 8 + i * 13, r.y + 106, 10, 5);
            }
            g.setFont(Theme.font(Font.BOLD, 10));
            if (reserve) {
                boolean can = res != null && res.canAfford(ResourceType.SCRAP_METAL, s.getType().getRecruitScrap());
                if (!fm.isUnlocked(s.getType())) {
                    g.setColor(Theme.WARN);
                    g.drawString(LanguageManager.t("fleet.locked", s.getType().unlockWave()), r.x + 8, r.y + 130);
                } else {
                    g.setColor(can ? Theme.CYAN : Theme.DISABLED);
                    ResourceIcons.amount(g, ResourceType.SCRAP_METAL, String.valueOf(s.getType().getRecruitScrap()), r.x + 8, r.y + 130, 16);
                }
            } else {
                Color sc = switch (s.getStatus()) {
                    case DESTROYED -> Theme.DANGER;
                    case DAMAGED -> Theme.WARN;
                    default -> Theme.OK;
                };
                g.setColor(sc);
                g.drawString(LanguageManager.t("fleet.status." + s.getStatus().name()), r.x + 8, r.y + 130);
            }
            String pos = LanguageManager.t("fleet.slot.fmt", s.getDx(), s.getDy());
            g.setColor(Theme.DIM);
            g.drawString(pos, r.x + 8, r.y + 144);
        }
    }

    private void segments(Graphics2D g, int x, int y, int w, int h, double frac, Color c) {
        int n = 10;
        int on = (int) Math.ceil(frac * n - 1e-9);
        int sw = w / n;
        for (int i = 0; i < n; i++) {
            g.setColor(i < on ? c : new Color(40, 50, 70));
            g.fillRect(x + i * sw, y, sw - 2, h);
        }
    }

    private void drawDetail(Graphics2D g, FleetManager fm) {
        Theme.drawPanel(g, 640, 548, 620, 150, LanguageManager.t("fleet.detail.title"));
        ResourceManager res = resources();
        if (selected == null) {
            g.setFont(Theme.font(Font.PLAIN, 14));
            g.setColor(Theme.DIM);
            g.drawString(LanguageManager.t("fleet.detail.none"), 660, 620);
            return;
        }
        if (tab == 1) {
            drawWeaponTab(g, fm, res);
            return;
        }
        FleetShip s = selected;
        g.setFont(Theme.font(Font.BOLD, 20));
        g.setColor(Theme.WHITE);
        g.drawString(LanguageManager.t(s.getType().nameKey()), 660, 610);
        g.setFont(Theme.font(Font.PLAIN, 12));
        g.setColor(Theme.DIM);
        g.drawString(LanguageManager.t(s.getType().roleKey()), 660, 627);
        if (s.isRecruited()) {
            g.setColor(new Color(30, 44, 70));
            g.fillRect(660, 632, 190, 5);
            if (!s.isMaxLevel()) {
                g.setColor(Theme.PURPLE);
                g.fillRect(660, 632, (int) (190.0 * s.getExp() / s.expToNext()), 5);
            } else {
                g.setColor(Theme.OK);
                g.fillRect(660, 632, 190, 5);
            }
            g.setFont(Theme.font(Font.PLAIN, 10));
            g.setColor(Theme.DIM);
            g.drawString(s.isMaxLevel() ? LanguageManager.t("fleet.exp.max") : LanguageManager.t("fleet.exp", s.getExp(), s.expToNext()), 660, 647);
        }
        int[] e = fm.effectiveCell(s);
        String[][] rows = {
                {LanguageManager.t("fleet.stat.hp"), (int) Math.ceil(s.getHp()) + " / " + s.getMaxHp()},
                {LanguageManager.t("fleet.stat.armor"), String.valueOf(s.getArmor())},
                {LanguageManager.t("fleet.stat.damage"), String.valueOf(s.getDamage())},
                {LanguageManager.t("fleet.stat.level"), s.getLevel() + " / " + FleetShip.MAX_LEVEL},
                {LanguageManager.t("fleet.stat.status"), LanguageManager.t("fleet.status." + s.getStatus().name())},
                {LanguageManager.t("fleet.stat.combat"), LanguageManager.t("fleet.slot.fmt", e[0], e[1])},
        };
        for (int i = 0; i < rows.length; i++) {
            int col = i / 3;
            int row = i % 3;
            int x = 660 + col * 200;
            g.setFont(Theme.font(Font.PLAIN, 13));
            g.setColor(Theme.DIM);
            g.drawString(rows[i][0], x, 662 + row * 16);
            g.setFont(Theme.font(Font.BOLD, 13));
            g.setColor(Theme.WHITE);
            g.drawString(rows[i][1], x + 100, 662 + row * 16);
        }
        if (s.isRecruited() && !s.isAlive()) {
            // kapal hancur: info Reinforcement menggantikan deskripsi kemampuan (biaya terlihat sebelum dipanggil)
            g.setFont(Theme.font(Font.BOLD, 13));
            g.setColor(Theme.CYAN);
            g.drawString(LanguageManager.t("fleet.reinforce.title"), 860, 610);
            g.setFont(Theme.font(Font.BOLD, 12));
            g.setColor(Theme.WHITE);
            ResourceIcons.amountNamed(g, ResourceType.SCRAP_METAL, fm.reinforceCost(s), 860, 632, 16);
            g.setFont(Theme.font(Font.PLAIN, 11));
            g.setColor(Theme.DIM);
            wrappedMax(g, LanguageManager.t("fleet.reinforce.keep"), 860, 648, 170, 1);
        } else {
            g.setFont(Theme.font(Font.BOLD, 13));
            g.setColor(Theme.PURPLE);
            g.drawString(LanguageManager.t(s.getType().specialKey()), 860, 610);
            g.setFont(Theme.font(Font.PLAIN, 11));
            g.setColor(Theme.DIM);
            wrappedMax(g, LanguageManager.t(s.getType().specialKey() + ".desc"), 860, 627, 172, 2);
        }
        int cx = 1145;
        g.setFont(Theme.font(Font.BOLD, 11));
        g.setColor(Theme.CYAN);
        if (training) {
            // Mode Latihan: tombol uji ada di kolom kanan; tidak ada biaya
        } else if (res == null) {
            g.setColor(Theme.WARN);
            wrapped(g, LanguageManager.t("fleet.nosession"), 1050, 590, 190);
        } else if (!s.isRecruited()) {
            if (!fm.isUnlocked(s.getType())) {
                g.setColor(Theme.WARN);
                wrappedMax(g, LanguageManager.t("fleet.locked.why", s.getType().unlockWave()) + " " + LanguageManager.t(s.getType().unlockKey()), 1050, 620, 190, 5);
            } else {
                ResourceIcons.rowWrapped(g, cx, 618, 14, 0, 210, 15, ResourceType.SCRAP_METAL, s.getType().getRecruitScrap());
            }
        } else {
            if (fm.needsRepair(s)) {
                ResourceIcons.rowWrapped(g, cx, 616, 14, 0, 210, 15, ResourceType.REPAIR_MODULE, fm.repairModuleCost(s),
                        ResourceType.SCRAP_METAL, FleetManager.REPAIR_SCRAP);
            }
            if (!s.isMaxLevel()) {
                ResourceIcons.rowWrapped(g, cx, 686, 14, 0, 210, 15, ResourceType.WEAPON_CHIP, FleetManager.TRAIN_CHIPS,
                        ResourceType.SCRAP_METAL, fm.trainingScrapCost(s));
            }
        }
    }

    /** Tab SENJATA, panel bawah: ringkasan singkat + biaya dan syarat upgrade (tabel lengkap ada di panel besar). */
    private void drawWeaponTab(Graphics2D g, FleetManager fm, ResourceManager res) {
        FleetShip s = selected;
        g.setFont(Theme.font(Font.BOLD, 20));
        g.setColor(Theme.WHITE);
        g.drawString(LanguageManager.t(s.getType().nameKey()), 660, 612);
        g.setFont(Theme.font(Font.BOLD, 13));
        g.setColor(Theme.PURPLE);
        g.drawString(LanguageManager.t(s.getType().weaponNameKey()), 660, 632);
        if (!s.isRecruited()) {
            g.setFont(Theme.font(Font.PLAIN, 13));
            g.setColor(Theme.WARN);
            wrapped(g, LanguageManager.t("fleet.weapon.msg.notrecruited"), 660, 654, 380);
            return;
        }
        for (int i = 0; i < s.getMaxWeaponLevel(); i++) {
            g.setColor(i < s.getWeaponLevel() ? Theme.CYAN : new Color(30, 44, 70));
            g.fillRect(660 + i * 26, 644, 22, 7);
        }
        g.setFont(Theme.font(Font.BOLD, 12));
        g.setColor(Theme.CYAN);
        g.drawString(LanguageManager.t("fleet.weapon.level", s.getWeaponLevel(), s.getMaxWeaponLevel()), 800, 652);
        g.setFont(Theme.font(Font.PLAIN, 12));
        g.setColor(Theme.WHITE);
        g.drawString(LanguageManager.t("fleet.weapon.total", s.getTotalShots(), s.getTotalDamage()), 660, 680);
        g.setFont(Theme.font(Font.PLAIN, 11));
        int[] c = fm.weaponUpgradeCost(s);
        if (training) {
            return;     // kolom kanan dipakai tombol Mode Latihan
        }
        if (s.isWeaponSynced()) {
            g.setColor(Theme.PURPLE);
            g.setFont(Theme.font(Font.PLAIN, 11));
            wrappedMax(g, LanguageManager.t("fleet.weapon.synced"), 1050, 622, 190, 4);
        } else if (c == null) {
            g.setColor(Theme.OK);
            Theme.drawCentered(g, LanguageManager.t("fleet.weapon.maxed"), 1145, 630);
        } else {
            g.setColor(Theme.CYAN);
            g.setFont(Theme.font(Font.BOLD, 11));
            int lines = ResourceIcons.rowWrapped(g, 1145, 620, 14, 0, 210, 15, ResourceType.SCRAP_METAL, c[0],
                    ResourceType.ENERGY_CORE, c[1], ResourceType.WEAPON_CHIP, c[2]);
            boolean lvOk = s.getLevel() >= fm.weaponUpgradeShipLevelNeeded(s);
            g.setColor(lvOk ? Theme.DIM : Theme.WARN);
            g.setFont(Theme.font(Font.PLAIN, 11));
            Theme.drawCentered(g, LanguageManager.t("fleet.weapon.req", fm.weaponUpgradeShipLevelNeeded(s), s.getLevel()), 1145, 620 + lines * 15 + 6);
        }
    }

    /** Panel besar tab SENJATA (menggantikan grid taktis): kondisi sekarang vs level berikutnya. */
    private void drawWeaponPanel(Graphics2D g, FleetManager fm) {
        FleetShip s = selected;
        Theme.drawPanel(g, 320, 100, 590, 430, LanguageManager.t("fleet.weapon.panel"));
        int x = 346;
        g.setFont(Theme.font(Font.BOLD, 22));
        g.setColor(Theme.WHITE);
        g.drawString(LanguageManager.t(s.getType().nameKey()), x, 156);
        g.setFont(Theme.font(Font.BOLD, 15));
        g.setColor(Theme.PURPLE);
        g.drawString(LanguageManager.t(s.getType().weaponNameKey()), x, 180);
        if (!s.isRecruited()) {
            g.setFont(Theme.font(Font.PLAIN, 14));
            g.setColor(Theme.WARN);
            wrapped(g, LanguageManager.t("fleet.weapon.msg.notrecruited"), x, 220, 530);
            return;
        }
        for (int i = 0; i < s.getMaxWeaponLevel(); i++) {
            g.setColor(i < s.getWeaponLevel() ? Theme.CYAN : new Color(30, 44, 70));
            g.fillRect(x + i * 34, 194, 30, 9);
        }
        g.setFont(Theme.font(Font.BOLD, 13));
        g.setColor(Theme.CYAN);
        g.drawString(LanguageManager.t("fleet.weapon.level", s.getWeaponLevel(), s.getMaxWeaponLevel()), x + 186, 203);
        g.setFont(Theme.font(Font.PLAIN, 13));
        g.setColor(Theme.DIM);
        wrapped(g, LanguageManager.t(s.getType().weaponDescKey()), x, 232, 536);

        WeaponProfile now = s.getWeapon();
        WeaponProfile nxt = s.isWeaponMaxed() ? null : WeaponProfile.atLevel(s, s.getWeaponLevel() + 1);
        if (s.isWeaponSynced()) {
            g.setFont(Theme.font(Font.BOLD, 13));
            g.setColor(Theme.PURPLE);
            wrapped(g, LanguageManager.t("fleet.weapon.synced"), x, 270, 536);
        }
        combat.WeaponTier ref = combat.WeaponTier.NORMAL;
        String[] labels = {"fleet.weapon.damage", "fleet.weapon.shots", "fleet.weapon.rate", "fleet.weapon.pierce", "fleet.weapon.dps", "fleet.weapon.extra." + s.getType().name()};
        String[] a = weaponRow(now, s, ref);
        String[] b = nxt == null ? null : weaponRow(nxt, s, ref);
        int ty = 300;
        g.setColor(new Color(60, 110, 170, 120));
        g.drawLine(x, ty + 6, x + 536, ty + 6);
        g.setFont(Theme.font(Font.BOLD, 13));
        g.setColor(Theme.DIM);
        g.drawString(LanguageManager.t("fleet.weapon.now"), x + 290, ty);
        g.drawString(LanguageManager.t(nxt == null ? "fleet.weapon.next.none" : "fleet.weapon.next"), x + 400, ty);
        for (int i = 0; i < labels.length; i++) {
            int y = ty + 30 + i * 26;
            g.setFont(Theme.font(Font.PLAIN, 14));
            g.setColor(Theme.DIM);
            g.drawString(LanguageManager.t(labels[i]), x, y);
            g.setFont(Theme.font(Font.BOLD, 14));
            g.setColor(Theme.WHITE);
            g.drawString(a[i], x + 290, y);
            if (b != null) {
                g.setColor(b[i].equals(a[i]) ? Theme.DIM : Theme.OK);
                g.drawString(b[i], x + 400, y);
            }
        }
        g.setFont(Theme.font(Font.PLAIN, 12));
        g.setColor(Theme.DIM);
        g.drawString(LanguageManager.t("fleet.weapon.total", s.getTotalShots(), s.getTotalDamage()), x, 500);
    }

    private static String[] weaponRow(WeaponProfile w, FleetShip s, combat.WeaponTier ref) {
        String extra = switch (w.type) {
            case GUARDIAN_SHIP -> Math.round(100 * Math.min(0.80, FleetCombat.GUARDIAN_ABSORB * s.getSpecialPower() + w.absorbBonus)) + "%";
            case SQUADRON_SUPPORT -> Math.round(w.blastRadius) + " px";
            case BOMBER_SUPPORT -> String.valueOf(w.pierce);
            case CLONE_SHIP -> "Lv " + w.weaponLevel + " = " + LanguageManager.t("fleet.weapon.player");
            default -> String.valueOf(5 + (int) Math.round(s.getSpecialPower()));
        };
        return new String[]{
                String.valueOf(w.damageOf(w.shots > 2 && w.type == ShipType.CLONE_SHIP ? 1 : 0)),
                String.valueOf(w.shotsFor()),
                String.format("%.1f/s", 1.0 / w.interval),
                Math.round(w.armorPierce * 100) + "%",
                String.format("%.0f", w.dps()),
                extra};
    }

    // ------------------------------------------------------------------ input

    @Override
    public void mousePressed(int x, int y, int button) {
        if (dialog.mousePressed(x, y)) {
            return;
        }
        if (button != MouseEvent.BUTTON1) {
            return;
        }
        for (HoloButton b : buttons) {
            if (b.press(x, y)) {
                return;
            }
        }
        FleetManager fm = fleet();
        for (FleetShip s : fm.getShips()) {
            if (cardRect(s.getType().getIndex()).contains(x, y)) {
                selected = s;
                return;
            }
        }
        int[] cell = tab == 1 ? null : cellAt(x, y);
        if (cell != null) {
            for (FleetShip s : fm.getShips()) {
                if (s.isRecruited() && s.getDx() == cell[0] && s.getDy() == cell[1]) {
                    selected = s;
                    dragging = s;
                    dragX = x;
                    dragY = y;
                    return;
                }
            }
        }
    }

    @Override
    public void mouseDragged(int x, int y) {
        if (dragging != null) {
            dragX = x;
            dragY = y;
        }
    }

    @Override
    public void mouseReleased(int x, int y, int button) {
        if (dialog.mouseReleased(x, y)) {
            return;
        }
        if (button != MouseEvent.BUTTON1) {
            return;
        }
        if (dragging != null) {
            int[] c = cellAt(x, y);
            FleetShip s = dragging;
            dragging = null;
            if (c != null && fleet().moveShip(s, c[0], c[1])) {
                say(LanguageManager.t("fleet.msg.moved", LanguageManager.t(s.getType().nameKey()), c[0], c[1]));
            }
            return;
        }
        for (HoloButton b : new java.util.ArrayList<>(buttons)) {
            if (b.release(x, y)) {
                return;
            }
        }
    }

    /** Untuk pengujian: simulasi drag and drop penuh tanpa mouse nyata. */
    public boolean dropShip(FleetShip s, int dx, int dy) {
        boolean ok = fleet().moveShip(s, dx, dy);
        if (ok) {
            say(LanguageManager.t("fleet.msg.moved", LanguageManager.t(s.getType().nameKey()), dx, dy));
        }
        return ok;
    }

    @Override
    protected void onBack() {
        setTraining(false);       // keluar layar = kembali ke Campaign; armada latihan tetap tersimpan di memori untuk kunjungan berikutnya
        game.changeState(game.getReturnState());
    }
}

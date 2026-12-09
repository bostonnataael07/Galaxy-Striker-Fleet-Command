package ui;

import game.GameManager;
import game.GameState;
import game.PlayerProfile;
import game.ProfileManager;
import objects.EnemyType;
import systems.WaveManager;
import utils.AssetLoader;
import utils.AssetLoader.Category;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static utils.LanguageManager.t;

/**
 * GALACTIC INTELLIGENCE DATABASE: ensiklopedia 6 musuh reguler + 2 boss. Musuh yang belum pernah ditemui
 * pemain (profil + sesi berjalan) tampil terkunci. Angka statistik dan wave kemunculan dibaca langsung dari
 * EnemyType dan WaveManager, sehingga selalu cocok dengan mekanisme combat sebenarnya.
 */
public class BestiaryScreen extends BaseScreen {

    /** Satu entri: musuh reguler (type != null) atau boss (bossKey != null). */
    private static final class Entry {
        final EnemyType type;
        final String bossKey;

        Entry(EnemyType type, String bossKey) {
            this.type = type;
            this.bossKey = bossKey;
        }

        String id() { return type != null ? type.name() : bossKey; }
    }

    private static final int LIST_X = 40, LIST_Y = 100, LIST_W = 330, ITEM_H = 62;

    private final List<Entry> entries = new ArrayList<>();
    private int selected;

    public BestiaryScreen(GameManager game) {
        super(game, "wave_13_14_wreck", 0.6);
        for (EnemyType e : EnemyType.values()) {
            if (e.isBoss()) continue;
            entries.add(new Entry(e, null));
        }
        entries.add(new Entry(null, "THE_DESTROYER"));
        entries.add(new Entry(null, "GALACTIC_OVERLORD"));
        addButton(new HoloButton("@common.back", 40, 646, 220, 46, this::onBack));
    }

    @Override
    protected void onBack() {
        GameState back = game.getReturnState();
        game.changeState(back == null || back == GameState.BESTIARY ? GameState.MENU : back);
    }

    public int getEntryCount() { return entries.size(); }

    public void select(int i) { selected = Math.max(0, Math.min(entries.size() - 1, i)); }

    public int getSelected() { return selected; }

    /** Entri terbuka bila musuh sudah pernah muncul di pertempuran pemain. Boss belum dapat ditemui. */
    public boolean isUnlocked(int index) {
        Entry e = entries.get(index);
        if (e.type == null) {
            return false;
        }
        PlayerProfile p = ProfileManager.getInstance().getProfile();
        if (p != null && p.getDiscovered().contains(e.type.name())) {
            return true;
        }
        return game.getSession() != null && game.getSession().getStats().getSeen().contains(e.type);
    }

    /** Wave kemunculan ("1-7, 11-14") dihitung dari jadwal WaveManager. */
    public static String wavesOf(EnemyType type) {
        StringBuilder sb = new StringBuilder();
        int start = -1, prev = -1;
        for (int w = 1; w <= 16; w++) {
            boolean has = false;
            if (w <= 15) {
                for (WaveManager.SpawnEvent ev : WaveManager.build(w)) {
                    if (ev.getType() == type) {
                        has = true;
                        break;
                    }
                }
            }
            if (has) {
                if (start < 0) {
                    start = w;
                }
                prev = w;
            } else if (start >= 0) {
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append(start == prev ? String.valueOf(start) : start + "-" + prev);
                start = -1;
            }
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ gambar

    @Override
    protected void renderContent(Graphics2D g, int w, int h) {
        g.setFont(Theme.font(Font.BOLD, 28));
        g.setColor(Theme.WHITE);
        g.drawString(t("bestiary.title"), 40, 50);
        g.setFont(Theme.font(Font.PLAIN, 13));
        g.setColor(Theme.PURPLE);
        Theme.drawSpaced(g, t("bestiary.sub").toUpperCase(), 42, 72, 3);

        Theme.drawPanel(g, LIST_X, LIST_Y - 12, LIST_W, entries.size() * ITEM_H + 24, null);
        for (int i = 0; i < entries.size(); i++) {
            drawListItem(g, i, LIST_Y + i * ITEM_H);
        }
        drawDetail(g);
    }

    private BufferedImage sprite(Entry e, int size) {
        return e.type != null ? AssetLoader.getFit(Category.ENEMIES, e.type.getSprite(), size, size)
                : AssetLoader.getFit(Category.BOSSES, e.bossKey.equals("THE_DESTROYER") ? "the_destroyer" : "galactic_overlord", size, size);
    }

    private void drawListItem(Graphics2D g, int i, int y) {
        Entry e = entries.get(i);
        boolean open = isUnlocked(i);
        if (i == selected) {
            g.setColor(Theme.alpha(Theme.BLUE, 0.28));
            g.fillRect(LIST_X + 10, y, LIST_W - 20, ITEM_H - 6);
            g.setColor(Theme.CYAN);
            g.fillRect(LIST_X + 10, y, 4, ITEM_H - 6);
        }
        BufferedImage img = sprite(e, 44);
        if (img != null) {
            Theme.setAlpha(g, open ? 1f : 0.25f);
            g.drawImage(img, LIST_X + 26 + (44 - img.getWidth()) / 2, y + 4 + (44 - img.getHeight()) / 2, null);
            Theme.resetAlpha(g);
        }
        g.setFont(Theme.font(Font.BOLD, 16));
        g.setColor(open ? Theme.WHITE : Theme.DISABLED);
        g.drawString(open ? t("enemy." + e.id() + ".name") : t("bestiary.locked.name"), LIST_X + 84, y + 24);
        g.setFont(Theme.font(Font.PLAIN, 12));
        g.setColor(open ? Theme.DIM : Theme.DISABLED);
        g.drawString(open ? t("enemy." + e.id() + ".cat") : t("common.locked"), LIST_X + 84, y + 42);
    }

    private void drawDetail(Graphics2D g) {
        int x = 400, y = 90, w = 840, h = 530;
        Entry e = entries.get(selected);
        boolean open = isUnlocked(selected);
        Theme.drawPanel(g, x, y, w, h, open ? t("enemy." + e.id() + ".name").toUpperCase() : t("bestiary.locked.name"));
        BufferedImage img = sprite(e, 230);
        if (img != null) {
            Theme.setAlpha(g, open ? 1f : 0.18f);
            g.drawImage(img, x + 30 + (230 - img.getWidth()) / 2, y + 70 + (230 - img.getHeight()) / 2, null);
            Theme.resetAlpha(g);
        }
        if (!open) {
            g.setFont(Theme.font(Font.BOLD, 20));
            g.setColor(Theme.WARN);
            Theme.drawCentered(g, t("common.locked"), x + 145, y + 330);
            g.setFont(Theme.font(Font.PLAIN, 15));
            g.setColor(Theme.DIM);
            wrapText(g, t(e.type == null ? "bestiary.locked.boss" : "bestiary.locked.hint"), x + 290, y + 100, w - 330);
            return;
        }
        // tingkat ancaman
        int threat = e.type.getThreat();
        g.setFont(Theme.font(Font.BOLD, 13));
        g.setColor(Theme.CYAN);
        g.drawString(t("bestiary.threat"), x + 30, y + 330);
        for (int i = 0; i < 5; i++) {
            g.setColor(i < threat ? (threat >= 4 ? Theme.DANGER : threat == 3 ? Theme.WARN : Theme.OK) : new Color(40, 60, 100));
            g.fillRoundRect(x + 30 + i * 46, y + 340, 40, 8, 6, 6);
        }
        g.setFont(Theme.font(Font.PLAIN, 14));
        g.setColor(Theme.DIM);
        g.drawString(t("enemy." + e.id() + ".cat"), x + 30, y + 372);
        g.drawString(t("bestiary.waves") + ": " + wavesOf(e.type), x + 30, y + 396);

        // statistik nyata dari EnemyType
        int sx = x + 290;
        int sy = y + 76;
        String[][] stats = {
                {t("bestiary.hp"), String.valueOf(e.type.getBaseHp())},
                {t("bestiary.armor"), String.valueOf(e.type.getArmor())},
                {t("bestiary.speed"), String.valueOf((int) e.type.getSpeed())},
                {t("bestiary.contact"), String.valueOf(e.type.getContactDamage())},
                {t("bestiary.bullet"), String.valueOf(e.type.getBulletDamage())},
                {t("bestiary.score"), String.valueOf(e.type.getScore())},
                {t("bestiary.loot"), String.format(Locale.ROOT, "%d%%", Math.round(e.type.getLootChance() * 100))},
        };
        for (int i = 0; i < stats.length; i++) {
            int cx = sx + (i % 2) * 260;
            int cy = sy + (i / 2) * 34;
            g.setFont(Theme.font(Font.PLAIN, 15));
            g.setColor(Theme.DIM);
            g.drawString(stats[i][0], cx, cy);
            g.setFont(Theme.font(Font.BOLD, 16));
            g.setColor(Theme.WHITE);
            g.drawString(stats[i][1], cx + 230 - g.getFontMetrics().stringWidth(stats[i][1]), cy);
        }
        int ty = sy + 4 * 34 + 20;
        ty = block(g, t("bestiary.traits"), t("enemy." + e.id() + ".traits"), sx, ty, w - 330);
        ty = block(g, t("bestiary.special"), t("enemy." + e.id() + ".special"), sx, ty, w - 330);
        ty = block(g, t("bestiary.pattern"), t("enemy." + e.id() + ".pattern"), sx, ty, w - 330);
        block(g, t("bestiary.weakness"), t("enemy." + e.id() + ".weak"), sx, ty, w - 330);
    }

    private int block(Graphics2D g, String head, String text, int x, int y, int maxW) {
        g.setFont(Theme.font(Font.BOLD, 13));
        g.setColor(Theme.CYAN);
        g.drawString(head.toUpperCase(), x, y);
        g.setFont(Theme.font(Font.PLAIN, 14));
        g.setColor(Theme.WHITE);
        return wrapText(g, text, x, y + 20, maxW) + 8;
    }

    /** Menulis teks terbungkus; mengembalikan y berikutnya. */
    private int wrapText(Graphics2D g, String text, int x, int y, int maxW) {
        FontMetrics fm = g.getFontMetrics();
        StringBuilder cur = new StringBuilder();
        for (String word : text.split(" ")) {
            String test = cur.length() == 0 ? word : cur + " " + word;
            if (fm.stringWidth(test) > maxW && cur.length() > 0) {
                g.drawString(cur.toString(), x, y);
                y += 19;
                cur = new StringBuilder(word);
            } else {
                cur = new StringBuilder(test);
            }
        }
        if (cur.length() > 0) {
            g.drawString(cur.toString(), x, y);
            y += 19;
        }
        return y;
    }

    // ------------------------------------------------------------------ input

    private int itemAt(int x, int y) {
        if (x < LIST_X || x > LIST_X + LIST_W || y < LIST_Y) {
            return -1;
        }
        int i = (y - LIST_Y) / ITEM_H;
        return i >= 0 && i < entries.size() ? i : -1;
    }

    @Override
    public void mousePressed(int x, int y, int button) {
        int i = itemAt(x, y);
        if (i >= 0 && !dialog.isVisible()) {
            select(i);
            utils.AudioManager.getInstance().playSfx(utils.SoundIds.UI_CLICK);
            return;
        }
        super.mousePressed(x, y, button);
    }

    @Override
    public void keyPressed(int code) {
        switch (code) {
            case KeyEvent.VK_DOWN, KeyEvent.VK_S -> select(selected + 1);
            case KeyEvent.VK_UP, KeyEvent.VK_W -> select(selected - 1);
            case KeyEvent.VK_ESCAPE -> onBack();
            default -> super.keyPressed(code);
        }
    }
}

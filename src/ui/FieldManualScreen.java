package ui;

import game.GameManager;
import game.GameState;
import utils.LanguageManager;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

import static utils.LanguageManager.t;

/**
 * GALAXY STRIKER FIELD MANUAL: buku panduan 10 kategori (A-J) bergaya manual militer luar angkasa.
 * Isi diambil dari berkas bahasa (kunci manual.X.n) sehingga mengikuti pilihan bahasa; teks dapat di-scroll.
 */
public class FieldManualScreen extends BaseScreen {

    public static final String[] CATEGORIES = {"A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K"};

    private static final int LIST_X = 40, LIST_Y = 100, LIST_W = 300, ITEM_H = 44;
    private static final int TEXT_X = 370, TEXT_Y = 100, TEXT_W = 870, TEXT_H = 520;

    /** Satu baris hasil pembungkusan: gaya + teks. */
    private static final class Line {
        final char style;   // 'H' judul, 'B' butir, 'P' paragraf
        final String text;
        final boolean first;

        Line(char style, String text, boolean first) {
            this.style = style;
            this.text = text;
            this.first = first;
        }
    }

    private int category;
    private int scroll;
    private int contentHeight;
    private List<Line> lines = new ArrayList<>();
    private String linesFor = "";
    private int hoverItem = -1;

    public FieldManualScreen(GameManager game) {
        super(game, "wave_01_03_blue_field", 0.6);
        addButton(new HoloButton("@common.back", 40, 640, 220, 46, this::onBack));
        addButton(new HoloButton("@manual.tutorial", 280, 640, 220, 46, () -> game.openOverlayScreen(GameState.TUTORIAL)));
        addButton(new HoloButton("@manual.intel", 520, 640, 260, 46, () -> game.openOverlayScreen(GameState.BESTIARY)));
    }

    @Override
    public void onEnter() {
        super.onEnter();
        scroll = 0;
    }

    @Override
    protected void onBack() {
        GameState back = game.getReturnState();
        game.changeState(back == null || back == GameState.MANUAL ? GameState.MENU : back);
    }

    public int getCategory() { return category; }

    public int getCategoryCount() { return CATEGORIES.length; }

    public void selectCategory(int index) {
        category = Math.max(0, Math.min(CATEGORIES.length - 1, index));
        scroll = 0;
        linesFor = "";
    }

    public int getScroll() { return scroll; }

    /** Jumlah baris isi pada kategori terpilih (untuk pengujian: halaman tidak boleh kosong). */
    public int lineCount() {
        rebuild(Theme.font(Font.PLAIN, 16), Theme.font(Font.BOLD, 20));
        return lines.size();
    }

    // ------------------------------------------------------------------ isi

    private void rebuild(Font body, Font head) {
        String key = category + "/" + LanguageManager.get().getLanguage();
        if (key.equals(linesFor)) {
            return;
        }
        linesFor = key;
        lines = new ArrayList<>();
        String cat = CATEGORIES[category];
        int n = 0;
        try {
            n = Integer.parseInt(t("manual." + cat + ".count"));
        } catch (NumberFormatException ignored) {
            // kategori tanpa isi -> daftar kosong
        }
        java.awt.image.BufferedImage tmp = new java.awt.image.BufferedImage(1, 1, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = tmp.createGraphics();
        for (int i = 1; i <= n; i++) {
            String raw = t("manual." + cat + "." + i);
            char style = 'P';
            if (raw.startsWith("# ")) {
                style = 'H';
                raw = raw.substring(2);
            } else if (raw.startsWith("- ")) {
                style = 'B';
                raw = raw.substring(2);
            }
            g.setFont(style == 'H' ? head : body);
            int maxW = TEXT_W - 80 - (style == 'B' ? 22 : 0);
            wrap(g.getFontMetrics(), raw, maxW, style);
        }
        g.dispose();
        contentHeight = 0;
        for (Line l : lines) {
            contentHeight += l.style == 'H' ? (l.first ? 44 : 26) : 24;
        }
        contentHeight += 20;
    }

    private void wrap(FontMetrics fm, String text, int maxW, char style) {
        String[] words = text.split(" ");
        StringBuilder cur = new StringBuilder();
        boolean first = true;
        for (String w : words) {
            String test = cur.length() == 0 ? w : cur + " " + w;
            if (fm.stringWidth(test) > maxW && cur.length() > 0) {
                lines.add(new Line(style, cur.toString(), first));
                first = false;
                cur = new StringBuilder(w);
            } else {
                cur = new StringBuilder(test);
            }
        }
        if (cur.length() > 0) {
            lines.add(new Line(style, cur.toString(), first));
        }
    }

    private int maxScroll() {
        return Math.max(0, contentHeight - (TEXT_H - 85));
    }

    // ------------------------------------------------------------------ gambar

    @Override
    protected void renderContent(Graphics2D g, int w, int h) {
        Font body = Theme.font(Font.PLAIN, 16);
        Font head = Theme.font(Font.BOLD, 20);
        rebuild(body, head);
        scroll = Math.max(0, Math.min(scroll, maxScroll()));

        g.setFont(Theme.font(Font.BOLD, 30));
        g.setColor(Theme.WHITE);
        g.drawString(t("manual.title"), 40, 50);
        g.setFont(Theme.font(Font.PLAIN, 13));
        g.setColor(Theme.PURPLE);
        Theme.drawSpaced(g, t("manual.sub").toUpperCase(), 42, 72, 3);

        // daftar kategori
        Theme.drawPanel(g, LIST_X, LIST_Y - 10, LIST_W, CATEGORIES.length * ITEM_H + 24, null);
        for (int i = 0; i < CATEGORIES.length; i++) {
            int y = LIST_Y + i * ITEM_H;
            boolean sel = i == category;
            if (sel) {
                g.setColor(Theme.alpha(Theme.BLUE, 0.28));
                g.fillRect(LIST_X + 10, y, LIST_W - 20, ITEM_H - 6);
                g.setColor(Theme.CYAN);
                g.fillRect(LIST_X + 10, y, 4, ITEM_H - 6);
            } else if (i == hoverItem) {
                g.setColor(Theme.alpha(Theme.BLUE, 0.12));
                g.fillRect(LIST_X + 10, y, LIST_W - 20, ITEM_H - 6);
            }
            g.setFont(Theme.font(Font.BOLD, 18));
            g.setColor(sel ? Theme.CYAN : Theme.PURPLE);
            g.drawString(CATEGORIES[i], LIST_X + 26, y + 27);
            g.setFont(Theme.font(sel ? Font.BOLD : Font.PLAIN, 16));
            g.setColor(sel ? Theme.WHITE : Theme.DIM);
            g.drawString(t("manual.cat." + CATEGORIES[i]), LIST_X + 60, y + 27);
        }

        // isi
        Theme.drawPanel(g, TEXT_X, TEXT_Y - 10, TEXT_W, TEXT_H, CATEGORIES[category] + " - " + t("manual.cat." + CATEGORIES[category]).toUpperCase());
        Rectangle clip = new Rectangle(TEXT_X + 14, TEXT_Y + 40, TEXT_W - 28, TEXT_H - 85);
        java.awt.Shape old = g.getClip();
        g.setClip(clip);
        int y = TEXT_Y + 56 - scroll;
        for (Line l : lines) {
            switch (l.style) {
                case 'H' -> {
                    y += l.first ? 10 : 0;
                    g.setFont(head);
                    g.setColor(Theme.CYAN);
                    g.drawString(l.text, TEXT_X + 40, y + 14);
                    if (l.first) {
                        g.setColor(Theme.alpha(Theme.BLUE, 0.5));
                        g.drawLine(TEXT_X + 40, y + 20, TEXT_X + TEXT_W - 60, y + 20);
                    }
                    y += l.first ? 34 : 26;
                }
                case 'B' -> {
                    g.setFont(body);
                    g.setColor(Theme.WARN);
                    if (l.first) {
                        g.fillRect(TEXT_X + 44, y + 7, 6, 6);
                    }
                    g.setColor(Theme.WHITE);
                    g.drawString(l.text, TEXT_X + 62, y + 15);
                    y += 24;
                }
                default -> {
                    g.setFont(body);
                    g.setColor(Theme.WHITE);
                    g.drawString(l.text, TEXT_X + 40, y + 15);
                    y += 24;
                }
            }
        }
        g.setClip(old);

        // scrollbar
        int max = maxScroll();
        if (max > 0) {
            int trackY = TEXT_Y + 44, trackH = TEXT_H - 80;
            g.setColor(Theme.alpha(Theme.BLUE, 0.2));
            g.fillRect(TEXT_X + TEXT_W - 22, trackY, 6, trackH);
            int thumbH = Math.max(30, trackH * (TEXT_H - 85) / contentHeight);
            int thumbY = trackY + (int) ((trackH - thumbH) * (scroll / (double) max));
            g.setColor(Theme.CYAN);
            g.fillRect(TEXT_X + TEXT_W - 22, thumbY, 6, thumbH);
            g.setFont(Theme.font(Font.PLAIN, 12));
            g.setColor(Theme.alpha(Theme.DIM, 0.8));
            g.drawString(t("manual.scroll"), TEXT_X + 24, TEXT_Y + TEXT_H - 20);
        }
        g.setStroke(new BasicStroke(1f));
    }

    // ------------------------------------------------------------------ input

    private int itemAt(int x, int y) {
        if (x < LIST_X || x > LIST_X + LIST_W) {
            return -1;
        }
        int i = (y - LIST_Y) / ITEM_H;
        return y >= LIST_Y && i >= 0 && i < CATEGORIES.length ? i : -1;
    }

    @Override
    public void mouseMoved(int x, int y) {
        super.mouseMoved(x, y);
        hoverItem = itemAt(x, y);
    }

    @Override
    public void mousePressed(int x, int y, int button) {
        int i = itemAt(x, y);
        if (i >= 0 && !dialog.isVisible()) {
            selectCategory(i);
            utils.AudioManager.getInstance().playSfx(utils.SoundIds.UI_CLICK);
            return;
        }
        super.mousePressed(x, y, button);
    }

    @Override
    public void mouseWheel(int rotation) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll + rotation * 48));
    }

    @Override
    public void keyPressed(int code) {
        switch (code) {
            case KeyEvent.VK_PAGE_DOWN -> mouseWheel(8);
            case KeyEvent.VK_PAGE_UP -> mouseWheel(-8);
            case KeyEvent.VK_DOWN, KeyEvent.VK_S -> mouseWheel(1);
            case KeyEvent.VK_UP, KeyEvent.VK_W -> mouseWheel(-1);
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> selectCategory(category + 1);
            case KeyEvent.VK_LEFT, KeyEvent.VK_A -> selectCategory(category - 1);
            case KeyEvent.VK_ESCAPE -> onBack();
            default -> super.keyPressed(code);
        }
    }
}

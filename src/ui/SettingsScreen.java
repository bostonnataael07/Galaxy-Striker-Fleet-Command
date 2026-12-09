package ui;

import game.GameManager;
import utils.AudioManager;
import utils.GameSettings;
import utils.LanguageManager;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;

/**
 * Pengaturan lengkap dalam empat tab: AUDIO (master/musik/SFX/mute), LANGUAGE (Indonesia/English),
 * DISPLAY (fullscreen/windowed/ukuran jendela) dan COMFORT (kurangi goyangan & kilatan).
 * Semua nilai langsung berlaku dan disimpan ke ~/.galaxystriker/settings.properties.
 */
public class SettingsScreen extends BaseScreen {

    public enum Tab { AUDIO, LANGUAGE, DISPLAY, ACCESS }

    private static final int TRACK_X = 500;
    private static final int TRACK_W = 380;
    private static final String[] SIZES = {"1280 x 720", "1600 x 900", "1920 x 1080"};

    private static final class Slider {
        final String labelKey;
        final int y;
        final DoubleSupplier getter;
        final DoubleConsumer setter;

        Slider(String labelKey, int y, DoubleSupplier getter, DoubleConsumer setter) {
            this.labelKey = labelKey;
            this.y = y;
            this.getter = getter;
            this.setter = setter;
        }

        Rectangle hit() {
            return new Rectangle(TRACK_X - 12, y - 18, TRACK_W + 24, 40);
        }
    }

    private final GameSettings settings = GameSettings.getInstance();
    private final Slider[] sliders;
    private Tab tab = Tab.AUDIO;
    private int dragging = -1;
    private HoloButton muteButton;
    private HoloButton shakeButton;
    private HoloButton flashButton;
    private HoloButton idButton;
    private HoloButton enButton;
    private HoloButton fullButton;
    private HoloButton windowButton;
    private final HoloButton[] sizeButtons = new HoloButton[3];

    public SettingsScreen(GameManager game) {
        super(game, "menu_alien_planet", 0.5);
        sliders = new Slider[]{
                new Slider("settings.master", 300, settings::getMasterVolume, v -> settings.setMasterVolume((float) v)),
                new Slider("settings.music", 370, settings::getMusicVolume, v -> settings.setMusicVolume((float) v)),
                new Slider("settings.sfx", 440, settings::getSfxVolume, v -> settings.setSfxVolume((float) v)),
        };
        rebuild();
    }

    public Tab getTab() { return tab; }

    public void selectTab(Tab t) {
        tab = t;
        rebuild();
    }

    @Override
    public void onEnter() {
        super.onEnter();
        rebuild();
    }

    private void rebuild() {
        buttons.clear();
        Tab[] tabs = Tab.values();
        String[] keys = {"@settings.tab.audio", "@settings.tab.language", "@settings.tab.display", "@settings.tab.access"};
        for (int i = 0; i < tabs.length; i++) {
            final Tab t = tabs[i];
            HoloButton b = addButton(new HoloButton(keys[i], 330 + i * 156, 176, 148, 38, () -> selectTab(t)));
            b.setAccent(t == tab ? Theme.CYAN : Theme.BLUE);
        }
        int cx = 640;
        switch (tab) {
            case AUDIO -> muteButton = addButton(new HoloButton("", cx - 130, 492, 260, 46, () -> {
                settings.setMuted(!settings.isMuted());
                AudioManager.getInstance().refreshVolumes();
                settings.save();
            }));
            case LANGUAGE -> {
                idButton = addButton(new HoloButton("Bahasa Indonesia", cx - 290, 300, 270, 60, () -> setLanguage(LanguageManager.ID)));
                enButton = addButton(new HoloButton("English", cx + 20, 300, 270, 60, () -> setLanguage(LanguageManager.EN)));
            }
            case DISPLAY -> {
                fullButton = addButton(new HoloButton("@settings.display.fullscreen", cx - 290, 290, 270, 52, () -> setFullscreen(true)));
                windowButton = addButton(new HoloButton("@settings.display.windowed", cx + 20, 290, 270, 52, () -> setFullscreen(false)));
                for (int i = 0; i < 3; i++) {
                    final int idx = i;
                    sizeButtons[i] = addButton(new HoloButton(SIZES[i], cx - 330 + i * 226, 400, 210, 48, () -> setSize(idx)));
                }
            }
            case ACCESS -> {
                shakeButton = addButton(new HoloButton("", cx - 190, 290, 380, 52, () -> {
                    settings.setReduceShake(!settings.isReduceShake());
                    settings.save();
                }));
                flashButton = addButton(new HoloButton("", cx - 190, 362, 380, 52, () -> {
                    settings.setReduceFlash(!settings.isReduceFlash());
                    settings.save();
                }));
            }
            default -> {
            }
        }
        addButton(new HoloButton("@common.back", cx - 130, 572, 260, 46, this::onBack));
        refreshAccents();
    }

    private void setLanguage(String code) {
        settings.setLanguage(code);
        settings.save();
        refreshAccents();
    }

    private void setFullscreen(boolean fs) {
        settings.setFullscreen(fs);
        settings.save();
        game.applyDisplaySettings();
        refreshAccents();
    }

    private void setSize(int idx) {
        settings.setWindowSizeIndex(idx);
        settings.setFullscreen(false);
        settings.save();
        game.applyDisplaySettings();
        refreshAccents();
    }

    private void refreshAccents() {
        if (idButton != null) {
            boolean id = LanguageManager.ID.equals(settings.getLanguage());
            idButton.setAccent(id ? Theme.CYAN : Theme.BLUE);
            enButton.setAccent(id ? Theme.BLUE : Theme.CYAN);
        }
        if (fullButton != null) {
            fullButton.setAccent(settings.isFullscreen() ? Theme.CYAN : Theme.BLUE);
            windowButton.setAccent(settings.isFullscreen() ? Theme.BLUE : Theme.CYAN);
            for (int i = 0; i < 3; i++) {
                sizeButtons[i].setAccent(!settings.isFullscreen() && settings.getWindowSizeIndex() == i ? Theme.CYAN : Theme.BLUE);
                sizeButtons[i].setEnabled(!settings.isFullscreen());
            }
        }
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        if (muteButton != null) {
            muteButton.setLabel(settings.isMuted() ? "@settings.sound.off" : "@settings.sound.on");
            muteButton.setAccent(settings.isMuted() ? Theme.DANGER : Theme.BLUE);
        }
        if (shakeButton != null) {
            shakeButton.setLabel((settings.isReduceShake() ? "[X] " : "[  ] ") + LanguageManager.t("settings.access.shake"));
            flashButton.setLabel((settings.isReduceFlash() ? "[X] " : "[  ] ") + LanguageManager.t("settings.access.flash"));
        }
    }

    @Override
    protected void renderContent(Graphics2D g, int w, int h) {
        Theme.drawPanel(g, 300, 120, 680, 520, LanguageManager.t("settings.title"));
        g.setFont(Theme.font(Font.BOLD, 14));
        switch (tab) {
            case AUDIO -> {
                for (Slider s : sliders) {
                    double v = s.getter.getAsDouble();
                    g.setFont(Theme.font(Font.BOLD, 14));
                    g.setColor(Theme.DIM);
                    g.drawString(LanguageManager.t(s.labelKey), 340, s.y + 5);
                    Theme.drawBar(g, TRACK_X, s.y - 4, TRACK_W, 12, v, settings.isMuted() ? Theme.DISABLED : Theme.BLUE);
                    int kx = TRACK_X + (int) (TRACK_W * v);
                    g.setColor(Theme.WHITE);
                    g.fillOval(kx - 9, s.y - 7, 18, 18);
                    g.setColor(Theme.CYAN);
                    g.drawOval(kx - 9, s.y - 7, 18, 18);
                    g.setColor(Theme.WHITE);
                    g.drawString(Math.round(v * 100) + "%", TRACK_X + TRACK_W + 24, s.y + 5);
                }
            }
            case LANGUAGE -> {
                g.setFont(Theme.font(Font.BOLD, 22));
                g.setColor(Theme.WHITE);
                Theme.drawCentered(g, LanguageManager.t("settings.language.title"), 640, 270);
                note(g, "settings.language.note", 410);
            }
            case DISPLAY -> {
                g.setFont(Theme.font(Font.BOLD, 16));
                g.setColor(Theme.DIM);
                Theme.drawCentered(g, LanguageManager.t("settings.display.mode"), 640, 272);
                Theme.drawCentered(g, LanguageManager.t("settings.display.size"), 640, 382);
                note(g, "settings.display.note", 480);
            }
            case ACCESS -> note(g, "settings.access.note", 450);
            default -> {
            }
        }
        g.setFont(Theme.font(Font.PLAIN, 12));
        g.setColor(Theme.alpha(Theme.DIM, 0.7));
        Theme.drawCentered(g, LanguageManager.t("settings.saved"), 640, 628);
    }

    private void note(Graphics2D g, String key, int y) {
        g.setFont(Theme.font(Font.PLAIN, 14));
        g.setColor(Theme.alpha(Theme.DIM, 0.9));
        Theme.drawCentered(g, LanguageManager.t(key), 640, y);
    }

    private void applyDrag(int index, int mx) {
        double v = (mx - TRACK_X) / (double) TRACK_W;
        sliders[index].setter.accept(Math.max(0, Math.min(1, v)));
        AudioManager.getInstance().refreshVolumes();
    }

    @Override
    public void mousePressed(int x, int y, int button) {
        super.mousePressed(x, y, button);
        if (button != java.awt.event.MouseEvent.BUTTON1 || tab != Tab.AUDIO) {
            return;
        }
        for (int i = 0; i < sliders.length; i++) {
            if (sliders[i].hit().contains(x, y)) {
                dragging = i;
                applyDrag(i, x);
                return;
            }
        }
    }

    @Override
    public void mouseDragged(int x, int y) {
        if (dragging >= 0) {
            applyDrag(dragging, x);
        }
    }

    @Override
    public void mouseReleased(int x, int y, int button) {
        super.mouseReleased(x, y, button);
        if (dragging >= 0) {
            if (dragging == 2) {
                AudioManager.getInstance().playSfx("ui/click");   // contoh volume SFX
            }
            dragging = -1;
            settings.save();
        }
    }

    /** Untuk pengujian: atur slider tanpa mouse. */
    public void setSliderValue(int index, double value) {
        sliders[index].setter.accept(Math.max(0, Math.min(1, value)));
        AudioManager.getInstance().refreshVolumes();
        settings.save();
    }

    @Override
    protected void onBack() {
        settings.save();
        game.changeState(game.getReturnState());
    }
}

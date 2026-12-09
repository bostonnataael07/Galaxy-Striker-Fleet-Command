package ui;

import game.GameManager;
import game.GameState;
import game.ProfileManager;
import utils.AvatarManager;
import utils.LanguageManager;

import javax.swing.JFileChooser;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Path;

import static utils.LanguageManager.t;

/**
 * Pengaturan foto profil: pilih berkas lokal (PNG/JPG/JPEG), pratinjau sebelum disimpan, simpan,
 * atau kembali ke avatar bawaan. Tidak ada unggahan ke mana pun; foto disalin ke folder data aplikasi.
 */
public class AvatarScreen extends BaseScreen {

    private BufferedImage preview;          // hasil crop yang menunggu persetujuan
    private String message = "";
    private boolean error;
    private volatile Path pendingFile;       // diisi thread dialog berkas, dibaca thread game
    private boolean chooserOpen;
    private final HoloButton saveButton;
    private final HoloButton chooseButton;

    public AvatarScreen(GameManager game) {
        super(game, "wave_13_14_wreck", 0.65);
        chooseButton = addButton(new HoloButton("@avatar.choose", 490, 470, 300, 44, this::openChooser));
        saveButton = addButton(new HoloButton("@avatar.save", 490, 522, 300, 44, this::save));
        HoloButton reset = addButton(new HoloButton("@avatar.reset", 490, 574, 300, 44, this::reset));
        reset.setAccent(Theme.WARN);
        addButton(new HoloButton("@common.back", 490, 626, 300, 40, this::onBack));
    }

    @Override
    public void onEnter() {
        super.onEnter();
        preview = null;
        message = t("avatar.hint");
        error = false;
        pendingFile = null;
    }

    @Override
    protected void onBack() {
        game.changeState(GameState.PROFILE);
    }

    public BufferedImage getPreview() { return preview; }
    public String getMessage() { return message; }
    public boolean isError() { return error; }

    /** Memilih berkas (dari dialog atau pengujian): validasi lalu tampilkan pratinjau. Tidak mengubah profil. */
    public boolean selectFile(Path file) {
        AvatarManager.Result r = AvatarManager.validate(file);
        if (r != AvatarManager.Result.OK) {
            fail(r);
            return false;
        }
        try {
            preview = AvatarManager.loadAndCrop(file);
            message = t("avatar.preview.ok");
            error = false;
            return true;
        } catch (java.io.IOException | RuntimeException e) {
            fail(AvatarManager.Result.NOT_IMAGE);
            return false;
        }
    }

    private void fail(AvatarManager.Result r) {
        message = t(AvatarManager.messageKey(r), AvatarManager.MAX_BYTES / (1024 * 1024));
        error = true;
    }

    /** Simpan pratinjau yang sudah disetujui. */
    public boolean save() {
        if (preview == null) {
            message = t("avatar.err.NONE");
            error = true;
            return false;
        }
        AvatarManager.Result r = ProfileManager.getInstance().setAvatarImage(preview);
        if (r != AvatarManager.Result.OK) {
            fail(r);
            return false;
        }
        message = t("avatar.saved");
        error = false;
        preview = null;
        return true;
    }

    /** Kembali ke avatar bawaan. */
    public void reset() {
        ProfileManager.getInstance().clearAvatar();
        preview = null;
        message = t("avatar.reset.done");
        error = false;
    }

    private void openChooser() {
        if (chooserOpen || java.awt.GraphicsEnvironment.isHeadless()) {
            return;
        }
        chooserOpen = true;
        SwingUtilities.invokeLater(() -> {
            try {
                JFileChooser fc = new JFileChooser();
                fc.setDialogTitle(LanguageManager.t("avatar.choose.title"));
                fc.setAcceptAllFileFilterUsed(false);
                fc.setFileFilter(new FileNameExtensionFilter(LanguageManager.t("avatar.filter"), "png", "jpg", "jpeg"));
                if (fc.showOpenDialog(null) == JFileChooser.APPROVE_OPTION && fc.getSelectedFile() != null) {
                    pendingFile = fc.getSelectedFile().toPath();
                }
            } finally {
                chooserOpen = false;
            }
        });
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        Path f = pendingFile;
        if (f != null) {
            pendingFile = null;
            selectFile(f);
        }
        saveButton.setEnabled(preview != null);
        chooseButton.setEnabled(!chooserOpen);
    }

    @Override
    protected void renderContent(Graphics2D g, int w, int h) {
        Theme.drawPanel(g, 420, 60, 440, 620, t("avatar.title"));
        BufferedImage shown = preview != null ? preview : ProfileManager.getInstance().getAvatar();
        String name = ProfileManager.getInstance().hasProfile() ? ProfileManager.getInstance().getProfile().getName() : "";
        AvatarView.draw(g, shown, name, 640, 230, 100, time);
        g.setFont(Theme.font(Font.BOLD, 14));
        g.setColor(preview != null ? Theme.WARN : Theme.DIM);
        Theme.drawCentered(g, t(preview != null ? "avatar.label.preview" : "avatar.label.current"), 640, 358);
        g.setFont(Theme.font(Font.PLAIN, 13));
        g.setColor(error ? Theme.DANGER : Theme.CYAN);
        int y = 392;
        for (String line : wrap(g, message, 380)) {
            Theme.drawCentered(g, line, 640, y);
            y += 18;
        }
        g.setFont(Theme.font(Font.PLAIN, 12));
        g.setColor(Theme.DIM);
        Theme.drawCentered(g, t("avatar.rules", AvatarManager.MAX_BYTES / (1024 * 1024)), 640, 446);
    }

    private static java.util.List<String> wrap(Graphics2D g, String text, int maxW) {
        java.util.List<String> out = new java.util.ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String trial = line.length() == 0 ? word : line + " " + word;
            if (g.getFontMetrics().stringWidth(trial) > maxW && line.length() > 0) {
                out.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(trial);
            }
        }
        out.add(line.toString());
        return out;
    }
}

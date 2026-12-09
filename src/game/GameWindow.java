package game;

import utils.GameConfig;

import javax.swing.JFrame;
import java.awt.GraphicsEnvironment;
import java.awt.GraphicsDevice;
import utils.GameSettings;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class GameWindow extends JFrame {

    private final GameManager gameManager;
    private final GamePanel gamePanel;
    private final GameLoop gameLoop;

    public GameWindow() {
        setTitle("GALAXY STRIKER - Fleet Command");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setResizable(true);

        gameManager = new GameManager();
        gameManager.setDisplayApplier(this::applyDisplay);
        gamePanel = new GamePanel(gameManager);
        gameLoop = new GameLoop(gameManager, gamePanel);

        add(gamePanel);
        pack();
        setMinimumSize(new Dimension(GameConfig.MIN_WINDOW_WIDTH, GameConfig.MIN_WINDOW_HEIGHT));
        setLocationRelativeTo(null);
        applyDisplay();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                gameManager.requestExit();
            }
        });
    }

    private static final int[][] SIZES = {{1280, 720}, {1600, 900}, {1920, 1080}};

    /** Menerapkan pengaturan layar: fullscreen / windowed + ukuran jendela (UI otomatis diskalakan oleh GamePanel). */
    public void applyDisplay() {
        GameSettings s = GameSettings.getInstance();
        if (GraphicsEnvironment.isHeadless()) {
            return;
        }
        boolean fs = s.isFullscreen();
        GraphicsDevice gd = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        if (fs != isUndecorated()) {
            boolean wasVisible = isVisible();
            dispose();
            setUndecorated(fs);
            if (!fs) {
                gd.setFullScreenWindow(null);
            }
            if (wasVisible || fs) {
                setVisible(true);
            }
            if (fs && gd.isFullScreenSupported()) {
                gd.setFullScreenWindow(this);
            }
        }
        if (!fs) {
            int[] sz = SIZES[Math.max(0, Math.min(2, s.getWindowSizeIndex()))];
            gamePanel.setPreferredSize(new Dimension(sz[0], sz[1]));
            pack();
            setLocationRelativeTo(null);
        }
        gamePanel.requestFocusInWindow();
    }

    public void startGameLoop() {
        gameLoop.start();
        gamePanel.requestFocusInWindow();
    }

    public void stopGameLoop() {
        gameLoop.stop();
    }
}

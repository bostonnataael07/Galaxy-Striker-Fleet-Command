package game;

import utils.GameConfig;

import javax.swing.Timer;

/**
 * Game loop langkah-tetap (fixed timestep). Loop TIDAK PERNAH dihentikan oleh panel UI mana pun:
 * membuka Inventory/Fleet hanya mengubah overlay UI, sedangkan update pertempuran tetap berjalan.
 * Hanya GameManager yang memutuskan apa yang di-update pada tiap state.
 */
public class GameLoop {

    private final GameManager gameManager;
    private final GamePanel gamePanel;
    private final Timer timer;

    private long lastTime;
    private double accumulator;

    public GameLoop(GameManager gameManager, GamePanel gamePanel) {
        this.gameManager = gameManager;
        this.gamePanel = gamePanel;
        this.timer = new Timer(GameConfig.TIMER_DELAY_MS, e -> tick());
        this.timer.setCoalesce(true);
    }

    private void tick() {
        long now = System.nanoTime();
        double frame = (now - lastTime) / 1_000_000_000.0;
        lastTime = now;
        // Cegah "spiral of death" setelah jendela di-drag / laptop lag.
        accumulator += Math.min(frame, GameConfig.FIXED_STEP * GameConfig.MAX_STEPS_PER_FRAME);

        int steps = 0;
        while (accumulator >= GameConfig.FIXED_STEP && steps < GameConfig.MAX_STEPS_PER_FRAME) {
            gameManager.update(GameConfig.FIXED_STEP);
            accumulator -= GameConfig.FIXED_STEP;
            steps++;
        }
        gamePanel.repaint();
    }

    public void start() {
        lastTime = System.nanoTime();
        accumulator = 0;
        timer.start();
    }

    public void stop() {
        timer.stop();
    }

    public boolean isRunning() {
        return timer.isRunning();
    }
}

package game;

import utils.GameConfig;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Kanvas Swing. Game digambar pada ruang logis 1280x720 lalu diskalakan proporsional (letterbox)
 * ke ukuran jendela; koordinat mouse dikonversi balik ke ruang logis.
 */
public class GamePanel extends JPanel implements KeyListener {

    private final GameManager gameManager;

    private double scale = 1.0;
    private double offsetX;
    private double offsetY;

    public GamePanel(GameManager gameManager) {
        this.gameManager = gameManager;
        setPreferredSize(new Dimension(GameConfig.WIDTH, GameConfig.HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);
        setDoubleBuffered(true);
        addKeyListener(this);
        addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                gameManager.handleFocusLost();
            }
        });

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                gameManager.handleMouseMoved(toLogicalX(e), toLogicalY(e));
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                gameManager.handleMouseDragged(toLogicalX(e), toLogicalY(e));
            }

            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                gameManager.handleMousePressed(toLogicalX(e), toLogicalY(e), e.getButton());
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                gameManager.handleMouseReleased(toLogicalX(e), toLogicalY(e), e.getButton());
            }
        };
        addMouseWheelListener(e -> gameManager.handleMouseWheel(e.getWheelRotation()));
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    private int toLogicalX(MouseEvent e) {
        return (int) Math.round((e.getX() - offsetX) / scale);
    }

    private int toLogicalY(MouseEvent e) {
        return (int) Math.round((e.getY() - offsetY) / scale);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            int pw = getWidth();
            int ph = getHeight();
            scale = Math.min((double) pw / GameConfig.WIDTH, (double) ph / GameConfig.HEIGHT);
            offsetX = (pw - GameConfig.WIDTH * scale) / 2.0;
            offsetY = (ph - GameConfig.HEIGHT * scale) / 2.0;

            g2.translate(offsetX, offsetY);
            g2.scale(scale, scale);
            g2.setClip(0, 0, GameConfig.WIDTH, GameConfig.HEIGHT);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            gameManager.render(g2, GameConfig.WIDTH, GameConfig.HEIGHT);
        } finally {
            g2.dispose();
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        gameManager.handleKeyPressed(e.getKeyCode());
    }

    @Override
    public void keyReleased(KeyEvent e) {
        gameManager.handleKeyReleased(e.getKeyCode());
    }

    @Override
    public void keyTyped(KeyEvent e) {
        gameManager.handleKeyTyped(e.getKeyChar());
    }
}

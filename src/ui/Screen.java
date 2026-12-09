package ui;

import java.awt.Graphics2D;

/**
 * Satu layar/state UI. Semua koordinat berada di ruang logis 1280x720 (lihat GameConfig).
 * Layar tidak boleh menghentikan GameLoop; ia hanya menerima update() dan render() setiap frame.
 */
public interface Screen {

    /** Dipanggil setiap layar ditampilkan (reset animasi, fokus, dsb). */
    void onEnter();

    void update(double dt);

    void render(Graphics2D g, int width, int height);

    default void mouseMoved(int x, int y) {
    }

    default void mouseDragged(int x, int y) {
    }

    default void mousePressed(int x, int y, int button) {
    }

    default void mouseReleased(int x, int y, int button) {
    }

    /** Roda mouse: rotation > 0 = ke bawah. */
    default void mouseWheel(int rotation) {
    }

    default void keyPressed(int keyCode) {
    }

    default void keyReleased(int keyCode) {
    }

    default void keyTyped(char c) {
    }

    /** Jendela kehilangan fokus (mis. Alt+Tab): layar pertempuran otomatis pause. */
    default void focusLost() {
    }
}

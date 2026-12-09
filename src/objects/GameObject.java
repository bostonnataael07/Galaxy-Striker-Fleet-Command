package objects;

import java.awt.Graphics2D;

/**
 * Dasar semua entitas pertempuran. Posisi (x, y) adalah titik TENGAH objek; tabrakan memakai lingkaran
 * (radius) yang sengaja lebih kecil dari gambar agar terasa adil bagi pemain.
 */
public abstract class GameObject {

    public double x;
    public double y;
    protected double vx;
    protected double vy;
    protected double width;
    protected double height;
    public double radius;
    protected boolean active = true;

    protected GameObject(double x, double y, double width, double height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.radius = Math.min(width, height) * 0.4;
    }

    public abstract void update(double dt);

    public abstract void render(Graphics2D g);

    protected void move(double dt) {
        x += vx * dt;
        y += vy * dt;
    }

    public boolean overlaps(GameObject other) {
        return overlaps(other, 0);
    }

    public boolean overlaps(GameObject other, double extra) {
        double dx = x - other.x;
        double dy = y - other.y;
        double r = radius + other.radius + extra;
        return dx * dx + dy * dy <= r * r;
    }

    public double distanceTo(double px, double py) {
        return Math.hypot(x - px, y - py);
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getVx() { return vx; }
    public double getVy() { return vy; }
    public double getWidth() { return width; }
    public double getHeight() { return height; }
    public double getRadius() { return radius; }
    public boolean isActive() { return active; }

    public void setPosition(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public void destroy() {
        active = false;
    }
}

package combat;

import java.awt.Color;

/**
 * Cetak biru (spec) sebuah proyektil: tampilan, ukuran, daya tembus, dan sifat khusus.
 * Kecepatan dan damage ditentukan saat ditembakkan (oleh Weapon / Enemy), lalu menjadi objek hidup
 * {@code objects.Bullet}. Dengan pemisahan ini, penambahan jenis peluru baru tidak mengubah kode Bullet.
 */
public final class Projectile {

    public enum Owner { PLAYER, ENEMY, FLEET }

    /** Cara menggambar: sprite PNG (dengan fallback kapsul Java2D), orb bercahaya, atau bom. */
    public enum Shape { SPRITE, ORB, BOMB }

    // --- peluru pemain ---
    public static final Projectile LASER_1 = new Projectile(Owner.PLAYER, Shape.SPRITE, "laser_blue_1", 13, 46, 0, new Color(90, 200, 255));
    public static final Projectile LASER_2 = new Projectile(Owner.PLAYER, Shape.SPRITE, "laser_blue_2", 12, 44, 0, new Color(90, 200, 255));
    public static final Projectile LASER_3 = new Projectile(Owner.PLAYER, Shape.SPRITE, "laser_blue_3", 12, 42, 0, new Color(120, 220, 255));
    public static final Projectile PLASMA = new Projectile(Owner.PLAYER, Shape.SPRITE, "plasma_bolt", 30, 100, 3, new Color(140, 190, 255));
    // --- peluru armada ---
    public static final Projectile FLEET_LASER = new Projectile(Owner.FLEET, Shape.SPRITE, "laser_blue_2", 11, 38, 0, new Color(120, 255, 200));
    public static final Projectile FLEET_PULSE = new Projectile(Owner.FLEET, Shape.SPRITE, "laser_blue_1", 10, 34, 0, new Color(120, 255, 200));      // Wingman: pulsa cepat hijau
    public static final Projectile FLEET_AEGIS = new Projectile(Owner.FLEET, Shape.SPRITE, "laser_long", 14, 52, 0, new Color(110, 190, 255));        // Guardian: sinar aegis biru
    public static final Projectile FLEET_ORDNANCE = new Projectile(Owner.FLEET, Shape.SPRITE, "plasma_bolt", 30, 96, 3, new Color(255, 180, 90));     // Bomber: plasma oranye menembus
    public static final Projectile FLEET_MIRROR = new Projectile(Owner.FLEET, Shape.SPRITE, "laser_blue_3", 11, 40, 0, new Color(200, 150, 255));     // Clone: cermin ungu
    public static final Projectile FLEET_WING = new Projectile(Owner.FLEET, Shape.SPRITE, "laser_split", 12, 40, 0, new Color(255, 230, 120));       // Squadron: kuning
    // --- peluru musuh ---
    public static final Projectile ENEMY_RED = new Projectile(Owner.ENEMY, Shape.SPRITE, "enemy_red_1", 13, 46, 0, new Color(255, 90, 70));
    public static final Projectile ENEMY_PURPLE = new Projectile(Owner.ENEMY, Shape.SPRITE, "enemy_purple_1", 13, 50, 0, new Color(190, 110, 255));
    public static final Projectile ENEMY_ORB = new Projectile(Owner.ENEMY, Shape.ORB, "", 20, 20, 0, new Color(255, 120, 80));
    public static final Projectile BOMB = new Projectile(Owner.ENEMY, Shape.BOMB, "", 30, 30, 0, new Color(255, 170, 60));

    private final Owner owner;
    private final Shape shape;
    private final String sprite;
    private final double width;
    private final double height;
    private final int pierce;
    private final Color glow;

    private Projectile(Owner owner, Shape shape, String sprite, double width, double height, int pierce, Color glow) {
        this.owner = owner;
        this.shape = shape;
        this.sprite = sprite;
        this.width = width;
        this.height = height;
        this.pierce = pierce;
        this.glow = glow;
    }

    public Owner getOwner() { return owner; }
    public Shape getShape() { return shape; }
    public String getSprite() { return sprite; }
    public double getWidth() { return width; }
    public double getHeight() { return height; }
    /** Jumlah target tambahan yang bisa ditembus (0 = hancur pada tabrakan pertama). */
    public int getPierce() { return pierce; }
    public Color getGlow() { return glow; }
}

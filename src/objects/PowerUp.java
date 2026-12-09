package objects;

import utils.AssetLoader;
import utils.AssetLoader.Category;
import utils.GameConfig;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Item yang jatuh dari musuh dan diambil dengan menyentuhnya (tertarik pelan ke pemain bila dekat). */
public class PowerUp extends GameObject {

    public enum Type {
        REPAIR("pu_heart", "Hull Repair", new Color(255, 90, 110)),
        SHIELD("pu_shield", "Shield Boost", new Color(90, 190, 255)),
        ENERGY("pu_energy", "Ultimate Charge", new Color(170, 110, 255)),
        WEAPON_UP("pu_upgrade", "Weapon Upgrade", new Color(120, 255, 130)),
        // Drop resource (ikon final menunggu persetujuan pemetaan -> sementara chip berkode teks)
        RES_SCRAP(null, "Scrap Metal", new Color(170, 180, 195)),
        RES_ENERGY(null, "Energy Core", new Color(90, 200, 255)),
        RES_REPAIR(null, "Repair Module", new Color(255, 200, 80)),
        RES_CHIP(null, "Weapon Chip", new Color(190, 120, 255));

        private final String sprite;
        private final String label;
        private final Color color;

        Type(String sprite, String label, Color color) {
            this.sprite = sprite;
            this.label = label;
            this.color = color;
        }

        public String getLabel() { return label; }
        public Color getColor() { return color; }
        public boolean isResource() { return sprite == null; }

        public systems.ResourceType toResource() {
            return switch (this) {
                case RES_SCRAP -> systems.ResourceType.SCRAP_METAL;
                case RES_ENERGY -> systems.ResourceType.ENERGY_CORE;
                case RES_REPAIR -> systems.ResourceType.REPAIR_MODULE;
                case RES_CHIP -> systems.ResourceType.WEAPON_CHIP;
                default -> null;
            };
        }
    }

    private static final double LIFETIME = 14.0;
    private static final double MAGNET_RANGE = 150;

    private final Type type;
    private double age;
    private int amount;

    public PowerUp(Type type, double x, double y, int amount) {
        this(type, x, y);
        this.amount = amount;
    }

    public int getAmount() { return amount; }

    public PowerUp(Type type, double x, double y) {
        super(x, y, 44, 44);
        this.type = type;
        this.radius = 18;
        this.vy = 85;
    }

    public Type getType() { return type; }

    /** Tarik ke arah pemain bila cukup dekat. */
    public void attractTo(double px, double py, double dt) {
        double d = Math.hypot(px - x, py - y);
        if (d < MAGNET_RANGE && d > 1) {
            double pull = 260 * (1 - d / MAGNET_RANGE) + 60;
            x += (px - x) / d * pull * dt;
            y += (py - y) / d * pull * dt;
        }
    }

    @Override
    public void update(double dt) {
        age += dt;
        move(dt);
        x += Math.sin(age * 3) * 22 * dt;
        if (age > LIFETIME || y > GameConfig.HEIGHT + 50) {
            active = false;
        }
    }

    @Override
    public void render(Graphics2D g) {
        if (age > LIFETIME - 3 && ((int) (age * 8)) % 2 == 0) {
            return;   // berkedip sebelum hilang
        }
        double pulse = 1 + 0.06 * Math.sin(age * 6);
        int s = (int) (44 * pulse);
        g.setColor(new Color(type.color.getRed(), type.color.getGreen(), type.color.getBlue(), 55));
        g.fillOval((int) (x - s * 0.8), (int) (y - s * 0.8), (int) (s * 1.6), (int) (s * 1.6));
        if (type.isResource()) {
            // ikon resource ASLI (cadangan: chip kode teks bila berkas tidak ada)
            int is = 34;
            ui.ResourceIcons.icon(g, type.toResource(), (int) (x - is / 2.0), (int) (y - is / 2.0), is);
            if (amount > 1) {
                g.setFont(g.getFont().deriveFont(java.awt.Font.BOLD, 13f));
                String t = "+" + amount;
                int tw = g.getFontMetrics().stringWidth(t);
                g.setColor(new Color(0, 0, 0, 170));
                g.fillRoundRect((int) (x - tw / 2.0) - 3, (int) y + 16, tw + 6, 16, 8, 8);
                g.setColor(Color.WHITE);
                g.drawString(t, (int) (x - tw / 2.0), (int) y + 29);
            }
            return;
        }
        BufferedImage img = AssetLoader.getFit(Category.ITEMS, type.sprite, s, s);
        if (img != null) {
            g.drawImage(img, (int) (x - img.getWidth() / 2.0), (int) (y - img.getHeight() / 2.0), null);
        } else {
            g.setColor(type.color);
            g.fillOval((int) (x - 14), (int) (y - 14), 28, 28);
            g.setColor(Color.WHITE);
            g.drawOval((int) (x - 14), (int) (y - 14), 28, 28);
        }
    }
}

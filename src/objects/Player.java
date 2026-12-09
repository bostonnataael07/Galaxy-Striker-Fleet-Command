package objects;

import combat.Ability;
import combat.Weapon;
import combat.WeaponTier;
import systems.ResourceManager;
import utils.AssetLoader;
import utils.AssetLoader.Category;
import utils.GameConfig;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Pesawat utama pemain. Menyimpan HP, shield, nyawa, senjata, kemampuan khusus, dan Ultimate.
 * Urutan penyerapan damage: Emergency Shield (bubble) -> shield bar -> hull.
 */
public class Player extends GameObject {

    public static final int MAX_HP = 100;
    public static final int MAX_SHIELD = 40;
    public static final double MAX_ULT = 100;
    public static final double SPEED = 400;

    private static final double INVULN_AFTER_HIT = 0.5;
    private static final double INVULN_AFTER_RESPAWN = 2.5;
    private static final double BUBBLE_HP = 60;
    private static final double MARGIN_X = 40;
    private static final double MARGIN_TOP = 80;
    private static final double MARGIN_BOTTOM = 60;

    private final Weapon weapon;
    private double hp = MAX_HP;
    private double shield = MAX_SHIELD;
    private int lives;
    private boolean dead;

    private double inputX;
    private double inputY;
    private boolean firing;

    private double invulnerable;
    private double sinceDamage = 99;
    private double hitFlash;
    private double bubbleTimer;
    private double bubbleHp;
    private double overchargeTimer;
    private double ultCharge;
    private double age;

    // penanda kejadian untuk efek/suara; dibaca lalu dibersihkan oleh BattleWorld
    private boolean tookDamageEvent;
    private boolean lostLifeEvent;

    public Player(double x, double y, int lives, WeaponTier tier) {
        super(x, y, 88, 90);
        this.radius = 17;
        this.lives = lives;
        this.weapon = new Weapon(tier);
    }

    // ------------------------------------------------------------------ kontrol

    public void setMoveInput(double ix, double iy) {
        double len = Math.hypot(ix, iy);
        if (len > 1) {
            ix /= len;
            iy /= len;
        }
        inputX = ix;
        inputY = iy;
    }

    public void setFiring(boolean firing) {
        this.firing = firing;
    }

    public boolean isFiring() { return firing; }

    @Override
    public void update(double dt) {
        age += dt;
        // gerak halus: kecepatan mendekati target, bukan melompat
        double k = Math.min(1, dt * 14);
        vx += (inputX * SPEED - vx) * k;
        vy += (inputY * SPEED - vy) * k;
        move(dt);
        x = Math.max(MARGIN_X, Math.min(GameConfig.WIDTH - MARGIN_X, x));
        y = Math.max(MARGIN_TOP, Math.min(GameConfig.HEIGHT - MARGIN_BOTTOM, y));

        weapon.update(dt);
        invulnerable = Math.max(0, invulnerable - dt);
        hitFlash = Math.max(0, hitFlash - dt);
        sinceDamage += dt;
        // Shield TIDAK beregenerasi otomatis: hanya pickup Shield (loot) yang mengisinya.
        bubbleTimer = Math.max(0, bubbleTimer - dt);
        if (bubbleTimer <= 0) {
            bubbleHp = 0;
        }
        overchargeTimer = Math.max(0, overchargeTimer - dt);
    }

    // ------------------------------------------------------------------ damage

    /**
     * @return damage yang benar-benar diterima (0 bila kebal atau sudah mati).
     */
    public int takeDamage(int amount) {
        if (dead || amount <= 0 || invulnerable > 0) {
            return 0;
        }
        double remaining = amount;
        sinceDamage = 0;
        tookDamageEvent = true;
        invulnerable = INVULN_AFTER_HIT;

        if (bubbleHp > 0) {
            double absorbed = Math.min(bubbleHp, remaining);
            bubbleHp -= absorbed;
            remaining -= absorbed;
            if (bubbleHp <= 0) {
                bubbleTimer = 0;
            }
        }
        if (remaining > 0 && shield > 0) {
            double absorbed = Math.min(shield, remaining);
            shield -= absorbed;
            remaining -= absorbed;
        }
        if (remaining > 0) {
            hitFlash = 0.25;
            hp -= remaining;
            if (hp <= 0) {
                loseLife();
            }
        }
        return amount;
    }

    private void loseLife() {
        lives--;
        lostLifeEvent = true;
        if (lives <= 0) {
            lives = 0;
            hp = 0;
            dead = true;
            return;
        }
        // respawn: hull penuh, kebal sebentar, senjata turun satu tier sebagai risiko
        hp = MAX_HP;       // shield TIDAK diisi ulang: tetap seperti saat nyawa hilang
        invulnerable = INVULN_AFTER_RESPAWN;
        bubbleTimer = 0;
        bubbleHp = 0;
        overchargeTimer = 0;
        weapon.setTier(weapon.getTier().previous());
        setPosition(GameConfig.WIDTH / 2.0, GameConfig.HEIGHT - 130);
        vx = 0;
        vy = 0;
    }

    /** Dipakai antar-wave: memulihkan kondisi yang dibawa dari wave sebelumnya. */
    public void restoreState(double hull, double shieldValue, double ult) {
        this.hp = Math.max(1, Math.min(MAX_HP, hull));
        this.shield = Math.max(0, Math.min(MAX_SHIELD, shieldValue));
        this.ultCharge = Math.max(0, Math.min(MAX_ULT, ult));
    }

    public void heal(int amount) {
        if (!dead) {
            hp = Math.min(MAX_HP, hp + amount);
        }
    }

    public void addShield(int amount) {
        if (!dead) {
            shield = Math.min(MAX_SHIELD, shield + amount);
        }
    }

    public void addUltCharge(double amount) {
        ultCharge = Math.max(0, Math.min(MAX_ULT, ultCharge + amount));
    }

    public boolean isUltReady() {
        return ultCharge >= MAX_ULT && !dead;
    }

    /** Menghabiskan seluruh charge Ultimate. @return true bila sebelumnya penuh. */
    public boolean consumeUlt() {
        if (!isUltReady()) {
            return false;
        }
        ultCharge = 0;
        invulnerable = Math.max(invulnerable, 1.0);   // kebal singkat saat melepas Ultimate
        return true;
    }

    // ------------------------------------------------------------------ kemampuan

    /**
     * Mengaktifkan kemampuan nomor 1-4 bila: sudah diimplementasikan, dan resource cukup (tanpa cooldown).
     * Resource hanya dikurangi bila aktivasi benar-benar terjadi.
     */
    public Ability.Result activate(Ability a, ResourceManager resources) {
        if (dead || !a.isImplemented()) {
            return Ability.Result.LOCKED;
        }
        if ((a == Ability.EMERGENCY_SHIELD && bubbleTimer > 0) || (a == Ability.WEAPON_OVERCHARGE && overchargeTimer > 0)) {
            return Ability.Result.NOT_NEEDED;   // efek masih aktif: resource tidak boleh terbuang
        }
        if (!resources.canAfford(a.getCostType(), a.getCostAmount())) {
            return Ability.Result.NO_RESOURCE;
        }
        resources.spend(a.getCostType(), a.getCostAmount());
        switch (a) {
            case EMERGENCY_SHIELD -> {
                bubbleTimer = a.getDuration();
                bubbleHp = BUBBLE_HP;
            }
            case WEAPON_OVERCHARGE -> overchargeTimer = a.getDuration();
            default -> {
            }
        }
        return Ability.Result.OK;
    }

    /** Tier yang sedang dipakai menembak (Overcharge menaikkan satu tier). */
    public WeaponTier getEffectiveTier() {
        return overchargeTimer > 0 ? weapon.getTier().next() : weapon.getTier();
    }

    public double getFireRateMultiplier() {
        return overchargeTimer > 0 ? 1.25 : 1.0;
    }

    // ------------------------------------------------------------------ penanda kejadian

    public boolean pollDamageEvent() {
        boolean r = tookDamageEvent;
        tookDamageEvent = false;
        return r;
    }

    public boolean pollLostLifeEvent() {
        boolean r = lostLifeEvent;
        lostLifeEvent = false;
        return r;
    }

    // ------------------------------------------------------------------ gambar

    @Override
    public void render(Graphics2D g) {
        if (dead) {
            return;
        }
        boolean blink = invulnerable > 0 && ((int) (age * 14)) % 2 == 0 && invulnerable > INVULN_AFTER_HIT;
        if (blink) {
            return;
        }
        // perisai
        double shieldFrac = shield / MAX_SHIELD;
        if (bubbleTimer > 0 || shieldFrac > 0.02) {
            BufferedImage s = AssetLoader.getFit(Category.EFFECTS, "shield_sphere", 150, 150);
            float a = bubbleTimer > 0 ? (float) (0.65 + 0.15 * Math.sin(age * 8)) : (float) (0.10 + 0.18 * shieldFrac * (sinceDamage < 0.3 ? 2 : 1));
            if (s != null) {
                ui.Theme.setAlpha(g, a);
                g.drawImage(s, (int) (x - s.getWidth() / 2.0), (int) (y - s.getHeight() / 2.0), null);
                ui.Theme.resetAlpha(g);
            } else {
                g.setColor(new Color(90, 190, 255, (int) (Math.min(1f, a) * 110)));
                g.fillOval((int) (x - 55), (int) (y - 55), 110, 110);
            }
        }
        BufferedImage img = hitFlash > 0
                ? AssetLoader.getFlashFit(Category.PLAYER, "player_ship", 88, 90)
                : AssetLoader.getFit(Category.PLAYER, "player_ship", 88, 90);
        if (img != null) {
            g.drawImage(img, (int) (x - img.getWidth() / 2.0), (int) (y - img.getHeight() / 2.0), null);
        } else {
            ui.Theme.drawShipPlaceholder(g, x, y, 80, ui.Theme.BLUE);
        }
        if (overchargeTimer > 0) {
            g.setColor(new Color(255, 200, 80, 90 + (int) (50 * Math.sin(age * 12))));
            g.drawOval((int) (x - 42), (int) (y - 42), 84, 84);
        }
    }

    // ------------------------------------------------------------------ getter

    public Weapon getWeapon() { return weapon; }
    public double getHp() { return hp; }
    public double getShield() { return shield; }
    public int getLives() { return lives; }
    public boolean isDead() { return dead; }
    public boolean isInvulnerable() { return invulnerable > 0; }
    public double getInvulnerableTime() { return invulnerable; }
    public double getUltCharge() { return ultCharge; }
    public double getBubbleHp() { return bubbleHp; }
    public double getBubbleTimer() { return bubbleTimer; }
    public double getOverchargeTimer() { return overchargeTimer; }
    public double getInputX() { return inputX; }
    public double getInputY() { return inputY; }
}

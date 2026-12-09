package objects;

import game.Difficulty;
import combat.BattleWorld;
import combat.Projectile;
import ui.Theme;
import utils.AssetLoader;
import utils.AssetLoader.Category;
import utils.GameConfig;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Kelas dasar musuh. Subclass menentukan pola gerak ({@link #updateMovement}) dan pola serang
 * ({@link #updateAttack}); statistik dasar berasal dari {@link EnemyType} yang diskalakan
 * oleh Difficulty dan nomor wave.
 */
public abstract class Enemy extends GameObject {

    protected final EnemyType type;
    protected double maxHp;
    protected double hp;
    protected final int armor;
    protected final int waveNo;
    protected final double fireRateMul;   // laju serang naik bertahap per wave
    protected final int bulletDamage;
    protected final int contactDamage;
    protected final double speedMul;
    protected final double bulletSpeedMul;
    protected BattleWorld world;
    protected double age;
    protected double flash;
    protected double fireTimer;
    /** Siklus hidup: ACTIVE (di arena) -> DYING (animasi mati, tidak dapat dikenai) -> DEAD (dihapus). */
    public enum Life { ACTIVE, DYING, DEAD }
    protected Life life = Life.ACTIVE;
    protected double dyingTimer;
    protected boolean entered;
    protected int reEntries;
    protected boolean enraged;
    public static final double DEATH_ANIM_TIME = 0.25;

    protected Enemy(EnemyType type, double x, double y, Difficulty d, int wave) {
        super(x, y, type.getSize(), type.getSize());
        this.type = type;
        this.waveNo = wave;
        this.fireRateMul = 1 + 0.055 * (wave - 1);
        this.radius = type.getSize() * 0.34;
        double waveHp = 1 + 0.06 * (wave - 1);
        double waveDmg = 1 + 0.065 * (wave - 1);   // ancaman naik bertahap: wave 9 = +52% damage, wave 14 = +85% (Fase 6: sebelumnya 0.09/wave)
        this.maxHp = Math.max(1, Math.round(type.getBaseHp() * d.getEnemyHpMultiplier() * waveHp));
        this.hp = maxHp;
        this.armor = type.getArmor();
        this.bulletDamage = Math.max(1, (int) Math.round(type.getBulletDamage() * d.getEnemyDamageMultiplier() * waveDmg));
        this.contactDamage = Math.max(1, (int) Math.round(type.getContactDamage() * d.getEnemyDamageMultiplier() * waveDmg));
        this.speedMul = d.getEnemySpeedMultiplier() * (1 + 0.01 * (wave - 1));
        this.bulletSpeedMul = 1 + (speedMul - 1) * 0.5;
        this.fireTimer = 0.8;
    }

    /** Pabrik musuh: satu tempat untuk membuat instance sesuai tipe. */
    public static Enemy create(EnemyType type, double x, double y, Difficulty d, int wave) {
        return switch (type) {
            case SCOUT_FIGHTER -> new ScoutFighter(x, y, d, wave);
            case INTERCEPTOR -> new Interceptor(x, y, d, wave);
            case HEAVY_CRUISER -> new HeavyCruiser(x, y, d, wave);
            case BOMBER -> new Bomber(x, y, d, wave);
            case PHANTOM -> new Phantom(x, y, d, wave);
            case ELITE_GUARDIAN -> new EliteGuardian(x, y, d, wave);
            case BOSS_DESTROYER, BOSS_OVERLORD -> new Boss(type, x, y, d, wave);
        };
    }

    public void attach(BattleWorld world) {
        this.world = world;
    }

    protected abstract void updateMovement(double dt);

    protected abstract void updateAttack(double dt);

    /**
     * Setelah sekian detik hidup tanpa dikalahkan musuh menjadi ENRAGED (menembak lebih cepat).
     * Musuh TIDAK PERNAH meninggalkan arena: wave hanya selesai bila semua musuh benar-benar dikalahkan.
     */
    protected double enrageTime() {
        return 45;
    }

    /** Dipanggil BattleWorld saat musuh kehilangan seluruh HP: masuk animasi kematian. */
    public void beginDeath() {
        if (life != Life.ACTIVE) {
            return;
        }
        life = Life.DYING;
        dyingTimer = deathTime();
        hp = Math.min(hp, 0);
    }

    protected double deathTime() { return DEATH_ANIM_TIME; }

    public Life getLife() { return life; }
    public boolean isDying() { return life == Life.DYING; }
    public boolean isEnraged() { return enraged; }
    public boolean hasEntered() { return entered; }

    @Override
    public void update(double dt) {
        age += dt;
        flash = Math.max(0, flash - dt);
        if (life == Life.DYING) {
            dyingTimer -= dt;
            if (dyingTimer <= 0) {
                life = Life.DEAD;
                active = false;
            }
            return;
        }
        if (!enraged && age > enrageTime()) {
            enraged = true;
        }
        updateMovement(dt);
        confineToArena();
        if (world != null && age > 0.3) {
            updateAttack(dt * fireRateMul * (enraged ? 1.5 : 1.0));
        }
    }

    /**
     * Batas arena. Setelah musuh pertama kali masuk layar ia dikurung di dalam arena (tidak ada lagi
     * "melewati layar dan hilang"). Perilaku keluar-masuk (mis. teleportasi Phantom) hanya terjadi bila
     * subclass memang menginginkannya.
     */
    protected void confineToArena() {
        double m = radius;
        if (!entered) {
            if (x >= m && x <= GameConfig.WIDTH - m && y >= m && y <= GameConfig.HEIGHT - m) {
                entered = true;
            } else {
                return;
            }
        }
        if (x < m) { x = m; if (vx < 0) vx = 0; }
        if (x > GameConfig.WIDTH - m) { x = GameConfig.WIDTH - m; if (vx > 0) vx = 0; }
        if (y < m) { y = m; if (vy < 0) vy = 0; }
        double maxY = GameConfig.HEIGHT - m - 40;
        if (y > maxY) { y = maxY; if (vy > 0) vy = 0; }
    }

    /** Hanya dapat ditembak ketika sudah masuk layar; subclass dapat menolak (Phantom cloak, Guardian shield). */
    public boolean isTargetable() {
        return active && life == Life.ACTIVE && hp > 0 && y > 8 && y < GameConfig.HEIGHT + 20 && x > -20 && x < GameConfig.WIDTH + 20;
    }

    /** @return damage nyata setelah armor (minimal 1), 0 bila tidak dapat dikenai. */
    public int takeDamage(int raw) {
        return takeDamage(raw, 0);
    }

    /**
     * Damage setelah armor: armor efektif = armor x (1 - armorPierce). Peluru selalu memberi minimal
     * 20% damage aslinya (dan minimal 1) sehingga musuh berarmor tebal tetap bisa dikalahkan.
     */
    public int damageAfterArmor(int raw, double armorPierce) {
        double effArmor = armor * (1.0 - Math.max(0, Math.min(0.9, armorPierce)));
        return (int) Math.max(Math.max(1, Math.ceil(raw * 0.2)), Math.round(raw - effArmor));
    }

    public int takeDamage(int raw, double armorPierce) {
        if (!isTargetable() || raw <= 0) {
            return 0;
        }
        int dmg = damageAfterArmor(raw, armorPierce);
        hp -= dmg;
        flash = 0.08;
        return dmg;
    }

    public boolean isDead() { return hp <= 0; }
    public boolean isBoss() { return false; }
    public EnemyType getType() { return type; }
    public double getHp() { return hp; }
    public double getMaxHp() { return maxHp; }
    public int getArmor() { return armor; }
    public int getBulletDamage() { return bulletDamage; }
    public int getContactDamage() { return contactDamage; }
    public double getAge() { return age; }
    /** Nama state perilaku saat ini (untuk debugging dan pengujian). */
    public String getBehaviorState() { return "NORMAL"; }

    // ------------------------------------------------------------------ helper serangan

    protected double aimAngleToPlayer() {
        if (world == null || world.getPlayer() == null) {
            return Math.PI / 2;
        }
        return Math.atan2(world.getPlayer().getY() - y, world.getPlayer().getX() - x);
    }

    protected void fire(Projectile spec, double ox, double oy, double angle, double speed, int damage) {
        if (world != null) {
            world.spawnEnemyBullet(spec, ox, oy, angle, speed * bulletSpeedMul, damage);
        }
    }

    // ------------------------------------------------------------------ gambar

    protected float renderAlpha() {
        return 1f;
    }

    protected void renderOverlay(Graphics2D g) {
    }

    @Override
    public void render(Graphics2D g) {
        int s = type.getSize();
        BufferedImage img = flash > 0
                ? AssetLoader.getFlashFit(Category.ENEMIES, type.getSprite(), s, s)
                : AssetLoader.getFit(Category.ENEMIES, type.getSprite(), s, s);
        float a = life == Life.DYING ? (float) Math.max(0, dyingTimer / deathTime()) : renderAlpha();
        if (a < 1f) {
            Theme.setAlpha(g, a);
        }
        if (img != null) {
            g.drawImage(img, (int) (x - img.getWidth() / 2.0), (int) (y - img.getHeight() / 2.0), null);
        } else {
            Theme.drawShipPlaceholder(g, x, y, s * 0.9, new Color(220, 70, 70));
        }
        if (a < 1f) {
            Theme.resetAlpha(g);
        }
        renderOverlay(g);
        if (hp < maxHp && s >= 90 && hp > 0) {
            int bw = (int) (s * 0.7);
            Theme.drawBar(g, (int) (x - bw / 2.0), (int) (y - s / 2.0 - 8), bw, 5, hp / maxHp, Theme.DANGER);
        }
    }
}

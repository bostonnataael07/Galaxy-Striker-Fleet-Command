package combat;

import game.Difficulty;
import objects.Bullet;
import objects.Enemy;
import objects.Explosion;
import objects.GameObject;
import objects.Player;
import objects.PowerUp;
import objects.ShockRing;
import systems.ResourceManager;
import utils.AudioManager;
import utils.GameConfig;
import utils.SoundIds;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Dunia pertempuran real-time: pemain, musuh, peluru, item, dan efek. Tidak bergantung pada UI sehingga
 * dapat diuji tanpa layar. Dunia TIDAK PERNAH berhenti karena panel UI dibuka; hanya layar Pause yang
 * membekukan pemanggilan {@link #update(double)}.
 */
public class BattleWorld {

    public static final int ULTIMATE_DAMAGE = 140;
    private static final int MAX_ENEMY_BULLETS = 420;

    private final Difficulty difficulty;
    private final int wave;
    private final Random rng;
    private final ResourceManager resources;
    private final Player player;
    private final CollisionManager collisions = new CollisionManager();
    private final LootManager loot = new LootManager();

    private final List<Enemy> enemies = new ArrayList<>();
    private final List<Enemy> spawnQueue = new ArrayList<>();
    private final List<Bullet> bullets = new ArrayList<>();
    private final List<PowerUp> powerUps = new ArrayList<>();
    private final List<GameObject> effects = new ArrayList<>();

    private FleetCombat fleetCombat;
    private final List<Warning> warnings = new ArrayList<>();
    private double hullWarnCd;
    private game.SessionStats stats = new game.SessionStats();
    private boolean soundEnabled = true;
    private long score;
    private int kills;
    private double shake;
    private double damageFlash;
    private double time;
    private String lastToast = "";
    private double toastTimer;
    private double smokeTimer;

    public BattleWorld(Difficulty difficulty, int wave, int lives, WeaponTier tier, ResourceManager resources, Random rng) {
        this.difficulty = difficulty;
        this.wave = wave;
        this.rng = rng;
        this.resources = resources;
        this.player = new Player(GameConfig.WIDTH / 2.0, GameConfig.HEIGHT - 130, lives, tier);
    }

    // ------------------------------------------------------------------ armada & peringatan

    /** Menyalakan armada (kapal yang sudah direkrut dan hidup) di pertempuran ini. */
    public void setFleet(fleet.FleetManager fm) {
        this.fleetCombat = fm == null ? null : new FleetCombat(this, fm);
    }

    public FleetCombat getFleetCombat() { return fleetCombat; }

    /** Peringatan taktis di HUD. Prioritas lebih tinggi menggantikan yang lebih rendah; kunci sama tidak menumpuk. */
    public static final class Warning {
        public final String key;
        public final String arg;
        public final int priority;
        public double timer;
        Warning(String key, int priority, String arg, double timer) {
            this.key = key; this.priority = priority; this.arg = arg; this.timer = timer;
        }
    }

    public void pushWarning(String key, int priority, String arg) {
        for (Warning w : warnings) {
            if (w.key.equals(key) && java.util.Objects.equals(w.arg, arg)) {
                w.timer = 2.8;
                return;
            }
        }
        warnings.add(new Warning(key, priority, arg, 2.8));
        if (priority >= 2) {
            sfx(SoundIds.UI_DENY);
        }
        if (warnings.size() > 4) {
            warnings.sort((a, b) -> Integer.compare(a.priority, b.priority));
            warnings.remove(0);
        }
    }

    public List<Warning> getWarnings() { return warnings; }

    /** Peringatan aktif dengan prioritas tertinggi (null bila tidak ada). */
    public Warning topWarning() {
        Warning best = null;
        for (Warning w : warnings) {
            if (best == null || w.priority > best.priority || (w.priority == best.priority && w.timer > best.timer)) {
                best = w;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ siklus update

    public void update(double dt) {
        time += dt;
        stats.addTime(dt);
        player.update(dt);

        if (!player.isDead() && player.isFiring()) {
            List<Bullet> shots = player.getWeapon().fire(player.getX(), player.getY(),
                    player.getEffectiveTier(), player.getFireRateMultiplier());
            if (!shots.isEmpty()) {
                bullets.addAll(shots);
                stats.addShots(shots.size());
                sfx(player.getEffectiveTier() == WeaponTier.PLASMA ? SoundIds.PLAYER_PLASMA : SoundIds.PLAYER_LASER);
            }
        }

        for (Enemy e : enemies) {
            e.update(dt);
        }
        if (fleetCombat != null) {
            fleetCombat.update(dt);
        }
        enemies.addAll(spawnQueue);
        spawnQueue.clear();

        for (Bullet b : bullets) {
            b.update(dt);
        }
        for (Bullet b : new ArrayList<>(bullets)) {
            if (b.isBomb() && b.consumeDetonation()) {
                explodeBomb(b);
            }
        }

        collisions.resolve(this);

        for (PowerUp p : powerUps) {
            if (!player.isDead()) {
                p.attractTo(player.getX(), player.getY(), dt);
            }
            p.update(dt);
        }
        for (GameObject fx : effects) {
            fx.update(dt);
        }

        enemies.removeIf(e -> !e.isActive());
        bullets.removeIf(b -> !b.isActive());
        powerUps.removeIf(p -> !p.isActive());
        effects.removeIf(fx -> !fx.isActive());

        handlePlayerEvents(dt);
        updateWarnings(dt);
        shake = Math.max(0, shake - dt * 28);
        damageFlash = Math.max(0, damageFlash - dt * 2.2);
        toastTimer = Math.max(0, toastTimer - dt);
    }

    private void updateWarnings(double dt) {
        warnings.removeIf(w -> (w.timer -= dt) <= 0);
        hullWarnCd = Math.max(0, hullWarnCd - dt);
        if (!player.isDead() && hullWarnCd <= 0) {
            if (player.getHp() < Player.MAX_HP * 0.3) {
                pushWarning("warn.hull", 3, null);
                hullWarnCd = 6;
            } else if (player.getShield() <= 0 && player.getHp() < Player.MAX_HP) {
                pushWarning("warn.shield", 1, null);
                hullWarnCd = 8;
            }
        }
    }

    private void handlePlayerEvents(double dt) {
        if (player.pollDamageEvent()) {
            sfx(SoundIds.PLAYER_DAMAGE);
            addShake(9);
            damageFlash = 0.6;
        }
        if (player.pollLostLifeEvent()) {
            addEffect(new Explosion(player.getX(), player.getY(), 150));
            addEffect(new ShockRing(player.getX(), player.getY(), 200, 0.6, new Color(255, 120, 80), true));
            sfx(SoundIds.EXPLOSION);
            addShake(20);
            toast(utils.LanguageManager.t(player.isDead() ? "toast.ship.destroyed" : "toast.life.lost"));
        }
        // asap/percikan saat hull kritis
        if (!player.isDead() && player.getHp() < Player.MAX_HP * 0.3) {
            smokeTimer -= dt;
            if (smokeTimer <= 0) {
                smokeTimer = 0.22;
                addEffect(new Explosion(player.getX() + (rng.nextDouble() - 0.5) * 30,
                        player.getY() + 18 + rng.nextDouble() * 12, 30, 3, 0.07));
            }
        }
    }

    // ------------------------------------------------------------------ spawn

    public void spawnEnemy(Enemy e) {
        stats.markSeen(e.getType());
        switch (e.getType()) {
            case HEAVY_CRUISER -> pushWarning("warn.heavy", 2, null);
            case ELITE_GUARDIAN -> pushWarning("warn.elite", 3, null);
            case BOMBER -> pushWarning("warn.bomber", 2, null);
            default -> {
            }
        }
        e.attach(this);
        spawnQueue.add(e);
    }

    public Bullet spawnEnemyBullet(Projectile spec, double x, double y, double angle, double speed, int damage) {
        if (countEnemyBullets() >= MAX_ENEMY_BULLETS) {
            return null;
        }
        Bullet b = new Bullet(spec, x, y, angle, speed, damage);
        bullets.add(b);
        sfx(SoundIds.ENEMY_LASER);
        return b;
    }

    public Bullet spawnBomb(double x, double y, double vx, double vy, int damage, double fuse, double blastRadius) {
        double speed = Math.hypot(vx, vy);
        double angle = Math.atan2(vy, vx);
        Bullet b = new Bullet(Projectile.BOMB, x, y, angle, speed, damage).withFuse(fuse, blastRadius);
        bullets.add(b);
        return b;
    }

    public void addEffect(GameObject fx) {
        effects.add(fx);
    }

    private int countEnemyBullets() {
        int n = 0;
        for (Bullet b : bullets) {
            if (b.getOwner() == Projectile.Owner.ENEMY) {
                n++;
            }
        }
        return n;
    }

    // ------------------------------------------------------------------ kejadian tempur (dipanggil CollisionManager)

    public void hitEnemy(Enemy e, Bullet b) {
        int dealt = e.takeDamage(b.getDamage(), b.getArmorPierce());
        if (dealt <= 0) {
            return;
        }
        stats.addDamageDealt(dealt);
        if (b.getSource() != null) {
            b.getSource().addContribution(dealt + (e.isDead() ? 12 : 0));
            b.getSource().recordDamage(dealt);
        }
        if (b.getOwner() == Projectile.Owner.PLAYER) {
            stats.addHit();
        }
        addEffect(new Explosion(b.getX(), b.getY(), 30, 3, 0.04));
        if (e.isDead()) {
            killEnemy(e);
        }
    }

    /**
     * Damage ledakan area dari kapal armada (bukan peluru). Dipakai Area Bombardment Squadron Support.
     * @return damage nyata yang dijatuhkan (0 bila musuh kebal/sudah mati)
     */
    public int blastEnemy(Enemy e, int damage, double armorPierce, fleet.FleetShip source) {
        int dealt = e.takeDamage(damage, armorPierce);
        if (dealt <= 0) {
            return 0;
        }
        stats.addDamageDealt(dealt);
        if (source != null) {
            source.addContribution(dealt + (e.isDead() ? 12 : 0));
            source.recordDamage(dealt);
        }
        if (e.isDead()) {
            killEnemy(e);
        }
        return dealt;
    }

    public void killEnemy(Enemy e) {
        if (!e.isActive() || e.isDying()) {
            return;
        }
        e.beginDeath();
        kills++;
        stats.recordKill(e.getType());
        if (e.getType() == objects.EnemyType.HEAVY_CRUISER && player.getWeapon().getTier() == WeaponTier.NORMAL
                && player.getOverchargeTimer() <= 0) {
            stats.markHeavyKilledWithTier1();
        }
        if (e.isBoss()) {
            stats.recordBossKill();
            pushWarning("warn.boss.down", 4, null);
            for (int i = 0; i < 3; i++) {
                powerUps.add(new PowerUp(i == 0 ? PowerUp.Type.SHIELD : i == 1 ? PowerUp.Type.REPAIR : PowerUp.Type.RES_CHIP,
                        e.getX() + (i - 1) * 60, e.getY()));
            }
        }
        score += e.getType().getScore();
        player.addUltCharge(Math.max(3, e.getType().getScore() / 40.0));
        addEffect(new Explosion(e.getX(), e.getY(), e.getType().getSize() * 1.25));
        sfx(SoundIds.EXPLOSION);
        addShake(e.getType().getSize() >= 100 ? 10 : 3);
        PowerUp drop = loot.rollDrop(e, difficulty, player, rng);
        if (drop != null) {
            powerUps.add(drop);
        }
        powerUps.addAll(loot.rollResources(e, difficulty, wave, rng));
    }

    /** @return true bila pemain benar-benar menerima damage. */
    public boolean damagePlayer(int amount) {
        if (fleetCombat != null && !player.isInvulnerable()) {
            amount = fleetCombat.absorbForPlayer(amount);
        }
        int taken = player.takeDamage(amount);
        stats.addDamageTaken(taken);
        return taken > 0;
    }

    public void explodeBomb(Bullet bomb) {
        double r = bomb.getBlastRadius();
        addEffect(new Explosion(bomb.getX(), bomb.getY(), r * 1.5));
        addEffect(new ShockRing(bomb.getX(), bomb.getY(), r, 0.35, new Color(255, 150, 70), true));
        sfx(SoundIds.EXPLOSION);
        addShake(5);
        if (!player.isDead() && player.distanceTo(bomb.getX(), bomb.getY()) <= r + player.getRadius()) {
            damagePlayer(bomb.getDamage());
        }
        if (fleetCombat != null) {
            fleetCombat.bombBlast(bomb.getX(), bomb.getY(), r, bomb.getDamage());
        }
    }

    public void collectPowerUp(PowerUp p) {
        if (!p.isActive()) {
            return;
        }
        p.destroy();
        if (p.getType().isResource()) {
            resources.add(p.getType().toResource(), p.getAmount());
            stats.addResources(p.getAmount());
            sfx(SoundIds.ITEM_PICKUP);
            toast("+" + p.getAmount() + " " + utils.LanguageManager.t(p.getType().toResource().nameKey()).toUpperCase(),
                    p.getType().toResource());
            return;
        }
        switch (p.getType()) {
            case REPAIR -> player.heal(35);
            case SHIELD -> player.addShield(25);
            case ENERGY -> player.addUltCharge(25);
            case WEAPON_UP -> {
                if (player.getWeapon().getTier() != WeaponTier.PLASMA) {
                    player.getWeapon().setTier(player.getWeapon().getTier().next());
                    sfx(SoundIds.WEAPON_UPGRADE);
                    toast("WEAPON UPGRADE: " + player.getWeapon().getTier().getLabel().toUpperCase());
                    return;
                }
                player.addUltCharge(25);
            }
        }
        sfx(SoundIds.ITEM_PICKUP);
        toast(p.getType().getLabel().toUpperCase());
    }

    // ------------------------------------------------------------------ aksi pemain

    /** Plasma Nova: melukai semua musuh yang dapat dikenai dan menghapus peluru musuh. */
    public boolean activateUltimate() {
        if (!player.consumeUlt()) {
            return false;
        }
        sfx(SoundIds.PLAYER_ULTIMATE);
        addShake(16);
        addEffect(new ShockRing(player.getX(), player.getY(), 900, 0.9, new Color(150, 200, 255), true));
        addEffect(new ShockRing(player.getX(), player.getY(), 620, 0.6, new Color(255, 255, 255), false));
        for (Enemy e : new ArrayList<>(enemies)) {
            if (e.takeDamage(ULTIMATE_DAMAGE) > 0) {
                addEffect(new Explosion(e.getX(), e.getY(), 60, 3, 0.05));
                if (e.isDead()) {
                    killEnemy(e);
                }
            }
        }
        for (Bullet b : bullets) {
            if (b.getOwner() == Projectile.Owner.ENEMY) {
                addEffect(new Explosion(b.getX(), b.getY(), 26, 2, 0.05));
                b.destroy();
            }
        }
        return true;
    }

    private int needAmount;
    private systems.ResourceType needType;
    private fleet.FleetShip reinforceTarget;

    /** Biaya Reinforcement saat ini (kapal hancur yang akan dipanggil) untuk HUD; 0 bila tidak ada kapal hancur. */
    public int reinforceCostNow() {
        if (fleetCombat == null) {
            return 0;
        }
        fleet.FleetShip c = fleetCombat.getFleet().reinforceCandidate(resources);
        return c == null ? 0 : fleetCombat.getFleet().reinforceCost(c);
    }

    public fleet.FleetShip reinforceCandidateNow() {
        return fleetCombat == null ? null : fleetCombat.getFleet().reinforceCandidate(resources);
    }

    /** Fleet Repair / Reinforcement: tanpa cooldown; resource hanya berkurang bila efeknya benar-benar terjadi. */
    private Ability.Result useFleetAbility(Ability a) {
        if (player.isDead() || fleetCombat == null) {
            return Ability.Result.LOCKED;
        }
        if (a == Ability.FLEET_REPAIR) {
            if (!fleetCombat.anyDamaged()) {
                return Ability.Result.NOT_NEEDED;
            }
            if (!resources.spend(a.getCostType(), a.getCostAmount())) {
                return Ability.Result.NO_RESOURCE;
            }
            return Ability.Result.OK;
        }
        fleet.FleetShip target = fleetCombat.getFleet().reinforceCandidate(resources);
        if (target == null) {
            return Ability.Result.NOT_NEEDED;
        }
        int cost = fleetCombat.getFleet().reinforceCost(target);
        needType = systems.ResourceType.SCRAP_METAL;
        needAmount = cost;
        if (!resources.spend(systems.ResourceType.SCRAP_METAL, cost)) {
            return Ability.Result.NO_RESOURCE;
        }
        reinforceTarget = target;
        return Ability.Result.OK;
    }

    public Ability.Result useAbility(Ability a) {
        String name = utils.LanguageManager.t("ability." + a.name()).toUpperCase();
        Ability.Result r;
        needAmount = a.getCostAmount();
        needType = a.getCostType();
        if (a == Ability.FLEET_REPAIR || a == Ability.REINFORCEMENT) {
            r = useFleetAbility(a);
        } else {
            r = player.activate(a, resources);
        }
        switch (r) {
            case OK -> {
                switch (a) {
                    case EMERGENCY_SHIELD -> {
                        sfx(SoundIds.SHIELD);
                        toast(utils.LanguageManager.t("toast.shield.active"));
                    }
                    case WEAPON_OVERCHARGE -> {
                        sfx(SoundIds.WEAPON_UPGRADE);
                        toast(utils.LanguageManager.t("toast.overcharge.active"));
                    }
                    case FLEET_REPAIR -> {
                        fleetCombat.repairAll();
                        sfx(SoundIds.FLEET_REPAIR);
                        toast(utils.LanguageManager.t("toast.fleetrepair"));
                    }
                    case REINFORCEMENT -> {
                        fleetCombat.reinforce(reinforceTarget);
                        sfx(SoundIds.FLEET_REPAIR);
                        toast(utils.LanguageManager.t("toast.reinforce", utils.LanguageManager.t(reinforceTarget.getType().nameKey()),
                                needAmount));
                    }
                }
            }
            case LOCKED -> {
                sfx(SoundIds.UI_DENY);
                toast(utils.LanguageManager.t("toast.locked", name));
            }
            case NO_RESOURCE -> {
                sfx(SoundIds.UI_DENY);
                toast(utils.LanguageManager.t("toast.noresource.n", utils.LanguageManager.t("res." + needType.name()), needAmount));
            }
            case NOT_NEEDED -> toast(a == Ability.EMERGENCY_SHIELD ? utils.LanguageManager.t("toast.already", name)
                    : utils.LanguageManager.t("toast.notneeded", name));
        }
        return r;
    }

    // ------------------------------------------------------------------ util

    public void addShake(double amount) {
        shake = Math.min(24, Math.max(shake, amount));
    }

    private systems.ResourceType toastRes;

    /** Ikon resource yang ditampilkan di samping toast saat ini (null bila bukan toast resource). */
    public systems.ResourceType getToastResource() { return toastTimer > 0 ? toastRes : null; }

    public void toast(String text, systems.ResourceType res) {
        toast(text);
        toastRes = res;
    }

    public void toast(String text) {
        toastRes = null;
        lastToast = text;
        toastTimer = 2.0;
    }

    public void sfx(String id) {
        if (soundEnabled) {
            AudioManager.getInstance().playSfx(id);
        }
    }

    public void setSoundEnabled(boolean enabled) {
        this.soundEnabled = enabled;
    }

    public void setStats(game.SessionStats s) {
        if (s != null) {
            this.stats = s;
        }
    }

    public game.SessionStats getStats() { return stats; }

    /** Musuh di arena yang AKTIF atau sedang animasi mati (belum benar-benar dihapus). */
    public int getArenaEnemyCount() {
        int n = 0;
        for (Enemy e : enemies) {
            if (e.isActive()) {
                n++;
            }
        }
        return n;
    }

    /** Musuh yang sudah dijadwalkan muncul pada frame berikutnya (antrean spawn). */
    public int getPendingSpawnCount() {
        return spawnQueue.size();
    }

    public int getLiveEnemyCount() {
        int n = 0;
        for (Enemy e : enemies) {
            if (e.isActive()) {
                n++;
            }
        }
        return n + spawnQueue.size();
    }

    public Player getPlayer() { return player; }
    public Random getRng() { return rng; }
    public Difficulty getDifficulty() { return difficulty; }
    public int getWave() { return wave; }
    public ResourceManager getResources() { return resources; }
    public List<Enemy> getEnemies() { return enemies; }
    public List<Bullet> getBullets() { return bullets; }
    public List<PowerUp> getPowerUps() { return powerUps; }
    public List<GameObject> getEffects() { return effects; }
    public long getScore() { return score; }
    public int getKills() { return kills; }
    public double getShake() { return shake; }
    public double getDamageFlash() { return damageFlash; }
    public double getTime() { return time; }
    public String getToast() { return toastTimer > 0 ? lastToast : ""; }
    public double getToastTimer() { return toastTimer; }
}

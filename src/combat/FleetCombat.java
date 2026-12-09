package combat;

import fleet.FleetCommand;
import fleet.FleetManager;
import fleet.FleetShip;
import fleet.ShipType;
import fleet.WeaponProfile;
import objects.Bullet;
import objects.Enemy;
import objects.Explosion;
import objects.GameObject;
import objects.Player;
import utils.AssetLoader;
import utils.AssetLoader.Category;
import utils.SoundIds;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Armada pendukung di dalam pertempuran. Data kapal (HP, level, posisi formasi) tetap milik
 * {@link FleetManager}; kelas ini hanya menyalakan kapal aktif sebagai agen yang mengikuti slot formasi,
 * menembak sesuai perintah + prioritas target, menerima damage, dan menjalankan kemampuan khusus.
 * Perubahan HP langsung tertulis ke FleetShip sehingga bertahan antar-wave.
 */
public class FleetCombat {

    public static final int CELL_W = 74;
    public static final int CELL_H = 62;
    public static final double GUARDIAN_ABSORB = 0.35;
    public static final double REPAIR_ABILITY_FRACTION = 0.35;
    public static final double REINFORCE_FRACTION = 0.40;

    /** Satu kapal armada di arena. */
    public static final class Agent extends GameObject {
        private final FleetShip ship;
        private double fireTimer;
        private double hitFlash;
        private double invul;
        private int focusShots;
        private boolean wasAlive;
        private double muzzle;   // kilatan moncong singkat saat menembak (umpan balik visual)

        Agent(FleetShip ship, double x, double y) {
            super(x, y, 52, 52);
            this.ship = ship;
            this.radius = 22;
            this.wasAlive = true;
        }

        public FleetShip getShip() { return ship; }

        @Override
        public void update(double dt) {
            hitFlash = Math.max(0, hitFlash - dt);
            invul = Math.max(0, invul - dt);
            fireTimer = Math.max(0, fireTimer - dt);
            muzzle = Math.max(0, muzzle - dt);
        }

        @Override
        public void render(Graphics2D g) {
            if (!ship.isAlive()) {
                return;
            }
            BufferedImage img = AssetLoader.getFit(Category.FLEET, ship.getType().getSprite(), 52, 52);
            if (img != null) {
                g.drawImage(img, (int) x - img.getWidth() / 2, (int) y - img.getHeight() / 2, null);
            } else {
                g.setColor(new Color(120, 255, 200));
                g.fillOval((int) x - 14, (int) y - 14, 28, 28);
            }
            if (muzzle > 0) {
                Color mc = ship.getWeapon().projectile().getGlow();
                g.setColor(new Color(mc.getRed(), mc.getGreen(), mc.getBlue(), (int) (200 * muzzle / 0.10)));
                g.fillOval((int) x - 7, (int) y - 34, 14, 14);
            }
            if (hitFlash > 0) {
                g.setColor(new Color(255, 255, 255, (int) (140 * hitFlash / 0.12)));
                g.fillOval((int) x - 20, (int) y - 20, 40, 40);
            }
            int bw = 38;
            g.setColor(new Color(0, 0, 0, 150));
            g.fillRect((int) x - bw / 2, (int) y + 28, bw, 4);
            g.setColor(ship.isCritical() ? new Color(255, 95, 115) : new Color(105, 235, 175));
            g.fillRect((int) x - bw / 2, (int) y + 28, (int) (bw * ship.hpFraction()), 4);
        }
    }

    private final BattleWorld world;
    private final FleetManager fleet;
    private final List<Agent> agents = new ArrayList<>();
    private final List<FleetBomb> bombs = new ArrayList<>();

    public FleetCombat(BattleWorld world, FleetManager fleet) {
        this.world = world;
        this.fleet = fleet;
        Player p = world.getPlayer();
        fleet.syncPlayerWeapon(p.getEffectiveTier());
        for (FleetShip s : fleet.getShips()) {
            if (s.isRecruited()) {
                double[] t = slotFor(s, p);
                agents.add(new Agent(s, t[0], t[1] + 90));
            }
        }
    }

    public List<Agent> getAgents() { return agents; }

    public FleetManager getFleet() { return fleet; }

    /** Posisi layar slot formasi efektif (sudah memperhitungkan perintah armada), dibatasi di dalam arena. */
    public double[] slotFor(FleetShip s, Player p) {
        int[] c = fleet.effectiveCell(s);
        double x = p.getX() + c[0] * CELL_W;
        double y = p.getY() + c[1] * CELL_H;
        x = Math.max(30, Math.min(utils.GameConfig.WIDTH - 30, x));
        y = Math.max(60, Math.min(utils.GameConfig.HEIGHT - 40, y));
        return new double[]{x, y};
    }

    public List<FleetBomb> getBombs() { return bombs; }

    public void update(double dt) {
        Player p = world.getPlayer();
        fleet.syncPlayerWeapon(p.getEffectiveTier());   // senjata Clone selalu = senjata pemain saat ini
        for (FleetBomb b : bombs) {
            b.update(dt);
        }
        bombs.removeIf(b -> !b.isActive());
        for (Agent a : agents) {
            FleetShip s = a.ship;
            if (!s.isAlive()) {
                if (a.wasAlive) {
                    a.wasAlive = false;
                    onDestroyed(a);
                }
                continue;
            }
            a.wasAlive = true;
            s.update(dt);
            a.update(dt);
            double[] t = slotFor(s, p);
            double k = Math.min(1, dt * 7);
            a.x += (t[0] - a.x) * k;
            a.y += (t[1] - a.y) * k;
            a.x = Math.max(20, Math.min(utils.GameConfig.WIDTH - 20, a.x));
            a.y = Math.max(40, Math.min(utils.GameConfig.HEIGHT - 20, a.y));
            if (!p.isDead()) {
                fire(a);
                special(a);
            }
        }
    }

    private Enemy pickTarget(Agent a) {
        List<Enemy> list = world.getEnemies();
        FleetCommand cmd = fleet.getCommand();
        Player p = world.getPlayer();
        return switch (cmd) {
            case ESCORT, DEFENSE -> {
                Enemy e = TargetManager.select(list, p.getX(), p.getY(), TargetManager.Priority.NEAREST);
                yield e;
            }
            case SPREAD -> TargetManager.select(list, a.x, a.y, TargetManager.Priority.NEAREST);
            default -> TargetManager.select(list, a.x, a.y, fleet.getPriority());
        };
    }

    private void fire(Agent a) {
        if (a.fireTimer > 0) {
            return;
        }
        FleetShip s = a.ship;
        Enemy target = pickTarget(a);
        double angle = target != null ? TargetManager.angleTo(a.x, a.y, target.getX(), target.getY()) : -Math.PI / 2;
        if (target == null && fleet.getCommand() == FleetCommand.DEFENSE) {
            return;
        }
        if (target == null) {
            return;
        }
        WeaponProfile wp = s.getWeapon();
        if (wp.isBomb()) {
            launchBombs(a, wp);
            return;
        }
        int n = wp.shotsFor();
        for (int i = 0; i < n; i++) {
            int dmg = wp.damageOf(i);
            if (s.getType() == ShipType.FIGHTER_WINGMAN && a.focusShots > 0) {
                dmg *= 2;   // Focus Fire
            }
            double ang = angle + (i - (n - 1) / 2.0) * Math.toRadians(wp.spreadDeg);
            double off = n > 1 ? (i - (n - 1) / 2.0) * 7 : 0;
            Bullet b = new Bullet(wp.projectile(), a.x + off, a.y - 18, ang, wp.speed, dmg).withSource(s);
            b.setArmorPierce(wp.armorPierce);
            if (s.getType() == ShipType.BOMBER_SUPPORT) {
                b.setPierce(wp.pierce);
            }
            world.getBullets().add(b);
        }
        if (s.getType() == ShipType.FIGHTER_WINGMAN && a.focusShots > 0) {
            a.focusShots--;
        }
        s.recordShots(n);
        a.muzzle = 0.10;
        world.sfx(SoundIds.FLEET_ATTACK);
        a.fireTimer = wp.interval;
    }

    /** Area Bombardment: melontarkan bom ke gerombolan musuh terpadat (satu titik per bom, tidak menumpuk). */
    private void launchBombs(Agent a, WeaponProfile wp) {
        List<double[]> points = pickBombPoints(a, wp.blastRadius, wp.shotsFor());
        if (points.isEmpty()) {
            return;
        }
        for (double[] pt : points) {
            bombs.add(new FleetBomb(this, a.ship, a.x, a.y - 10, pt[0], pt[1], BOMB_FLIGHT,
                    wp.damageOf(0), wp.blastRadius, wp.armorPierce));
        }
        a.ship.recordShots(points.size());
        a.muzzle = 0.18;
        world.sfx(SoundIds.FLEET_BOMB_LAUNCH);
        a.fireTimer = wp.interval;
    }

    public static final double BOMB_FLIGHT = 0.55;

    /**
     * Memilih titik jatuh bom: musuh yang radius ledakannya mencakup paling banyak musuh lain (boss bernilai lebih),
     * dengan prediksi gerak selama waktu terbang. Bom berikutnya menghindari area yang sudah dibidik.
     */
    List<double[]> pickBombPoints(Agent a, double radius, int count) {
        List<Enemy> list = new ArrayList<>();
        for (Enemy e : world.getEnemies()) {
            if (e.isTargetable()) {
                list.add(e);
            }
        }
        List<double[]> out = new ArrayList<>();
        for (int k = 0; k < count && !list.isEmpty(); k++) {
            Enemy best = null;
            double bestScore = -1;
            for (Enemy c : list) {
                double cx = c.getX() + c.getVx() * BOMB_FLIGHT;
                double cy = c.getY() + c.getVy() * BOMB_FLIGHT;
                double score = 0;
                for (Enemy o : list) {
                    double ox = o.getX() + o.getVx() * BOMB_FLIGHT;
                    double oy = o.getY() + o.getVy() * BOMB_FLIGHT;
                    if (Math.hypot(ox - cx, oy - cy) <= radius + o.getRadius()) {
                        score += o.isBoss() ? 3 : 1;
                    }
                }
                score -= 0.0005 * Math.hypot(c.getX() - a.x, c.getY() - a.y);   // seri: pilih yang lebih dekat
                if (score > bestScore) {
                    bestScore = score;
                    best = c;
                }
            }
            double tx = best.getX() + best.getVx() * BOMB_FLIGHT;
            double ty = Math.max(20, Math.min(utils.GameConfig.HEIGHT - 20, best.getY() + best.getVy() * BOMB_FLIGHT));
            tx = Math.max(20, Math.min(utils.GameConfig.WIDTH - 20, tx));
            out.add(new double[]{tx, ty});
            final double fx = tx;
            final double fy = ty;
            list.removeIf(o -> Math.hypot(o.getX() - fx, o.getY() - fy) <= radius * 0.6);
        }
        return out;
    }

    /**
     * Ledakan bom: SEMUA musuh yang tubuhnya menyentuh lingkaran ledakan terkena; damage penuh di pusat
     * dan turun linear sampai 70% di tepi. Di luar radius tidak ada damage sama sekali.
     * @return jumlah musuh yang terkena
     */
    public int detonate(FleetShip source, double bx, double by, double radius, int damage, double armorPierce) {
        int hit = 0;
        for (Enemy e : new ArrayList<>(world.getEnemies())) {
            if (!e.isTargetable()) {
                continue;
            }
            double d = Math.hypot(e.getX() - bx, e.getY() - by);
            if (d > radius + e.getRadius()) {
                continue;
            }
            double frac = Math.min(1, d / Math.max(1, radius));
            int dmg = Math.max(1, (int) Math.round(damage * (1.0 - 0.30 * frac)));
            if (world.blastEnemy(e, dmg, armorPierce, source) > 0) {
                hit++;
            }
        }
        world.addEffect(new Explosion(bx, by, radius * 1.3));
        world.addEffect(new objects.ShockRing(bx, by, radius, 0.40, new Color(255, 170, 70), true));
        world.addEffect(new objects.ShockRing(bx, by, radius * 0.6, 0.28, new Color(255, 245, 190), false));
        world.addShake(2.5);
        world.sfx(SoundIds.FLEET_BOMB_BLAST);
        return hit;
    }

    private void special(Agent a) {
        FleetShip s = a.ship;
        if (s.getAbilityCooldown() > 0) {
            return;
        }
        switch (s.getType()) {
            case FIGHTER_WINGMAN -> {
                if (!world.getEnemies().isEmpty()) {
                    a.focusShots = 5 + (int) Math.round(s.getSpecialPower());
                    s.startAbilityCooldown();
                }
            }
            default -> {
            }
        }
    }

    private void onDestroyed(Agent a) {
        world.addEffect(new Explosion(a.x, a.y, 90));
        world.sfx(SoundIds.EXPLOSION);
        world.getStats().addFleetLost();
        world.pushWarning("warn.fleet.destroyed", 2, a.ship.getType().nameKey());
        world.pushWarning("warn.reinforce", 1, null);
    }

    // ------------------------------------------------------------------ damage

    /** Menyerap sebagian damage yang ditujukan ke pemain bila Guardian hidup. @return sisa damage untuk pemain. */
    public int absorbForPlayer(int amount) {
        for (Agent a : agents) {
            if (a.ship.getType() == ShipType.GUARDIAN_SHIP && a.ship.isAlive() && amount > 1) {
                int share = (int) Math.round(amount * Math.min(0.80, GUARDIAN_ABSORB * a.ship.getSpecialPower() + a.ship.getWeapon().absorbBonus));
                if (share > 0) {
                    a.ship.takeDamage(share);
                    a.ship.addContribution(share * 1.5);   // melindungi pemain dihitung sebagai kontribusi
                    a.hitFlash = 0.12;
                    return amount - share;
                }
            }
        }
        return amount;
    }

    public boolean hurt(Agent a, int dmg) {
        if (!a.ship.isAlive() || a.invul > 0) {
            return false;
        }
        int d = a.ship.takeDamage(dmg);
        a.hitFlash = 0.12;
        a.invul = 0.15;
        world.getStats().addFleetDamageTaken(d);
        return d > 0;
    }

    /**
     * Peluru musuh mengenai kapal armada: tiap peluru hanya boleh melukai SATU kali (peluru dihancurkan; bom meledak
     * lewat jalur ledakan). Kapal yang sedang kebal singkat (invul setelah terkena) atau sudah hancur dilewati peluru.
     * @return true bila peluru terpakai
     */
    public boolean enemyBulletHit(objects.Bullet b) {
        for (Agent a : agents) {
            if (!a.ship.isAlive() || !a.overlaps(b)) {
                continue;
            }
            if (b.isBomb()) {
                b.detonateNow();
                if (b.consumeDetonation()) {
                    world.explodeBomb(b);
                }
                return true;
            }
            if (a.invul > 0) {
                continue;
            }
            b.destroy();
            hurt(a, b.getDamage());
            return true;
        }
        return false;
    }

    public void bombBlast(double bx, double by, double r, int dmg) {
        for (Agent a : agents) {
            if (a.ship.isAlive() && a.distanceTo(bx, by) <= r + a.radius) {
                hurt(a, dmg);
            }
        }
    }

    // ------------------------------------------------------------------ kemampuan pemain

    public boolean anyDamaged() {
        for (Agent a : agents) {
            if (a.ship.isAlive() && a.ship.hpFraction() < 1) {
                return true;
            }
        }
        return false;
    }

    public boolean anyDestroyed() {
        for (Agent a : agents) {
            if (a.ship.isRecruited() && !a.ship.isAlive()) {
                return true;
            }
        }
        return false;
    }

    /** Fleet Repair (tombol 2): memulihkan semua kapal yang hidup. @return jumlah kapal terbantu. */
    public int repairAll() {
        int n = 0;
        for (Agent a : agents) {
            if (a.ship.isAlive() && a.ship.hpFraction() < 1) {
                boolean wasCritical = a.ship.isCritical();
                a.ship.heal(REPAIR_ABILITY_FRACTION);
                world.getStats().addFleetRepaired();
                if (wasCritical && !a.ship.isCritical()) {
                    world.getStats().markFleetRescue();
                }
                world.addEffect(new objects.ShockRing(a.x, a.y, 60, 0.4, new Color(105, 235, 175), false));
                n++;
            }
        }
        return n;
    }

    /** Memanggil kembali kapal tertentu (sudah dibayar oleh pemanggil). Level dan EXP kapal TIDAK berubah. */
    public boolean reinforce(FleetShip ship) {
        for (Agent a : agents) {
            if (a.ship == ship && ship.isRecruited() && !ship.isAlive()) {
                ship.heal(REINFORCE_FRACTION);
                a.wasAlive = true;
                Player p = world.getPlayer();
                a.setPosition(p.getX(), p.getY() + 120);
                world.addEffect(new objects.ShockRing(a.x, a.y, 100, 0.5, new Color(120, 230, 255), true));
                return true;
            }
        }
        return false;
    }

    public void render(Graphics2D g) {
        for (Agent a : agents) {
            a.render(g);
        }
        for (FleetBomb b : bombs) {
            b.render(g);
        }
    }
}

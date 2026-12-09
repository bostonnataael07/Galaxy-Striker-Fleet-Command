import combat.*; import game.*; import objects.*; import systems.*;
import java.util.*;

public class Sim {
    static Bullet worstThreat(BattleWorld w) {
        Player p = w.getPlayer(); Bullet best = null; double bd = 1e9;
        for (Bullet b : w.getBullets()) {
            if (b.getOwner() != Projectile.Owner.ENEMY) continue;
            double dy = p.getY() - b.getY();
            if (dy < -30 || dy > 220) continue;
            double d = Math.abs(b.getX() - p.getX());
            if (d < 55 && dy < bd) { bd = dy; best = b; }
        }
        return best;
    }
    public static void main(String[] a) {
        Difficulty diff = Difficulty.valueOf(a.length > 0 ? a[0] : "EASY");
        double skill = a.length > 1 ? Double.parseDouble(a[1]) : 1.0;   // 1 = bot teliti, 0.5 = ceroboh
        GameSession s = new GameSession("Bot", diff);
        Random rng = new Random(42);
        for (int wave = 1; wave <= 15; wave++) {
            while (s.getCurrentWave() < wave) s.advanceWave();
            boolean recruit = a.length > 2 && a[2].equals("recruit");
            if (recruit) for (fleet.ShipType t : fleet.ShipType.values()) if (s.getFleet().isUnlocked(t)) s.getFleet().recruit(t, s.getResources());
            // Revisi final: armada kini bisa terkena peluru musuh. Opsi "repair": pemain memperbaiki kapal antar-wave
            // (Fleet Command, memakai Scrap + Repair Module) seperti pemain nyata; tanpa opsi ini bot tidak pernah memperbaiki.
            if (a.length > 3 && a[3].equals("repair")) {
                for (fleet.FleetShip fs : s.getFleet().getShips()) {
                    while (fs.isRecruited() && s.getFleet().needsRepair(fs) && s.getFleet().repair(fs, s.getResources())) { }
                }
            }
            StageManager st = new StageManager(s, rng);
            BattleWorld w = st.getWorld(); w.setSoundEnabled(false);
            Player p = w.getPlayer();
            double dt = 1.0 / 60; int steps = 0; int hitsTaken = 0; double lastHp = p.getHp();
            int maxEnemies = 0, maxBullets = 0;
            while (steps < 60 * 300 && st.getStatus() != StageManager.Status.CLEARED && st.getStatus() != StageManager.Status.FAILED && st.getStatus() != StageManager.Status.VICTORY) {
                // --- bot
                double ix = 0, iy = 0;
                Enemy tgt = TargetManager.select(w.getEnemies(), p.getX(), p.getY(), TargetManager.Priority.NEAREST);
                PowerUp pu = null; double pd = 1e9;
                for (PowerUp u : w.getPowerUps()) { double d = u.distanceTo(p.getX(), p.getY()); if (d < pd) { pd = d; pu = u; } }
                if (pu != null && pd < 320) { ix = Math.signum(pu.getX() - p.getX()); iy = Math.signum(pu.getY() - p.getY()) * 0.6; }
                else if (tgt != null) { double dx = tgt.getX() - p.getX(); ix = Math.abs(dx) > 12 ? Math.signum(dx) : 0; iy = p.getY() < 560 ? 0.6 : (p.getY() > 620 ? -0.4 : 0); }
                Bullet th = worstThreat(w);
                if (th != null && rng.nextDouble() < skill) { ix = th.getX() < p.getX() ? 1 : -1; if (p.getX() < 120) ix = 1; if (p.getX() > 1160) ix = -1; }
                p.setMoveInput(ix, iy); p.setFiring(true);
                if (p.isUltReady() && w.getEnemies().size() >= 3) w.activateUltimate();
                if (p.getHp() < 45) w.useAbility(Ability.EMERGENCY_SHIELD);
                if (w.getEnemies().size() >= 4) w.useAbility(Ability.WEAPON_OVERCHARGE);
                st.update(dt); steps++;
                if (p.getHp() < lastHp - 0.5) hitsTaken++; lastHp = p.getHp();
                maxEnemies = Math.max(maxEnemies, w.getEnemies().size()); maxBullets = Math.max(maxBullets, w.getBullets().size());
            }
            System.out.printf("wave %d: %-8s %5.1fs  kills=%d/%d lives=%d tier=%s hits=%d maxE=%d maxB=%d score=%d%n", wave, st.getStatus(), steps * dt,
                w.getKills(), st.getWaves().getTotalEnemies(), s.getLives(), s.getWeaponTier(), hitsTaken, maxEnemies, maxBullets, s.getScore());
            System.out.println("   fleet: " + s.getFleet().countRecruited() + " kapal, levels=" + s.getFleet().getShips().stream().filter(fleet.FleetShip::isRecruited).map(f -> f.getType().name().charAt(0) + "" + f.getLevel()).collect(java.util.stream.Collectors.joining(",")) + " scrap=" + s.getResources().get(ResourceType.SCRAP_METAL));
            if (st.getStatus() == StageManager.Status.FAILED) { System.out.println("  -> GAME OVER di wave " + wave); break; }
            if (st.getStatus() != StageManager.Status.CLEARED && st.getStatus() != StageManager.Status.VICTORY) { System.out.println("  -> TIDAK SELESAI (stall?)"); for (Enemy e : w.getEnemies()) System.out.println("   sisa: "+e.getType()+" x="+(int)e.getX()+" y="+(int)e.getY()+" hp="+e.getHp()+"/"+e.getMaxHp()+" state="+e.getBehaviorState()+" tgt="+e.isTargetable()+" age="+(int)e.getAge()+" playerX="+(int)p.getX()+" unspawned="+st.getUnspawnedCount()); break; }
        }
    }
}

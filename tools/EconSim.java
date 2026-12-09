import combat.*; import fleet.*; import game.*; import objects.*; import systems.*; import java.util.*;

/** Simulasi ekonomi Fase 5: pemasukan (reward + loot Monte-Carlo dari jadwal wave nyata) vs pengeluaran kebijakan pemain. */
public class EconSim {
    static final double PICKUP = 0.85;

    static Map<ResourceType,Integer> loot(int wave, Difficulty d, Random rng) {
        Map<ResourceType,Integer> m = new EnumMap<>(ResourceType.class);
        LootManager lm = new LootManager();
        for (WaveManager.SpawnEvent ev : WaveManager.build(wave)) {
            Enemy e = Enemy.create(ev.getType(), ev.getX(), 100, d, wave);
            for (PowerUp p : lm.rollResources(e, d, wave, rng))
                if (rng.nextDouble() < PICKUP) m.merge(p.getType().toResource(), p.getAmount(), Integer::sum);
        }
        return m;
    }

    static int sc, rep, up, tr, rec, rein, unmet;

    static void run(String name, Difficulty d, String policy, long seed) {
        Random rng = new Random(seed);
        ResourceManager res = ResourceManager.startingFor(d);
        FleetManager fm = new FleetManager(); fm.setPersistence(false);
        sc = rep = up = tr = rec = rein = unmet = 0;
        System.out.printf("%n== %s / %s%n", name, d);
        System.out.println("wave |   SM   EC  RM  WC | ships avgLv avgWpn | wave: upg trn rec rep rein unmet");
        for (int wave = 1; wave <= 14; wave++) {
            int u0=up,t0=tr,r0=rec,p0=rep,n0=rein,m0=unmet;
            // pemasukan
            for (var en : StageManager.rewardFor(wave).entrySet()) res.add(en.getKey(), en.getValue());
            if (!policy.equals("DAMAGED") && !policy.equals("BOSS")) { res.add(ResourceType.ENERGY_CORE, StageManager.FLAWLESS_ENERGY); res.add(ResourceType.REPAIR_MODULE, StageManager.FLAWLESS_REPAIR); }
            for (var en : loot(wave, d, rng).entrySet()) res.add(en.getKey(), en.getValue());
            fm.setClearedWave(wave);
            // pemakaian skill (Emergency Shield 1 EC tiap wave, Overcharge 1 WC tiap 2 wave) dari wave 3
            if (wave >= 3) { if (res.canAfford(ResourceType.ENERGY_CORE,1)) res.spend(ResourceType.ENERGY_CORE,1); if (wave%2==0 && res.canAfford(ResourceType.WEAPON_CHIP,1) && !policy.equals("UPGRADER")) res.spend(ResourceType.WEAPON_CHIP,1); }
            // EXP kontribusi
            for (FleetShip s : fm.getShips()) if (s.isRecruited()) s.addContribution(60 + 14 * wave);
            fm.awardWaveExp(wave, true);
            // kerusakan
            if (policy.equals("DAMAGED") || policy.equals("BOSS")) {
                for (FleetShip s : fm.getShips()) if (s.isRecruited()) s.takeDamage((int)(s.getMaxHp()*0.5) + s.getArmor());
                if (wave % 3 == 0) for (FleetShip s : fm.getShips()) if (s.isRecruited() && s.getType()!=ShipType.FIGHTER_WINGMAN) { s.takeDamage(10000); break; }
            }
            if (policy.equals("BOSS") && wave == 10) for (FleetShip s : fm.getShips()) if (s.isRecruited()) s.takeDamage(10000);
            // kebijakan pembelian
            boolean solo = policy.equals("SOLO");
            for (ShipType t : ShipType.values()) {
                if (solo) break;
                FleetShip s = fm.get(t);
                if (!s.isRecruited() && fm.isUnlocked(t)) { if (fm.recruit(t,res)) rec++; }
            }
            for (FleetShip s : fm.getShips()) {
                if (!s.isRecruited()) continue;
                if (s.getHp() < s.getMaxHp() && !policy.equals("UPGRADER")) {
                    if (s.isAlive()) { if (fm.repair(s,res)) rep++; else unmet++; }
                    else { int c = fm.reinforceCost(s); if (res.canAfford(ResourceType.SCRAP_METAL,c)) { res.spend(ResourceType.SCRAP_METAL,c); s.heal(0.4); rein++; } else unmet++; }
                }
            }
            // upgrade senjata (round robin: kapal dengan level senjata terendah dulu), lalu latihan
            for (int pass = 0; pass < 6; pass++) {
                FleetShip best = null;
                for (FleetShip s : fm.getShips()) if (s.isRecruited() && fm.weaponUpgradeStatus(s,res)==FleetManager.UpgradeStatus.OK && (best==null || s.getWeaponLevel()<best.getWeaponLevel())) best = s;
                if (best == null) break;
                fm.upgradeWeapon(best,res); up++;
            }
            for (FleetShip s : fm.getShips()) {
                if (!s.isRecruited()) continue;
                // latihan hanya bila level kapal menghambat upgrade senjata dan masih ada sisa WC cadangan
                boolean blocked = fm.weaponUpgradeStatus(s,res)==FleetManager.UpgradeStatus.SHIP_LEVEL_REQUIRED;
                if (blocked && res.get(ResourceType.WEAPON_CHIP) >= 2 && fm.train(s,res)) tr++;
            }
            int n=0; double lv=0, wl=0;
            for (FleetShip s : fm.getShips()) if (s.isRecruited()) { n++; lv+=s.getLevel(); wl+=s.getWeaponLevel(); }
            System.out.printf("%4d | %4d %3d %3d %3d | %5d %5.1f %6.1f | %9d %3d %3d %3d %4d %5d%n", wave,
                res.get(ResourceType.SCRAP_METAL),res.get(ResourceType.ENERGY_CORE),res.get(ResourceType.REPAIR_MODULE),res.get(ResourceType.WEAPON_CHIP),
                n, lv/n, wl/n, up-u0,tr-t0,rec-r0,rep-p0,rein-n0,unmet-m0);
        }
        System.out.printf("TOTAL upgrade=%d latih=%d rekrut=%d repair=%d reinforce=%d unmet=%d%n", up,tr,rec,rep,rein,unmet);
    }
    public static void main(String[] a) {
        for (Difficulty d : new Difficulty[]{Difficulty.EASY, Difficulty.HARD})
            for (String p : new String[]{"SOLO","NORMAL","DAMAGED","UPGRADER","BOSS"}) run(p, d, p, 7);
    }
}

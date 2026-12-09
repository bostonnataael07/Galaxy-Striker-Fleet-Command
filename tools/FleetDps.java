package fleet;
import combat.WeaponTier;
/** Tabel DPS armada per level kapal x level senjata (satu target, tanpa armor; Squadron per bom; Clone per tier pemain). */
public class FleetDps {
    public static void main(String[] a) {
        System.out.println("tipe            shipLv wpnLv  dmg  shots  interval  DPS(1 target)  HP   extra");
        for (ShipType t : ShipType.values()) {
            for (int[] lw : new int[][]{{1,1},{3,3},{5,5}}) {
                FleetShip s = FleetShip.create(t); s.setRecruited(true); s.setLevel(lw[0]);
                for (int i = 1; i < lw[1]; i++) s.upgradeWeaponLevel();
                WeaponTier tier = t == ShipType.CLONE_SHIP ? (lw[0]==1?WeaponTier.NORMAL:lw[0]==3?WeaponTier.TRIPLE:WeaponTier.PLASMA) : WeaponTier.NORMAL;
                s.syncPlayerWeapon(tier);
                WeaponProfile w = s.getWeapon();
                if (t == ShipType.CLONE_SHIP) s.syncPlayerWeapon(tier);
                String extra = "";
                extra = "radius=" + (int) w.blastRadius;
                System.out.printf("%-15s %5d %5d %4d %5d %9.2f %12.1f %5d  %s%n", t, lw[0], lw[1], w.damage, w.shotsFor(), w.interval, w.dps(), s.getMaxHp(), extra);
            }
        }
    }
}

package fleet;

/** Guardian Ship: tank berarmor tinggi; Shield Link menyerap sebagian damage pemain. */
public class GuardianShip extends FleetShip {
    public GuardianShip() { super(ShipType.GUARDIAN_SHIP); }
    @Override public double getSpecialCooldown() { return 18; }
}

package fleet;

/** Clone Ship: menyalin tier senjata pemain; Mirror Fire. */
public class CloneShip extends FleetShip {
    public CloneShip() { super(ShipType.CLONE_SHIP); }
    @Override public double getSpecialCooldown() { return 20; }
}

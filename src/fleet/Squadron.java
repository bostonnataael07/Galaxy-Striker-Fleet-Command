package fleet;

/** Squadron Support: skuadron kecil; Repair Pulse memulihkan kapal di sekitarnya. */
public class Squadron extends FleetShip {
    public Squadron() { super(ShipType.SQUADRON_SUPPORT); }
    @Override public double getSpecialCooldown() { return 25; }
}

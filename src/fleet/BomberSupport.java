package fleet;

/** Bomber Support: damage area besar tetapi lambat; Carpet Bomb. */
public class BomberSupport extends FleetShip {
    public BomberSupport() { super(ShipType.BOMBER_SUPPORT); }
    @Override public double getSpecialCooldown() { return 15; }
}

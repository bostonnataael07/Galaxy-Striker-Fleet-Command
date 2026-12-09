package fleet;

/** Fighter Wingman: penyerang cepat; Focus Fire menambah damage pada target pemain. */
public class Wingman extends FleetShip {
    public Wingman() { super(ShipType.FIGHTER_WINGMAN); }
    @Override public double getSpecialCooldown() { return 10; }
}

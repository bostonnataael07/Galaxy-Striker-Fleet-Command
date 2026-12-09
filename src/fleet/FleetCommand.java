package fleet;

/** Perintah umum armada. Menggeser posisi efektif kapal dan menentukan perilaku di pertempuran. */
public enum FleetCommand {
    ATTACK(0, -1, 1.0),    // maju satu baris ke depan
    DEFENSE(0, 1, 1.0),    // mundur satu baris, merapat ke pemain
    ESCORT(0, 0, 0.6),     // merapat ketat ke pesawat utama
    SPREAD(0, 0, 1.6);     // menyebar lebar

    private final int shiftX;
    private final int shiftY;
    private final double spacing;

    FleetCommand(int shiftX, int shiftY, double spacing) {
        this.shiftX = shiftX;
        this.shiftY = shiftY;
        this.spacing = spacing;
    }

    public int getShiftX() { return shiftX; }
    public int getShiftY() { return shiftY; }
    public double getSpacing() { return spacing; }
    public String labelKey() { return "fleet.cmd." + name(); }
    public String descKey() { return "fleet.cmd." + name() + ".desc"; }
}

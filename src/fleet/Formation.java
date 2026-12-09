package fleet;

/** Formasi armada. CUSTOM = posisi yang diatur sendiri oleh pemain lewat drag and drop. */
public enum Formation {
    OFFENSIVE, DEFENSIVE, BALANCED, CUSTOM;

    public String labelKey() { return "fleet.formation." + name(); }
    public String descKey() { return "fleet.formation." + name() + ".desc"; }
}

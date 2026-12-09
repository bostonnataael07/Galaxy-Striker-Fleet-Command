package combat;

import systems.ResourceType;

import java.awt.event.KeyEvent;

/**
 * Kemampuan aktif pemain (tombol 1-4). TIDAK ADA cooldown waktu: pembatasnya hanya biaya resource dan
 * syarat aktivasi (mis. kapal rusak untuk Fleet Repair, kapal hancur untuk Reinforcement, bubble belum aktif
 * untuk Emergency Shield). Biaya Reinforcement dihitung per kapal (level dan jenis), lihat FleetCombat.
 */
public enum Ability {

    EMERGENCY_SHIELD("Emergency Shield", KeyEvent.VK_1, "1", 6.0, ResourceType.ENERGY_CORE, 1, true),
    FLEET_REPAIR("Fleet Repair", KeyEvent.VK_2, "2", 0.0, ResourceType.REPAIR_MODULE, 1, true),
    WEAPON_OVERCHARGE("Weapon Overcharge", KeyEvent.VK_3, "3", 8.0, ResourceType.WEAPON_CHIP, 1, true),
    REINFORCEMENT("Reinforcement", KeyEvent.VK_4, "4", 0.0, ResourceType.SCRAP_METAL, 40, true);

    private final String label;
    private final int keyCode;
    private final String keyLabel;
    private final double duration;
    private final ResourceType costType;
    private final int costAmount;
    private final boolean implemented;

    Ability(String label, int keyCode, String keyLabel, double duration,
            ResourceType costType, int costAmount, boolean implemented) {
        this.label = label;
        this.keyCode = keyCode;
        this.keyLabel = keyLabel;
        this.duration = duration;
        this.costType = costType;
        this.costAmount = costAmount;
        this.implemented = implemented;
    }

    public String getLabel() { return label; }
    public int getKeyCode() { return keyCode; }
    public String getKeyLabel() { return keyLabel; }
    public double getDuration() { return duration; }
    public ResourceType getCostType() { return costType; }
    public int getCostAmount() { return costAmount; }
    public boolean isImplemented() { return implemented; }

    public static Ability fromKey(int keyCode) {
        for (Ability a : values()) {
            if (a.keyCode == keyCode) {
                return a;
            }
        }
        return null;
    }

    /** Hasil percobaan mengaktifkan kemampuan. */
    public enum Result { OK, LOCKED, NO_RESOURCE, NOT_NEEDED }
}

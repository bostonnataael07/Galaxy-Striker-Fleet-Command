package systems;

/** Empat resource utama game. */
public enum ResourceType {

    SCRAP_METAL("Scrap Metal", "SM", "icon_r1c01"),
    ENERGY_CORE("Energy Core", "EC", "icon_r5c05"),
    REPAIR_MODULE("Repair Module", "RM", "icon_r5c02"),
    WEAPON_CHIP("Weapon Chip", "WC", "icon_r5c01");

    private final String displayName;
    private final String shortCode;
    private final String iconName;

    ResourceType(String displayName, String shortCode, String iconName) {
        this.displayName = displayName;
        this.shortCode = shortCode;
        this.iconName = iconName;
    }

    /** Nama berkas ikon asli (kategori ITEMS di AssetLoader). */
    public String getIconName() { return iconName; }

    /** Kunci bahasa nama resource (res.NAME). */
    public String nameKey() { return "res." + name(); }

    public String getDisplayName() { return displayName; }
    public String getShortCode() { return shortCode; }
}

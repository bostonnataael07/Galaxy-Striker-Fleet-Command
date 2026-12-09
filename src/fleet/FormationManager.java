package fleet;

/**
 * Geometri formasi pada grid relatif terhadap pesawat pemain.
 * Grid: dx -3..3, dy -2..2 (dy negatif = di depan). Sel (0,0) milik pesawat pemain.
 */
public final class FormationManager {

    public static final int MAX_DX = 3;
    public static final int MAX_DY = 2;

    // urutan: Wingman, Guardian, Bomber, Clone, Squadron  -> {dx, dy}
    private static final int[][] OFFENSIVE = {{-2, -2}, {-1, 0}, {2, -2}, {0, -2}, {1, 0}};
    private static final int[][] DEFENSIVE = {{-2, 0}, {0, -1}, {2, 0}, {-1, 1}, {1, 1}};
    private static final int[][] BALANCED = {{-2, -1}, {0, -1}, {2, -1}, {-1, 1}, {1, 1}};

    private FormationManager() {
    }

    /** Slot preset untuk jenis kapal pada formasi tertentu (CUSTOM memakai BALANCED sebagai titik awal). */
    public static int[] presetSlot(Formation f, ShipType type) {
        int[][] table = switch (f) {
            case OFFENSIVE -> OFFENSIVE;
            case DEFENSIVE -> DEFENSIVE;
            default -> BALANCED;
        };
        return table[type.getIndex()].clone();
    }

    public static boolean isValidCell(int dx, int dy) {
        return Math.abs(dx) <= MAX_DX && Math.abs(dy) <= MAX_DY && !(dx == 0 && dy == 0);
    }

    private static int clamp(int v, int lim) {
        return Math.max(-lim, Math.min(lim, v));
    }

    /**
     * Posisi efektif di pertempuran = sel dasar setelah dipengaruhi perintah:
     * ATTACK maju satu baris, DEFENSE mundur satu baris, ESCORT merapat (x0.6), SPREAD melebar (x1.6).
     * Hasil selalu berada di dalam grid dan tidak menimpa sel pemain.
     */
    public static int[] effectiveCell(int dx, int dy, FleetCommand cmd) {
        int x = (int) Math.round(dx * cmd.getSpacing()) + cmd.getShiftX();
        int y = (int) Math.round(dy * (cmd == FleetCommand.SPREAD ? 1.0 : cmd.getSpacing())) + cmd.getShiftY();
        x = clamp(x, MAX_DX);
        y = clamp(y, MAX_DY);
        if (x == 0 && y == 0) {
            y = dy <= 0 ? -1 : 1;
        }
        return new int[]{x, y};
    }
}

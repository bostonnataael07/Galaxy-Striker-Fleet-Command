package combat;

import objects.Enemy;
import objects.GameObject;

import java.util.List;

/**
 * Utilitas pembidikan dan pemilihan target. Dipakai musuh (membidik pemain) dan, mulai Fase 5,
 * armada pemain (memilih target prioritas).
 */
public final class TargetManager {

    /** Prioritas target yang dapat diperintahkan pemain kepada armada. */
    public enum Priority {
        NEAREST("Nearest"), STRONGEST("Strongest"), WEAKEST("Weakest"), BOSS_FIRST("Boss First");

        private final String label;

        Priority(String label) {
            this.label = label;
        }

        public String getLabel() { return label; }
    }

    private TargetManager() {
    }

    /** Sudut (radian) dari titik A ke titik B. */
    public static double angleTo(double ax, double ay, double bx, double by) {
        return Math.atan2(by - ay, bx - ax);
    }

    /** Memilih musuh yang dapat dikenai sesuai prioritas; null bila tidak ada. */
    public static Enemy select(List<Enemy> enemies, double fromX, double fromY, Priority priority) {
        Enemy best = null;
        double bestScore = Double.NaN;
        for (Enemy e : enemies) {
            if (e == null || !e.isTargetable()) {
                continue;
            }
            double dist = e.distanceTo(fromX, fromY);
            double score = switch (priority) {
                case NEAREST -> dist;
                case STRONGEST -> -e.getHp();
                case WEAKEST -> e.getHp();
                case BOSS_FIRST -> (e.isBoss() ? -1_000_000 : 0) + dist;
            };
            if (best == null || score < bestScore) {
                best = e;
                bestScore = score;
            }
        }
        return best;
    }

    public static Enemy nearest(List<Enemy> enemies, GameObject from) {
        return select(enemies, from.getX(), from.getY(), Priority.NEAREST);
    }
}

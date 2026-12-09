package game;

import systems.ResourceType;

import java.util.ArrayList;
import java.util.List;

/** Menilai pencapaian, mencatat tanggal buka ke profil (sekali saja), dan memberi reward ke sesi. */
public final class AchievementManager {

    private AchievementManager() {
    }

    /**
     * @param session sesi aktif (boleh null untuk penilaian murni-profil)
     * @return daftar pencapaian yang BARU terbuka pada pemanggilan ini
     */
    public static List<Achievement> evaluate(PlayerProfile profile, GameSession session, long nowMillis) {
        List<Achievement> unlocked = new ArrayList<>();
        if (profile == null) {
            return unlocked;
        }
        for (Achievement a : Achievement.values()) {
            if (profile.hasAchievement(a.name()) || !a.isObtainableNow()) {
                continue;
            }
            if (a.isMet(profile, session)) {
                profile.getAchievements().put(a.name(), nowMillis);
                unlocked.add(a);
                if (session != null && a.getRewardCode() != null) {
                    ResourceType t = switch (a.getRewardCode()) {
                        case "SM" -> ResourceType.SCRAP_METAL;
                        case "EC" -> ResourceType.ENERGY_CORE;
                        case "RM" -> ResourceType.REPAIR_MODULE;
                        default -> ResourceType.WEAPON_CHIP;
                    };
                    session.getResources().add(t, a.getRewardAmount());
                }
            }
        }
        return unlocked;
    }
}

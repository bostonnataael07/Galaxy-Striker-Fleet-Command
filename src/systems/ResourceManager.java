package systems;

import game.Difficulty;

import java.util.EnumMap;
import java.util.Map;

/**
 * Dompet resource pemain. Semua pengeluaran harus lewat {@link #spend}, sehingga biaya benar-benar
 * mengurangi saldo dan tidak ada aksi gratis tanpa batas.
 */
public class ResourceManager {

    public static final int CAP = 999;

    private final Map<ResourceType, Integer> amounts = new EnumMap<>(ResourceType.class);

    public ResourceManager() {
        for (ResourceType t : ResourceType.values()) {
            amounts.put(t, 0);
        }
    }

    /** Saldo awal sesuai tingkat kesulitan. */
    public static ResourceManager startingFor(Difficulty d) {
        ResourceManager r = new ResourceManager();
        if (d == Difficulty.HARD) {
            r.add(ResourceType.SCRAP_METAL, 60);
            r.add(ResourceType.ENERGY_CORE, 4);
            r.add(ResourceType.REPAIR_MODULE, 3);
            r.add(ResourceType.WEAPON_CHIP, 3);
        } else {
            r.add(ResourceType.SCRAP_METAL, 90);
            r.add(ResourceType.ENERGY_CORE, 5);
            r.add(ResourceType.REPAIR_MODULE, 4);
            r.add(ResourceType.WEAPON_CHIP, 5);
        }
        return r;
    }

    public int get(ResourceType type) {
        return amounts.get(type);
    }

    /** @return jumlah yang benar-benar ditambahkan (dibatasi CAP). */
    public int add(ResourceType type, int amount) {
        if (amount <= 0) {
            return 0;
        }
        int before = amounts.get(type);
        int after = Math.min(CAP, before + amount);
        amounts.put(type, after);
        return after - before;
    }

    public boolean canAfford(ResourceType type, int amount) {
        return amount <= 0 || amounts.get(type) >= amount;
    }

    /** Mengurangi saldo bila cukup. @return true jika berhasil. */
    public boolean spend(ResourceType type, int amount) {
        if (amount < 0 || !canAfford(type, amount)) {
            return false;
        }
        amounts.put(type, amounts.get(type) - amount);
        return true;
    }

    public ResourceManager copy() {
        ResourceManager c = new ResourceManager();
        for (ResourceType t : ResourceType.values()) {
            c.amounts.put(t, amounts.get(t));
        }
        return c;
    }
}

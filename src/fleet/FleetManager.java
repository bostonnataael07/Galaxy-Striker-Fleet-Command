package fleet;

import combat.TargetManager;
import game.GameSession;
import systems.ResourceManager;
import systems.ResourceType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Data armada pendukung satu sesi: lima kapal (satu per jenis), formasi, perintah, dan prioritas target.
 * Preferensi (formasi/perintah/prioritas/posisi custom) disimpan di profil pemain (PlayerProfile)
 * dan dimuat kembali pada sesi berikutnya; kondisi kapal (HP, level, rekrut) hanya berlaku per sesi.
 */
public class FleetManager {

    public static final int REPAIR_SCRAP = 5;
    public static final int REPAIR_MODULES = 1;
    public static final int REVIVE_MODULES = 2;
    public static final double REPAIR_FRACTION = 0.6;

    private final List<FleetShip> ships = new ArrayList<>();
    private Formation formation = Formation.BALANCED;
    private FleetCommand command = FleetCommand.ATTACK;
    private TargetManager.Priority priority = TargetManager.Priority.NEAREST;
    private boolean persist = true;
    private int clearedWave;    // wave tertinggi yang sudah diselesaikan: menentukan rekrutmen yang terbuka

    /** Hasil pembagian EXP setelah satu wave. */
    public static final class ExpGain {
        public final FleetShip ship;
        public final int exp;
        public final int levelsGained;

        ExpGain(FleetShip ship, int exp, int levelsGained) {
            this.ship = ship;
            this.exp = exp;
            this.levelsGained = levelsGained;
        }
    }

    public static final int TRAIN_EXP = 35;
    public static final int TRAIN_CHIPS = 1;
    public static final int TRAIN_SCRAP_PER_LEVEL = 10;
    public static final int REINFORCE_BASE_SCRAP = 12;

    // ------------------------------------------------------------------ upgrade senjata
    /** Status upgrade senjata berikutnya. */
    public enum UpgradeStatus { OK, NOT_RECRUITED, MAX_LEVEL, SHIP_LEVEL_REQUIRED, NO_RESOURCE, SYNCED }

    /** Biaya naik dari level senjata {@code w} ke w+1: {scrap, energy core, weapon chip}. */
    public static int[] weaponCostAt(ShipType t, int w) {
        double mult = switch (t) {
            case FIGHTER_WINGMAN -> 1.0;
            case GUARDIAN_SHIP -> 1.1;
            case BOMBER_SUPPORT -> 1.25;
            case CLONE_SHIP -> 1.25;
            case SQUADRON_SUPPORT -> 1.3;
        };
        int scrap = (int) Math.round((20 + 22 * w) * mult);
        int ec = w >= 3 ? w - 2 : 0;
        int wc = new int[]{1, 1, 2, 2}[Math.max(1, Math.min(4, w)) - 1];
        return new int[]{scrap, ec, wc};
    }

    /** @return biaya upgrade senjata berikutnya, atau null bila sudah level senjata maksimum. */
    public int[] weaponUpgradeCost(FleetShip s) {
        return s.isWeaponMaxed() ? null : weaponCostAt(s.getType(), s.getWeaponLevel());
    }

    /** Syarat level kapal untuk naik ke level senjata berikutnya (level kapal minimal = level senjata + 1). */
    public int weaponUpgradeShipLevelNeeded(FleetShip s) { return s.getWeaponLevel() + 1; }

    public UpgradeStatus weaponUpgradeStatus(FleetShip s, ResourceManager res) {
        if (!s.isRecruited()) {
            return UpgradeStatus.NOT_RECRUITED;
        }
        if (s.isWeaponSynced()) {
            return UpgradeStatus.SYNCED;   // Clone: senjata mengikuti pemain, tidak bisa di-upgrade terpisah
        }
        if (s.isWeaponMaxed()) {
            return UpgradeStatus.MAX_LEVEL;
        }
        if (s.getLevel() < weaponUpgradeShipLevelNeeded(s)) {
            return UpgradeStatus.SHIP_LEVEL_REQUIRED;
        }
        int[] c = weaponUpgradeCost(s);
        if (res == null || !res.canAfford(ResourceType.SCRAP_METAL, c[0]) || !res.canAfford(ResourceType.ENERGY_CORE, c[1])
                || !res.canAfford(ResourceType.WEAPON_CHIP, c[2])) {
            return UpgradeStatus.NO_RESOURCE;
        }
        return UpgradeStatus.OK;
    }

    /**
     * Upgrade senjata. Tanpa cooldown: dibatasi biaya dan syarat level kapal. Resource hanya berkurang bila
     * upgrade benar-benar terjadi. Hasilnya langsung mengubah {@link WeaponProfile} yang dipakai di pertempuran.
     */
    public boolean upgradeWeapon(FleetShip s, ResourceManager res) {
        if (weaponUpgradeStatus(s, res) != UpgradeStatus.OK) {
            return false;
        }
        int[] c = weaponUpgradeCost(s);
        res.spend(ResourceType.SCRAP_METAL, c[0]);
        if (c[1] > 0) {
            res.spend(ResourceType.ENERGY_CORE, c[1]);
        }
        res.spend(ResourceType.WEAPON_CHIP, c[2]);
        s.upgradeWeaponLevel();
        notifyProgress();
        return true;
    }

    private Runnable progressListener;

    /** GameSession mendaftar di sini agar perubahan di Fleet Command Center (rekrut/latih/repair/upgrade) langsung tersimpan. */
    public void setProgressListener(Runnable r) { progressListener = r; }

    private void notifyProgress() {
        if (persist && progressListener != null) {
            progressListener.run();
        }
    }

    public FleetManager() {
        for (ShipType t : ShipType.values()) {
            ships.add(FleetShip.create(t));
        }
        FleetShip wing = get(ShipType.FIGHTER_WINGMAN);
        wing.setRecruited(true);
        placeByPreset();
    }

    private combat.WeaponTier playerTier = combat.WeaponTier.NORMAL;

    /** Level senjata pemain saat ini; Clone Ship langsung menyamakan senjatanya (berlaku seketika). */
    public void syncPlayerWeapon(combat.WeaponTier tier) {
        playerTier = tier == null ? combat.WeaponTier.NORMAL : tier;
        for (FleetShip s : ships) {
            s.syncPlayerWeapon(playerTier);
        }
    }

    public combat.WeaponTier getPlayerTier() { return playerTier; }

    /** Dipanggil saat sesi dimulai: memuat preferensi tersimpan ke armada sesi tersebut. */
    public static FleetManager loadFor(GameSession session) {
        FleetManager fm = session.getFleet();
        fm.loadPreferences();
        return fm;
    }

    // ------------------------------------------------------------------ akses

    public List<FleetShip> getShips() { return Collections.unmodifiableList(ships); }

    public FleetShip get(ShipType t) { return ships.get(t.getIndex()); }

    public Formation getFormation() { return formation; }
    public FleetCommand getCommand() { return command; }
    public TargetManager.Priority getPriority() { return priority; }

    public void setPersistence(boolean enabled) { persist = enabled; }

    public int countRecruited() { return (int) ships.stream().filter(FleetShip::isRecruited).count(); }

    public int countByStatus(FleetShip.Status s) { return (int) ships.stream().filter(x -> x.getStatus() == s).count(); }

    public List<FleetShip> activeShips() {
        List<FleetShip> r = new ArrayList<>();
        for (FleetShip s : ships) {
            if (s.isAlive()) {
                r.add(s);
            }
        }
        return r;
    }

    /** Kapal yang sedang dalam kondisi kritis (peringatan di dashboard). */
    public List<FleetShip> criticalShips() {
        List<FleetShip> r = new ArrayList<>();
        for (FleetShip s : ships) {
            if (s.isCritical()) {
                r.add(s);
            }
        }
        return r;
    }

    /** Posisi efektif kapal (setelah perintah) pada grid. */
    public int[] effectiveCell(FleetShip s) {
        return FormationManager.effectiveCell(s.getDx(), s.getDy(), command);
    }

    // ------------------------------------------------------------------ pengaturan

    public void setFormation(Formation f) {
        formation = f;
        if (f != Formation.CUSTOM) {
            placeByPreset();
        }
        savePreferences();
    }

    public void setCommand(FleetCommand c) {
        command = c;
        savePreferences();
    }

    public void setPriority(TargetManager.Priority p) {
        priority = p;
        savePreferences();
    }

    private void placeByPreset() {
        for (FleetShip s : ships) {
            int[] c = FormationManager.presetSlot(formation, s.getType());
            s.setCell(c[0], c[1]);
        }
    }

    /**
     * Memindahkan kapal ke sel baru (drag and drop). Sel harus valid; bila sel dihuni kapal lain,
     * keduanya bertukar tempat. Formasi otomatis menjadi CUSTOM. Hanya kapal yang sudah direkrut yang bisa dipindah.
     */
    public boolean moveShip(FleetShip ship, int dx, int dy) {
        if (ship == null || !ship.isRecruited() || !FormationManager.isValidCell(dx, dy)) {
            return false;
        }
        if (ship.getDx() == dx && ship.getDy() == dy) {
            return true;
        }
        FleetShip other = shipAt(dx, dy, ship);
        if (other != null) {
            other.setCell(ship.getDx(), ship.getDy());
        }
        ship.setCell(dx, dy);
        formation = Formation.CUSTOM;
        savePreferences();
        return true;
    }

    /** Kapal (recruited) pada sel tertentu selain {@code except}. */
    public FleetShip shipAt(int dx, int dy, FleetShip except) {
        for (FleetShip s : ships) {
            if (s != except && s.isRecruited() && s.getDx() == dx && s.getDy() == dy) {
                return s;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ rekrut & repair

    public int getClearedWave() { return clearedWave; }

    /** Dipanggil saat sebuah wave selesai: membuka rekrutmen sesuai milestone cerita. */
    public void setClearedWave(int wave) { clearedWave = Math.max(clearedWave, wave); }

    /** Kapal yang baru terbuka karena wave {@code wave} selesai (untuk ditampilkan sebagai berita cerita). */
    public List<ShipType> newlyUnlockedAt(int wave) {
        List<ShipType> r = new ArrayList<>();
        for (ShipType t : ShipType.values()) {
            if (t.unlockWave() > 0 && t.unlockWave() == wave) {
                r.add(t);
            }
        }
        return r;
    }

    public boolean isUnlocked(ShipType t) { return t.unlockWave() <= clearedWave; }

    public boolean canRecruit(FleetShip s, ResourceManager res) {
        return !s.isRecruited() && isUnlocked(s.getType())
                && res.canAfford(ResourceType.SCRAP_METAL, s.getType().getRecruitScrap());
    }

    // ------------------------------------------------------------------ EXP, level, pelatihan

    /**
     * Membagi EXP setelah wave berakhir. Setiap kapal yang direkrut mendapat EXP dari kontribusi tempurnya
     * (damage dilakukan + damage diserap) ditambah EXP dasar: kapal yang selamat mendapat lebih banyak.
     * Kapal yang hancur di tengah wave tetap menerima EXP dari kontribusinya dan TIDAK kehilangan level/EXP lama.
     */
    public List<ExpGain> awardWaveExp(int wave, boolean waveCleared) {
        List<ExpGain> out = new ArrayList<>();
        for (FleetShip s : ships) {
            if (!s.isRecruited()) {
                continue;
            }
            int base = waveCleared ? (s.isAlive() ? 8 + 2 * wave : 3) : 0;
            int amount = s.consumeContribution() + base;
            int lv = s.addExp(amount);
            s.resetWaveStats();
            out.add(new ExpGain(s, s.isMaxLevel() ? 0 : amount, lv));
        }
        return out;
    }

    public int trainingScrapCost(FleetShip s) { return TRAIN_SCRAP_PER_LEVEL * s.getLevel(); }

    public boolean canTrain(FleetShip s, ResourceManager res) {
        return s.isRecruited() && !s.isMaxLevel()
                && res.canAfford(ResourceType.WEAPON_CHIP, TRAIN_CHIPS)
                && res.canAfford(ResourceType.SCRAP_METAL, trainingScrapCost(s));
    }

    /** Pelatihan (upgrade kapal): menukar Weapon Chip + Scrap Metal dengan EXP tetap. Tanpa cooldown; dibatasi biaya dan level maksimum. */
    public boolean train(FleetShip s, ResourceManager res) {
        if (!canTrain(s, res)) {
            return false;
        }
        res.spend(ResourceType.WEAPON_CHIP, TRAIN_CHIPS);
        res.spend(ResourceType.SCRAP_METAL, trainingScrapCost(s));
        s.addExp(TRAIN_EXP);
        notifyProgress();
        return true;
    }

    // ------------------------------------------------------------------ Reinforcement

    /** Biaya Scrap Metal memanggil kembali kapal hancur: naik sesuai level dan jenis kapal. */
    public int reinforceCost(FleetShip s) {
        double base = REINFORCE_BASE_SCRAP + s.getType().getRecruitScrap() * 0.3;
        return (int) Math.round(base * (1 + 0.30 * (s.getLevel() - 1)));
    }

    /** Kapal hancur yang akan dipanggil: level tertinggi yang mampu dibayar; bila tak ada, yang termurah. */
    public FleetShip reinforceCandidate(ResourceManager res) {
        FleetShip best = null;
        FleetShip cheapest = null;
        for (FleetShip s : ships) {
            if (!s.isRecruited() || s.isAlive()) {
                continue;
            }
            if (cheapest == null || reinforceCost(s) < reinforceCost(cheapest)) {
                cheapest = s;
            }
            if (res.canAfford(ResourceType.SCRAP_METAL, reinforceCost(s))
                    && (best == null || s.getLevel() > best.getLevel()
                    || (s.getLevel() == best.getLevel() && reinforceCost(s) > reinforceCost(best)))) {
                best = s;
            }
        }
        return best != null ? best : cheapest;
    }

    // ------------------------------------------------------------------ progres tersimpan

    /** Serialisasi seluruh progres kapal (rekrut, level, EXP, HP) + wave terselesaikan. */
    public String exportProgress() {
        StringBuilder sb = new StringBuilder();
        sb.append(clearedWave);
        for (FleetShip s : ships) {
            sb.append(';').append(s.getType().name()).append('=').append(s.exportProgress());
        }
        return sb.toString();
    }

    /** Mengembalikan progres dari snapshot (dipakai retry dari checkpoint): level/EXP kembali ke kondisi snapshot. */
    public void restoreProgress(String data) {
        for (FleetShip sh : ships) {
            sh.resetProgress();
        }
        clearedWave = 0;
        importProgress(data);
    }

    public void importProgress(String data) {
        if (data == null || data.isBlank()) {
            return;
        }
        String[] parts = data.split(";");
        try {
            clearedWave = Math.max(0, Math.min(utils.GameConfig.TOTAL_WAVES, Integer.parseInt(parts[0].trim())));
        } catch (NumberFormatException e) {
            clearedWave = 0;
        }
        for (int i = 1; i < parts.length; i++) {
            try {
                String[] kv = parts[i].split("=");
                get(ShipType.valueOf(kv[0].trim())).importProgress(kv[1]);
            } catch (RuntimeException ignored) {
                // entri rusak dilewati
            }
        }
        for (FleetShip s : ships) {
            if (s.getType() == ShipType.FIGHTER_WINGMAN) {
                s.setRecruited(true);
            }
        }
    }

    public boolean recruit(ShipType type, ResourceManager res) {
        FleetShip s = get(type);
        if (!canRecruit(s, res)) {
            return false;
        }
        res.spend(ResourceType.SCRAP_METAL, type.getRecruitScrap());
        s.setRecruited(true);
        s.restoreFull();
        resolveCollision(s);
        notifyProgress();
        return true;
    }

    /** Bila sel kapal yang baru direkrut sudah dipakai kapal lain (formasi custom), pindahkan ke sel kosong terdekat. */
    private void resolveCollision(FleetShip s) {
        if (shipAt(s.getDx(), s.getDy(), s) == null) {
            return;
        }
        int bestD = Integer.MAX_VALUE;
        int bx = s.getDx();
        int by = s.getDy();
        for (int x = -FormationManager.MAX_DX; x <= FormationManager.MAX_DX; x++) {
            for (int y = -FormationManager.MAX_DY; y <= FormationManager.MAX_DY; y++) {
                if (FormationManager.isValidCell(x, y) && shipAt(x, y, s) == null) {
                    int d = Math.abs(x - s.getDx()) + Math.abs(y - s.getDy());
                    if (d < bestD) {
                        bestD = d;
                        bx = x;
                        by = y;
                    }
                }
            }
        }
        s.setCell(bx, by);
        savePreferences();
    }

    /** Biaya repair (Repair Module). Kapal hancur butuh lebih banyak modul. */
    public int repairModuleCost(FleetShip s) {
        return s.getStatus() == FleetShip.Status.DESTROYED ? REVIVE_MODULES : REPAIR_MODULES;
    }

    public boolean needsRepair(FleetShip s) {
        return s.isRecruited() && s.getHp() < s.getMaxHp();
    }

    public boolean canRepair(FleetShip s, ResourceManager res) {
        return needsRepair(s)
                && res.canAfford(ResourceType.REPAIR_MODULE, repairModuleCost(s))
                && res.canAfford(ResourceType.SCRAP_METAL, REPAIR_SCRAP);
    }

    /** Memperbaiki satu kapal secara individual. Resource hanya berkurang bila perbaikan benar-benar terjadi. */
    public boolean repair(FleetShip s, ResourceManager res) {
        if (!canRepair(s, res)) {
            return false;
        }
        res.spend(ResourceType.REPAIR_MODULE, repairModuleCost(s));
        res.spend(ResourceType.SCRAP_METAL, REPAIR_SCRAP);
        if (s.getStatus() == FleetShip.Status.DESTROYED) {
            s.heal(0.35);          // kapal hancur kembali dengan 35% HP
        } else {
            s.heal(REPAIR_FRACTION);
        }
        notifyProgress();
        return true;
    }

    // ------------------------------------------------------------------ Mode Latihan
    // Armada latihan adalah objek TERPISAH dari armada Campaign: semua kapal terbuka dan direkrut, tidak pernah
    // menulis ke profil/save (persist=false, tanpa progressListener) dan tidak memakai resource apa pun.

    private boolean trainingMode;

    /** true bila ini armada Mode Latihan (bukan armada Campaign). */
    public boolean isTraining() { return trainingMode; }

    /**
     * Membuat armada latihan: lima kapal terbuka dan siap pakai, level kapal dan level senjata bisa diatur bebas.
     * Susunan awal (formasi, perintah, prioritas, posisi grid) hanya DISALIN dari armada Campaign bila ada;
     * armada Campaign sendiri tidak diubah.
     */
    public static FleetManager createTraining(FleetManager campaignLayout) {
        FleetManager t = new FleetManager();
        t.trainingMode = true;
        t.persist = false;
        t.clearedWave = Integer.MAX_VALUE / 2;
        for (FleetShip s : t.ships) {
            s.setRecruited(true);
            s.restoreFull();
        }
        if (campaignLayout != null) {
            t.formation = campaignLayout.formation;
            t.command = campaignLayout.command;
            t.priority = campaignLayout.priority;
            for (FleetShip s : t.ships) {
                FleetShip from = campaignLayout.get(s.getType());
                s.setCell(from.getDx(), from.getDy());
            }
        }
        return t;
    }

    /** Menyalin armada latihan untuk satu sesi uji (hanya {@code only} bila tidak null; kapal lain tidak direkrut). */
    public FleetManager copyForTest(ShipType only) {
        FleetManager c = new FleetManager();
        c.trainingMode = true;
        c.persist = false;
        c.clearedWave = clearedWave;
        c.formation = formation;
        c.command = command;
        c.priority = priority;
        c.playerTier = playerTier;
        for (FleetShip s : ships) {
            FleetShip d = c.get(s.getType());
            d.setRecruited(only == null || only == s.getType());
            d.setLevel(s.getLevel());
            d.setWeaponLevel(s.getWeaponLevel());
            d.setCell(s.getDx(), s.getDy());
            d.restoreFull();
        }
        return c;
    }

    /** Level kapal 1..5 (hanya armada latihan). */
    public boolean trainingSetLevel(FleetShip s, int level) {
        if (!trainingMode || s == null) {
            return false;
        }
        s.setLevel(level);
        s.restoreFull();
        return true;
    }

    /** Level senjata (hanya armada latihan; Clone selalu mengikuti senjata pemain sehingga tidak bisa diatur). */
    public boolean trainingSetWeaponLevel(FleetShip s, int level) {
        if (!trainingMode || s == null || s.isWeaponSynced()) {
            return false;
        }
        s.setWeaponLevel(level);
        return true;
    }

    // ------------------------------------------------------------------ penyimpanan preferensi
    // Preferensi armada disimpan di PlayerProfile (ikut checksum + backup ProfileManager).

    public void savePreferences() {
        if (!persist) {
            return;
        }
        game.ProfileManager pm = game.ProfileManager.getInstance();
        if (!pm.hasProfile()) {
            return;     // belum ada profil: tersimpan setelah profil dibuat (saat PLAY)
        }
        StringBuilder custom = new StringBuilder();
        for (FleetShip s : ships) {
            if (custom.length() > 0) {
                custom.append(';');
            }
            custom.append(s.getType().name()).append(':').append(s.getDx()).append(',').append(s.getDy());
        }
        pm.getProfile().setFleetConfig(formation.name(), command.name(), priority.name(), custom.toString());
        pm.save();
    }

    public void loadPreferences() {
        game.ProfileManager pm = game.ProfileManager.getInstance();
        if (!pm.hasProfile()) {
            return;
        }
        game.PlayerProfile pr = pm.getProfile();
        try {
            formation = Formation.valueOf(pr.getFleetFormation());
            command = FleetCommand.valueOf(pr.getFleetCommand());
            priority = TargetManager.Priority.valueOf(pr.getFleetPriority());
        } catch (IllegalArgumentException | NullPointerException e) {
            formation = Formation.BALANCED;
            command = FleetCommand.ATTACK;
            priority = TargetManager.Priority.NEAREST;
        }
        placeByPreset();
        if (formation == Formation.CUSTOM && pr.getFleetCustom() != null) {
            for (String part : pr.getFleetCustom().split(";")) {
                try {
                    String[] kv = part.split(":");
                    String[] xy = kv[1].split(",");
                    FleetShip s = get(ShipType.valueOf(kv[0].trim()));
                    int x = Integer.parseInt(xy[0].trim());
                    int y = Integer.parseInt(xy[1].trim());
                    if (FormationManager.isValidCell(x, y)) {
                        s.setCell(x, y);
                    }
                } catch (RuntimeException ignored) {
                    // entri rusak diabaikan; slot preset dipertahankan
                }
            }
            if (hasDuplicateCells()) {
                formation = Formation.BALANCED;
                placeByPreset();
            }
        }
    }

    private boolean hasDuplicateCells() {
        for (int i = 0; i < ships.size(); i++) {
            for (int j = i + 1; j < ships.size(); j++) {
                if (ships.get(i).getDx() == ships.get(j).getDx() && ships.get(i).getDy() == ships.get(j).getDy()) {
                    return true;
                }
            }
        }
        return false;
    }
}

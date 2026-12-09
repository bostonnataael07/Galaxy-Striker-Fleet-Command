import combat.*; import fleet.*; import game.*; import objects.*; import systems.*; import ui.*;
import java.awt.*; import java.awt.image.BufferedImage; import java.io.File; import java.nio.file.*; import java.util.*;
import javax.imageio.ImageIO;

/** Screenshot headless Fase 6: java -cp ... Shots <folder> [id|en]. Menyimpan PNG tiap layar yang diubah Fase 6. */
public class Shots {
    static GameManager gm;
    static void save(String dir, String name) throws Exception {
        for (int i = 0; i < 6; i++) gm.update(1.0 / 60);
        BufferedImage img = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        gm.render(g, 1280, 720); g.dispose();
        ImageIO.write(img, "png", new File(dir, name + ".png"));
    }
    static Object field(Object o, String f) throws Exception { java.lang.reflect.Field x = findField(o.getClass(), f); x.setAccessible(true); return x.get(o); }
    static java.lang.reflect.Field findField(Class<?> c, String f) throws Exception { try { return c.getDeclaredField(f); } catch (NoSuchFieldException e) { return findField(c.getSuperclass(), f); } }
    static void setField(Object o, String f, Object v) throws Exception { java.lang.reflect.Field x = findField(o.getClass(), f); x.setAccessible(true); x.set(o, v); }

    public static void main(String[] a) throws Exception {
        System.setProperty("java.awt.headless", "true");
        String dir = a[0]; new File(dir).mkdirs();
        Path home = Files.createTempDirectory("gs-shot");
        System.setProperty("user.home", home.toString());
        ProfileManager.useForTesting(new ProfileManager(home.resolve("profile.properties")));
        utils.LanguageManager.get().setLanguage(a.length > 1 && a[1].equals("en") ? "en" : "id");
        gm = new GameManager();
        gm.ensureProfile("Nova");
        gm.beginSession("Nova", Difficulty.EASY);
        GameSession s = gm.getSession();
        for (int w = 1; w <= 9; w++) { while (s.getCurrentWave() < w) s.advanceWave(); s.getFleet().setClearedWave(w); }
        s.setWeaponTier(WeaponTier.TRIPLE);
        FleetManager fm = s.getFleet();
        s.getResources().add(ResourceType.SCRAP_METAL, 600); s.getResources().add(ResourceType.ENERGY_CORE, 20); s.getResources().add(ResourceType.REPAIR_MODULE, 10); s.getResources().add(ResourceType.WEAPON_CHIP, 12);
        for (ShipType t : ShipType.values()) fm.recruit(t, s.getResources());
        fm.get(ShipType.GUARDIAN_SHIP).takeDamage(60); fm.get(ShipType.BOMBER_SUPPORT).takeDamage(500);
        // ---- Fleet Command: tab kapal & senjata
        gm.setCurrentState(GameState.FLEET_COMMAND);
        FleetCommandScreen fc = (FleetCommandScreen) ((Map<?,?>) field(gm, "screens")).get(GameState.FLEET_COMMAND);
        for (int sel = 0; sel < 5; sel++) {
            setField(fc, "selected", fm.getShips().get(sel));
            fc.setTab(0); save(dir, "fleet_ship_" + ShipType.values()[sel].name());
            fc.setTab(1); save(dir, "fleet_weapon_" + ShipType.values()[sel].name());
        }
        // ---- Preparation
        gm.setCurrentState(GameState.PREPARATION); save(dir, "preparation");
        // ---- Profil
        gm.setCurrentState(GameState.PROFILE); save(dir, "profile");
        // ---- Pertempuran HUD + bombardir
        s.getFleet().get(ShipType.GUARDIAN_SHIP).heal(1); fm.get(ShipType.BOMBER_SUPPORT).heal(1);
        gm.setCurrentState(GameState.PLAYING);
        BattleScreen bs = (BattleScreen) ((Map<?,?>) field(gm, "screens")).get(GameState.PLAYING);
        StageManager st = (StageManager) field(bs, "stage");
        BattleWorld w = st.getWorld(); w.setSoundEnabled(false);
        for (int i = 0; i < 60 * 4; i++) gm.update(1.0 / 60);   // lewati intro
        w.spawnEnemy(Enemy.create(EnemyType.HEAVY_CRUISER, 500, 200, Difficulty.EASY, 9));
        for (int i = 0; i < 6; i++) w.spawnEnemy(Enemy.create(EnemyType.SCOUT_FIGHTER, 560 + (i % 3) * 50, 190 + (i / 3) * 50, Difficulty.EASY, 9));
        w.getPowerUps().add(new PowerUp(PowerUp.Type.RES_CHIP, 760, 330, 1));
        w.getPowerUps().add(new PowerUp(PowerUp.Type.RES_SCRAP, 820, 330, 12));
        w.getPowerUps().add(new PowerUp(PowerUp.Type.RES_ENERGY, 880, 330, 1));
        w.getPowerUps().add(new PowerUp(PowerUp.Type.RES_REPAIR, 940, 330, 2));
        for (int i = 0; i < 70; i++) gm.update(1.0 / 60);
        save(dir, "battle_hud");
        // ---- Area Bombardment: gerombolan musuh, tangkap saat bom meledak
        for (Enemy e : new java.util.ArrayList<>(w.getEnemies())) e.takeDamage(100000);
        for (int i = 0; i < 30; i++) gm.update(1.0 / 60);
        for (int i = 0; i < 7; i++) { Enemy sc = Enemy.create(EnemyType.INTERCEPTOR, 520 + (i % 4) * 46, 200 + (i / 4) * 44, Difficulty.EASY, 9); w.spawnEnemy(sc); }
        gm.update(1.0 / 60);
        for (int i = 0; i < 60 * 8; i++) {
            for (Enemy e : w.getEnemies()) if (e.getY() < 400) { e.setPosition(e.getX(), Math.max(190, e.getY() - 0.0)); }
            gm.update(1.0 / 60);
            boolean midair = !w.getFleetCombat().getBombs().isEmpty();
            if (midair && w.getFleetCombat().getBombs().get(0).getBlastRadius() > 0 && i % 60 == 20 && i > 0) { save(dir, "bomb_flight"); break; }
        }
        for (int i = 0; i < 40; i++) { gm.update(1.0 / 60); if (!w.getEffects().isEmpty() && i > 3) { } }
        save(dir, "bomb_blast");
        // ---- layar hadiah wave
        for (Enemy e : new java.util.ArrayList<>(w.getEnemies())) e.takeDamage(100000);
        setField(st, "status", StageManager.Status.CLEARED); setField(st, "timer", 5.0);
        setField(st, "reward", StageManager.rewardFor(9)); setField(st, "waveBonus", 4500L);
        setField(st, "expGains", fm.awardWaveExp(9, true));
        setField(st, "newShips", new java.util.ArrayList<>(java.util.List.of(ShipType.SQUADRON_SUPPORT)));
        for (int i = 0; i < 20; i++) gm.update(1.0 / 60);
        save(dir, "wave_clear_panel");
        // ---- foto profil
        BufferedImage photo = new BufferedImage(640, 480, BufferedImage.TYPE_INT_RGB);
        Graphics2D pg = photo.createGraphics();
        pg.setPaint(new GradientPaint(0, 0, new Color(255, 140, 60), 640, 480, new Color(60, 30, 140)));
        pg.fillRect(0, 0, 640, 480); pg.setColor(new Color(255, 255, 255, 230)); pg.fillOval(220, 110, 200, 200); pg.fillOval(150, 290, 340, 300); pg.dispose();
        File pf = new File(dir, "contoh_foto.jpg"); ImageIO.write(photo, "jpg", pf);
        gm.setCurrentState(GameState.AVATAR);
        ui.AvatarScreen av = (ui.AvatarScreen) ((Map<?,?>) field(gm, "screens")).get(GameState.AVATAR);
        av.onEnter(); av.selectFile(pf.toPath()); save(dir, "avatar_preview");
        av.save(); save(dir, "avatar_saved");
        av.onEnter(); av.selectFile(new File(dir, "tidak_ada.png").toPath()); save(dir, "avatar_error");
        gm.setCurrentState(GameState.PROFILE); save(dir, "profile_with_photo");
        pf.delete();
    }
}

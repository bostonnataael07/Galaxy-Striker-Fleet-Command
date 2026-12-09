import combat.*; import fleet.*; import game.*; import objects.*; import systems.*; import ui.*;
import java.awt.*; import java.awt.image.BufferedImage; import java.io.File; import java.nio.file.*; import java.util.*;
import javax.imageio.ImageIO;

/** Screenshot headless revisi final: java -cp ... ShotsFinal <folder> [id|en]. */
public class ShotsFinal {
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
    static void run(int frames) { for (int i = 0; i < frames; i++) gm.update(1.0 / 60); }
    public static void main(String[] a) throws Exception {
        System.setProperty("java.awt.headless", "true");
        String dir = a[0]; new File(dir).mkdirs();
        Path home = Files.createTempDirectory("gs-shot");
        System.setProperty("user.home", home.toString());
        ProfileManager.useForTesting(new ProfileManager(home.resolve("profile.properties")));
        utils.LanguageManager.get().setLanguage(a.length > 1 && a[1].equals("en") ? "en" : "id");
        gm = new GameManager();
        gm.ensureProfile("Nova");
        gm.setCurrentState(GameState.MENU); save(dir, "menu_tanpa_versi");
        gm.setCurrentState(GameState.CREDITS); save(dir, "credits");
        gm.beginSession("Nova", Difficulty.EASY);
        gm.setCurrentState(GameState.FLEET_COMMAND);
        FleetCommandScreen fc = (FleetCommandScreen) gm.getScreen(GameState.FLEET_COMMAND);
        save(dir, "fleet_campaign_awal");
        fc.setTraining(true);
        fc.select(gm.getTrainingFleet().get(ShipType.SQUADRON_SUPPORT));
        save(dir, "fleet_mode_latihan");
        fc.setTab(1); save(dir, "fleet_mode_latihan_senjata"); fc.setTab(0);
        for (ShipType t : new ShipType[]{ShipType.SQUADRON_SUPPORT, ShipType.BOMBER_SUPPORT, ShipType.CLONE_SHIP}) {
            gm.getTrainingFleet().trainingSetLevel(gm.getTrainingFleet().get(t), 3);
        }
        gm.startTrainingArena(ShipType.SQUADRON_SUPPORT); run(80);
        gm.getTrainingArena().getWorld().setSoundEnabled(false);
        run(60 * 6); save(dir, "arena_satu_kapal_squadron");
        gm.setCurrentState(GameState.FLEET_COMMAND);
        gm.startTrainingArena(null); run(80);
        gm.getTrainingArena().getWorld().setSoundEnabled(false);
        run(60 * 8); save(dir, "arena_seluruh_armada");
    }
}

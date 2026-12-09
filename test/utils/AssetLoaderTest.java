package utils;

import org.junit.jupiter.api.Test;
import utils.AssetLoader.Category;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssetLoaderTest {

    @Test
    void missingAssetReturnsNullInsteadOfThrowing() {
        assertNull(AssetLoader.get(Category.ENEMIES, "tidak_ada_file_ini"));
        assertNull(AssetLoader.getScaled(Category.UI, "tidak_ada", 10, 10));
        assertNull(AssetLoader.getCover(Category.BACKGROUNDS, "tidak_ada", 100, 100));
        assertEquals(0, AssetLoader.getSequence(Category.EFFECTS, "tidak_ada").length);
        assertEquals(0, AssetLoader.getFrames(Category.EFFECTS, "tidak_ada", 2, 2).length);
    }

    @Test
    void allGameplayCharactersExist() {
        String[] enemies = {"scout_fighter", "interceptor", "heavy_cruiser", "bomber", "phantom", "elite_guardian"};
        for (String n : enemies) {
            assertNotNull(AssetLoader.get(Category.ENEMIES, n), n);
        }
        assertNotNull(AssetLoader.get(Category.PLAYER, "player_ship"));
        assertNotNull(AssetLoader.get(Category.BOSSES, "the_destroyer"));
        assertNotNull(AssetLoader.get(Category.BOSSES, "galactic_overlord"));
        String[] fleet = {"fighter_wingman", "guardian_ship", "bomber_support", "clone_ship", "squadron_support"};
        for (String n : fleet) {
            assertNotNull(AssetLoader.get(Category.FLEET, n), n);
        }
    }

    @Test
    void everyWaveHasABackground() {
        for (int wave = 1; wave <= GameConfig.TOTAL_WAVES; wave++) {
            assertNotNull(AssetLoader.get(Category.BACKGROUNDS, AssetLoader.backgroundForWave(wave)), "wave " + wave);
        }
        assertNotNull(AssetLoader.get(Category.BACKGROUNDS, AssetLoader.BG_MENU));
        assertNotNull(AssetLoader.get(Category.BACKGROUNDS, AssetLoader.BG_VICTORY));
        assertNotNull(AssetLoader.get(Category.BACKGROUNDS, AssetLoader.BG_GAME_OVER));
    }

    @Test
    void coverFillsTargetWithoutDistortion() {
        BufferedImage img = AssetLoader.getCover(Category.BACKGROUNDS, AssetLoader.BG_MENU, 1280, 720);
        assertNotNull(img);
        assertEquals(1280, img.getWidth());
        assertEquals(720, img.getHeight());
    }

    @Test
    void fitKeepsAspectRatio() {
        BufferedImage src = AssetLoader.get(Category.BOSSES, "the_destroyer");
        BufferedImage fit = AssetLoader.getFit(Category.BOSSES, "the_destroyer", 200, 200);
        assertNotNull(fit);
        assertTrue(fit.getWidth() <= 200 && fit.getHeight() <= 200);
        double a = (double) src.getWidth() / src.getHeight();
        double b = (double) fit.getWidth() / fit.getHeight();
        assertTrue(Math.abs(a - b) < 0.03);
    }

    @Test
    void explosionSequenceIsLoaded() {
        assertEquals(6, AssetLoader.getSequence(Category.EFFECTS, "explosion").length);
    }

    @Test
    void shipSpritesAreTransparent() {
        BufferedImage ship = AssetLoader.get(Category.BOSSES, "galactic_overlord");
        assertNotNull(ship);
        assertEquals(0, (ship.getRGB(1, 1) >>> 24), "sudut gambar harus transparan");
    }
}

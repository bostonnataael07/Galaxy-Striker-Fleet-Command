package ui;

import static utils.LanguageManager.t;
import game.GameManager;
import utils.GameConfig;

import java.awt.Font;
import java.awt.Graphics2D;

public class CreditsScreen extends BaseScreen {

    public CreditsScreen(GameManager game) {
        super(game, "victory_ringed_planet", 0.5);
        addButton(new HoloButton("@common.back", 500, 600, 280, 52, this::onBack));
    }

    @Override
    protected void renderContent(Graphics2D g, int w, int h) {
        Theme.drawPanel(g, 300, 90, 680, 490, t("credits.title"));

        Font title = Theme.font(Font.BOLD, 44);
        Theme.drawGlowText(g, GameConfig.TITLE, w / 2 - g.getFontMetrics(title).stringWidth(GameConfig.TITLE) / 2,
                170, title, Theme.CYAN, 3);
        g.setFont(Theme.font(Font.BOLD, 16));
        g.setColor(Theme.PURPLE);
        Theme.drawCentered(g, GameConfig.SUBTITLE, w / 2, 202);

        String[][] lines = {
                {t("credits.design"), GameConfig.AUTHOR},
                {t("credits.engine"), t("credits.engine.v")},
                {t("credits.database"), t("credits.database.v")},
                {t("credits.visual"), t("credits.visual.v")},
                {t("credits.audio"), t("credits.audio.v")},
                {t("credits.project"), t("credits.project.v")},
        };
        int y = 272;
        for (String[] l : lines) {
            g.setFont(Theme.font(Font.PLAIN, 13));
            g.setColor(Theme.DIM);
            Theme.drawCentered(g, l[0], w / 2, y);
            g.setFont(Theme.font(Font.BOLD, 20));
            g.setColor(Theme.WHITE);
            Theme.drawCentered(g, l[1], w / 2, y + 26);
            y += 46;
        }
    }

    @Override
    protected void onBack() {
        game.changeState(game.getReturnState());
    }
}

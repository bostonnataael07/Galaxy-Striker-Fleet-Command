package game;

import ui.BattleScreen;
import ui.BestiaryScreen;
import ui.FieldManualScreen;
import ui.FleetCommandScreen;
import ui.ProfileScreen;
import ui.TutorialScreen;
import ui.CreditsScreen;
import ui.DifficultyScreen;
import ui.GameOverPanel;
import ui.VictoryPanel;
import ui.MainMenu;
import ui.PlayerSetupScreen;
import ui.PreparationScreen;
import ui.Screen;
import ui.SettingsScreen;
import utils.AudioManager;
import utils.GameSettings;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.EnumMap;
import java.util.Map;

/**
 * Pusat koordinasi: menyimpan state aktif, sesi permainan, dan layar (Screen) untuk tiap state.
 * Perpindahan state memakai fade singkat; input diabaikan selama fade-out agar tidak terjadi klik ganda.
 */
public class GameManager {

    private static final double FADE_TIME = 0.18;

    private final Map<GameState, Screen> screens = new EnumMap<>(GameState.class);
    private GameState currentState = GameState.MENU;
    private GameState pendingState;
    private GameState returnState = GameState.MENU;   // tujuan tombol BACK pada Settings/Credits
    private double fade;                              // 0 = transparan, 1 = hitam penuh
    private boolean fadingOut;
    private GameSession session;
    private String pendingPlayerName = GameSettings.getInstance().getLastPlayerName();
    private SetupMode setupMode = SetupMode.CREATE;
    private Runnable displayApplier;

    /** Mode layar PlayerSetup: membuat profil pertama kali, atau mengubah nama profil yang ada. */
    public enum SetupMode { CREATE, EDIT }

    public GameManager() {
        GameSettings.getInstance().load();
        AudioManager.getInstance().preloadAsync(utils.SoundIds.ALL_SFX);

        screens.put(GameState.MENU, new MainMenu(this));
        screens.put(GameState.PLAYER_SETUP, new PlayerSetupScreen(this));
        screens.put(GameState.DIFFICULTY_SELECT, new DifficultyScreen(this));
        screens.put(GameState.PREPARATION, new PreparationScreen(this));
        screens.put(GameState.SETTINGS, new SettingsScreen(this));
        screens.put(GameState.CREDITS, new CreditsScreen(this));
        screens.put(GameState.PLAYING, new BattleScreen(this));
        screens.put(GameState.GAME_OVER, new GameOverPanel(this));
        screens.put(GameState.VICTORY, new VictoryPanel(this));
        screens.put(GameState.PROFILE, new ProfileScreen(this));
        screens.put(GameState.FLEET_COMMAND, new FleetCommandScreen(this));
        screens.put(GameState.MANUAL, new FieldManualScreen(this));
        screens.put(GameState.BESTIARY, new BestiaryScreen(this));
        screens.put(GameState.TUTORIAL, new TutorialScreen(this));
        screens.put(GameState.AVATAR, new ui.AvatarScreen(this));
        trainingArena = new ui.TrainingArenaScreen(this);
        screens.put(GameState.TRAINING_ARENA, trainingArena);
        utils.MusicDirector.getInstance().onState(currentState, 0);

        Screen first = screens.get(currentState);
        if (first != null) {
            first.onEnter();
        }
    }

    // ------------------------------------------------------------------ update / render

    public void update(double dt) {
        if (pendingState != null) {
            if (fadingOut) {
                fade = Math.min(1.0, fade + dt / FADE_TIME);
                if (fade >= 1.0) {
                    switchNow(pendingState);
                    pendingState = null;
                    fadingOut = false;
                }
            }
        } else if (fade > 0) {
            fade = Math.max(0.0, fade - dt / FADE_TIME);
        }

        Screen screen = screens.get(currentState);
        if (screen != null) {
            screen.update(dt);
        }
    }

    public void render(Graphics2D g, int width, int height) {
        Screen screen = screens.get(currentState);
        if (screen != null) {
            screen.render(g, width, height);
        } else {
            g.setColor(Color.BLACK);
            g.fillRect(0, 0, width, height);
        }
        if (fade > 0.001) {
            g.setColor(new Color(0f, 0f, 0f, (float) Math.min(1.0, fade)));
            g.fillRect(0, 0, width, height);
        }
    }

    // ------------------------------------------------------------------ state

    /** Pindah state dengan efek fade. Aman dipanggil dari event handler. */
    public void changeState(GameState target) {
        if (target == null || pendingState != null || (target == currentState && fade <= 0)) {
            return;
        }
        pendingState = target;
        fadingOut = true;
    }

    /** Pindah state seketika (tanpa fade) - dipakai pengujian. */
    public void setCurrentState(GameState state) {
        pendingState = null;
        fadingOut = false;
        fade = 0;
        switchNow(state);
    }

    private void switchNow(GameState target) {
        currentState = target;
        utils.MusicDirector.getInstance().onState(target, session == null ? 1 : session.getCurrentWave());
        Screen screen = screens.get(target);
        if (screen != null) {
            screen.onEnter();
        }
    }

    public GameState getCurrentState() {
        return currentState;
    }

    /** Layar Settings/Credits kembali ke sini; diset oleh pemanggil sebelum membuka layar tsb. */
    public void openOverlayScreen(GameState screen) {
        returnState = currentState;
        changeState(screen);
    }

    public GameState getReturnState() {
        return returnState;
    }

    // ------------------------------------------------------------------ sesi

    public void beginSession(String playerName, Difficulty difficulty) {
        session = new GameSession(playerName, difficulty);
        if (ProfileManager.getInstance().hasProfile()) {
            ProfileManager.getInstance().getProfile().setCampaign("");   // run baru menggantikan kampanye lama
        }
        GameSettings.getInstance().setLastPlayerName(session.getPlayerName());
        GameSettings.getInstance().save();
        ProfileManager.getInstance().recordGameStarted(session.getDifficulty());
        menuFleet = null;
        fleet.FleetManager.loadFor(session);
    }

    /** Sesi baru memakai nama dari profil (tidak pernah menanyakan nama lagi). */
    public void beginSession(Difficulty difficulty) {
        beginSession(getProfileName(), difficulty);
    }

    public boolean hasProfile() {
        return ProfileManager.getInstance().hasProfile();
    }

    public String getProfileName() {
        ProfileManager pm = ProfileManager.getInstance();
        return pm.hasProfile() ? pm.getProfile().getName() : getPendingPlayerName();
    }

    /** Membuat profil (mode CREATE) atau mengganti nama (mode EDIT). */
    public void ensureProfile(String name) {
        ProfileManager pm = ProfileManager.getInstance();
        if (setupMode == SetupMode.EDIT && pm.hasProfile()) {
            pm.rename(name);
        } else if (!pm.hasProfile()) {
            pm.createProfile(name);
        }
    }

    public SetupMode getSetupMode() { return setupMode; }

    public void setSetupMode(SetupMode m) { setupMode = m; }

    /**
     * Tombol PLAY: pemain baru -> buat profil; pemain lama -> langsung Preparation Room
     * (melanjutkan sesi yang berjalan, atau membuka sesi baru dengan kesulitan terakhir).
     */
    public void startPlay() {
        ProfileManager pm = ProfileManager.getInstance();
        if (!pm.hasProfile()) {
            setupMode = SetupMode.CREATE;
            changeState(GameState.PLAYER_SETUP);
            return;
        }
        if (session == null && pm.getProfile().hasCampaign()) {
            GameSession loaded = GameSession.fromCampaign(pm.getProfile().getName(), pm.getProfile().getCampaign());
            if (loaded != null) {
                session = loaded;   // lanjutkan kampanye tersimpan
                menuFleet = null;
                fleet.FleetManager.loadFor(session);
            }
        }
        if (session == null) {
            Difficulty d = "HARD".equals(pm.getProfile().getLastDifficulty()) ? Difficulty.HARD : Difficulty.EASY;
            beginSession(d);
        }
        changeState(GameState.PREPARATION);
    }

    public void setDisplayApplier(Runnable r) { displayApplier = r; }

    public void applyDisplaySettings() {
        if (displayApplier != null) {
            displayApplier.run();
        }
    }

    /** Nama yang diketik di Player Setup, dipakai saat sesi dibuat setelah memilih difficulty. */
    public void setPendingPlayerName(String name) {
        pendingPlayerName = GameSettings.sanitizeName(name == null ? "" : name);
    }

    public String getPendingPlayerName() {
        return pendingPlayerName.isEmpty() ? utils.GameConfig.DEFAULT_PLAYER_NAME : pendingPlayerName;
    }

    public GameSession getSession() {
        return session;
    }

    private fleet.FleetManager menuFleet;
    private fleet.FleetManager trainingFleet;
    private ui.TrainingArenaScreen trainingArena;

    /**
     * Armada Mode Latihan: objek terpisah dari armada Campaign (semua kapal terbuka, tidak pernah disimpan, tanpa
     * resource). Dibuat sekali dengan susunan awal disalin dari armada yang sedang aktif.
     */
    public fleet.FleetManager getTrainingFleet() {
        if (trainingFleet == null) {
            trainingFleet = fleet.FleetManager.createTraining(getFleet());
        }
        return trainingFleet;
    }

    public ui.TrainingArenaScreen getTrainingArena() { return trainingArena; }

    /** Layar terdaftar untuk sebuah state (dipakai pengujian dan alur UI). */
    public Screen getScreen(GameState state) { return screens.get(state); }

    /** Memulai pengujian di arena latihan: satu kapal ({@code only}) atau seluruh armada (null). */
    public void startTrainingArena(fleet.ShipType only) {
        trainingArena.setTarget(only);
        changeState(GameState.TRAINING_ARENA);
    }

    /** Armada sesi berjalan; di luar sesi memakai armada pratinjau (hanya mengatur formasi, tanpa resource). */
    public fleet.FleetManager getFleet() {
        if (session != null) {
            return session.getFleet();
        }
        if (menuFleet == null) {
            menuFleet = new fleet.FleetManager();
            menuFleet.loadPreferences();
        }
        return menuFleet;
    }

    /** Resource sesi berjalan, atau null bila belum ada sesi. */
    public systems.ResourceManager getResourcesOrNull() {
        return session == null ? null : session.getResources();
    }

    /** Menghapus sesi (kembali ke menu utama). */
    public void clearSession() {
        if (session != null) {
            ProfileManager.getInstance().syncAndEvaluate(session);
        }
        session = null;
    }

    public void handleFocusLost() {
        Screen s = screens.get(currentState);
        if (s != null) {
            s.focusLost();
        }
    }

    public void requestExit() {
        if (session != null) {
            ProfileManager.getInstance().syncAndEvaluate(session);
        }
        utils.MusicDirector.getInstance().shutdown();
        GameSettings.getInstance().save();
        System.exit(0);
    }

    // ------------------------------------------------------------------ input

    private boolean acceptsInput() {
        return pendingState == null;
    }

    public void handleMouseMoved(int x, int y) {
        Screen s = screens.get(currentState);
        if (s != null && acceptsInput()) {
            s.mouseMoved(x, y);
        }
    }

    public void handleMouseDragged(int x, int y) {
        Screen s = screens.get(currentState);
        if (s != null && acceptsInput()) {
            s.mouseDragged(x, y);
        }
    }

    public void handleMousePressed(int x, int y, int button) {
        Screen s = screens.get(currentState);
        if (s != null && acceptsInput()) {
            s.mousePressed(x, y, button);
        }
    }

    public void handleMouseReleased(int x, int y, int button) {
        Screen s = screens.get(currentState);
        if (s != null && acceptsInput()) {
            s.mouseReleased(x, y, button);
        }
    }

    public void handleMouseWheel(int rotation) {
        Screen s = screens.get(currentState);
        if (s != null && acceptsInput()) {
            s.mouseWheel(rotation);
        }
    }

    public void handleKeyPressed(int keyCode) {
        Screen s = screens.get(currentState);
        if (s != null && acceptsInput()) {
            s.keyPressed(keyCode);
        }
    }

    public void handleKeyReleased(int keyCode) {
        Screen s = screens.get(currentState);
        if (s != null) {
            s.keyReleased(keyCode);
        }
    }

    public void handleKeyTyped(char c) {
        Screen s = screens.get(currentState);
        if (s != null && acceptsInput()) {
            s.keyTyped(c);
        }
    }
}

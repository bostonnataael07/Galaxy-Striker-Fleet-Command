package utils;

/** Daftar id suara (path relatif di /resources/sounds tanpa ekstensi .wav). Satu tempat agar tidak ada salah ketik. */
public final class SoundIds {

    private SoundIds() {
    }

    // UI
    public static final String UI_HOVER = "ui/hover";
    public static final String UI_CLICK = "ui/click";
    public static final String UI_OPEN = "ui/open";
    public static final String UI_CLOSE = "ui/close";
    public static final String UI_DENY = "ui/deny";
    public static final String UI_REWARD = "ui/reward";

    // Pemain
    public static final String PLAYER_LASER = "player/laser";
    public static final String PLAYER_PLASMA = "player/plasma";
    public static final String PLAYER_DAMAGE = "player/damage";
    public static final String PLAYER_ULTIMATE = "player/ultimate";

    // Efek umum
    public static final String EXPLOSION = "effects/explosion";
    public static final String SHIELD = "effects/shield";

    // Musuh & boss
    public static final String ENEMY_LASER = "enemies/laser";
    public static final String BOSS_ATTACK = "bosses/attack";
    public static final String BOSS_ARRIVAL = "bosses/arrival";

    // Armada & item
    public static final String FLEET_ATTACK = "fleet/attack";
    public static final String FLEET_REPAIR = "fleet/repair";
    public static final String FLEET_BOMB_LAUNCH = "fleet/bomb_launch";
    public static final String FLEET_BOMB_BLAST = "fleet/bomb_blast";
    public static final String WEAPON_UPGRADE = "items/upgrade";
    public static final String ITEM_PICKUP = "items/pickup";

    // Hasil
    public static final String VICTORY = "results/victory";
    public static final String GAME_OVER = "results/game_over";

    /** Seluruh efek suara yang dimuat di awal. */
    public static final String[] ALL_SFX = {
            UI_HOVER, UI_CLICK, UI_OPEN, UI_CLOSE, UI_DENY, UI_REWARD,
            PLAYER_LASER, PLAYER_PLASMA, PLAYER_DAMAGE, PLAYER_ULTIMATE, EXPLOSION, SHIELD,
            ENEMY_LASER, BOSS_ATTACK, BOSS_ARRIVAL, FLEET_ATTACK, FLEET_REPAIR, FLEET_BOMB_LAUNCH, FLEET_BOMB_BLAST, WEAPON_UPGRADE, ITEM_PICKUP,
            VICTORY, GAME_OVER
    };

    // Musik (WAV nyata hasil tools/generate_music.py)
    public static final String MUSIC_MENU = "music/menu";
    public static final String MUSIC_PREPARATION = "music/preparation";
    public static final String MUSIC_GAMEPLAY = "music/gameplay";
    public static final String MUSIC_INTENSE = "music/battle_intense";
    public static final String MUSIC_BOSS = "music/boss";
    public static final String MUSIC_FINAL_BOSS = "music/final_boss";
    public static final String MUSIC_VICTORY = "music/victory";
    public static final String MUSIC_GAME_OVER = "music/game_over";

    public static final String[] ALL_MUSIC = {
            MUSIC_MENU, MUSIC_PREPARATION, MUSIC_GAMEPLAY, MUSIC_INTENSE, MUSIC_BOSS,
            MUSIC_FINAL_BOSS, MUSIC_VICTORY, MUSIC_GAME_OVER
    };
}

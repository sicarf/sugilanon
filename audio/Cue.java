package sugilanon.audio;

/**
 * Every short sound effect of the game (ENUM = a fixed, type-checked list; a typo is a compile error, not a silent bug).
 * file = path of the WAV inside this package. gain = loudness 0..1. cooldownMs = the same sound cannot start again sooner than this
 * (it stops a state that stays true for many frames from machine-gunning the sound). pitch = random speed variation (0.05 = +-5 %)
 * so that repeated hits and steps do not sound identical.
 * Sounds from the supplied pack keep the gains and cooldowns of its AudioManifest.json.
 */
public enum Cue {
    // ---- menus (pack)
    UI_MOVE("sfx/ui_move", 0.65, 60, 0), UI_CONFIRM("sfx/ui_confirm", 0.65, 0, 0), UI_BACK("sfx/ui_back", 0.65, 0, 0), UI_ERROR("sfx/ui_error", 0.65, 250, 0),
    // ---- movement (pack + made for this game)
    STEP_GRASS_1("sfx/footstep_grass_1", 0.5, 120, 0.04), STEP_GRASS_2("sfx/footstep_grass_2", 0.5, 120, 0.04),
    STEP_STONE_1("sfx/footstep_stone_1", 0.5, 120, 0.04), STEP_STONE_2("sfx/footstep_stone_2", 0.5, 120, 0.04),
    JUMP("sfx/jump", 0.65, 0, 0.03), LAND("sfx/land", 0.65, 120, 0.04), DASH("sfx/dash", 0.6, 150, 0.03),
    // ---- fighting
    ITAK_SWING("sfx/itak_swing", 0.65, 80, 0.05), PANDAY_SWING("sfx/panday_swing", 0.7, 80, 0.03), ITAK_HIT("sfx/itak_hit", 0.65, 70, 0.07),
    SLASH_WAVE("sfx/slash_wave", 0.65, 100, 0.02), HOLY_BURST("sfx/holy_burst", 0.75, 200, 0), SLAM_LEAP("sfx/slam_leap", 0.65, 0, 0), SLAM_IMPACT("sfx/slam_impact", 0.85, 0, 0),
    SACRED_WATER("sfx/sacred_water", 0.65, 0, 0.03), SALT_THROW("sfx/salt_throw", 0.65, 0, 0.04),
    PLAYER_HURT("sfx/player_hurt", 0.7, 200, 0.03), PLAYER_DEFEAT("sfx/player_defeat", 0.7, 0, 0), RESPAWN("sfx/respawn", 0.65, 0, 0), PIT_FALL("sfx/pit_fall", 0.6, 300, 0),
    ENEMY_DEFEAT("sfx/enemy_defeat", 0.65, 0, 0.05),
    // ---- creatures
    WOLF_ALERT("sfx/wolf_alert", 0.6, 1800, 0.05), WOLF_BITE("sfx/wolf_bite", 0.6, 400, 0.05), CLAW_SWIPE("sfx/claw_swipe", 0.55, 250, 0.06),
    ASWANG_ALERT("sfx/aswang_alert", 0.65, 2000, 0.03), GHOST_ALERT("sfx/ghost_alert", 0.6, 2000, 0.03), BOAR_CHARGE("sfx/boar_charge", 0.6, 1500, 0.04),
    TIKTIK_CALL("sfx/tiktik_call", 0.55, 1800, 0.04), WING_FLAP("sfx/wing_flap", 0.5, 350, 0.05),
    TIKBALANG_STOMP("sfx/tikbalang_stomp", 0.7, 400, 0.04), TIKBALANG_NEIGH("sfx/tikbalang_neigh", 0.7, 900, 0.02), SOIL_WAVE("sfx/soil_wave", 0.7, 600, 0), CURSE_CAST("sfx/curse_cast", 0.75, 1500, 0),
    KAPRE_RUMBLE("sfx/kapre_rumble", 0.75, 2500, 0), KAPRE_SMASH("sfx/kapre_smash", 0.85, 800, 0), KAPRE_ROAR("sfx/kapre_roar", 0.8, 1500, 0),
    SMOKE_PUFF("sfx/smoke_puff", 0.7, 1500, 0), SUMMON("sfx/summon", 0.75, 1500, 0),
    // ---- creature voices: how each monster breathes, howls, cries out in pain and dies (made for this game, loud on purpose)
    ASWANG_IDLE_1("sfx/aswang_idle_1", 0.9, 1200, 0.04), ASWANG_IDLE_2("sfx/aswang_idle_2", 0.9, 1200, 0.04), ASWANG_HURT("sfx/aswang_hurt", 0.95, 300, 0.06),
    ASWANG_DEATH("sfx/aswang_death", 1.0, 0, 0), ASWANG_ATTACK("sfx/aswang_attack", 0.95, 500, 0.04),
    GHOST_IDLE_1("sfx/ghost_idle_1", 0.85, 1500, 0.03), GHOST_IDLE_2("sfx/ghost_idle_2", 0.8, 1500, 0.03), GHOST_HURT("sfx/ghost_hurt", 0.95, 300, 0.05),
    GHOST_DEATH("sfx/ghost_death", 1.0, 0, 0), GHOST_ATTACK("sfx/ghost_attack", 0.95, 500, 0.03),
    TIKTIK_IDLE("sfx/tiktik_idle", 0.85, 1200, 0.03), TIKTIK_HURT("sfx/tiktik_hurt", 0.9, 300, 0.06), TIKTIK_DEATH("sfx/tiktik_death", 0.95, 0, 0),
    MANANANGGAL_IDLE("sfx/manananggal_idle", 0.9, 1200, 0.03), MANANANGGAL_ATTACK("sfx/manananggal_attack", 0.95, 500, 0.03),
    MANANANGGAL_HURT("sfx/manananggal_hurt", 0.95, 300, 0.05), MANANANGGAL_DEATH("sfx/manananggal_death", 1.0, 0, 0),
    BOAR_IDLE("sfx/boar_idle", 0.9, 1200, 0.04), BOAR_HURT("sfx/boar_hurt", 0.95, 300, 0.06), BOAR_DEATH("sfx/boar_death", 1.0, 0, 0),
    TIKBALANG_IDLE("sfx/tikbalang_idle", 0.9, 1200, 0.03), TIKBALANG_ATTACK("sfx/tikbalang_attack", 0.95, 500, 0.03),
    TIKBALANG_HURT("sfx/tikbalang_hurt", 0.95, 350, 0.04), TIKBALANG_DEATH("sfx/tikbalang_death", 1.0, 0, 0),
    KAPRE_IDLE("sfx/kapre_idle", 0.95, 1500, 0.02), KAPRE_LAUGH("sfx/kapre_laugh", 1.0, 1500, 0), KAPRE_HURT("sfx/kapre_hurt", 1.0, 450, 0.03), KAPRE_DEATH("sfx/kapre_death", 1.0, 0, 0),
    // ---- items, rewards, riddles
    PICKUP("sfx/pickup", 0.65, 0, 0.02), XP_ORB("sfx/xp_orb", 0.5, 45, 0.08), HEAL("sfx/heal", 0.65, 500, 0), MANA_DRINK("sfx/mana_drink", 0.65, 400, 0),
    LEVEL_UP("sfx/level_up", 0.75, 0, 0), REWARD_GET("sfx/reward_get", 0.75, 0, 0), RIDDLE_CORRECT("sfx/riddle_correct", 0.7, 0, 0), RIDDLE_WRONG("sfx/riddle_wrong", 0.7, 300, 0),
    // ---- world and story
    CHECKPOINT("sfx/checkpoint", 0.65, 1000, 0), SEAL_RESTORE("sfx/seal_restore", 0.7, 0, 0), PORTAL_OPEN("sfx/portal_open", 0.7, 0, 0), LEVEL_COMPLETE("sfx/level_complete", 0.7, 0, 0),
    HOMECOMING("sfx/homecoming", 0.7, 0, 0), TORCH_IGNITE("sfx/torch_ignite", 0.65, 600, 0),
    MUSHROOM_POP("sfx/mushroom_pop", 0.6, 300, 0.02), MUSHROOM_HIDE("sfx/mushroom_hide", 0.5, 300, 0.02),
    DIALOGUE_BLIP("sfx/dialogue_blip", 0.5, 0, 0.12), DIALOGUE_OPEN("sfx/dialogue_open", 0.55, 200, 0),
    BOOK_PAGE("sfx/book_page", 0.6, 80, 0.04), BOOK_DISCOVER("sfx/book_discover", 0.65, 0, 0);

    final String file;
    final double gain;
    final int cooldownMs;
    final double pitch;

    Cue(String file, double gain, int cooldownMs, double pitch) { this.file = file; this.gain = gain; this.cooldownMs = cooldownMs; this.pitch = pitch; }
}

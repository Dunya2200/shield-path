package com.shieldpath.config;

/**
 * Central gameplay metrics, virtual resolution, and Box2D collision bitmasks.
 * 1 Box2D meter == 1 tile (16x16 pixels).
 * Tuned per platformer feel guidelines:
 *  - Normal jump apex ~= 3.42 tiles (2-tile critical ledges sit at ~58% of reach — crisp & fair!)
 *  - Shield Pogo apex ~= 4.41 tiles (3-tile Pogo ledges sit at ~68% of reach!)
 *  - Asymmetric fall gravity (1.32x) + subtle apex hang (0.68x) for weighty, responsive arcs.
 */
public final class GameConfig {
    private GameConfig() {}

    // Crisp 16-bit virtual resolution (1920x1080 / 4)
    public static final int VIEWPORT_WIDTH = 480;
    public static final int VIEWPORT_HEIGHT = 270;
    public static final float TILE_SIZE = 16f;
    public static final float PPM = 16f;

    // Physics world
    public static final float GRAVITY = -32.0f;
    public static final float FIXED_STEP = 1f / 60f;

    // Player movement metrics (in tiles / sec)
    public static final float PLAYER_WIDTH = 0.68f;
    public static final float PLAYER_HEIGHT = 1.25f;
    public static final float PLAYER_RUN_SPEED = 7.6f;
    public static final float PLAYER_BLOCK_SPEED_MULT = 0.45f;
    public static final float PLAYER_GROUND_ACCEL = 72.0f;
    public static final float PLAYER_AIR_ACCEL = 54.0f;
    public static final float PLAYER_JUMP_VEL = 14.8f;
    public static final float PLAYER_JUMP_CUT_MULT = 0.45f;
    public static final float PLAYER_MAX_FALL = -18.5f;
    public static final float FALL_GRAVITY_MULT = 1.32f;
    public static final float APEX_HANG_THRESHOLD = 2.2f;
    public static final float APEX_HANG_GRAVITY_MULT = 0.68f;

    // Game-feel helpers (snappy Celeste-style responsiveness!)
    public static final float COYOTE_TIME = 0.12f;
    public static final float WALL_COYOTE_TIME = 0.10f;
    public static final float JUMP_BUFFER = 0.14f;
    public static final float WALL_SLIDE_SPEED = -2.8f;
    public static final float WALL_JUMP_VX = 5.6f;
    public static final float WALL_JUMP_VY = 13.8f;
    public static final float WALL_JUMP_LOCK = 0.08f;

    // Shield (Block, Parry & Location 2 Shield Bounce / Pogo)
    public static final float PARRY_WINDOW = 0.22f;
    public static final float PARRY_COOLDOWN_MISS = 0.32f;
    public static final float BLOCK_KNOCKBACK = 5.4f;
    public static final float PARRY_HITSTOP = 0.065f;
    public static final float POGO_BOUNCE_VEL = 16.8f;
    public static final float POGO_BOULDER_BOUNCE_VEL = 17.2f;
    public static final float POGO_GRACE_TIME = 0.15f;

    // Location 3: Water Geysers + Moving Platforms
    public static final float GEYSER_HEIGHT = 4.6f;
    public static final float GEYSER_LIFT_VEL = 13.8f;
    public static final float MOVING_PLAT_SPEED = 1.65f;

    // Location 4 & 5: Shield Glide + Crumble Slabs + Wind Rings + Final Boss
    public static final float GLIDE_FALL_SPEED = -2.2f;
    public static final float GLIDE_RUN_SPEED = 8.4f;
    public static final float CRUMBLE_SHAKE_TIME = 0.60f;
    public static final float CRUMBLE_RESPAWN_TIME = 2.20f;
    public static final float WIND_RING_LAUNCH_VX = 10.6f;
    public static final float WIND_RING_LAUNCH_VY = 12.2f;
    public static final int BOSS_MAX_HP = 9;

    // Projectiles & Enemies
    public static final float ARROW_SPEED_ENEMY = 9.5f;
    public static final float ARROW_SPEED_PARRIED = 18.0f;
    public static final float ARCHER_FIRE_INTERVAL = 2.0f;
    public static final float ARCHER_TELEGRAPH_TIME = 0.38f;

    // Location 2: Red Quarry mechanics (Rolling Boulders & Horned Quarry Rams)
    public static final float BOULDER_RADIUS = 0.54f;
    public static final float BOULDER_SPEED = 4.6f;
    public static final float BOULDER_PARRIED_SPEED = 11.5f;
    public static final float BOULDER_SPAWN_INTERVAL = 3.2f;

    public static final float RAM_PATROL_SPEED = 2.3f;
    public static final float RAM_CHARGE_SPEED = 7.2f;
    public static final float RAM_TELEGRAPH_TIME = 0.40f;
    public static final float RAM_STUN_BLOCK = 1.45f;
    public static final float RAM_STUN_PARRY = 2.50f;
    public static final float RAM_STUN_POGO = 1.25f;

    // 1 HP instant retry
    public static final float RESPAWN_DELAY = 0.26f;
    public static final float LEVEL_CLEAR_DELAY = 0.85f;

    // Box2D collision filter bits
    public static final short BIT_GROUND        = 1 << 0;
    public static final short BIT_PLAYER        = 1 << 1;
    public static final short BIT_SENSOR        = 1 << 2;
    public static final short BIT_ENEMY         = 1 << 3;
    public static final short BIT_ARROW_ENEMY   = 1 << 4;
    public static final short BIT_ARROW_PARRIED = 1 << 5;
    public static final short BIT_HAZARD        = 1 << 6;
    public static final short BIT_TARGET        = 1 << 7;
    public static final short BIT_CRYSTAL       = 1 << 8;
    public static final short BIT_EXIT          = 1 << 9;
    public static final short BIT_BOULDER       = 1 << 10;
}

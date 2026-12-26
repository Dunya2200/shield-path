package com.shieldpath.world;

import com.badlogic.gdx.math.Vector2;
import com.shieldpath.config.GameConfig;

/**
 * Location 3 Water Geyser ('G'): continuously shoots a sparkling turquoise water column upward,
 * lifting the Shieldbearer smoothly without harming them and refreshing mid-air Shield Dash.
 */
public class WaterGeyser {
    public final int gx, gy;
    public final float spoutX;
    public final float baseY;
    public final float columnHeight;
    public float animTimer = 0f;
    private float splashCooldown = 0f;
    private float sfxCooldown = 0f;

    public WaterGeyser(int gx, int gy, LevelData level) {
        this.gx = gx;
        this.gy = gy;
        this.spoutX = gx + 0.5f;
        this.baseY = gy;

        // Trace upward so the water jet stops cleanly beneath solid ceilings
        float maxH = GameConfig.GEYSER_HEIGHT;
        float h = 0.8f;
        for (int dy = 1; dy <= (int) Math.ceil(maxH); dy++) {
            int ty = gy + dy;
            if (ty >= level.height - 1) break;
            char c = level.tileAt(gx, ty);
            if (c == '#' || c == 'S') break;
            h = Math.min(maxH, dy + 0.65f);
        }
        this.columnHeight = Math.max(1.5f, h);
    }

    public boolean contains(float wx, float wy) {
        return Math.abs(wx - spoutX) <= 0.72f
            && wy >= baseY + 0.15f
            && wy <= baseY + columnHeight + 0.35f;
    }

    public void update(float dt, GameWorld gw) {
        animTimer += dt;
        if (splashCooldown > 0f) splashCooldown -= dt;
        if (sfxCooldown > 0f) sfxCooldown -= dt;

        // Ambient turquoise spray particles at top of jet
        if (splashCooldown <= 0f) {
            splashCooldown = 0.18f;
            gw.particles.spawnGeyserSplash(spoutX, baseY + columnHeight - 0.15f, 2);
        }

        Player p = gw.player;
        if (p == null || !p.alive || p.reachedExit) return;

        if (contains(p.getX(), p.getY())) {
            Vector2 v = p.body.getLinearVelocity();
            float heightRatio = (p.getY() - baseY) / columnHeight;
            float targetVy = (heightRatio > 0.86f)
                ? GameConfig.GEYSER_LIFT_VEL * 0.62f
                : GameConfig.GEYSER_LIFT_VEL;
            float nextVy = Math.min(targetVy, Math.max(v.y + 52f * dt, targetVy * 0.55f));
            p.body.setLinearVelocity(v.x, nextVy);
            p.body.setGravityScale(0.35f);
            if (sfxCooldown <= 0f) {
                sfxCooldown = 0.42f;
                gw.onPlayerGeyserLift(spoutX, p.getY());
            }
        }
    }
}

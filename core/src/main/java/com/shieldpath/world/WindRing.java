package com.shieldpath.world;

import com.badlogic.gdx.graphics.Color;
import com.shieldpath.config.GameConfig;
import com.shieldpath.input.InputState;

/**
 * Location 4 & 5 Golden Wind Ring ('@'):
 * Floating sunlit boost ring over mountain chasms! Touching it mid-jump or mid-glide
 * launches the hero cleanly forward/upward and immediately refreshes Shield Dash.
 */
public class WindRing {
    public final int gx, gy;
    public final float cx, cy;
    public float cooldown = 0f;
    public float pulseTimer = 0f;

    public WindRing(int gx, int gy) {
        this.gx = gx;
        this.gy = gy;
        this.cx = gx + 0.5f;
        this.cy = gy + 0.5f;
    }

    public void update(float dt, InputState input, GameWorld gw) {
        if (cooldown > 0f) cooldown = Math.max(0f, cooldown - dt);
        if (pulseTimer > 0f) pulseTimer = Math.max(0f, pulseTimer - dt);

        Player p = gw.player;
        if (p == null || !p.alive || p.reachedExit || cooldown > 0f) return;

        float dx = p.getX() - cx;
        float dy = p.getY() - cy;
        if (dx * dx + dy * dy <= 0.96f * 0.96f) {
            cooldown = 0.62f;
            pulseTimer = 0.28f;
            int dir = (input.right ? 1 : 0) - (input.left ? 1 : 0);
            if (dir == 0) dir = p.facing;
            else p.facing = dir;

            p.applyWindRingLaunch(dir * GameConfig.WIND_RING_LAUNCH_VX, GameConfig.WIND_RING_LAUNCH_VY);
            gw.particles.spawnParryEffect(cx, cy);
            gw.particles.spawnBurst(cx, cy, 10, new Color(1f, 0.96f, 0.72f, 1f), 2f, 7f, 0.26f, 2.2f, -4f);
            gw.onWindRingBoost();
        }
    }
}

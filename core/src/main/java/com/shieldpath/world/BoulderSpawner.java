package com.shieldpath.world;

import com.shieldpath.config.GameConfig;

/**
 * Quarry boulder dispenser ('O' rolls left, 'o' rolls right).
 * Releases RollingBoulders on a steady rhythm (capped at 2 live boulders per chute).
 */
public class BoulderSpawner {
    public final int gx, gy;
    public final int dir; // -1 left, +1 right
    public float timer;
    public int activeCount = 0;

    public BoulderSpawner(int gx, int gy, int dir, float initialDelay) {
        this.gx = gx;
        this.gy = gy;
        this.dir = dir;
        this.timer = initialDelay;
    }

    public void update(float dt, GameWorld gw) {
        timer -= dt;
        if (timer <= 0f) {
            timer = GameConfig.BOULDER_SPAWN_INTERVAL;
            if (activeCount < 2) {
                gw.spawnBoulder(this);
            }
        }
    }
}

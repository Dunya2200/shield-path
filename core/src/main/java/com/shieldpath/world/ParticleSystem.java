package com.shieldpath.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;
import com.shieldpath.assets.Assets;
import com.shieldpath.config.GameConfig;

/**
 * Lightweight pixel particle system for parry rings, sparks, dust puffs,
 * crystal shards, and crisp 1-HP death bursts.
 */
public class ParticleSystem {
    private static class Particle {
        float x, y, vx, vy, life, maxLife, size, gravity;
        final Color color = new Color();
    }

    private static class Ring {
        float x, y, radius, maxRadius, life, maxLife;
        final Color color = new Color();
    }

    private final Array<Particle> particles = new Array<>();
    private final Array<Ring> rings = new Array<>();

    public void clear() {
        particles.clear();
        rings.clear();
    }

    public void spawnBurst(float wx, float wy, int count, Color color, float speedMin, float speedMax, float life, float size, float gravity) {
        for (int i = 0; i < count; i++) {
            Particle p = new Particle();
            float angle = MathUtils.random(0f, MathUtils.PI2);
            float spd = MathUtils.random(speedMin, speedMax);
            p.x = wx;
            p.y = wy;
            p.vx = MathUtils.cos(angle) * spd;
            p.vy = MathUtils.sin(angle) * spd;
            p.life = MathUtils.random(life * 0.6f, life);
            p.maxLife = p.life;
            p.size = size;
            p.gravity = gravity;
            p.color.set(color);
            particles.add(p);
        }
    }

    public void spawnParryEffect(float wx, float wy) {
        Ring r = new Ring();
        r.x = wx; r.y = wy;
        r.radius = 0.2f; r.maxRadius = 1.7f;
        r.life = 0.22f; r.maxLife = 0.22f;
        r.color.set(1f, 0.94f, 0.42f, 1f);
        rings.add(r);
        spawnBurst(wx, wy, 14, new Color(1f, 0.94f, 0.42f, 1f), 3f, 10f, 0.28f, 2f, -10f);
        spawnBurst(wx, wy, 6, new Color(0.58f, 0.97f, 1f, 1f), 4f, 9f, 0.24f, 2f, -4f);
    }

    public void spawnBlockEffect(float wx, float wy) {
        spawnBurst(wx, wy, 9, new Color(0.95f, 0.72f, 0.25f, 1f), 2.5f, 7f, 0.22f, 2f, -16f);
    }

    public void spawnPogoEffect(float wx, float wy) {
        Ring r = new Ring();
        r.x = wx; r.y = wy;
        r.radius = 0.15f; r.maxRadius = 1.25f;
        r.life = 0.18f; r.maxLife = 0.18f;
        r.color.set(1f, 0.92f, 0.45f, 1f);
        rings.add(r);
        spawnBurst(wx, wy, 10, new Color(1f, 0.90f, 0.38f, 1f), 2.5f, 7.5f, 0.24f, 2f, -12f);
        spawnBurst(wx, wy, 5, new Color(0.55f, 0.95f, 1f, 1f), 2f, 6f, 0.20f, 2f, -6f);
    }

    public void spawnStoneShatter(float wx, float wy) {
        spawnBurst(wx, wy, 14, new Color(0.76f, 0.50f, 0.32f, 1f), 2.5f, 8.5f, 0.36f, 3f, -24f);
        spawnBurst(wx, wy, 6, new Color(0.95f, 0.78f, 0.48f, 1f), 2f, 6.5f, 0.28f, 2f, -18f);
    }

    public void spawnDashBurst(float wx, float wy, int facing) {
        Ring r = new Ring();
        r.x = wx; r.y = wy;
        r.radius = 0.15f; r.maxRadius = 1.45f;
        r.life = 0.18f; r.maxLife = 0.18f;
        r.color.set(0.32f, 0.94f, 0.96f, 1f);
        rings.add(r);
        for (int i = 0; i < 10; i++) {
            Particle p = new Particle();
            p.x = wx - facing * MathUtils.random(0.05f, 0.35f);
            p.y = wy + MathUtils.random(-0.45f, 0.45f);
            p.vx = -facing * MathUtils.random(3.5f, 8.5f);
            p.vy = MathUtils.random(-1.8f, 1.8f);
            p.life = MathUtils.random(0.14f, 0.24f);
            p.maxLife = p.life;
            p.size = MathUtils.random(2f, 3.2f);
            p.gravity = -2f;
            p.color.set(i % 3 == 0 ? Color.WHITE : new Color(0.35f, 0.92f, 0.96f, 1f));
            particles.add(p);
        }
    }

    public void spawnDashTrail(float wx, float wy, int facing) {
        for (int i = 0; i < 3; i++) {
            Particle p = new Particle();
            p.x = wx - facing * MathUtils.random(0.15f, 0.45f);
            p.y = wy + MathUtils.random(-0.42f, 0.42f);
            p.vx = -facing * MathUtils.random(1.5f, 4.0f);
            p.vy = MathUtils.random(-0.8f, 0.8f);
            p.life = MathUtils.random(0.10f, 0.18f);
            p.maxLife = p.life;
            p.size = 2.2f;
            p.gravity = 0f;
            p.color.set(i == 0 ? Color.WHITE : new Color(0.28f, 0.88f, 0.94f, 0.92f));
            particles.add(p);
        }
    }

    public void spawnGeyserSplash(float wx, float wy, int count) {
        for (int i = 0; i < count; i++) {
            Particle p = new Particle();
            p.x = wx + MathUtils.random(-0.45f, 0.45f);
            p.y = wy + MathUtils.random(-0.15f, 0.25f);
            p.vx = MathUtils.random(-2.2f, 2.2f);
            p.vy = MathUtils.random(2.5f, 6.2f);
            p.life = MathUtils.random(0.18f, 0.34f);
            p.maxLife = p.life;
            p.size = MathUtils.random(1.8f, 2.8f);
            p.gravity = -14f;
            p.color.set(i % 2 == 0 ? new Color(0.76f, 0.98f, 1f, 0.95f) : new Color(0.24f, 0.84f, 0.88f, 0.92f));
            particles.add(p);
        }
    }

    public void spawnDust(float wx, float wy, int count) {
        spawnBurst(wx, wy, count, new Color(0.92f, 0.89f, 0.78f, 0.9f), 0.8f, 3.0f, 0.24f, 2f, -3f);
    }

    public void spawnCrystalShatter(float wx, float wy) {
        spawnBurst(wx, wy, 18, new Color(0.45f, 0.92f, 1f, 1f), 3f, 9.5f, 0.42f, 3f, -22f);
        spawnBurst(wx, wy, 6, Color.WHITE, 2f, 6f, 0.30f, 2f, -15f);
    }

    public void spawnDeathBurst(float wx, float wy) {
        spawnBurst(wx, wy, 20, new Color(1f, 0.38f, 0.38f, 1f), 3f, 10f, 0.35f, 3f, -18f);
        spawnBurst(wx, wy, 10, new Color(1f, 0.92f, 0.6f, 1f), 2f, 8f, 0.30f, 2f, -10f);
    }

    public void update(float dt) {
        for (int i = particles.size - 1; i >= 0; i--) {
            Particle p = particles.get(i);
            p.life -= dt;
            if (p.life <= 0f) {
                particles.removeIndex(i);
                continue;
            }
            p.vy += p.gravity * dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
        }
        for (int i = rings.size - 1; i >= 0; i--) {
            Ring r = rings.get(i);
            r.life -= dt;
            if (r.life <= 0f) {
                rings.removeIndex(i);
                continue;
            }
            float prog = 1f - (r.life / r.maxLife);
            r.radius = MathUtils.lerp(0.2f, r.maxRadius, prog);
        }
    }

    public void render(SpriteBatch batch, Assets assets) {
        float ppm = GameConfig.PPM;
        for (Particle p : particles) {
            float alpha = MathUtils.clamp(p.life / p.maxLife, 0f, 1f);
            batch.setColor(p.color.r, p.color.g, p.color.b, alpha * p.color.a);
            float sz = p.size * (0.5f + 0.5f * alpha);
            batch.draw(assets.whitePixel, p.x * ppm - sz * 0.5f, p.y * ppm - sz * 0.5f, sz, sz);
        }
        // Pixel square-ring burst on parry
        for (Ring r : rings) {
            float alpha = MathUtils.clamp(r.life / r.maxLife, 0f, 1f);
            batch.setColor(r.color.r, r.color.g, r.color.b, alpha);
            float rad = r.radius * ppm;
            float cx = r.x * ppm;
            float cy = r.y * ppm;
            int segs = 12;
            for (int k = 0; k < segs; k++) {
                float a = (MathUtils.PI2 * k) / segs;
                float px = cx + MathUtils.cos(a) * rad;
                float py = cy + MathUtils.sin(a) * rad;
                batch.draw(assets.whitePixel, px - 1.5f, py - 1.5f, 3f, 3f);
            }
        }
        batch.setColor(Color.WHITE);
    }
}

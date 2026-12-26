package com.shieldpath.world;

import com.badlogic.gdx.physics.box2d.*;
import com.shieldpath.config.GameConfig;

/**
 * Location 4 & 5 Crumbling Cliff Slab ('X'):
 * Shakes for 0.60s when stepped on, shatters cleanly (disabling collision),
 * then reforms after 2.20s so the player can never soft-lock.
 */
public class CrumblePlatform {
    public enum State { SOLID, SHAKING, BROKEN }

    public final int x0, x1, gy;
    public final Body body;
    public final Fixture fixture;
    public State state = State.SOLID;
    public float timer = 0f;

    public CrumblePlatform(World world, int x0, int x1, int gy) {
        this.x0 = x0;
        this.x1 = x1;
        this.gy = gy;

        float w = (x1 - x0 + 1);
        float h = 0.56f;
        float cx = x0 + w * 0.5f;
        float cy = gy + 0.5f + h * 0.5f - 0.06f;

        BodyDef bd = new BodyDef();
        bd.type = BodyDef.BodyType.StaticBody;
        bd.position.set(cx, cy);
        body = world.createBody(bd);
        body.setUserData(this);

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(w * 0.5f, h * 0.5f);
        FixtureDef fd = new FixtureDef();
        fd.shape = shape;
        fd.friction = 0.0f;
        fd.filter.categoryBits = GameConfig.BIT_GROUND;
        fd.filter.maskBits = (short) (
            GameConfig.BIT_PLAYER | GameConfig.BIT_SENSOR |
            GameConfig.BIT_ENEMY | GameConfig.BIT_BOULDER |
            GameConfig.BIT_ARROW_ENEMY | GameConfig.BIT_ARROW_PARRIED
        );
        fixture = body.createFixture(fd);
        fixture.setUserData(this);
        shape.dispose();
    }

    public void triggerShake() {
        if (state == State.SOLID) {
            state = State.SHAKING;
            timer = GameConfig.CRUMBLE_SHAKE_TIME;
        }
    }

    private static final short ACTIVE_MASK = (short) (
        GameConfig.BIT_PLAYER | GameConfig.BIT_SENSOR |
        GameConfig.BIT_ENEMY | GameConfig.BIT_BOULDER |
        GameConfig.BIT_ARROW_ENEMY | GameConfig.BIT_ARROW_PARRIED
    );

    private void setSolidCollision(boolean solid) {
        Filter f = fixture.getFilterData();
        f.maskBits = solid ? ACTIVE_MASK : 0;
        fixture.setFilterData(f);
    }

    public void update(float dt, GameWorld gw) {
        if (state == State.SHAKING) {
            timer -= dt;
            if (timer <= 0f) {
                state = State.BROKEN;
                timer = GameConfig.CRUMBLE_RESPAWN_TIME;
                setSolidCollision(false);
                for (int x = x0; x <= x1; x++) {
                    gw.particles.spawnStoneShatter(x + 0.5f, gy + 0.72f);
                }
                gw.onCrumbleBreak();
            }
        } else if (state == State.BROKEN) {
            timer -= dt;
            if (timer <= 0f) {
                state = State.SOLID;
                setSolidCollision(true);
            }
        }
    }
}

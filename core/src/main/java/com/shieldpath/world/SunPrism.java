package com.shieldpath.world;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.*;
import com.shieldpath.config.GameConfig;

/**
 * Location 5 Golden Sun Prism ('/' and '\'):
 * Ancient sky-citadel mirror that redirects parried Sun-Arrows strictly 90 degrees
 * around corners to smash hidden crystal barriers and hit recessed royal targets!
 */
public class SunPrism {
    public final int gx, gy;
    public final boolean slash; // true = '/', false = '\'
    public final Body body;
    public float flashTimer = 0f;
    private ArrowProjectile lastArrow = null;
    private float ignoreTimer = 0f;

    public SunPrism(World world, int gx, int gy, boolean slash) {
        this.gx = gx;
        this.gy = gy;
        this.slash = slash;

        BodyDef bd = new BodyDef();
        bd.type = BodyDef.BodyType.StaticBody;
        bd.position.set(gx + 0.5f, gy + 0.5f);
        body = world.createBody(bd);
        body.setUserData(this);

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(0.42f, 0.42f);
        FixtureDef fd = new FixtureDef();
        fd.shape = shape;
        fd.isSensor = true;
        fd.filter.categoryBits = GameConfig.BIT_TARGET;
        fd.filter.maskBits = GameConfig.BIT_ARROW_PARRIED;
        body.createFixture(fd).setUserData(this);
        shape.dispose();
    }

    public void update(float dt) {
        if (flashTimer > 0f) flashTimer = Math.max(0f, flashTimer - dt);
        if (ignoreTimer > 0f) {
            ignoreTimer = Math.max(0f, ignoreTimer - dt);
            if (ignoreTimer <= 0f) lastArrow = null;
        }
    }

    public boolean deflectArrow(ArrowProjectile arrow) {
        if (!arrow.parried || arrow.markedForRemoval) return false;
        if (arrow == lastArrow && ignoreTimer > 0f) return false;

        Vector2 v = arrow.body.getLinearVelocity();
        float spd = Math.max(GameConfig.ARROW_SPEED_PARRIED, v.len());
        float nvx, nvy;

        if (Math.abs(v.x) >= Math.abs(v.y)) {
            // Incoming horizontal
            if (v.x > 0f) {
                nvx = 0f;
                nvy = slash ? spd : -spd;   // '/' right->up, '\' right->down
            } else {
                nvx = 0f;
                nvy = slash ? -spd : spd;   // '/' left->down, '\' left->up
            }
        } else {
            // Incoming vertical
            if (v.y > 0f) {
                nvx = slash ? spd : -spd;   // '/' up->right, '\' up->left
                nvy = 0f;
            } else {
                nvx = slash ? -spd : spd;   // '/' down->left, '\' down->right
                nvy = 0f;
            }
        }

        arrow.body.setTransform(gx + 0.5f, gy + 0.5f, 0f);
        arrow.body.setLinearVelocity(nvx, nvy);
        arrow.lifeTimer = 4.0f;
        lastArrow = arrow;
        ignoreTimer = 0.14f;
        flashTimer = 0.25f;
        return true;
    }
}

package com.shieldpath.world;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.*;
import com.shieldpath.config.GameConfig;

/**
 * Box2D projectile fired by archers.
 * When parried by the hero's shield, flips into an empowered golden-cyan projectile
 * that kills enemies, shatters fragile crystals, and triggers target buttons!
 */
public class ArrowProjectile {
    public final Body body;
    public final Fixture fixture;
    public boolean parried = false;
    public boolean markedForRemoval = false;
    public float lifeTimer = 6.0f;

    public ArrowProjectile(World world, float x, float y, float vx, float vy) {
        BodyDef bd = new BodyDef();
        bd.type = BodyDef.BodyType.DynamicBody;
        bd.position.set(x, y);
        bd.bullet = true;
        bd.gravityScale = 0f;
        bd.fixedRotation = true;
        body = world.createBody(bd);
        body.setUserData(this);
        body.setLinearVelocity(vx, vy);

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(0.36f, 0.14f);
        FixtureDef fd = new FixtureDef();
        fd.shape = shape;
        fd.isSensor = true;
        fd.filter.categoryBits = GameConfig.BIT_ARROW_ENEMY;
        fd.filter.maskBits = (short) (GameConfig.BIT_GROUND | GameConfig.BIT_PLAYER | GameConfig.BIT_CRYSTAL);
        fixture = body.createFixture(fd);
        fixture.setUserData(this);
        shape.dispose();
    }

    public void reflect(float newVx, float newVy) {
        parried = true;
        lifeTimer = 5.0f;
        body.setLinearVelocity(newVx, newVy);

        Filter f = fixture.getFilterData();
        f.categoryBits = GameConfig.BIT_ARROW_PARRIED;
        f.maskBits = (short) (GameConfig.BIT_GROUND | GameConfig.BIT_ENEMY | GameConfig.BIT_TARGET | GameConfig.BIT_CRYSTAL);
        fixture.setFilterData(f);
    }

    public float getAngleDeg() {
        Vector2 v = body.getLinearVelocity();
        return MathUtils.atan2(v.y, v.x) * MathUtils.radiansToDegrees;
    }

    public float getX() { return body.getPosition().x; }
    public float getY() { return body.getPosition().y; }
}

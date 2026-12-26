package com.shieldpath.world;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.*;
import com.shieldpath.config.GameConfig;

/**
 * Real Box2D Dynamic CircleShape Quarry Boulder.
 * Rolls continuously from a BoulderSpawner chute; players can:
 *  - Shield Bounce / Pogo off its top for a high springboard launch!
 *  - Block it safely (shatters with knockback)
 *  - Parry it back at high speed to smash crystals, targets, or enemies!
 */
public class RollingBoulder {
    public final Body body;
    public final BoulderSpawner owner;
    public int dir; // -1 left, +1 right
    public boolean parried = false;
    public boolean markedForRemoval = false;
    public float lifeTimer = 10.0f;
    private float stuckTimer = 0f;

    public RollingBoulder(World world, BoulderSpawner owner, float x, float y, int dir) {
        this.owner = owner;
        this.dir = dir;

        BodyDef bd = new BodyDef();
        bd.type = BodyDef.BodyType.DynamicBody;
        bd.position.set(x, y);
        bd.bullet = true;
        body = world.createBody(bd);
        body.setUserData(this);

        CircleShape circle = new CircleShape();
        circle.setRadius(GameConfig.BOULDER_RADIUS);
        FixtureDef fd = new FixtureDef();
        fd.shape = circle;
        fd.density = 1.8f;
        fd.friction = 0.25f;
        fd.restitution = 0.08f;
        fd.filter.categoryBits = GameConfig.BIT_BOULDER;
        fd.filter.maskBits = (short) (
            GameConfig.BIT_GROUND | GameConfig.BIT_PLAYER | GameConfig.BIT_SENSOR |
            GameConfig.BIT_ENEMY | GameConfig.BIT_CRYSTAL | GameConfig.BIT_TARGET
        );
        body.createFixture(fd).setUserData(this);
        circle.dispose();

        body.setLinearVelocity(dir * GameConfig.BOULDER_SPEED, 0f);
        body.setAngularVelocity(-dir * GameConfig.BOULDER_SPEED / GameConfig.BOULDER_RADIUS);
    }

    public void reflectBack(int newDir) {
        this.dir = newDir;
        this.parried = true;
        this.lifeTimer = 4.5f;
        this.stuckTimer = 0f;
        body.setLinearVelocity(newDir * GameConfig.BOULDER_PARRIED_SPEED, 1.8f);
        body.setAngularVelocity(-newDir * GameConfig.BOULDER_PARRIED_SPEED / GameConfig.BOULDER_RADIUS);
    }

    public void update(float dt) {
        if (markedForRemoval) return;
        lifeTimer -= dt;
        if (lifeTimer <= 0f || getY() < -2f) {
            markedForRemoval = true;
            return;
        }

        Vector2 v = body.getLinearVelocity();
        float targetSpeed = dir * (parried ? GameConfig.BOULDER_PARRIED_SPEED : GameConfig.BOULDER_SPEED);
        // Gently sustain rolling momentum along flat ledges & bridges
        if (Math.abs(v.x) < 0.75f) {
            stuckTimer += dt;
            if (stuckTimer > 0.22f) {
                markedForRemoval = true;
                return;
            }
        } else {
            stuckTimer = 0f;
        }

        float accel = parried ? 26f : 14f;
        float nextVx = v.x;
        if (nextVx < targetSpeed) nextVx = Math.min(targetSpeed, nextVx + accel * dt);
        else if (nextVx > targetSpeed) nextVx = Math.max(targetSpeed, nextVx - accel * dt);
        body.setLinearVelocity(nextVx, v.y);
        body.setAngularVelocity(-nextVx / GameConfig.BOULDER_RADIUS);
    }

    public float getX() { return body.getPosition().x; }
    public float getY() { return body.getPosition().y; }
    public float getAngleDeg() { return (float) Math.toDegrees(body.getAngle()); }
}

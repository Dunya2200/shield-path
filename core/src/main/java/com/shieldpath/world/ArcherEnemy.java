package com.shieldpath.world;

import com.badlogic.gdx.physics.box2d.*;
import com.shieldpath.config.GameConfig;

/**
 * Forest Goblin Archer: aims with a clear 0.38s golden telegraph glint,
 * then fires an ArrowProjectile. Eliminated when hit by a parried arrow.
 */
public class ArcherEnemy {
    public final Body body;
    public int facing; // -1 left, +1 right
    public boolean alive = true;
    public boolean markedForRemoval = false;

    private float fireTimer;
    private float recoilTimer = 0f;

    public ArcherEnemy(World world, float x, float y, int facing) {
        this(world, x, y, facing, 0f);
    }

    public ArcherEnemy(World world, float x, float y, int facing, float extraDelay) {
        this.facing = facing;
        // Slight initial stagger so first shot arrives smoothly (and twin archers create a crisp rhythm)
        this.fireTimer = GameConfig.ARCHER_FIRE_INTERVAL * 0.55f + extraDelay;

        BodyDef bd = new BodyDef();
        bd.type = BodyDef.BodyType.StaticBody;
        bd.position.set(x, y);
        body = world.createBody(bd);
        body.setUserData(this);

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(0.38f, 0.62f);
        FixtureDef fd = new FixtureDef();
        fd.shape = shape;
        fd.isSensor = true;
        fd.filter.categoryBits = GameConfig.BIT_ENEMY;
        fd.filter.maskBits = (short) (
            GameConfig.BIT_PLAYER | GameConfig.BIT_SENSOR |
            GameConfig.BIT_ARROW_PARRIED | GameConfig.BIT_BOULDER
        );
        body.createFixture(fd).setUserData(this);
        shape.dispose();
    }

    public void update(float dt, GameWorld gw) {
        if (!alive) return;
        if (recoilTimer > 0f) recoilTimer = Math.max(0f, recoilTimer - dt);

        fireTimer -= dt;
        if (fireTimer <= 0f) {
            fireTimer = GameConfig.ARCHER_FIRE_INTERVAL;
            recoilTimer = 0.22f;
            float spawnX = body.getPosition().x + facing * 0.58f;
            float spawnY = body.getPosition().y + 0.08f;
            gw.spawnEnemyArrow(spawnX, spawnY, facing * GameConfig.ARROW_SPEED_ENEMY, 0f);
        }
    }

    /** 0=idle, 1=aiming, 2=telegraph glint, 3=recoil */
    public int getAnimFrame() {
        if (recoilTimer > 0f) return 3;
        if (fireTimer <= GameConfig.ARCHER_TELEGRAPH_TIME) return 2;
        if (fireTimer <= GameConfig.ARCHER_TELEGRAPH_TIME + 0.55f) return 1;
        return 0;
    }

    public boolean isTelegraphing() {
        return alive && fireTimer <= GameConfig.ARCHER_TELEGRAPH_TIME;
    }

    public float getX() { return body.getPosition().x; }
    public float getY() { return body.getPosition().y; }
}

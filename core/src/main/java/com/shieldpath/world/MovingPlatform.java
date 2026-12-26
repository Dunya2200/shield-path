package com.shieldpath.world;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.*;
import com.shieldpath.config.GameConfig;

/**
 * Location 3 Moving Platform ('M' horizontal patrol, 'm' vertical patrol).
 * Uses a Box2D KinematicBody with automatically clamped clear corridor so it never clips walls.
 */
public class MovingPlatform {
    public static final float WIDTH = 3.0f;
    public static final float HEIGHT = 0.56f;

    public final Body body;
    public final boolean vertical;
    public final float minCoord;
    public final float maxCoord;
    public final float speed;
    public int dir = 1;
    public float vx = 0f;
    public float vy = 0f;

    public MovingPlatform(World world, int gx, int gy, boolean vertical, LevelData level) {
        this.vertical = vertical;
        this.speed = GameConfig.MOVING_PLAT_SPEED;

        float startX = gx + 0.5f;
        float startY = gy + 0.5f;

        if (!vertical) {
            // Measure open horizontal clearance left & right (platform half-width = 1.5 tiles)
            float leftLimit = startX - 2.5f;
            float rightLimit = startX + 2.5f;
            for (int dx = 1; dx <= 4; dx++) {
                char cl = level.tileAt(gx - dx, gy);
                if (cl == '#' || cl == 'S' || cl == 'D') {
                    leftLimit = Math.max(leftLimit, (gx - dx + 1) + WIDTH * 0.5f + 0.12f);
                    break;
                }
            }
            for (int dx = 1; dx <= 4; dx++) {
                char cr = level.tileAt(gx + dx, gy);
                if (cr == '#' || cr == 'S' || cr == 'D') {
                    rightLimit = Math.min(rightLimit, (gx + dx) - WIDTH * 0.5f - 0.12f);
                    break;
                }
            }
            if (leftLimit > rightLimit) {
                leftLimit = startX;
                rightLimit = startX;
            }
            this.minCoord = leftLimit;
            this.maxCoord = rightLimit;
        } else {
            // Measure open vertical clearance down & up
            float lowLimit = startY - 2.0f;
            float highLimit = startY + 2.0f;
            for (int dy = 1; dy <= 3; dy++) {
                if (isBlockedRow(level, gx, gy - dy)) {
                    lowLimit = Math.max(lowLimit, (gy - dy + 1) + HEIGHT * 0.5f + 0.15f);
                    break;
                }
            }
            for (int dy = 1; dy <= 3; dy++) {
                if (isBlockedRow(level, gx, gy + dy)) {
                    highLimit = Math.min(highLimit, (gy + dy) - HEIGHT * 0.5f - 0.15f);
                    break;
                }
            }
            if (lowLimit > highLimit) {
                lowLimit = startY;
                highLimit = startY;
            }
            this.minCoord = lowLimit;
            this.maxCoord = highLimit;
        }

        BodyDef bd = new BodyDef();
        bd.type = BodyDef.BodyType.KinematicBody;
        bd.position.set(startX, startY);
        bd.fixedRotation = true;
        body = world.createBody(bd);
        body.setUserData(this);

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(WIDTH * 0.5f, HEIGHT * 0.5f);
        FixtureDef fd = new FixtureDef();
        fd.shape = shape;
        fd.friction = 0.0f;
        fd.filter.categoryBits = GameConfig.BIT_GROUND;
        fd.filter.maskBits = (short) (
            GameConfig.BIT_PLAYER | GameConfig.BIT_SENSOR |
            GameConfig.BIT_ENEMY | GameConfig.BIT_BOULDER |
            GameConfig.BIT_ARROW_ENEMY | GameConfig.BIT_ARROW_PARRIED
        );
        body.createFixture(fd).setUserData(this);
        shape.dispose();
    }

    private boolean isBlockedRow(LevelData level, int cx, int y) {
        if (y <= 0 || y >= level.height - 1) return true;
        for (int dx = -1; dx <= 1; dx++) {
            char c = level.tileAt(cx + dx, y);
            if (c == '#' || c == 'S' || c == '^' || c == 'v') return true;
        }
        return false;
    }

    public void update(float dt) {
        Vector2 pos = body.getPosition();
        if (maxCoord - minCoord < 0.15f) {
            vx = 0f;
            vy = 0f;
            body.setLinearVelocity(0f, 0f);
            return;
        }
        if (!vertical) {
            if (pos.x >= maxCoord && dir > 0) dir = -1;
            else if (pos.x <= minCoord && dir < 0) dir = 1;
            vx = dir * speed;
            vy = 0f;
        } else {
            if (pos.y >= maxCoord && dir > 0) dir = -1;
            else if (pos.y <= minCoord && dir < 0) dir = 1;
            vx = 0f;
            vy = dir * speed;
        }
        body.setLinearVelocity(vx, vy);
    }

    public float getX() { return body.getPosition().x; }
    public float getY() { return body.getPosition().y; }
}

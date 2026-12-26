package com.shieldpath.world;

import com.badlogic.gdx.physics.box2d.*;
import com.shieldpath.config.GameConfig;

/**
 * Solid blocking door that opens when all TargetButtons in the room are activated.
 */
public class Door {
    public final Body body;
    public final Fixture fixture;
    public final int gx, gy;
    public boolean open = false;

    public Door(World world, int gx, int gy) {
        this.gx = gx;
        this.gy = gy;
        BodyDef bd = new BodyDef();
        bd.type = BodyDef.BodyType.StaticBody;
        bd.position.set(gx + 0.5f, gy + 0.5f);
        body = world.createBody(bd);
        body.setUserData(this);

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(0.38f, 0.5f);
        FixtureDef fd = new FixtureDef();
        fd.shape = shape;
        fd.filter.categoryBits = GameConfig.BIT_GROUND;
        fd.filter.maskBits = (short) (
            GameConfig.BIT_PLAYER | GameConfig.BIT_SENSOR |
            GameConfig.BIT_ARROW_ENEMY | GameConfig.BIT_ARROW_PARRIED |
            GameConfig.BIT_BOULDER | GameConfig.BIT_ENEMY
        );
        fixture = body.createFixture(fd);
        fixture.setUserData(this);
        shape.dispose();
    }

    public void setOpen(boolean open) {
        if (this.open == open) return;
        this.open = open;
        fixture.setSensor(open);
    }
}

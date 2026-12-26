package com.shieldpath.world;

import com.badlogic.gdx.physics.box2d.*;
import com.shieldpath.config.GameConfig;

/**
 * Solid crystalline barrier that shatters when struck by a parried arrow.
 */
public class FragileCrystal {
    public final Body body;
    public final int gx, gy;
    public boolean shattered = false;
    public boolean markedForRemoval = false;

    public FragileCrystal(World world, int gx, int gy) {
        this.gx = gx;
        this.gy = gy;
        BodyDef bd = new BodyDef();
        bd.type = BodyDef.BodyType.StaticBody;
        bd.position.set(gx + 0.5f, gy + 0.5f);
        body = world.createBody(bd);
        body.setUserData(this);

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(0.46f, 0.48f);
        FixtureDef fd = new FixtureDef();
        fd.shape = shape;
        fd.filter.categoryBits = GameConfig.BIT_CRYSTAL;
        fd.filter.maskBits = (short) (
            GameConfig.BIT_PLAYER | GameConfig.BIT_SENSOR |
            GameConfig.BIT_ARROW_ENEMY | GameConfig.BIT_ARROW_PARRIED |
            GameConfig.BIT_BOULDER
        );
        body.createFixture(fd).setUserData(this);
        shape.dispose();
    }
}

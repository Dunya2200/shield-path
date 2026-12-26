package com.shieldpath.world;

import com.badlogic.gdx.physics.box2d.*;
import com.shieldpath.config.GameConfig;

/**
 * Target button triggered by a parried arrow. Activating all buttons opens level doors.
 */
public class TargetButton {
    public final Body body;
    public final int gx, gy;
    public boolean activated = false;

    public TargetButton(World world, int gx, int gy) {
        this.gx = gx;
        this.gy = gy;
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
        fd.filter.maskBits = (short) (GameConfig.BIT_ARROW_PARRIED | GameConfig.BIT_BOULDER);
        body.createFixture(fd).setUserData(this);
        shape.dispose();
    }
}

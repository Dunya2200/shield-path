package com.shieldpath.world;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.*;
import com.badlogic.gdx.physics.box2d.joints.RevoluteJointDef;
import com.badlogic.gdx.utils.Array;
import com.shieldpath.config.GameConfig;

/**
 * Real Box2D RevoluteJoint suspension bridge spanning contiguous '~' tiles.
 * Planks sag and sway naturally under the Shieldbearer's boots and rolling boulders
 * while angle limits & angular damping keep the physics rock-solid and fair.
 */
public class SwingBridge {
    public final Array<Body> planks = new Array<>();
    public final float leftAnchorX, leftAnchorY;
    public final float rightAnchorX, rightAnchorY;

    public SwingBridge(World world, int x0, int x1, int gy) {
        float plankY = gy + 0.78f;
        this.leftAnchorX = x0;
        this.leftAnchorY = plankY;
        this.rightAnchorX = x1 + 1f;
        this.rightAnchorY = plankY;

        Body leftAnchor = createAnchor(world, leftAnchorX, leftAnchorY);
        Body rightAnchor = createAnchor(world, rightAnchorX, rightAnchorY);

        Body prev = leftAnchor;
        int count = x1 - x0 + 1;

        for (int i = 0; i < count; i++) {
            float cx = x0 + i + 0.5f;
            BodyDef bd = new BodyDef();
            bd.type = BodyDef.BodyType.DynamicBody;
            bd.position.set(cx, plankY);
            bd.linearDamping = 0.85f;
            bd.angularDamping = 5.5f;
            Body plank = world.createBody(bd);
            plank.setUserData("ground");

            PolygonShape shape = new PolygonShape();
            shape.setAsBox(0.52f, 0.17f);
            FixtureDef fd = new FixtureDef();
            fd.shape = shape;
            fd.density = 2.6f;
            fd.friction = 0.35f;
            fd.restitution = 0.0f;
            fd.filter.categoryBits = GameConfig.BIT_GROUND;
            fd.filter.maskBits = (short) (
                GameConfig.BIT_PLAYER | GameConfig.BIT_SENSOR |
                GameConfig.BIT_ENEMY | GameConfig.BIT_BOULDER |
                GameConfig.BIT_ARROW_ENEMY | GameConfig.BIT_ARROW_PARRIED
            );
            plank.createFixture(fd).setUserData("bridge_plank");
            shape.dispose();

            RevoluteJointDef rjd = new RevoluteJointDef();
            rjd.initialize(prev, plank, new Vector2(x0 + i, plankY));
            rjd.collideConnected = false;
            rjd.enableLimit = true;
            rjd.lowerAngle = -0.26f;
            rjd.upperAngle = 0.26f;
            world.createJoint(rjd);

            planks.add(plank);
            prev = plank;
        }

        // Tie final plank to right anchor pin
        RevoluteJointDef endJoint = new RevoluteJointDef();
        endJoint.initialize(prev, rightAnchor, new Vector2(rightAnchorX, plankY));
        endJoint.collideConnected = false;
        endJoint.enableLimit = true;
        endJoint.lowerAngle = -0.26f;
        endJoint.upperAngle = 0.26f;
        world.createJoint(endJoint);
    }

    private Body createAnchor(World world, float x, float y) {
        BodyDef bd = new BodyDef();
        bd.type = BodyDef.BodyType.StaticBody;
        bd.position.set(x, y);
        return world.createBody(bd);
    }
}

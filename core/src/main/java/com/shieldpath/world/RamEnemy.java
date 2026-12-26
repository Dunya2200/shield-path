package com.shieldpath.world;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.*;
import com.shieldpath.config.GameConfig;

/**
 * Horned Quarry Ram Enemy ('R' facing left, 'r' facing right).
 * Patrols ledges safely (turns at walls, cliffs & spikes), telegraphs & charges when
 * spotting the hero, and interacts strictly through Shield defense:
 *  - Front Block: knocks player back safely and stuns the Ram (1.45s)
 *  - Front Parry: slides Ram back & stuns longer (2.50s) with golden hitstop
 *  - Pogo from above: launches hero high & stuns the Ram (1.25s)
 *  - Parried arrow / parried boulder: defeats the Ram!
 */
public class RamEnemy {
    public enum State { PATROL, TELEGRAPH, CHARGE, STUNNED }

    public final Body body;
    public int facing; // -1 left, +1 right
    public State state = State.PATROL;
    public boolean alive = true;
    public boolean markedForRemoval = false;

    private float stateTimer = 0f;
    private float chargeCooldown = 0f;
    private float animTimer = 0f;

    public RamEnemy(World world, float x, float y, int facing) {
        this.facing = facing;

        BodyDef bd = new BodyDef();
        bd.type = BodyDef.BodyType.DynamicBody;
        bd.position.set(x, y);
        bd.fixedRotation = true;
        body = world.createBody(bd);
        body.setUserData(this);

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(0.46f, 0.44f);
        FixtureDef fd = new FixtureDef();
        fd.shape = shape;
        fd.density = 2.0f;
        fd.friction = 0.0f;
        fd.restitution = 0.0f;
        fd.filter.categoryBits = GameConfig.BIT_ENEMY;
        fd.filter.maskBits = (short) (
            GameConfig.BIT_GROUND | GameConfig.BIT_PLAYER | GameConfig.BIT_SENSOR |
            GameConfig.BIT_ARROW_PARRIED | GameConfig.BIT_BOULDER
        );
        body.createFixture(fd).setUserData(this);
        shape.dispose();
    }

    public boolean isStunned() {
        return state == State.STUNNED;
    }

    public void stun(float duration, float pushVx) {
        state = State.STUNNED;
        stateTimer = duration;
        chargeCooldown = 0.65f;
        Vector2 v = body.getLinearVelocity();
        body.setLinearVelocity(pushVx, Math.max(v.y, 1.5f));
    }

    public void update(float dt, GameWorld gw) {
        if (!alive || markedForRemoval) return;
        animTimer += dt;
        if (chargeCooldown > 0f) chargeCooldown = Math.max(0f, chargeCooldown - dt);

        Vector2 pos = body.getPosition();
        Vector2 vel = body.getLinearVelocity();
        float vx = vel.x;

        switch (state) {
            case STUNNED: {
                stateTimer -= dt;
                // Smooth friction slide to stop
                vx *= Math.max(0f, 1f - 8f * dt);
                if (stateTimer <= 0f) {
                    state = State.PATROL;
                }
                break;
            }
            case TELEGRAPH: {
                vx = 0f;
                stateTimer -= dt;
                if (stateTimer <= 0f) {
                    state = State.CHARGE;
                    stateTimer = 1.05f;
                }
                break;
            }
            case CHARGE: {
                stateTimer -= dt;
                if (!canMoveForward(gw.level, pos.x, pos.y, facing)) {
                    facing = -facing;
                    state = State.PATROL;
                    chargeCooldown = 0.85f;
                    vx = 0f;
                } else {
                    vx = facing * GameConfig.RAM_CHARGE_SPEED;
                    if (stateTimer <= 0f) {
                        state = State.PATROL;
                        chargeCooldown = 0.85f;
                    }
                }
                break;
            }
            case PATROL:
            default: {
                if (!canMoveForward(gw.level, pos.x, pos.y, facing)) {
                    facing = -facing;
                }
                vx = facing * GameConfig.RAM_PATROL_SPEED;

                // Spot hero on same ledge to telegraph a charge
                if (chargeCooldown <= 0f && gw.player != null && gw.player.alive) {
                    float dx = gw.player.getX() - pos.x;
                    float dy = Math.abs(gw.player.getY() - pos.y);
                    if (dy < 1.35f && Math.abs(dx) > 1.2f && Math.abs(dx) < 9.5f
                            && hasClearLine(gw.level, pos.x, pos.y, gw.player.getX())) {
                        facing = dx >= 0 ? 1 : -1;
                        if (canMoveForward(gw.level, pos.x, pos.y, facing)) {
                            state = State.TELEGRAPH;
                            stateTimer = GameConfig.RAM_TELEGRAPH_TIME;
                            vx = 0f;
                        }
                    }
                }
                break;
            }
        }

        body.setLinearVelocity(vx, vel.y);
    }

    private boolean canMoveForward(LevelData lv, float x, float y, int dir) {
        int aheadX = (int) Math.floor(x + dir * 0.62f);
        int curY = (int) Math.floor(y);
        char front = lv.tileAt(aheadX, curY);
        if (lv.isSolidTerrain(aheadX, curY) || front == '^' || front == 'D' || front == 'C') {
            return false;
        }
        // Keep ram safely on its ledge (don't blindly walk off cliffs!)
        char belowAhead = lv.tileAt(aheadX, curY - 1);
        return lv.isSolidTerrain(aheadX, curY - 1) || belowAhead == '~';
    }

    private boolean hasClearLine(LevelData lv, float x0, float y, float x1) {
        int gx0 = (int) Math.floor(x0);
        int gx1 = (int) Math.floor(x1);
        int gy = (int) Math.floor(y);
        int step = Integer.compare(gx1, gx0);
        if (step == 0) return true;
        for (int gx = gx0 + step; gx != gx1; gx += step) {
            char c = lv.tileAt(gx, gy);
            if (lv.isSolidTerrain(gx, gy) || c == '^' || c == 'D' || c == 'C') return false;
            char below = lv.tileAt(gx, gy - 1);
            if (!lv.isSolidTerrain(gx, gy - 1) && below != '~') return false;
        }
        return true;
    }

    /** 0=patrol A, 1=patrol B, 2=telegraph/charge, 3=stunned */
    public int getAnimFrame() {
        if (state == State.STUNNED) return 3;
        if (state == State.TELEGRAPH || state == State.CHARGE) return 2;
        return ((int) (animTimer * 6f)) % 2;
    }

    public float getX() { return body.getPosition().x; }
    public float getY() { return body.getPosition().y; }
}

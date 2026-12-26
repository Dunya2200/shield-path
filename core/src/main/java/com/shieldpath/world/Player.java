package com.shieldpath.world;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.*;
import com.shieldpath.config.GameConfig;
import com.shieldpath.input.InputState;

/**
 * The Shieldbearer hero: Box2D body + foot/wall/pogo sensors, Coyote Time (ground-only, vy <= 0.35),
 * Wall Coyote Time, sticky Jump Buffer with buffered short-hop check, asymmetric fall gravity & apex hang,
 * one-way wooden platform support, Shield Glide, and strictly gated ShieldController.
 */
public class Player {
    public final Body body;
    public final ShieldController shield = new ShieldController();

    public int facing = 1; // +1 right, -1 left
    public boolean alive = true;
    public boolean reachedExit = false;

    // Contact counters managed by ContactListener
    public int groundContacts = 0;      // solid ground / stone / bridges / crystals / moving platforms
    public int woodContacts = 0;        // one-way wooden planks '=' (grounded only when not rising!)
    public int leftWallContacts = 0;
    public int rightWallContacts = 0;
    public MovingPlatform standingPlatform = null;

    // Game-feel timers
    private float coyoteTimer = 0f;
    private float wallCoyoteTimer = 0f;
    private int lastWallPushDir = 0;
    private float jumpBufferTimer = 0f;
    private float wallJumpLockTimer = 0f;
    private float knockbackLockTimer = 0f;
    public float pogoGraceTimer = 0f;
    private boolean wasGrounded = false;
    private float prevCarryVx = 0f;

    // Location 4+: Shield Glide
    public boolean isGliding = false;
    private boolean wasGliding = false;

    public float animTimer = 0f;

    public Player(World world, float spawnX, float spawnY) {
        BodyDef bd = new BodyDef();
        bd.type = BodyDef.BodyType.DynamicBody;
        bd.position.set(spawnX, spawnY);
        bd.fixedRotation = true;
        body = world.createBody(bd);
        body.setUserData(this);

        float hw = GameConfig.PLAYER_WIDTH * 0.5f;
        float hh = GameConfig.PLAYER_HEIGHT * 0.5f;

        PolygonShape hull = new PolygonShape();
        float bevel = 0.06f;
        hull.set(new float[]{
            -hw + bevel, -hh,
             hw - bevel, -hh,
             hw,         -hh + bevel,
             hw,          hh - bevel,
             hw - bevel,  hh,
            -hw + bevel,  hh,
            -hw,          hh - bevel,
            -hw,         -hh + bevel
        });
        FixtureDef fd = new FixtureDef();
        fd.shape = hull;
        fd.density = 1.0f;
        fd.friction = 0.0f;
        fd.restitution = 0.0f;
        fd.filter.categoryBits = GameConfig.BIT_PLAYER;
        fd.filter.maskBits = (short) (
            GameConfig.BIT_GROUND | GameConfig.BIT_HAZARD | GameConfig.BIT_ARROW_ENEMY |
            GameConfig.BIT_ENEMY | GameConfig.BIT_CRYSTAL | GameConfig.BIT_EXIT | GameConfig.BIT_BOULDER
        );
        body.createFixture(fd).setUserData("player_body");
        hull.dispose();

        addSensor(0f, -hh - 0.04f, hw * 0.86f, 0.09f, "player_foot",
            (short) (GameConfig.BIT_GROUND | GameConfig.BIT_CRYSTAL));
        addSensor(-hw - 0.07f, 0f, 0.11f, hh * 0.72f, "player_wall_left",
            (short) (GameConfig.BIT_GROUND | GameConfig.BIT_CRYSTAL));
        addSensor( hw + 0.07f, 0f, 0.11f, hh * 0.72f, "player_wall_right",
            (short) (GameConfig.BIT_GROUND | GameConfig.BIT_CRYSTAL));
        addSensor(0f, -hh - 0.16f, hw * 0.98f, 0.17f, "player_pogo",
            (short) (GameConfig.BIT_HAZARD | GameConfig.BIT_ENEMY | GameConfig.BIT_BOULDER));
    }

    private void addSensor(float cx, float cy, float hx, float hy, String tag, short mask) {
        PolygonShape s = new PolygonShape();
        s.setAsBox(hx, hy, new Vector2(cx, cy), 0f);
        FixtureDef fd = new FixtureDef();
        fd.shape = s;
        fd.isSensor = true;
        fd.filter.categoryBits = GameConfig.BIT_SENSOR;
        fd.filter.maskBits = mask;
        body.createFixture(fd).setUserData(tag);
        s.dispose();
    }

    public boolean isGrounded() {
        float vy = body.getLinearVelocity().y;
        return groundContacts > 0 || (woodContacts > 0 && vy <= 0.35f);
    }

    public boolean isWallSliding() {
        if (isGrounded()) return false;
        Vector2 v = body.getLinearVelocity();
        if (v.y >= 0.1f) return false;
        return leftWallContacts > 0 || rightWallContacts > 0;
    }

    public void update(float dt, InputState input, GameWorld gw) {
        if (!alive || reachedExit) return;

        animTimer += dt;
        Vector2 vel = body.getLinearVelocity();
        float carryVx = (standingPlatform != null) ? standingPlatform.vx : 0f;
        float vx = vel.x - prevCarryVx;
        float vy = vel.y;

        boolean grounded = isGrounded();
        shield.update(dt, input, grounded, gw.shieldUnlocked, gw.upParryUnlocked, gw.pogoUnlocked);

        if (grounded && !wasGrounded && vy <= 0.25f) {
            gw.onPlayerLanded(body.getPosition().x, body.getPosition().y - GameConfig.PLAYER_HEIGHT * 0.5f);
        }
        wasGrounded = grounded;

        // Horizontal direction intent
        int moveDir = 0;
        if (input.left) moveDir -= 1;
        if (input.right) moveDir += 1;

        // Refresh coyote while standing/settling (accounts for rising vertical platforms!)
        float platVy = (standingPlatform != null) ? standingPlatform.vy : 0f;
        if (grounded && vy <= platVy + 0.45f) {
            coyoteTimer = GameConfig.COYOTE_TIME;
            wallCoyoteTimer = 0f;
        } else {
            coyoteTimer = Math.max(0f, coyoteTimer - dt);
            if (leftWallContacts > 0 && wallJumpLockTimer <= 0f) {
                wallCoyoteTimer = GameConfig.WALL_COYOTE_TIME;
                lastWallPushDir = 1;
            } else if (rightWallContacts > 0 && wallJumpLockTimer <= 0f) {
                wallCoyoteTimer = GameConfig.WALL_COYOTE_TIME;
                lastWallPushDir = -1;
            } else {
                wallCoyoteTimer = Math.max(0f, wallCoyoteTimer - dt);
            }
        }

        if (input.jumpJustPressed) {
            jumpBufferTimer = GameConfig.JUMP_BUFFER;
        } else {
            jumpBufferTimer = Math.max(0f, jumpBufferTimer - dt);
        }

        if (wallJumpLockTimer > 0f) wallJumpLockTimer = Math.max(0f, wallJumpLockTimer - dt);
        if (knockbackLockTimer > 0f) knockbackLockTimer = Math.max(0f, knockbackLockTimer - dt);
        if (pogoGraceTimer > 0f) pogoGraceTimer = Math.max(0f, pogoGraceTimer - dt);

        if (moveDir != 0 && wallJumpLockTimer <= 0f) {
            facing = moveDir;
        }

        // Location 4+: Shield Glide (hold Jump while descending in mid-air without raising Pogo/Parry!)
        isGliding = gw.glideUnlocked && !grounded && !isWallSliding()
            && input.jumpHeld && vy < -0.15f && !shield.isActive();
        if (isGliding && !wasGliding) {
            gw.onPlayerGlideStart();
        }
        wasGliding = isGliding;

        if (wallJumpLockTimer <= 0f && knockbackLockTimer <= 0f) {
            float maxSpeed = isGliding ? GameConfig.GLIDE_RUN_SPEED : GameConfig.PLAYER_RUN_SPEED;
            // Blocking slows grounded walking, while mid-air shield keeps full crisp steering for Smart Pogo!
            if (grounded && shield.isBlocking()) {
                maxSpeed *= GameConfig.PLAYER_BLOCK_SPEED_MULT;
            }
            float targetVx = moveDir * maxSpeed;
            float accel = grounded ? GameConfig.PLAYER_GROUND_ACCEL : GameConfig.PLAYER_AIR_ACCEL;
            if (vx < targetVx) vx = Math.min(targetVx, vx + accel * dt);
            else if (vx > targetVx) vx = Math.max(targetVx, vx - accel * dt);
        }

        // Jump (Ground / Coyote) or Controllable Wall Jump (with Wall Coyote!)
        boolean jumpedThisStep = false;
        if (jumpBufferTimer > 0f) {
            if (coyoteTimer > 0f) {
                vy = GameConfig.PLAYER_JUMP_VEL;
                if (!input.jumpHeld) {
                    vy *= GameConfig.PLAYER_JUMP_CUT_MULT;
                }
                coyoteTimer = 0f;
                wallCoyoteTimer = 0f;
                jumpBufferTimer = 0f;
                jumpedThisStep = true;
                carryVx = 0f;
                gw.onPlayerJump(body.getPosition().x, body.getPosition().y - GameConfig.PLAYER_HEIGHT * 0.5f, false);
            } else if (wallCoyoteTimer > 0f && lastWallPushDir != 0) {
                int pushDir = lastWallPushDir;
                vx = pushDir * GameConfig.WALL_JUMP_VX;
                vy = GameConfig.WALL_JUMP_VY;
                facing = pushDir;
                wallJumpLockTimer = GameConfig.WALL_JUMP_LOCK;
                coyoteTimer = 0f;
                wallCoyoteTimer = 0f;
                jumpBufferTimer = 0f;
                jumpedThisStep = true;
                carryVx = 0f;
                gw.onPlayerJump(body.getPosition().x - pushDir * 0.35f, body.getPosition().y, true);
            }
        }

        // Variable jump height cut (not on takeoff tick and never cutting a Pogo spring launch)
        if (!jumpedThisStep && input.jumpJustReleased && vy > 2.0f && pogoGraceTimer <= 0f) {
            vy *= GameConfig.PLAYER_JUMP_CUT_MULT;
        }

        // Asymmetric fall gravity + subtle apex hang + crisp Shield Glide canopy
        if (grounded) {
            body.setGravityScale(1.0f);
        } else if (isGliding) {
            body.setGravityScale(0.28f);
            if (vy < GameConfig.GLIDE_FALL_SPEED) vy = GameConfig.GLIDE_FALL_SPEED;
        } else if (input.jumpHeld && Math.abs(vy) < GameConfig.APEX_HANG_THRESHOLD && pogoGraceTimer <= 0f) {
            body.setGravityScale(GameConfig.APEX_HANG_GRAVITY_MULT);
        } else if (vy < -0.5f && !isWallSliding()) {
            body.setGravityScale(GameConfig.FALL_GRAVITY_MULT);
        } else {
            body.setGravityScale(1.0f);
        }

        // Wall slide clamping
        if (isWallSliding() && vy < GameConfig.WALL_SLIDE_SPEED) {
            vy = GameConfig.WALL_SLIDE_SPEED;
        }
        if (vy < GameConfig.PLAYER_MAX_FALL) {
            vy = GameConfig.PLAYER_MAX_FALL;
        }

        prevCarryVx = carryVx;
        body.setLinearVelocity(vx + carryVx, vy);
    }

    public boolean isShieldCovering(ArrowProjectile arrow) {
        if (!shield.isActive()) return false;
        Vector2 av = arrow.body.getLinearVelocity();
        Vector2 ap = arrow.body.getPosition();
        Vector2 pp = body.getPosition();

        if (shield.aim == ShieldController.AimDir.UP) {
            if (av.y < -0.5f || ap.y > pp.y + 0.25f) return true;
            return (av.x * facing < 0f) || ((ap.x - pp.x) * facing > -0.15f);
        } else {
            boolean incomingFromFront = (av.x * facing < -0.2f);
            boolean positionedInFront = ((ap.x - pp.x) * facing > -0.2f);
            return incomingFromFront || positionedInFront;
        }
    }

    /**
     * Smart Air Shield Pogo: once unlocked (Location 2+), pressing/holding Shield in mid-air
     * (without aiming UP) automatically bounces off spikes, boulders, and enemies from above,
     * leaving the left thumb 100% free to steer sideways on phones!
     */
    public boolean isPogoReady(boolean pogoUnlocked) {
        return pogoUnlocked && !isGrounded() && shield.isActive()
            && shield.aim != ShieldController.AimDir.UP;
    }

    public boolean isShieldFacingX(float otherX) {
        if (!shield.isActive()) return false;
        return (otherX - getX()) * facing >= -0.25f;
    }

    public void applyBlockKnockback(float dirX) {
        Vector2 vel = body.getLinearVelocity();
        body.setLinearVelocity(dirX * GameConfig.BLOCK_KNOCKBACK, Math.max(vel.y, 1.5f));
        knockbackLockTimer = 0.12f;
    }

    public void applyPogoBounce(float bounceVel) {
        Vector2 vel = body.getLinearVelocity();
        body.setLinearVelocity(vel.x, bounceVel);
        pogoGraceTimer = GameConfig.POGO_GRACE_TIME;
        wallJumpLockTimer = 0f;
        knockbackLockTimer = 0f;
        isGliding = false;
        wasGliding = false;
        body.setGravityScale(1.0f);
        shield.onPogoSuccess();
    }

    public void applyWindRingLaunch(float vx, float vy) {
        body.setLinearVelocity(vx, vy);
        pogoGraceTimer = 0.16f;
        wallJumpLockTimer = 0f;
        knockbackLockTimer = 0f;
        isGliding = false;
        wasGliding = false;
        body.setGravityScale(1.0f);
    }

    public float getX() { return body.getPosition().x; }
    public float getY() { return body.getPosition().y; }
}

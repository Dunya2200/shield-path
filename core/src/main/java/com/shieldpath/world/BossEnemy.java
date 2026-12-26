package com.shieldpath.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.*;
import com.shieldpath.config.GameConfig;

/**
 * Final Boss of Location 5 ("Страж Затмения") — challenging, fair 3-phase defense-only boss (9 HP)!
 * Defeated solely via Shield Parry, Upward Parry, Smart Air Pogo, and parried arena Boulders.
 * All flight perches sit strictly in open sky (zero self-blocked arrows!):
 *
 *  Phase 1 (HP 9..7): Swift aimed 2-bolt volleys + telegraphed Low Swoop Charge
 *  Phase 2 (HP 6..4): Rapid 3-bolt volleys, high-speed Swoop Charge, and Eclipse Sky Rain (3-bolt fan)
 *  Phase 3 (HP 3..1): Enraged tempo, 3-bolt Spread Volleys, Double Swoop Charge, and 4-bolt Eclipse Rain!
 */
public class BossEnemy {
    public enum State { MOVE, TELEGRAPH_SHOT, SWOOP_WINDUP, SWOOP_CHARGE, SKY_BARRAGE, STUNNED, DEFEATED }

    public final Body body;
    public int hp = GameConfig.BOSS_MAX_HP;
    public final int maxHp = GameConfig.BOSS_MAX_HP;
    public int facing = -1;
    public State state = State.MOVE;
    public boolean defeated = false;

    public float stateTimer = 0.70f;
    public float invulnTimer = 0f;
    public float flashTimer = 0f;
    public float animTimer = 0f;

    private final float arenaLeftX = 4.6f;
    private final float arenaRightX = 21.8f;
    private final float highY = 9.2f;
    private final float skyY = 12.2f;
    private final float lowY = 3.15f;
    private float targetX, targetY;
    private int perchIdx = 1; // 0=left high, 1=right high, 2=center sky
    private int shotsRemaining = 0;
    private float shotDelay = 0f;
    private int swoopsRemaining = 0;
    private int attackCycle = 0;

    public BossEnemy(World world, float spawnX, float spawnY) {
        float clampedX = MathUtils.clamp(spawnX, arenaLeftX, arenaRightX);
        this.targetX = clampedX;
        this.targetY = highY;

        BodyDef bd = new BodyDef();
        bd.type = BodyDef.BodyType.KinematicBody;
        bd.position.set(clampedX, highY);
        bd.fixedRotation = true;
        body = world.createBody(bd);
        body.setUserData(this);

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(0.85f, 1.10f);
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

    public int getPhase() {
        if (hp >= 7) return 1;
        if (hp >= 4) return 2;
        return 3;
    }

    public boolean isStunned() {
        return state == State.STUNNED;
    }

    public boolean isCharging() {
        return state == State.SWOOP_CHARGE;
    }

    public int getAnimFrame() {
        if (state == State.STUNNED) return 3;
        if (state == State.TELEGRAPH_SHOT || state == State.SKY_BARRAGE || state == State.SWOOP_WINDUP) return 1;
        if (state == State.SWOOP_CHARGE) return 2;
        return 0;
    }

    public void update(float dt, GameWorld gw) {
        if (defeated) {
            body.setLinearVelocity(0f, 0f);
            return;
        }
        animTimer += dt;
        if (invulnTimer > 0f) invulnTimer = Math.max(0f, invulnTimer - dt);
        if (flashTimer > 0f) flashTimer = Math.max(0f, flashTimer - dt);

        Player p = gw.player;
        if (p == null || !p.alive || p.reachedExit) {
            body.setLinearVelocity(0f, 0f);
            return;
        }

        Vector2 pos = body.getPosition();
        if (state != State.SWOOP_CHARGE) {
            facing = (p.getX() < pos.x) ? -1 : 1;
        }

        int phase = getPhase();
        stateTimer -= dt;

        switch (state) {
            case STUNNED: {
                body.setLinearVelocity(0f, MathUtils.sin(animTimer * 12f) * 0.65f);
                if (stateTimer <= 0f) {
                    pickNextPerch(p.getX());
                    state = State.MOVE;
                    stateTimer = (phase == 3) ? 0.85f : 1.05f;
                }
                break;
            }
            case MOVE: {
                float dx = targetX - pos.x;
                float dy = targetY - pos.y;
                float dist = (float) Math.hypot(dx, dy);
                float spd = (phase == 3) ? 12.0f : (phase == 2 ? 10.2f : 8.8f);
                if (dist > 0.30f) {
                    body.setLinearVelocity((dx / dist) * spd, (dy / dist) * spd);
                } else {
                    body.setLinearVelocity(0f, MathUtils.sin(animTimer * 5f) * 0.45f);
                    if (stateTimer <= 0.45f) {
                        chooseNextAttack(gw, p, pos, phase);
                    }
                }
                break;
            }
            case TELEGRAPH_SHOT: {
                body.setLinearVelocity(0f, MathUtils.sin(animTimer * 7f) * 0.35f);
                shotDelay -= dt;
                if (shotDelay <= 0f && shotsRemaining > 0) {
                    if (phase == 3) {
                        fireSpreadVolley(gw, p, 3, 15f, 1.18f);
                    } else {
                        fireAimedBolt(gw, p, 0f, phase == 2 ? 1.12f : 1.04f);
                    }
                    shotsRemaining--;
                    shotDelay = (phase == 3) ? 0.56f : (phase == 2 ? 0.40f : 0.48f);
                }
                if (shotsRemaining <= 0 && shotDelay <= 0.14f) {
                    pickNextPerch(p.getX());
                    state = State.MOVE;
                    stateTimer = (phase == 3) ? 0.72f : (phase == 2 ? 0.90f : 1.08f);
                }
                break;
            }
            case SKY_BARRAGE: {
                // Hover high in clear center sky and rain angled Sun-Bolts across the floor!
                body.setLinearVelocity(0f, MathUtils.sin(animTimer * 8f) * 0.30f);
                shotDelay -= dt;
                if (shotDelay <= 0f && shotsRemaining > 0) {
                    int count = (phase == 3) ? 4 : 3;
                    fireSkyRainFan(gw, count, phase == 3 ? 1.14f : 1.04f);
                    shotsRemaining--;
                    shotDelay = (phase == 3) ? 0.62f : 0.72f;
                }
                if (shotsRemaining <= 0 && shotDelay <= 0.14f) {
                    pickNextPerch(p.getX());
                    state = State.MOVE;
                    stateTimer = (phase == 3) ? 0.72f : 0.92f;
                }
                break;
            }
            case SWOOP_WINDUP: {
                // Crisp roar & flash telegraph before diving down to lowY!
                body.setLinearVelocity(0f, MathUtils.sin(animTimer * 18f) * 0.6f);
                if (stateTimer <= 0f) {
                    state = State.SWOOP_CHARGE;
                    facing = (p.getX() < pos.x) ? -1 : 1;
                    targetX = (facing > 0) ? arenaRightX : arenaLeftX;
                    targetY = lowY;
                    stateTimer = 2.1f;
                }
                break;
            }
            case SWOOP_CHARGE: {
                float dy = lowY - pos.y;
                if (Math.abs(dy) > 0.35f) {
                    body.setLinearVelocity(0f, Math.signum(dy) * 11.5f);
                } else {
                    float sweepSpd = (phase == 3) ? 13.0f : (phase == 2 ? 11.5f : 10.2f);
                    body.setLinearVelocity(facing * sweepSpd, 0f);
                    if ((facing > 0 && pos.x >= arenaRightX - 0.45f)
                            || (facing < 0 && pos.x <= arenaLeftX + 0.45f)
                            || stateTimer <= 0f) {
                        swoopsRemaining--;
                        if (swoopsRemaining > 0) {
                            // Phase 3 Double Swoop: roar & reverse right back across the arena!
                            facing = -facing;
                            targetX = (facing > 0) ? arenaRightX : arenaLeftX;
                            stateTimer = 1.9f;
                            flashTimer = 0.22f;
                            gw.onBossRoar(pos.x, pos.y);
                        } else {
                            pickNextPerch(p.getX());
                            state = State.MOVE;
                            stateTimer = (phase == 3) ? 0.78f : 0.98f;
                        }
                    }
                }
                break;
            }
            default:
                body.setLinearVelocity(0f, 0f);
                break;
        }
    }

    private void chooseNextAttack(GameWorld gw, Player p, Vector2 pos, int phase) {
        attackCycle++;
        if (perchIdx == 2 && phase >= 2) {
            // Center sky perch -> Eclipse Sky Rain!
            state = State.SKY_BARRAGE;
            shotsRemaining = (phase == 3) ? 2 : 1;
            shotDelay = 0.42f;
            stateTimer = 2.6f;
            flashTimer = 0.24f;
            gw.onBossRoar(pos.x, pos.y);
        } else if (perchIdx != 2 && (attackCycle % (phase == 1 ? 3 : 2) == 0)) {
            // Side perch -> Swoop Charge (Double Swoop in Phase 3!)
            state = State.SWOOP_WINDUP;
            swoopsRemaining = (phase == 3) ? 2 : 1;
            stateTimer = (phase == 3) ? 0.36f : 0.44f;
            flashTimer = 0.30f;
            gw.onBossRoar(pos.x, pos.y);
        } else {
            // Aimed Sun-Bolt Volley (2 bolts in P1, 3 bolts in P2, 2x 3-bolt spread in P3!)
            state = State.TELEGRAPH_SHOT;
            shotsRemaining = (phase == 2) ? 3 : 2;
            shotDelay = (phase == 3) ? 0.40f : 0.46f;
            stateTimer = 3.0f;
        }
    }

    private void fireAimedBolt(GameWorld gw, Player p, float angleOffsetDeg, float speedMult) {
        Vector2 pos = body.getPosition();
        float dx = p.getX() - pos.x;
        float dy = (p.getY() + 0.15f) - pos.y;
        float baseAngle = MathUtils.atan2(dy, dx);
        float angle = baseAngle + angleOffsetDeg * MathUtils.degreesToRadians;
        float dirX = MathUtils.cos(angle);
        float dirY = MathUtils.sin(angle);

        // Spawn cleanly outside boss silhouette in open air along the firing vector!
        float sx = pos.x + dirX * 0.95f;
        float sy = pos.y + dirY * 0.95f;
        float spd = GameConfig.ARROW_SPEED_ENEMY * speedMult;
        gw.spawnEnemyArrow(sx, sy, dirX * spd, dirY * spd);
    }

    private void fireSpreadVolley(GameWorld gw, Player p, int count, float stepDeg, float speedMult) {
        float half = (count - 1) * 0.5f;
        for (int i = 0; i < count; i++) {
            fireAimedBolt(gw, p, (i - half) * stepDeg, speedMult);
        }
    }

    private void fireSkyRainFan(GameWorld gw, int count, float speedMult) {
        Vector2 pos = body.getPosition();
        float spd = GameConfig.ARROW_SPEED_ENEMY * speedMult;
        float startDeg = -132f;
        float endDeg = -48f;
        for (int i = 0; i < count; i++) {
            float t = (count == 1) ? 0.5f : (float) i / (count - 1);
            float angle = MathUtils.lerp(startDeg, endDeg, t) * MathUtils.degreesToRadians;
            float dirX = MathUtils.cos(angle);
            float dirY = MathUtils.sin(angle);
            gw.spawnEnemyArrow(pos.x + dirX * 0.95f, pos.y + dirY * 0.95f, dirX * spd, dirY * spd);
        }
    }

    private void pickNextPerch(float playerX) {
        int phase = getPhase();
        if (perchIdx == 0) {
            perchIdx = (phase >= 2 && MathUtils.randomBoolean(0.45f)) ? 2 : 1;
        } else if (perchIdx == 1) {
            perchIdx = (phase >= 2 && MathUtils.randomBoolean(0.45f)) ? 2 : 0;
        } else {
            perchIdx = (playerX < 13.5f) ? 1 : 0;
        }

        if (perchIdx == 0) {
            targetX = arenaLeftX;
            targetY = highY;
        } else if (perchIdx == 1) {
            targetX = arenaRightX;
            targetY = highY;
        } else {
            targetX = 13.5f;
            targetY = skyY;
        }
    }

    public boolean takeHit(GameWorld gw) {
        if (defeated || invulnTimer > 0f) return false;
        hp--;
        invulnTimer = 0.62f;
        flashTimer = 0.28f;
        state = State.STUNNED;
        stateTimer = (getPhase() == 3) ? 0.72f : 0.88f;
        body.setLinearVelocity(0f, 0f);

        Vector2 pos = body.getPosition();
        gw.particles.spawnParryEffect(pos.x, pos.y);
        gw.particles.spawnBurst(pos.x, pos.y, 18, new Color(1f, 0.88f, 0.35f, 1f), 3f, 10f, 0.42f, 3.2f, -14f);

        if (hp <= 0) {
            defeated = true;
            state = State.DEFEATED;
            gw.onBossDefeated(pos.x, pos.y);
        } else {
            gw.onBossDamaged(pos.x, pos.y);
        }
        return true;
    }

    public float getX() { return body.getPosition().x; }
    public float getY() { return body.getPosition().y; }
}

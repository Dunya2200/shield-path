package com.shieldpath.world;

import com.shieldpath.config.GameConfig;
import com.shieldpath.input.InputState;

/**
 * Clean state machine for the hero's Shield with strict progressive ability gating:
 *  - shieldUnlocked  (loc1_02+): Block & Forward Parry
 *  - upParryUnlocked (loc1_04+): Upward Parry (Up + Shield)
 *  - pogoUnlocked    (loc2_01+): Smart Air Shield Bounce / Pogo (Mid-air Shield)
 */
public class ShieldController {
    public enum State { IDLE, PARRY_WINDOW, BLOCKING }
    public enum AimDir { FORWARD, UP }

    public State state = State.IDLE;
    public AimDir aim = AimDir.FORWARD;

    private float parryTimer = 0f;
    private float parryCooldown = 0f;
    private float flashTimer = 0f;
    private float pogoVisualTimer = 0f;

    public void reset() {
        state = State.IDLE;
        aim = AimDir.FORWARD;
        parryTimer = 0f;
        parryCooldown = 0f;
        flashTimer = 0f;
        pogoVisualTimer = 0f;
    }

    public void update(float dt, InputState input, boolean grounded,
                       boolean shieldUnlocked, boolean upParryUnlocked, boolean pogoUnlocked) {
        if (parryCooldown > 0f) parryCooldown = Math.max(0f, parryCooldown - dt);
        if (flashTimer > 0f) flashTimer = Math.max(0f, flashTimer - dt);
        if (pogoVisualTimer > 0f) pogoVisualTimer = Math.max(0f, pogoVisualTimer - dt);

        if (!shieldUnlocked) {
            state = State.IDLE;
            aim = AimDir.FORWARD;
            return;
        }

        if (upParryUnlocked && input.up) {
            aim = AimDir.UP;
        } else {
            aim = AimDir.FORWARD;
        }

        if (input.shieldJustPressed) {
            if (parryCooldown <= 0f) {
                state = State.PARRY_WINDOW;
                parryTimer = GameConfig.PARRY_WINDOW;
            } else {
                state = State.BLOCKING;
            }
        } else if (state == State.PARRY_WINDOW) {
            parryTimer -= dt;
            if (parryTimer <= 0f) {
                parryCooldown = GameConfig.PARRY_COOLDOWN_MISS;
                state = input.shieldHeld ? State.BLOCKING : State.IDLE;
            }
        } else if (input.shieldHeld) {
            state = State.BLOCKING;
        } else {
            state = State.IDLE;
        }
    }

    public void onParrySuccess() {
        parryCooldown = 0f;
        parryTimer = 0f;
        flashTimer = 0.22f;
        state = State.IDLE;
    }

    public void onPogoSuccess() {
        parryCooldown = 0f;
        flashTimer = 0.18f;
        pogoVisualTimer = 0.22f;
    }

    public boolean isPogoVisualActive() {
        return pogoVisualTimer > 0f;
    }

    public boolean isParrying() {
        return state == State.PARRY_WINDOW;
    }

    public boolean isBlocking() {
        return state == State.BLOCKING;
    }

    public boolean isActive() {
        return state != State.IDLE;
    }

    public boolean isParryFlashing() {
        return flashTimer > 0f || state == State.PARRY_WINDOW;
    }

    public float getCooldownRatio() {
        return parryCooldown / GameConfig.PARRY_COOLDOWN_MISS;
    }
}

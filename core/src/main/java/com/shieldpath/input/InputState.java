package com.shieldpath.input;

/**
 * Unified per-frame input state merged from PC keyboard/mouse and Android multitouch controls.
 * Edge events (justPressed / justReleased) are latched until consumed by a fixed physics step,
 * guaranteeing zero dropped jump or parry presses at any frame rate!
 */
public class InputState {
    public boolean left;
    public boolean right;
    public boolean up;
    public boolean jumpHeld;
    public boolean jumpJustPressed;
    public boolean jumpJustReleased;
    public boolean shieldHeld;
    public boolean shieldJustPressed;

    private boolean prevJump;
    private boolean prevShield;

    public void clearRaw() {
        left = false;
        right = false;
        up = false;
        jumpHeld = false;
        shieldHeld = false;
    }

    public void finalizeEdges() {
        if (jumpHeld && !prevJump) {
            jumpJustPressed = true;
        }
        if (!jumpHeld && prevJump) {
            jumpJustReleased = true;
        }
        if (shieldHeld && !prevShield) {
            shieldJustPressed = true;
        }
        prevJump = jumpHeld;
        prevShield = shieldHeld;
    }

    public void consumePhysicsEdges() {
        jumpJustPressed = false;
        jumpJustReleased = false;
        shieldJustPressed = false;
    }

    public void resetAll() {
        clearRaw();
        consumePhysicsEdges();
        prevJump = false;
        prevShield = false;
    }
}

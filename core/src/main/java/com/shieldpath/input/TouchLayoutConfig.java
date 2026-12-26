package com.shieldpath.input;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.shieldpath.data.SaveManager;

/**
 * Persistent, edge-anchored configuration for touch controls:
 *  - MoveStyle.BUTTONS (default): 3 large directional buttons (LEFT, RIGHT, UP) + JUMP + SHIELD
 *  - MoveStyle.DPAD: unified gamepad cross ('КРЕСТ', without DOWN) + JUMP + SHIELD
 * Sized generously to fill the full outer area around the playfield without covering the room!
 * Supports custom drag-and-drop positions and individual/global size scale (70% .. 150%).
 */
public class TouchLayoutConfig {
    public enum MoveStyle { DPAD, BUTTONS }

    public enum ButtonId {
        LEFT(0, "ВЛЕВО", 52f),
        RIGHT(1, "ВПРАВО", 52f),
        UP(2, "ВВЕРХ", 48f),
        SHIELD(4, "ЩИТ", 70f),
        JUMP(5, "ПРЫЖОК", 70f),
        DPAD(7, "КРЕСТ", 108f);

        public final int spriteCol;
        public final String label;
        public final float baseSize;

        ButtonId(int spriteCol, String label, float baseSize) {
            this.spriteCol = spriteCol;
            this.label = label;
            this.baseSize = baseSize;
        }
    }

    public static final int COUNT = ButtonId.values().length;
    public static final float MIN_SCALE = 0.70f;
    public static final float MAX_SCALE = 1.50f;
    public static final float SCALE_STEP = 0.05f;

    public MoveStyle moveStyle = MoveStyle.BUTTONS;
    public final boolean[] anchorRight = new boolean[COUNT];
    public final float[] edgeOffsetX   = new float[COUNT];
    public final float[] bottomY       = new float[COUNT];
    public final float[] scale         = new float[COUNT];

    public TouchLayoutConfig() {
        resetToDefaults();
    }

    public void resetToDefaults() {
        resetPositionsAndSizes();
        moveStyle = MoveStyle.BUTTONS;
    }

    public void resetPositionsAndSizes() {
        // Left outer area: large LEFT & RIGHT side-by-side along bottom-left + big UP right above them
        setSlot(ButtonId.LEFT,   false,  3f, 12f, 1.0f);
        setSlot(ButtonId.RIGHT,  false, 59f, 12f, 1.0f);
        setSlot(ButtonId.UP,     false, 33f, 70f, 1.0f);

        // Alternative unified Gamepad D-pad ('КРЕСТ')
        setSlot(ButtonId.DPAD,   false,  3f, 14f, 1.0f);

        // Right outer area: 2 massive 70px buttons (JUMP bottom, SHIELD top) filling the right margin!
        setSlot(ButtonId.JUMP,   true,  13f, 16f, 1.0f);
        setSlot(ButtonId.SHIELD, true,  13f, 100f, 1.0f);
    }

    private void setSlot(ButtonId id, boolean right, float offX, float y, float sc) {
        int i = id.ordinal();
        anchorRight[i] = right;
        edgeOffsetX[i] = offX;
        bottomY[i] = y;
        scale[i] = MathUtils.clamp(sc, MIN_SCALE, MAX_SCALE);
    }

    public ButtonId[] getStyleButtons() {
        if (moveStyle == MoveStyle.DPAD) {
            return new ButtonId[]{ ButtonId.DPAD, ButtonId.SHIELD, ButtonId.JUMP };
        }
        return new ButtonId[]{
            ButtonId.LEFT, ButtonId.RIGHT, ButtonId.UP, ButtonId.SHIELD, ButtonId.JUMP
        };
    }

    public void loadFrom(SaveManager save) {
        resetToDefaults();
        if (save == null) return;
        moveStyle = "DPAD".equalsIgnoreCase(save.getTouchMoveStyle()) ? MoveStyle.DPAD : MoveStyle.BUTTONS;
        if (!save.hasTouchLayout()) return;
        for (ButtonId id : ButtonId.values()) {
            int i = id.ordinal();
            String k = id.name().toLowerCase();
            anchorRight[i] = save.getTouchAnchorRight(k, anchorRight[i]);
            edgeOffsetX[i] = save.getTouchOffsetX(k, edgeOffsetX[i]);
            bottomY[i]     = save.getTouchBottomY(k, bottomY[i]);
            scale[i]       = MathUtils.clamp(save.getTouchScale(k, scale[i]), MIN_SCALE, MAX_SCALE);
        }
    }

    public void saveTo(SaveManager save) {
        if (save == null) return;
        save.setTouchMoveStyle(moveStyle.name());
        for (ButtonId id : ButtonId.values()) {
            int i = id.ordinal();
            String k = id.name().toLowerCase();
            save.putTouchSlot(k, anchorRight[i], edgeOffsetX[i], bottomY[i], scale[i]);
        }
        save.commitTouchLayout();
    }

    public float getSize(ButtonId id) {
        return Math.round(id.baseSize * scale[id.ordinal()]);
    }

    public void resolveRect(ButtonId id, float vw, float vh, Rectangle out) {
        int i = id.ordinal();
        float size = getSize(id);
        float x = anchorRight[i] ? (vw - edgeOffsetX[i] - size) : edgeOffsetX[i];
        float y = bottomY[i];
        x = MathUtils.clamp(x, 0f, Math.max(0f, vw - size));
        y = MathUtils.clamp(y, 0f, Math.max(0f, vh - size));
        out.set(Math.round(x), Math.round(y), size, size);
    }

    public void setFromScreenPos(ButtonId id, float x, float y, float vw, float vh, float maxTopY) {
        int i = id.ordinal();
        float size = getSize(id);
        float clampedX = MathUtils.clamp(x, 0f, Math.max(0f, vw - size));
        float clampedY = MathUtils.clamp(y, 0f, Math.max(0f, Math.min(vh, maxTopY) - size));
        if (clampedX + size * 0.5f > vw * 0.5f) {
            anchorRight[i] = true;
            edgeOffsetX[i] = Math.max(0f, vw - (clampedX + size));
        } else {
            anchorRight[i] = false;
            edgeOffsetX[i] = Math.max(0f, clampedX);
        }
        bottomY[i] = clampedY;
    }

    public void adjustScale(ButtonId id, float delta) {
        int i = id.ordinal();
        float snapped = Math.round((scale[i] + delta) / SCALE_STEP) * SCALE_STEP;
        scale[i] = MathUtils.clamp(snapped, MIN_SCALE, MAX_SCALE);
    }

    public void adjustAllScales(float delta) {
        for (ButtonId id : ButtonId.values()) {
            adjustScale(id, delta);
        }
    }

    public int getAverageScalePercent() {
        ButtonId[] active = getStyleButtons();
        float sum = 0f;
        for (ButtonId id : active) sum += scale[id.ordinal()];
        return Math.round((sum / active.length) * 100f);
    }

    public int getScalePercent(ButtonId id) {
        return Math.round(scale[id.ordinal()] * 100f);
    }
}

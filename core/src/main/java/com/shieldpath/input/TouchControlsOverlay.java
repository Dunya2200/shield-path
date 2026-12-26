package com.shieldpath.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.shieldpath.assets.Assets;
import com.shieldpath.config.GameConfig;
import com.shieldpath.data.SaveManager;
import com.shieldpath.input.TouchLayoutConfig.ButtonId;
import com.shieldpath.input.TouchLayoutConfig.MoveStyle;

/**
 * Event-driven, ultra-responsive 1:1 pixel-art multitouch overlay:
 *  - Captures every touchDown/touchDragged/touchUp immediately via PlayScreen's InputProcessor
 *    so even sub-frame quick taps (e.g. Shield Parry / short-hop Jump) are NEVER dropped!
 *  - Expands hitboxes seamlessly across the entire outer margin around the level (zero dead zones!).
 *  - Clean 5-button layout (LEFT, RIGHT, UP, JUMP, SHIELD) or 3-way DPAD + JUMP + SHIELD (no DOWN, no DASH).
 */
public class TouchControlsOverlay {
    private static final int MAX_POINTERS = 10;

    public final TouchLayoutConfig config = new TouchLayoutConfig();
    private final Rectangle[] visRects = new Rectangle[TouchLayoutConfig.COUNT];
    private final Rectangle[] hitRects = new Rectangle[TouchLayoutConfig.COUNT];
    private final boolean[] activeBtns = new boolean[TouchLayoutConfig.COUNT];

    private boolean shieldUnlocked = true;
    private boolean upParryUnlocked = true;

    // Event-driven pointer tracking + fast-tap latching (guarantees zero dropped taps!)
    private final boolean[] pointerActive = new boolean[MAX_POINTERS];
    private final float[] pointerUiX = new float[MAX_POINTERS];
    private final float[] pointerUiY = new float[MAX_POINTERS];
    private boolean latchedLeft, latchedRight, latchedUp, latchedJump, latchedShield;

    private final Vector2 tmp = new Vector2();
    private float lastW = -1f;
    private float lastH = -1f;
    private boolean dirty = true;

    public boolean visible;

    public TouchControlsOverlay(boolean startVisible, SaveManager save) {
        this.visible = startVisible;
        for (int i = 0; i < TouchLayoutConfig.COUNT; i++) {
            visRects[i] = new Rectangle();
            hitRects[i] = new Rectangle();
            activeBtns[i] = false;
        }
        reloadFromSave(save);
        syncActiveFlags();
        layoutForViewport(GameConfig.VIEWPORT_WIDTH, GameConfig.VIEWPORT_HEIGHT);
    }

    public void setUnlockedAbilities(boolean shieldUnlocked, boolean upParryUnlocked) {
        if (this.shieldUnlocked == shieldUnlocked && this.upParryUnlocked == upParryUnlocked) {
            return;
        }
        this.shieldUnlocked = shieldUnlocked;
        this.upParryUnlocked = upParryUnlocked;
        syncActiveFlags();
        dirty = true;
    }

    private void syncActiveFlags() {
        boolean dpad = (config.moveStyle == MoveStyle.DPAD);
        activeBtns[ButtonId.DPAD.ordinal()]   = dpad;
        activeBtns[ButtonId.LEFT.ordinal()]   = !dpad;
        activeBtns[ButtonId.RIGHT.ordinal()]  = !dpad;
        activeBtns[ButtonId.UP.ordinal()]     = !dpad && upParryUnlocked;
        activeBtns[ButtonId.SHIELD.ordinal()] = shieldUnlocked;
        activeBtns[ButtonId.JUMP.ordinal()]   = true;
    }

    public void reloadFromSave(SaveManager save) {
        config.loadFrom(save);
        syncActiveFlags();
        dirty = true;
    }

    public void markDirty() {
        syncActiveFlags();
        dirty = true;
    }

    public void clearTouches() {
        for (int i = 0; i < MAX_POINTERS; i++) pointerActive[i] = false;
        latchedLeft = latchedRight = latchedUp = latchedJump = latchedShield = false;
    }

    public void onTouchDown(int pointer, float uiX, float uiY, float vw, float vh) {
        if (!visible || pointer < 0 || pointer >= MAX_POINTERS) return;
        layoutForViewport(vw, vh);
        pointerActive[pointer] = true;
        pointerUiX[pointer] = uiX;
        pointerUiY[pointer] = uiY;
        applyPoint(uiX, uiY, true);
    }

    public void onTouchDragged(int pointer, float uiX, float uiY, float vw, float vh) {
        if (!visible || pointer < 0 || pointer >= MAX_POINTERS) return;
        layoutForViewport(vw, vh);
        pointerActive[pointer] = true;
        pointerUiX[pointer] = uiX;
        pointerUiY[pointer] = uiY;
    }

    public void onTouchUp(int pointer) {
        if (pointer < 0 || pointer >= MAX_POINTERS) return;
        pointerActive[pointer] = false;
    }

    public void layoutForViewport(float vw, float vh) {
        if (!dirty && Math.abs(vw - lastW) < 0.5f && Math.abs(vh - lastH) < 0.5f) return;
        lastW = vw;
        lastH = vh;
        dirty = false;
        syncActiveFlags();

        ButtonId[] all = ButtonId.values();

        for (int i = 0; i < all.length; i++) {
            config.resolveRect(all[i], vw, vh, visRects[i]);
            if (!activeBtns[i]) {
                hitRects[i].set(0, 0, 0, 0);
                continue;
            }
            Rectangle v = visRects[i];
            ButtonId id = all[i];

            // Fill the ENTIRE outer control area seamlessly around each button (zero dead zones!)
            float x0, y0, x1, y1;
            if (id == ButtonId.LEFT) {
                x0 = 0f;
                x1 = v.x + v.width + 26f;
                y0 = 0f;
                y1 = v.y + v.height + (upParryUnlocked ? 22f : 56f);
            } else if (id == ButtonId.RIGHT) {
                x0 = v.x - 26f;
                x1 = v.x + v.width + 32f;
                y0 = 0f;
                y1 = v.y + v.height + (upParryUnlocked ? 22f : 56f);
            } else if (id == ButtonId.UP) {
                x0 = 0f;
                x1 = v.x + v.width + 38f;
                y0 = v.y - 20f;
                y1 = Math.max(v.y + v.height + 24f, vh - 26f);
            } else if (id == ButtonId.DPAD) {
                x0 = 0f;
                x1 = v.x + v.width + 36f;
                y0 = 0f;
                y1 = Math.max(v.y + v.height + 36f, vh - 28f);
            } else if (id == ButtonId.JUMP) {
                x0 = v.x - 36f;
                x1 = vw;
                y0 = 0f;
                y1 = v.y + v.height + (shieldUnlocked ? 24f : 56f);
            } else { // SHIELD
                x0 = v.x - 36f;
                x1 = vw;
                y0 = v.y - 24f;
                y1 = Math.max(v.y + v.height + 24f, vh - 38f);
            }

            // Respect custom user drag positions (always include generous margin around visual rect)
            x0 = Math.min(x0, v.x - 24f);
            x1 = Math.max(x1, v.x + v.width + 24f);
            y0 = Math.min(y0, v.y - 20f);
            y1 = Math.max(y1, v.y + v.height + 20f);

            x0 = Math.max(0f, x0);
            y0 = Math.max(0f, y0);
            x1 = Math.min(vw, x1);
            y1 = Math.min(vh - 20f, y1);
            if (id == ButtonId.SHIELD) {
                y1 = Math.min(vh - 36f, y1); // Keep top-right Pause button safely separate
            }
            hitRects[i].set(x0, y0, Math.max(1f, x1 - x0), Math.max(1f, y1 - y0));
        }

        // Resolve pairwise hitbox overlap cleanly ONLY among active visible controls
        for (int i = 0; i < all.length; i++) {
            if (!activeBtns[i]) continue;
            for (int j = i + 1; j < all.length; j++) {
                if (!activeBtns[j]) continue;
                if (!hitRects[i].overlaps(hitRects[j])) continue;
                ButtonId bi = all[i];
                ButtonId bj = all[j];
                Rectangle vi = visRects[i];
                Rectangle vj = visRects[j];
                float cix = vi.x + vi.width * 0.5f,  ciy = vi.y + vi.height * 0.5f;
                float cjx = vj.x + vj.width * 0.5f,  cjy = vj.y + vj.height * 0.5f;
                float dx = Math.abs(cjx - cix);
                float dy = Math.abs(cjy - ciy);

                boolean lrVsUp = ((bi == ButtonId.LEFT || bi == ButtonId.RIGHT) && bj == ButtonId.UP)
                              || ((bj == ButtonId.LEFT || bj == ButtonId.RIGHT) && bi == ButtonId.UP);

                if (!lrVsUp && dx >= dy) {
                    float midX = (cix + cjx) * 0.5f;
                    if (cix <= cjx) {
                        trimRight(hitRects[i], midX);
                        trimLeft(hitRects[j], midX);
                    } else {
                        trimRight(hitRects[j], midX);
                        trimLeft(hitRects[i], midX);
                    }
                } else {
                    // Split cleanly at the midpoint between the facing visual edges!
                    float midY;
                    if (ciy <= cjy) {
                        midY = (vi.y + vi.height + vj.y) * 0.5f;
                        trimTop(hitRects[i], midY);
                        trimBottom(hitRects[j], midY);
                    } else {
                        midY = (vj.y + vj.height + vi.y) * 0.5f;
                        trimTop(hitRects[j], midY);
                        trimBottom(hitRects[i], midY);
                    }
                }
            }
        }
    }

    private void trimRight(Rectangle r, float maxX) {
        if (r.x + r.width > maxX) r.width = Math.max(4f, maxX - r.x);
    }

    private void trimLeft(Rectangle r, float minX) {
        if (r.x < minX) {
            float right = r.x + r.width;
            r.x = Math.min(minX, right - 4f);
            r.width = Math.max(4f, right - r.x);
        }
    }

    private void trimTop(Rectangle r, float maxY) {
        if (r.y + r.height > maxY) r.height = Math.max(4f, maxY - r.y);
    }

    private void trimBottom(Rectangle r, float minY) {
        if (r.y < minY) {
            float top = r.y + r.height;
            r.y = Math.min(minY, top - 4f);
            r.height = Math.max(4f, top - r.y);
        }
    }

    public Rectangle getVisualRect(ButtonId id) {
        return visRects[id.ordinal()];
    }

    private void applyPoint(float x, float y, boolean latchOnly) {
        if (config.moveStyle == MoveStyle.DPAD) {
            Rectangle dHit = hitRects[ButtonId.DPAD.ordinal()];
            if (dHit.contains(x, y)) {
                Rectangle dv = visRects[ButtonId.DPAD.ordinal()];
                float cx = dv.x + dv.width * 0.5f;
                float cy = dv.y + dv.height * 0.5f;
                float half = Math.max(1f, dv.width * 0.5f);
                float nx = (x - cx) / half;
                float ny = (y - cy) / half;
                if (nx * nx + ny * ny >= 0.025f) {
                    if (nx < -0.20f) latchedLeft = true;
                    if (nx >  0.20f) latchedRight = true;
                    if (upParryUnlocked && ny > 0.26f) latchedUp = true;
                }
            }
        } else {
            if (activeBtns[ButtonId.LEFT.ordinal()]  && hitRects[ButtonId.LEFT.ordinal()].contains(x, y))  latchedLeft = true;
            if (activeBtns[ButtonId.RIGHT.ordinal()] && hitRects[ButtonId.RIGHT.ordinal()].contains(x, y)) latchedRight = true;
            if (activeBtns[ButtonId.UP.ordinal()]    && hitRects[ButtonId.UP.ordinal()].contains(x, y))    latchedUp = true;
        }
        if (activeBtns[ButtonId.SHIELD.ordinal()] && hitRects[ButtonId.SHIELD.ordinal()].contains(x, y)) latchedShield = true;
        if (activeBtns[ButtonId.JUMP.ordinal()]   && hitRects[ButtonId.JUMP.ordinal()].contains(x, y))   latchedJump = true;
    }

    private void applyPointToInput(float x, float y, InputState input) {
        if (config.moveStyle == MoveStyle.DPAD) {
            Rectangle dHit = hitRects[ButtonId.DPAD.ordinal()];
            if (dHit.contains(x, y)) {
                Rectangle dv = visRects[ButtonId.DPAD.ordinal()];
                float cx = dv.x + dv.width * 0.5f;
                float cy = dv.y + dv.height * 0.5f;
                float half = Math.max(1f, dv.width * 0.5f);
                float nx = (x - cx) / half;
                float ny = (y - cy) / half;
                if (nx * nx + ny * ny >= 0.025f) {
                    if (nx < -0.20f) input.left = true;
                    if (nx >  0.20f) input.right = true;
                    if (upParryUnlocked && ny > 0.26f) input.up = true;
                }
            }
        } else {
            if (activeBtns[ButtonId.LEFT.ordinal()]  && hitRects[ButtonId.LEFT.ordinal()].contains(x, y))  input.left = true;
            if (activeBtns[ButtonId.RIGHT.ordinal()] && hitRects[ButtonId.RIGHT.ordinal()].contains(x, y)) input.right = true;
            if (activeBtns[ButtonId.UP.ordinal()]    && hitRects[ButtonId.UP.ordinal()].contains(x, y))    input.up = true;
        }
        if (activeBtns[ButtonId.SHIELD.ordinal()] && hitRects[ButtonId.SHIELD.ordinal()].contains(x, y)) input.shieldHeld = true;
        if (activeBtns[ButtonId.JUMP.ordinal()]   && hitRects[ButtonId.JUMP.ordinal()].contains(x, y))   input.jumpHeld = true;
    }

    public void pollInto(InputState input, Viewport uiViewport) {
        if (!visible) return;
        layoutForViewport(uiViewport.getWorldWidth(), uiViewport.getWorldHeight());

        // 1. Apply any sub-frame fast taps captured by InputProcessor (never drops a quick Parry/Jump!)
        if (latchedLeft)   input.left = true;
        if (latchedRight)  input.right = true;
        if (latchedUp)     input.up = true;
        if (latchedJump)   input.jumpHeld = true;
        if (latchedShield) input.shieldHeld = true;
        latchedLeft = latchedRight = latchedUp = latchedJump = latchedShield = false;

        // 2. Apply all active pointers (cross-checked with live Gdx.input so stuck touches are impossible)
        for (int p = 0; p < MAX_POINTERS; p++) {
            if (Gdx.input.isTouched(p)) {
                tmp.set(Gdx.input.getX(p), Gdx.input.getY(p));
                uiViewport.unproject(tmp);
                pointerActive[p] = true;
                pointerUiX[p] = tmp.x;
                pointerUiY[p] = tmp.y;
                applyPointToInput(tmp.x, tmp.y, input);
            } else {
                pointerActive[p] = false;
            }
        }
    }

    public void render(SpriteBatch batch, Assets assets, InputState input, float vw, float vh) {
        if (!visible) return;
        layoutForViewport(vw, vh);

        if (config.moveStyle == MoveStyle.DPAD) {
            renderDpad(batch, assets, input);
        } else {
            drawPixelBtn(batch, assets, ButtonId.LEFT,  input != null && input.left);
            drawPixelBtn(batch, assets, ButtonId.RIGHT, input != null && input.right);
            drawPixelBtn(batch, assets, ButtonId.UP,    input != null && input.up);
        }
        drawPixelBtn(batch, assets, ButtonId.SHIELD, input != null && input.shieldHeld);
        drawPixelBtn(batch, assets, ButtonId.JUMP,   input != null && input.jumpHeld);
        batch.setColor(Color.WHITE);
    }

    private void renderDpad(SpriteBatch batch, Assets assets, InputState input) {
        Rectangle r = visRects[ButtonId.DPAD.ordinal()];
        boolean l = input != null && input.left;
        boolean ri = input != null && input.right;
        boolean u = upParryUnlocked && input != null && input.up;
        boolean any = l || ri || u;

        batch.setColor(1f, 1f, 1f, any ? 0.88f : 0.72f);
        batch.draw(assets.uiDpad[0], r.x, r.y, r.width, r.height);

        // Visually mute unused bottom arm & locked top arm
        float sx = r.width / 44f;
        float sy = r.height / 44f;
        if (!upParryUnlocked) {
            batch.setColor(0.11f, 0.13f, 0.20f, 0.52f);
            batch.draw(assets.whitePixel, r.x + 16f * sx, r.y + 29f * sy, 12f * sx, 12f * sy);
        }
        batch.setColor(0.11f, 0.13f, 0.20f, 0.62f);
        batch.draw(assets.whitePixel, r.x + 16f * sx, r.y + 3f * sy, 12f * sx, 12f * sy);

        batch.setColor(1f, 1f, 1f, 0.96f);
        if (l)  batch.draw(assets.uiDpad[1], r.x, r.y, r.width, r.height);
        if (ri) batch.draw(assets.uiDpad[2], r.x, r.y, r.width, r.height);
        if (u)  batch.draw(assets.uiDpad[3], r.x, r.y, r.width, r.height);
        batch.setColor(Color.WHITE);
    }

    private void drawPixelBtn(SpriteBatch batch, Assets assets, ButtonId id, boolean pressed) {
        if (!activeBtns[id.ordinal()]) return;
        Rectangle r = visRects[id.ordinal()];
        TextureRegion tr = assets.uiButtons[pressed ? 1 : 0][id.spriteCol];
        batch.setColor(1f, 1f, 1f, pressed ? 0.96f : 0.72f);
        batch.draw(tr, r.x, r.y, r.width, r.height);
    }
}

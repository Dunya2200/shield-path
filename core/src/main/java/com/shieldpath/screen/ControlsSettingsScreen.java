package com.shieldpath.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.shieldpath.ShieldPathGame;
import com.shieldpath.config.GameConfig;
import com.shieldpath.input.TouchLayoutConfig;
import com.shieldpath.input.TouchLayoutConfig.ButtonId;
import com.shieldpath.input.TouchLayoutConfig.MoveStyle;
import com.shieldpath.ui.PixelUi;

/**
 * Interactive 1:1 pixel-art Touch Controls Editor (event-driven InputProcessor!):
 * - Toggle between 3 directional buttons ('3 КНОПКИ', default) and unified cross ('КРЕСТ')
 * - Displays the exact real level area so you can place buttons cleanly in the outer margins
 * - Drag any control freely and resize selected or all controls (70% .. 150%)
 */
public class ControlsSettingsScreen extends ScreenAdapter {
    private final ShieldPathGame game;
    private final Screen returnScreen;
    private final Runnable onSavedCallback;

    private final OrthographicCamera cam;
    private final Viewport viewport;
    private final SpriteBatch batch;
    private final GlyphLayout layout = new GlyphLayout();
    private final Vector2 touchPos = new Vector2();

    private final TouchLayoutConfig config = new TouchLayoutConfig();
    private final Rectangle[] btnRects = new Rectangle[TouchLayoutConfig.COUNT];

    private final Rectangle btnBack  = new Rectangle();
    private final Rectangle btnStyle = new Rectangle();
    private final Rectangle btnScope = new Rectangle();
    private final Rectangle btnMinus = new Rectangle();
    private final Rectangle sizePill = new Rectangle();
    private final Rectangle btnPlus  = new Rectangle();
    private final Rectangle btnReset = new Rectangle();

    private ButtonId selectedBtn;
    private boolean resizeAllMode = true;
    private ButtonId draggingBtn = null;
    private int dragPointer = -1;
    private float dragOffX = 0f;
    private float dragOffY = 0f;
    private boolean disposed = false;

    private static final float TOP_BAR_H = 34f;

    private final InputAdapter inputProcessor = new InputAdapter() {
        @Override
        public boolean touchDown(int screenX, int screenY, int pointer, int button) {
            if (disposed) return false;
            touchPos.set(screenX, screenY);
            viewport.unproject(touchPos);

            if (PixelUi.hit(btnBack, touchPos.x, touchPos.y, 6f, 6f)) {
                saveAndReturn();
                return true;
            }
            if (PixelUi.hit(btnStyle, touchPos.x, touchPos.y, 3f, 6f)) {
                config.moveStyle = (config.moveStyle == MoveStyle.DPAD) ? MoveStyle.BUTTONS : MoveStyle.DPAD;
                selectedBtn = (config.moveStyle == MoveStyle.DPAD) ? ButtonId.DPAD : ButtonId.LEFT;
                config.saveTo(game.save);
                game.assets.play(game.assets.sfxButtonHit, 0.7f, 1.05f);
                return true;
            }
            if (PixelUi.hit(btnScope, touchPos.x, touchPos.y, 3f, 6f)) {
                resizeAllMode = !resizeAllMode;
                game.assets.play(game.assets.sfxUiClick, 0.65f, 1.05f);
                return true;
            }
            if (PixelUi.hit(btnMinus, touchPos.x, touchPos.y, 4f, 6f)) {
                changeSize(-TouchLayoutConfig.SCALE_STEP);
                return true;
            }
            if (PixelUi.hit(btnPlus, touchPos.x, touchPos.y, 4f, 6f)) {
                changeSize(TouchLayoutConfig.SCALE_STEP);
                return true;
            }
            if (PixelUi.hit(btnReset, touchPos.x, touchPos.y, 6f, 6f)) {
                config.resetPositionsAndSizes();
                config.saveTo(game.save);
                game.assets.play(game.assets.sfxButtonHit, 0.7f, 1.0f);
                return true;
            }

            refreshButtonRects();
            ButtonId[] visibleControls = config.getStyleButtons();
            for (int i = visibleControls.length - 1; i >= 0; i--) {
                ButtonId id = visibleControls[i];
                Rectangle r = btnRects[id.ordinal()];
                if (PixelUi.hit(r, touchPos.x, touchPos.y, 10f, 10f)) {
                    selectedBtn = id;
                    draggingBtn = id;
                    dragPointer = pointer;
                    dragOffX = touchPos.x - r.x;
                    dragOffY = touchPos.y - r.y;
                    game.assets.play(game.assets.sfxUiClick, 0.5f, 1.1f);
                    return true;
                }
            }
            return true;
        }

        @Override
        public boolean touchDragged(int screenX, int screenY, int pointer) {
            if (disposed || draggingBtn == null || pointer != dragPointer) return false;
            touchPos.set(screenX, screenY);
            viewport.unproject(touchPos);
            float vw = viewport.getWorldWidth();
            float vh = viewport.getWorldHeight();
            float maxTop = vh - TOP_BAR_H - 16f;
            config.setFromScreenPos(draggingBtn, touchPos.x - dragOffX, touchPos.y - dragOffY, vw, vh, maxTop);
            return true;
        }

        @Override
        public boolean touchUp(int screenX, int screenY, int pointer, int button) {
            if (draggingBtn != null && pointer == dragPointer) {
                config.saveTo(game.save);
                draggingBtn = null;
                dragPointer = -1;
            }
            return true;
        }

        @Override
        public boolean touchCancelled(int screenX, int screenY, int pointer, int button) {
            return touchUp(screenX, screenY, pointer, button);
        }

        @Override
        public boolean mouseMoved(int screenX, int screenY) {
            touchPos.set(screenX, screenY);
            viewport.unproject(touchPos);
            return false;
        }
    };

    public ControlsSettingsScreen(ShieldPathGame game, Screen returnScreen, Runnable onSavedCallback) {
        this.game = game;
        this.returnScreen = returnScreen;
        this.onSavedCallback = onSavedCallback;

        cam = new OrthographicCamera();
        viewport = new ExtendViewport(GameConfig.VIEWPORT_WIDTH, GameConfig.VIEWPORT_HEIGHT, cam);
        batch = new SpriteBatch();

        config.loadFrom(game.save);
        selectedBtn = (config.moveStyle == MoveStyle.DPAD) ? ButtonId.DPAD : ButtonId.SHIELD;
        for (int i = 0; i < TouchLayoutConfig.COUNT; i++) {
            btnRects[i] = new Rectangle();
        }
        layoutUi();
    }

    public void setPreviewMode(MoveStyle style) {
        config.moveStyle = style;
        selectedBtn = (style == MoveStyle.DPAD) ? ButtonId.DPAD : ButtonId.SHIELD;
        refreshButtonRects();
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(inputProcessor);
    }

    @Override
    public void hide() {
        if (Gdx.input.getInputProcessor() == inputProcessor) {
            Gdx.input.setInputProcessor(null);
        }
    }

    private void layoutUi() {
        float vw = viewport.getWorldWidth();
        float vh = viewport.getWorldHeight();
        float safeX = PixelUi.safeInsetX();
        cam.position.set(vw * 0.5f, vh * 0.5f, 0f);
        cam.update();

        float bh = 24f;
        float barY = vh - bh - 5f;
        btnBack.set(safeX, barY, 64f, bh);
        btnReset.set(vw - safeX - 58f, barY, 58f, bh);

        float cx = vw * 0.5f;
        float styleW = 74f;
        float scopeW = 64f;
        float minusW = 28f;
        float pillW  = 46f;
        float plusW  = 28f;
        float gap    = 4f;
        float totalW = styleW + scopeW + minusW + pillW + plusW + gap * 4f;
        float x0 = Math.round(cx - totalW * 0.5f);

        btnStyle.set(x0, barY, styleW, bh);
        btnScope.set(btnStyle.x + styleW + gap, barY, scopeW, bh);
        btnMinus.set(btnScope.x + scopeW + gap, barY, minusW, bh);
        sizePill.set(btnMinus.x + minusW + gap, barY, pillW, bh);
        btnPlus.set(sizePill.x + pillW + gap, barY, plusW, bh);

        refreshButtonRects();
    }

    private void refreshButtonRects() {
        float vw = viewport.getWorldWidth();
        float vh = viewport.getWorldHeight();
        for (ButtonId id : ButtonId.values()) {
            config.resolveRect(id, vw, vh, btnRects[id.ordinal()]);
        }
    }

    @Override
    public void render(float delta) {
        handleKeys();
        if (disposed) return;

        float vw = viewport.getWorldWidth();
        float vh = viewport.getWorldHeight();
        refreshButtonRects();

        Gdx.gl.glClearColor(0.36f, 0.23f, 0.14f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        viewport.apply();
        batch.setProjectionMatrix(cam.combined);
        batch.begin();

        drawPreviewPlayfield(vw, vh);

        batch.setColor(0.08f, 0.10f, 0.16f, 0.88f);
        batch.draw(game.assets.whitePixel, 0f, vh - TOP_BAR_H, vw, TOP_BAR_H);
        batch.setColor(PixelUi.OUTLINE);
        batch.draw(game.assets.whitePixel, 0f, vh - TOP_BAR_H - 1f, vw, 1f);
        batch.setColor(Color.WHITE);

        PixelUi.drawButton(batch, game.assets, layout, btnBack, "< НАЗАД", btnBack.contains(touchPos), PixelUi.Style.GOLD);

        String styleText = (config.moveStyle == MoveStyle.DPAD) ? "КРЕСТ" : "3 КНОПКИ";
        PixelUi.drawButton(batch, game.assets, layout, btnStyle, styleText, btnStyle.contains(touchPos), PixelUi.Style.GREEN);

        String scopeText = resizeAllMode ? "ВСЕ" : selectedBtn.label;
        PixelUi.drawButton(batch, game.assets, layout, btnScope, scopeText, btnScope.contains(touchPos), PixelUi.Style.STONE);
        PixelUi.drawButton(batch, game.assets, layout, btnMinus, "-", btnMinus.contains(touchPos), PixelUi.Style.STONE);

        int pct = resizeAllMode ? config.getAverageScalePercent() : config.getScalePercent(selectedBtn);
        PixelUi.drawPanel(batch, game.assets, sizePill.x, sizePill.y, sizePill.width, sizePill.height);
        PixelUi.drawCenteredInRect(batch, game.assets, layout, pct + "%", sizePill, 1f, PixelUi.TEXT_GOLD, 0f);

        PixelUi.drawButton(batch, game.assets, layout, btnPlus, "+", btnPlus.contains(touchPos), PixelUi.Style.STONE);
        PixelUi.drawButton(batch, game.assets, layout, btnReset, "СБРОС", btnReset.contains(touchPos), PixelUi.Style.STONE);

        Rectangle hintRect = new Rectangle(0f, vh - TOP_BAR_H - 16f, vw, 14f);
        PixelUi.drawCenteredInRect(batch, game.assets, layout,
            "Перетащи кнопки | " + selectedBtn.label + ": " + config.getScalePercent(selectedBtn) + "%",
            hintRect, 1f, PixelUi.TEXT_GOLD, 0f);

        ButtonId[] visibleControls = config.getStyleButtons();
        for (ButtonId id : visibleControls) {
            Rectangle r = btnRects[id.ordinal()];
            boolean isSel = (id == selectedBtn);
            boolean isDrag = (id == draggingBtn);

            if (isSel) {
                float pad = isDrag ? 3f : 2f;
                float bx = Math.round(r.x - pad), by = Math.round(r.y - pad);
                float bw = Math.round(r.width + pad * 2f), bh = Math.round(r.height + pad * 2f);
                batch.setColor(PixelUi.GOLD_HI);
                batch.draw(game.assets.whitePixel, bx, by, bw, 2f);
                batch.draw(game.assets.whitePixel, bx, by + bh - 2f, bw, 2f);
                batch.draw(game.assets.whitePixel, bx, by, 2f, bh);
                batch.draw(game.assets.whitePixel, bx + bw - 2f, by, 2f, bh);
            }

            if (id == ButtonId.DPAD) {
                batch.setColor(1f, 1f, 1f, isSel ? 0.96f : 0.78f);
                batch.draw(game.assets.uiDpad[0], r.x, r.y, r.width, r.height);
            } else {
                TextureRegion tr = game.assets.uiButtons[isDrag ? 1 : 0][id.spriteCol];
                batch.setColor(1f, 1f, 1f, isSel ? 0.96f : 0.76f);
                batch.draw(tr, r.x, r.y, r.width, r.height);
            }
        }
        batch.setColor(Color.WHITE);

        batch.end();
    }

    private void drawPreviewPlayfield(float vw, float vh) {
        int cols = (int) Math.ceil(vw / 16f) + 1;
        int rows = (int) Math.ceil(vh / 16f) + 1;
        batch.setColor(Color.WHITE);
        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < cols; x++) {
                int v = PixelUi.dirtVariant(x, y);
                batch.draw(game.assets.tiles[0][v], x * 16f, y * 16f);
            }
        }

        // Exact visual footprint of the 30x17 level inside WorldRenderer's touch ExtendViewport(576, 320)!
        float aspect = vw / Math.max(1f, vh);
        float worldW, worldH;
        if (aspect >= 576f / 320f) {
            worldH = 320f;
            worldW = worldH * aspect;
        } else {
            worldW = 576f;
            worldH = worldW / aspect;
        }
        float scaleX = vw / worldW;
        float scaleY = vh / worldH;
        float roomW = Math.round(448f * scaleX); // 28 inner tiles
        float roomH = Math.round(224f * scaleY); // 14 inner rows
        float roomX = Math.round((vw - roomW) * 0.5f);
        float roomTop = Math.min(vh - TOP_BAR_H - 18f, Math.round(vh - 16f - 16f * scaleY));
        float roomY = Math.round(roomTop - roomH);

        batch.setColor(PixelUi.OUTLINE);
        batch.draw(game.assets.whitePixel, roomX - 2f, roomY - 2f, roomW + 4f, roomH + 4f);
        batch.setColor(Color.WHITE);

        batch.draw(game.assets.bgSkyTex, roomX, roomY, roomW, roomH);
        batch.draw(game.assets.bgMountainsTex, roomX, roomY, roomW, roomH);
        batch.draw(game.assets.bgTreesFarTex, roomX, roomY, roomW, roomH * 0.78f);

        float floorY = roomY;
        int floorCols = (int) Math.floor(roomW / 16f);
        for (int i = 0; i < floorCols; i++) {
            float fx = roomX + i * 16f;
            batch.draw(game.assets.tiles[0][PixelUi.dirtVariant(i, 2)], fx, floorY);
            batch.draw(game.assets.tiles[0][3], fx, floorY);
        }
        batch.draw(game.assets.heroFrames[0], roomX + 24f, floorY + 14f, 28f, 28f);
        batch.draw(game.assets.exitGateTex, roomX + roomW - 52f, floorY + 16f, 28f, 32f);
    }

    private void handleKeys() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) || Gdx.input.isKeyJustPressed(Input.Keys.BACK)) {
            saveAndReturn();
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.MINUS) || Gdx.input.isKeyJustPressed(Input.Keys.NUMPAD_SUBTRACT)) {
            changeSize(-TouchLayoutConfig.SCALE_STEP);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.EQUALS) || Gdx.input.isKeyJustPressed(Input.Keys.PLUS)
                || Gdx.input.isKeyJustPressed(Input.Keys.NUMPAD_ADD)) {
            changeSize(TouchLayoutConfig.SCALE_STEP);
        }
    }

    private void changeSize(float delta) {
        if (resizeAllMode) {
            config.adjustAllScales(delta);
        } else {
            config.adjustScale(selectedBtn, delta);
        }
        config.saveTo(game.save);
        game.assets.play(game.assets.sfxUiClick, 0.6f, delta > 0 ? 1.1f : 0.9f);
    }

    private void saveAndReturn() {
        config.saveTo(game.save);
        game.assets.play(game.assets.sfxUiClick, 0.65f, 0.95f);
        if (onSavedCallback != null) {
            onSavedCallback.run();
        }
        if (returnScreen != null) {
            game.setScreen(returnScreen);
        } else {
            game.setScreen(new MenuScreen(game));
        }
        dispose();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
        layoutUi();
    }

    @Override
    public void dispose() {
        disposed = true;
        if (Gdx.input.getInputProcessor() == inputProcessor) {
            Gdx.input.setInputProcessor(null);
        }
        batch.dispose();
    }
}

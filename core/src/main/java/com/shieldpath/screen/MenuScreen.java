package com.shieldpath.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.shieldpath.ShieldPathGame;
import com.shieldpath.config.GameConfig;
import com.shieldpath.ui.PixelUi;
import com.shieldpath.world.LevelRegistry;

/**
 * Clean, adaptive 16-bit main menu with large buttons and event-driven zero-latency touch input.
 */
public class MenuScreen extends ScreenAdapter {
    private final ShieldPathGame game;
    private final OrthographicCamera cam;
    private final Viewport viewport;
    private final SpriteBatch batch;
    private final GlyphLayout layout = new GlyphLayout();
    private final Vector2 touchPos = new Vector2();

    private final Rectangle titlePanel = new Rectangle();
    private final Rectangle[] buttons = new Rectangle[5];
    private int selectedIndex = 0;
    private int pendingButton = -1;
    private float time = 0f;
    private boolean disposed = false;

    private final InputAdapter inputProcessor = new InputAdapter() {
        @Override
        public boolean touchDown(int screenX, int screenY, int pointer, int button) {
            if (disposed) return false;
            touchPos.set(screenX, screenY);
            viewport.unproject(touchPos);
            for (int i = 0; i < buttons.length; i++) {
                if (PixelUi.hit(buttons[i], touchPos.x, touchPos.y, 12f, 2f)) {
                    selectedIndex = i;
                    pendingButton = i;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean mouseMoved(int screenX, int screenY) {
            if (disposed) return false;
            touchPos.set(screenX, screenY);
            viewport.unproject(touchPos);
            for (int i = 0; i < buttons.length; i++) {
                if (buttons[i].contains(touchPos)) {
                    selectedIndex = i;
                    break;
                }
            }
            return false;
        }
    };

    public MenuScreen(ShieldPathGame game) {
        this.game = game;
        cam = new OrthographicCamera();
        viewport = new ExtendViewport(GameConfig.VIEWPORT_WIDTH, GameConfig.VIEWPORT_HEIGHT, cam);
        batch = new SpriteBatch();
        for (int i = 0; i < buttons.length; i++) buttons[i] = new Rectangle();
        layoutButtons();
    }

    private void layoutButtons() {
        float vw = viewport.getWorldWidth();
        float vh = viewport.getWorldHeight();
        cam.position.set(vw * 0.5f, vh * 0.5f, 0f);
        cam.update();

        float bw = 188f, bh = 26f, step = 30f;
        float bx = Math.round((vw - bw) * 0.5f);
        float startY = Math.round(vh * 0.5f + 28f);
        for (int i = 0; i < buttons.length; i++) {
            buttons[i].set(bx, startY - i * step, bw, bh);
        }
        float tw = 264f, th = 40f;
        titlePanel.set(Math.round((vw - tw) * 0.5f), Math.round(startY + bh + 12f), tw, th);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(inputProcessor);
        pendingButton = -1;
        game.assets.setMenuMusic();
    }

    @Override
    public void hide() {
        if (Gdx.input.getInputProcessor() == inputProcessor) {
            Gdx.input.setInputProcessor(null);
        }
    }

    @Override
    public void render(float delta) {
        time += Math.min(delta, 0.05f);
        handleInput();
        if (disposed) return;

        float vw = viewport.getWorldWidth();
        float vh = viewport.getWorldHeight();

        Gdx.gl.glClearColor(0.36f, 0.23f, 0.14f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        viewport.apply();
        batch.setProjectionMatrix(cam.combined);
        batch.begin();

        PixelUi.drawSunlitBackdrop(batch, game.assets, vw, vh, time, true);

        PixelUi.drawPanel(batch, game.assets, titlePanel.x, titlePanel.y, titlePanel.width, titlePanel.height);
        PixelUi.drawCenteredInRect(batch, game.assets, layout, "ПУТЬ ЩИТОНОСЦА", titlePanel, 2f, PixelUi.TEXT_GOLD, 0f);

        String playLabel = game.save.hasAnyProgress() ? "ПРОДОЛЖИТЬ" : "ИГРАТЬ";
        String soundLabel = game.assets.soundEnabled ? "ЗВУК: ВКЛ" : "ЗВУК: ВЫКЛ";
        String[] labels = { playLabel, "УРОВНИ", "КНОПКИ", soundLabel, "ВЫХОД" };

        for (int i = 0; i < buttons.length; i++) {
            PixelUi.Style st = (i == 0) ? PixelUi.Style.GOLD : PixelUi.Style.STONE;
            PixelUi.drawButton(batch, game.assets, layout, buttons[i], labels[i], selectedIndex == i, st);
        }

        int cleared = game.save.getClearedCount(LevelRegistry.getAllIds());
        String footer = "Локаций: " + LevelRegistry.LOCATIONS.length + "  |  Комнат: " + cleared + "/" + LevelRegistry.LEVELS.length;
        Rectangle footBar = new Rectangle(0, 0, vw, 16f);
        batch.setColor(0.08f, 0.10f, 0.16f, 0.72f);
        batch.draw(game.assets.whitePixel, footBar.x, footBar.y, footBar.width, footBar.height);
        batch.setColor(Color.WHITE);
        PixelUi.drawCenteredInRect(batch, game.assets, layout, footer, footBar, 1f, PixelUi.TEXT_GOLD, 0f);

        batch.end();
    }

    private void handleInput() {
        if (pendingButton >= 0) {
            int idx = pendingButton;
            pendingButton = -1;
            activateButton(idx);
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W)) {
            selectedIndex = (selectedIndex + buttons.length - 1) % buttons.length;
            game.assets.play(game.assets.sfxUiClick, 0.55f, 1.05f);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S)) {
            selectedIndex = (selectedIndex + 1) % buttons.length;
            game.assets.play(game.assets.sfxUiClick, 0.55f, 0.95f);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            activateButton(selectedIndex);
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.M)) {
            toggleSound();
        }
    }

    private void activateButton(int index) {
        game.assets.play(game.assets.sfxUiClick, 0.7f, 1.0f);
        switch (index) {
            case 0: {
                int resumeIdx = game.save.getResumeLevelIndex(LevelRegistry.LEVELS.length);
                game.setScreen(new PlayScreen(game, resumeIdx));
                dispose();
                break;
            }
            case 1:
                game.setScreen(new LevelSelectScreen(game));
                dispose();
                break;
            case 2:
                game.setScreen(new ControlsSettingsScreen(game, null, null));
                dispose();
                break;
            case 3:
                toggleSound();
                break;
            case 4:
                Gdx.app.exit();
                break;
            default:
                break;
        }
    }

    private void toggleSound() {
        boolean next = !game.assets.soundEnabled;
        game.assets.setSoundEnabled(next);
        game.save.setSoundEnabled(next);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
        layoutButtons();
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

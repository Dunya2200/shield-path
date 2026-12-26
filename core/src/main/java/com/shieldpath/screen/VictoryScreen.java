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
 * Clean, adaptive per-location Victory screen with large buttons and event-driven touch input.
 */
public class VictoryScreen extends ScreenAdapter {
    private final ShieldPathGame game;
    private final int completedLocationIndex;
    private final boolean hasNextLocation;
    private final OrthographicCamera cam;
    private final Viewport viewport;
    private final SpriteBatch batch;
    private final GlyphLayout layout = new GlyphLayout();
    private final Vector2 touchPos = new Vector2();

    private final Rectangle panel     = new Rectangle();
    private final Rectangle titleRect = new Rectangle();
    private final Rectangle statsRect = new Rectangle();
    private final Rectangle subRect   = new Rectangle();
    private final Rectangle[] buttons;
    private int selected = 0;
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
                if (PixelUi.hit(buttons[i], touchPos.x, touchPos.y, 6f, 8f)) {
                    selected = i;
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
                    selected = i;
                    break;
                }
            }
            return false;
        }
    };

    public VictoryScreen(ShieldPathGame game) {
        this(game, 0);
    }

    public VictoryScreen(ShieldPathGame game, int completedLocationIndex) {
        this.game = game;
        this.completedLocationIndex = Math.max(0, Math.min(LevelRegistry.LOCATIONS.length - 1, completedLocationIndex));
        this.hasNextLocation = (this.completedLocationIndex + 1 < LevelRegistry.LOCATIONS.length);

        cam = new OrthographicCamera();
        viewport = new ExtendViewport(GameConfig.VIEWPORT_WIDTH, GameConfig.VIEWPORT_HEIGHT, cam);
        batch = new SpriteBatch();

        buttons = new Rectangle[hasNextLocation ? 3 : 2];
        for (int i = 0; i < buttons.length; i++) buttons[i] = new Rectangle();
        layoutButtons();
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(inputProcessor);
        pendingButton = -1;
        game.assets.setVictoryMusic();
    }

    @Override
    public void hide() {
        if (Gdx.input.getInputProcessor() == inputProcessor) {
            Gdx.input.setInputProcessor(null);
        }
    }

    private void layoutButtons() {
        float vw = viewport.getWorldWidth();
        float vh = viewport.getWorldHeight();
        cam.position.set(vw * 0.5f, vh * 0.5f, 0f);
        cam.update();
        float cx = vw * 0.5f;
        float cy = vh * 0.5f;

        float pw = 330f, ph = 104f;
        float px = Math.round(cx - pw * 0.5f);
        float py = Math.round(cy - 14f);
        panel.set(px, py, pw, ph);
        titleRect.set(px, py + ph - 40f, pw, 32f);
        statsRect.set(px, py + 32f, pw, 22f);
        subRect.set(px, py + 10f, pw, 20f);

        float by = py - 38f;
        float bh = 28f;
        if (hasNextLocation) {
            float bw = 104f, gap = 8f;
            float totalW = bw * 3f + gap * 2f;
            float bx0 = Math.round(cx - totalW * 0.5f);
            for (int i = 0; i < 3; i++) {
                buttons[i].set(bx0 + i * (bw + gap), by, bw, bh);
            }
        } else {
            buttons[0].set(Math.round(cx - 126f), by, 118f, bh);
            buttons[1].set(Math.round(cx + 8f), by, 118f, bh);
        }
    }

    @Override
    public void render(float delta) {
        time += Math.min(delta, 0.05f);
        handleInput();
        if (disposed) return;

        float vw = viewport.getWorldWidth();
        float vh = viewport.getWorldHeight();
        LevelRegistry.LocationInfo loc = LevelRegistry.LOCATIONS[completedLocationIndex];

        Gdx.gl.glClearColor(0.36f, 0.23f, 0.14f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        viewport.apply();
        batch.setProjectionMatrix(cam.combined);
        batch.begin();

        PixelUi.drawBackdrop(batch, game.assets, loc.biome, vw, vh, time, true);

        PixelUi.drawPanel(batch, game.assets, panel.x, panel.y, panel.width, panel.height);
        String heading;
        float titleScale = 1.5f;
        switch (completedLocationIndex) {
            case 0:  heading = "ОПУШКА ПРОЙДЕНА!";     titleScale = 2f; break;
            case 1:  heading = "КАМЕНОЛОМНЯ ПРОЙДЕНА!"; break;
            case 2:  heading = "ВОДОПАДЫ ПРОЙДЕНЫ!";    break;
            case 3:  heading = "ПЕРЕВАЛ ПРОЙДЕН!";      break;
            default: heading = "ФОНАРЬ ВОЗВРАЩЁН!";     titleScale = 2f; break;
        }
        PixelUi.drawCenteredInRect(batch, game.assets, layout, heading, titleRect, titleScale, PixelUi.TEXT_GOLD, 0f);

        int cleared = game.save.getClearedCount(loc.getLevelIds());
        PixelUi.drawCenteredInRect(batch, game.assets, layout,
            "Комнат: " + cleared + "/" + loc.count,
            statsRect, 1f, Color.WHITE, 0f);

        String sub;
        switch (completedLocationIndex) {
            case 0:  sub = "Путь в Рыжую каменоломню открыт!"; break;
            case 1:  sub = "Путь к Бирюзовым водопадам открыт!"; break;
            case 2:  sub = "Путь на Ветреный перевал открыт!"; break;
            case 3:  sub = "Впереди сияет Вершина Башни!"; break;
            default: sub = "Все 5 миров пройдены! Королевство спасено!"; break;
        }
        PixelUi.drawCenteredInRect(batch, game.assets, layout, sub, subRect, 1f, PixelUi.TEXT_MUTED, 0f);

        if (completedLocationIndex == 4) {
            float bob = (float) Math.round(Math.sin(time * 3.5f) * 2.5f);
            batch.draw(game.assets.sunLanternTex, Math.round(vw * 0.5f - 12f), Math.round(panel.y + panel.height + 6f + bob), 24f, 28f);
        }

        if (hasNextLocation) {
            PixelUi.drawButton(batch, game.assets, layout, buttons[0], "ДАЛЕЕ >", selected == 0, PixelUi.Style.GOLD);
            PixelUi.drawButton(batch, game.assets, layout, buttons[1], "УРОВНИ",  selected == 1, PixelUi.Style.STONE);
            PixelUi.drawButton(batch, game.assets, layout, buttons[2], "В МЕНЮ",  selected == 2, PixelUi.Style.STONE);
        } else {
            PixelUi.drawButton(batch, game.assets, layout, buttons[0], "УРОВНИ", selected == 0, PixelUi.Style.GOLD);
            PixelUi.drawButton(batch, game.assets, layout, buttons[1], "В МЕНЮ", selected == 1, PixelUi.Style.STONE);
        }

        batch.end();
    }

    private void handleInput() {
        if (pendingButton >= 0) {
            int idx = pendingButton;
            pendingButton = -1;
            activate(idx);
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT) || Gdx.input.isKeyJustPressed(Input.Keys.A)) {
            selected = (selected + buttons.length - 1) % buttons.length;
            game.assets.play(game.assets.sfxUiClick, 0.5f, 1.0f);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT) || Gdx.input.isKeyJustPressed(Input.Keys.D)) {
            selected = (selected + 1) % buttons.length;
            game.assets.play(game.assets.sfxUiClick, 0.5f, 1.0f);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            activate(selected);
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) || Gdx.input.isKeyJustPressed(Input.Keys.BACK)) {
            activate(buttons.length - 1);
        }
    }

    private void activate(int idx) {
        game.assets.play(game.assets.sfxUiClick, 0.7f, 1.0f);
        if (hasNextLocation) {
            if (idx == 0) {
                int nextStart = LevelRegistry.LOCATIONS[completedLocationIndex + 1].startLevelIndex;
                game.setScreen(new PlayScreen(game, nextStart));
            } else if (idx == 1) {
                game.setScreen(new LevelSelectScreen(game, completedLocationIndex + 1));
            } else {
                game.setScreen(new MenuScreen(game));
            }
        } else {
            if (idx == 0) game.setScreen(new LevelSelectScreen(game, completedLocationIndex));
            else game.setScreen(new MenuScreen(game));
        }
        dispose();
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

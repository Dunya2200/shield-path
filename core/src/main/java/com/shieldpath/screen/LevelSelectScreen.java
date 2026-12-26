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
 * Clean, cutout-safe multi-location level selector (2x5 grid per location)
 * with large responsive cards, generous hit targets, and event-driven touch input.
 */
public class LevelSelectScreen extends ScreenAdapter {
    private final ShieldPathGame game;
    private final OrthographicCamera cam;
    private final Viewport viewport;
    private final SpriteBatch batch;
    private final GlyphLayout layout = new GlyphLayout();
    private final Vector2 touchPos = new Vector2();

    private final Rectangle[] cards = new Rectangle[10];
    private final Rectangle btnBack    = new Rectangle();
    private final Rectangle btnPrevLoc = new Rectangle();
    private final Rectangle btnNextLoc = new Rectangle();
    private final Rectangle headerBar  = new Rectangle();
    private final Rectangle panel      = new Rectangle();
    private final Rectangle roomTitleRect = new Rectangle();

    private int locationIndex;
    private int selectedLocal;
    private float time = 0f;
    private boolean disposed = false;

    private boolean pendingBack = false;
    private int pendingSwitchDir = 0;
    private int pendingCardIndex = -1;

    private final InputAdapter inputProcessor = new InputAdapter() {
        @Override
        public boolean touchDown(int screenX, int screenY, int pointer, int button) {
            if (disposed) return false;
            touchPos.set(screenX, screenY);
            viewport.unproject(touchPos);

            if (PixelUi.hit(btnBack, touchPos.x, touchPos.y, 8f, 6f)) {
                pendingBack = true;
                return true;
            }
            if (PixelUi.hit(btnPrevLoc, touchPos.x, touchPos.y, 8f, 6f)) {
                pendingSwitchDir = -1;
                return true;
            }
            if (PixelUi.hit(btnNextLoc, touchPos.x, touchPos.y, 8f, 6f)) {
                pendingSwitchDir = 1;
                return true;
            }
            int count = LevelRegistry.LOCATIONS[locationIndex].count;
            for (int i = 0; i < count; i++) {
                if (PixelUi.hit(cards[i], touchPos.x, touchPos.y, 4f, 4f)) {
                    selectedLocal = i;
                    pendingCardIndex = i;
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
            int count = LevelRegistry.LOCATIONS[locationIndex].count;
            for (int i = 0; i < count; i++) {
                if (cards[i].contains(touchPos)) {
                    selectedLocal = i;
                    break;
                }
            }
            return false;
        }
    };

    public LevelSelectScreen(ShieldPathGame game) {
        this(game, LevelRegistry.getLocationForLevel(game.save.getResumeLevelIndex(LevelRegistry.LEVELS.length)));
    }

    public LevelSelectScreen(ShieldPathGame game, int startLocationIndex) {
        this.game = game;
        cam = new OrthographicCamera();
        viewport = new ExtendViewport(GameConfig.VIEWPORT_WIDTH, GameConfig.VIEWPORT_HEIGHT, cam);
        batch = new SpriteBatch();

        this.locationIndex = Math.max(0, Math.min(LevelRegistry.LOCATIONS.length - 1, startLocationIndex));
        int resumeGlobal = game.save.getResumeLevelIndex(LevelRegistry.LEVELS.length);
        LevelRegistry.LocationInfo loc = LevelRegistry.LOCATIONS[locationIndex];
        if (resumeGlobal >= loc.startLevelIndex && resumeGlobal < loc.startLevelIndex + loc.count) {
            this.selectedLocal = resumeGlobal - loc.startLevelIndex;
        } else {
            this.selectedLocal = 0;
        }

        for (int i = 0; i < cards.length; i++) cards[i] = new Rectangle();
        layoutGrid();
    }

    private void layoutGrid() {
        float vw = viewport.getWorldWidth();
        float vh = viewport.getWorldHeight();
        float safeX = PixelUi.safeInsetX();
        cam.position.set(vw * 0.5f, vh * 0.5f, 0f);
        cam.update();

        float topH = 26f;
        float topY = vh - topH - 6f;
        btnBack.set(safeX, topY, 72f, topH);

        float headerW = 240f;
        float arrowW = 30f;
        float hx = Math.round((vw - headerW) * 0.5f + 16f);
        if (hx - arrowW - 6f < btnBack.x + btnBack.width + 6f) {
            hx = btnBack.x + btnBack.width + arrowW + 12f;
        }
        btnPrevLoc.set(hx - arrowW - 4f, topY, arrowW, topH);
        headerBar.set(hx, topY, headerW, topH);
        btnNextLoc.set(hx + headerW + 4f, topY, arrowW, topH);

        float cardW = 64f, cardH = 44f, gapX = 10f, gapY = 10f;
        float gridW = 5 * cardW + 4 * gapX;
        float startX = Math.round((vw - gridW) * 0.5f);

        float pw = gridW + 28f;
        float ph = 148f;
        float px = Math.round((vw - pw) * 0.5f);
        float py = Math.round((vh - ph) * 0.5f - 10f);
        panel.set(px, py, pw, ph);
        roomTitleRect.set(px, py + 4f, pw, 22f);

        float row0Y = py + ph - 14f - cardH;
        float row1Y = row0Y - cardH - gapY;
        for (int i = 0; i < cards.length; i++) {
            int col = i % 5;
            int row = i / 5;
            cards[i].set(startX + col * (cardW + gapX), row == 0 ? row0Y : row1Y, cardW, cardH);
        }
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(inputProcessor);
        pendingBack = false;
        pendingSwitchDir = 0;
        pendingCardIndex = -1;
        game.assets.setBiomeMusic(LevelRegistry.LOCATIONS[locationIndex].biome);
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
        LevelRegistry.LocationInfo loc = LevelRegistry.LOCATIONS[locationIndex];

        Gdx.gl.glClearColor(0.36f, 0.23f, 0.14f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        viewport.apply();
        batch.setProjectionMatrix(cam.combined);
        batch.begin();

        PixelUi.drawBackdrop(batch, game.assets, loc.biome, vw, vh, time, false);

        PixelUi.drawButton(batch, game.assets, layout, btnBack, "< НАЗАД", btnBack.contains(touchPos), PixelUi.Style.STONE);

        PixelUi.drawButton(batch, game.assets, layout, btnPrevLoc, "<",
            locationIndex > 0 && btnPrevLoc.contains(touchPos),
            locationIndex > 0 ? PixelUi.Style.STONE : PixelUi.Style.LOCKED);
        PixelUi.drawButton(batch, game.assets, layout, btnNextLoc, ">",
            locationIndex + 1 < LevelRegistry.LOCATIONS.length && btnNextLoc.contains(touchPos),
            locationIndex + 1 < LevelRegistry.LOCATIONS.length ? PixelUi.Style.STONE : PixelUi.Style.LOCKED);

        int cleared = game.save.getClearedCount(loc.getLevelIds());
        PixelUi.drawPanel(batch, game.assets, headerBar.x, headerBar.y, headerBar.width, headerBar.height);
        PixelUi.drawCenteredInRect(batch, game.assets, layout,
            (locationIndex + 1) + ". " + loc.name.toUpperCase() + "  " + cleared + "/" + loc.count,
            headerBar, 1f, PixelUi.TEXT_GOLD, 0f);

        PixelUi.drawPanel(batch, game.assets, panel.x, panel.y, panel.width, panel.height);

        for (int i = 0; i < loc.count; i++) {
            int globalIdx = loc.startLevelIndex + i;
            LevelRegistry.Entry entry = LevelRegistry.LEVELS[globalIdx];
            boolean unlocked = game.save.isLevelUnlocked(globalIdx);
            boolean isCleared = game.save.isLevelCleared(entry.id);
            boolean sel = (selectedLocal == i);

            PixelUi.Style st = !unlocked ? PixelUi.Style.LOCKED : (isCleared ? PixelUi.Style.GREEN : PixelUi.Style.GOLD);
            PixelUi.drawButton(batch, game.assets, layout, cards[i], null, sel, st);

            Rectangle r = cards[i];
            String num = String.valueOf(i + 1);
            float dy = unlocked ? 0f : 4f;
            PixelUi.drawCenteredInRect(batch, game.assets, layout, num, r, 1.5f,
                unlocked ? Color.WHITE : PixelUi.TEXT_LOCKED, dy);

            if (isCleared) {
                PixelUi.drawCheckIcon(batch, game.assets, r.x + r.width - 12f, r.y + r.height - 11f);
            } else if (!unlocked) {
                PixelUi.drawLockIcon(batch, game.assets, r.x + r.width * 0.5f - 3.5f, r.y + 4f);
            }
        }

        int selGlobal = loc.startLevelIndex + selectedLocal;
        LevelRegistry.Entry cur = LevelRegistry.LEVELS[selGlobal];
        boolean curUnlocked = game.save.isLevelUnlocked(selGlobal);
        PixelUi.drawCenteredInRect(batch, game.assets, layout,
            (selectedLocal + 1) + ". " + cur.title,
            roomTitleRect, 1f, curUnlocked ? PixelUi.TEXT_GOLD : PixelUi.TEXT_MUTED, 0f);

        batch.end();
    }

    private void switchLocation(int dir) {
        int next = locationIndex + dir;
        if (next < 0 || next >= LevelRegistry.LOCATIONS.length) return;
        locationIndex = next;
        selectedLocal = 0;
        game.assets.setBiomeMusic(LevelRegistry.LOCATIONS[locationIndex].biome);
        game.assets.play(game.assets.sfxUiClick, 0.7f, dir > 0 ? 1.1f : 0.9f);
    }

    private void handleInput() {
        if (pendingBack) {
            pendingBack = false;
            goBack();
            return;
        }
        if (pendingSwitchDir != 0) {
            int dir = pendingSwitchDir;
            pendingSwitchDir = 0;
            switchLocation(dir);
            return;
        }
        if (pendingCardIndex >= 0) {
            int idx = pendingCardIndex;
            pendingCardIndex = -1;
            tryLaunchLevel(LevelRegistry.LOCATIONS[locationIndex].startLevelIndex + idx);
            return;
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) || Gdx.input.isKeyJustPressed(Input.Keys.BACK)) {
            goBack();
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F4)) {
            game.save.unlockAllForTesting(LevelRegistry.LEVELS.length);
            game.assets.play(game.assets.sfxButtonHit, 0.7f, 1.0f);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.Q)) {
            switchLocation(-1);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.E)) {
            switchLocation(1);
        }

        int count = LevelRegistry.LOCATIONS[locationIndex].count;
        if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT) || Gdx.input.isKeyJustPressed(Input.Keys.D)) {
            selectedLocal = (selectedLocal + 1) % count;
            game.assets.play(game.assets.sfxUiClick, 0.5f, 1.05f);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT) || Gdx.input.isKeyJustPressed(Input.Keys.A)) {
            selectedLocal = (selectedLocal + count - 1) % count;
            game.assets.play(game.assets.sfxUiClick, 0.5f, 0.95f);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S)) {
            selectedLocal = (selectedLocal + 5) % count;
            game.assets.play(game.assets.sfxUiClick, 0.5f, 0.95f);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W)) {
            selectedLocal = (selectedLocal + count - 5) % count;
            game.assets.play(game.assets.sfxUiClick, 0.5f, 1.05f);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            tryLaunchLevel(LevelRegistry.LOCATIONS[locationIndex].startLevelIndex + selectedLocal);
        }
    }

    private void tryLaunchLevel(int globalIndex) {
        if (game.save.isLevelUnlocked(globalIndex)) {
            game.assets.play(game.assets.sfxUiClick, 0.7f, 1.0f);
            game.setScreen(new PlayScreen(game, globalIndex));
            dispose();
        } else {
            game.assets.play(game.assets.sfxBlock, 0.5f, 0.8f);
        }
    }

    private void goBack() {
        game.assets.play(game.assets.sfxUiClick, 0.6f, 0.9f);
        game.setScreen(new MenuScreen(game));
        dispose();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
        layoutGrid();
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

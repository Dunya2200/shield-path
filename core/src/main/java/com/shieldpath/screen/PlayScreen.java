package com.shieldpath.screen;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.shieldpath.ShieldPathGame;
import com.shieldpath.input.InputState;
import com.shieldpath.input.TouchControlsOverlay;
import com.shieldpath.render.WorldRenderer;
import com.shieldpath.ui.PixelUi;
import com.shieldpath.world.GameWorld;
import com.shieldpath.world.LevelLoader;
import com.shieldpath.world.LevelRegistry;

/**
 * Core gameplay screen with adaptive ExtendViewport pause/story UI,
 * event-driven multitouch InputProcessor (zero dropped taps!), and full 5-world support.
 */
public class PlayScreen extends ScreenAdapter {
    private final ShieldPathGame game;
    private final GameWorld world;
    private final WorldRenderer renderer;
    private final InputState input = new InputState();
    private final TouchControlsOverlay touchOverlay;
    private final Vector2 uiTouch = new Vector2();

    private int currentLevel;
    private int syncedParries = 0;
    private int syncedDeaths = 0;

    private String storySpeaker = null;
    private String[] storyLines = null;
    private int storyIndex = 0;
    private String storyKey = null;
    private float storyOpenTimer = 0f;

    private boolean paused = false;
    private boolean disposed = false;
    private int pauseSelected = 0;
    private final Rectangle[] pauseButtons = new Rectangle[7];

    // Event-driven queued UI actions (captured in InputProcessor so zero quick taps are ever dropped!)
    private boolean pendingPauseTap = false;
    private boolean pendingStoryTap = false;
    private int pendingPauseOption = -1;

    private final InputAdapter inputProcessor = new InputAdapter() {
        @Override
        public boolean touchDown(int screenX, int screenY, int pointer, int button) {
            if (disposed) return false;
            game.assets.ensureMusicPlaying();
            uiTouch.set(screenX, screenY);
            renderer.uiViewport.unproject(uiTouch);

            if (paused) {
                for (int i = 0; i < pauseButtons.length; i++) {
                    if (PixelUi.hit(pauseButtons[i], uiTouch.x, uiTouch.y, 10f, 3f)) {
                        pauseSelected = i;
                        pendingPauseOption = i;
                        return true;
                    }
                }
                return true;
            }
            if (storyLines != null) {
                if (storyOpenTimer >= 0.14f) {
                    pendingStoryTap = true;
                }
                return true;
            }
            if (renderer.pauseHitRect.contains(uiTouch)) {
                pendingPauseTap = true;
                return true;
            }
            touchOverlay.onTouchDown(pointer, uiTouch.x, uiTouch.y,
                renderer.uiViewport.getWorldWidth(), renderer.uiViewport.getWorldHeight());
            return true;
        }

        @Override
        public boolean touchDragged(int screenX, int screenY, int pointer) {
            if (disposed) return false;
            uiTouch.set(screenX, screenY);
            renderer.uiViewport.unproject(uiTouch);
            if (!paused && storyLines == null) {
                touchOverlay.onTouchDragged(pointer, uiTouch.x, uiTouch.y,
                    renderer.uiViewport.getWorldWidth(), renderer.uiViewport.getWorldHeight());
            }
            return true;
        }

        @Override
        public boolean touchUp(int screenX, int screenY, int pointer, int button) {
            touchOverlay.onTouchUp(pointer);
            return false;
        }

        @Override
        public boolean touchCancelled(int screenX, int screenY, int pointer, int button) {
            touchOverlay.onTouchUp(pointer);
            return false;
        }

        @Override
        public boolean mouseMoved(int screenX, int screenY) {
            if (disposed || !paused) return false;
            uiTouch.set(screenX, screenY);
            renderer.uiViewport.unproject(uiTouch);
            for (int i = 0; i < pauseButtons.length; i++) {
                if (pauseButtons[i].contains(uiTouch)) {
                    pauseSelected = i;
                    break;
                }
            }
            return false;
        }
    };

    public PlayScreen(ShieldPathGame game) {
        this(game, 0);
    }

    public PlayScreen(ShieldPathGame game, int startLevelIndex) {
        this(game, startLevelIndex, game.isTouchDevice());
    }

    public PlayScreen(ShieldPathGame game, int startLevelIndex, boolean showTouchControls) {
        this.game = game;
        this.world = new GameWorld(game.assets);
        this.renderer = new WorldRenderer(game.assets);
        this.touchOverlay = new TouchControlsOverlay(showTouchControls, game.save);

        for (int i = 0; i < pauseButtons.length; i++) pauseButtons[i] = new Rectangle();
        layoutPauseButtons();
        loadLevelIndex(startLevelIndex);
    }

    private void layoutPauseButtons() {
        float vw = renderer.uiViewport.getWorldWidth();
        float vh = renderer.uiViewport.getWorldHeight();
        float bw = 182f, bh = 22f, step = 25f;
        float bx = Math.round((vw - bw) * 0.5f);
        float topBtnY = Math.round((vh + 224f) * 0.5f - 54f);
        for (int i = 0; i < pauseButtons.length; i++) {
            pauseButtons[i].set(bx, topBtnY - i * step, bw, bh);
        }
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(inputProcessor);
        touchOverlay.clearTouches();
        input.resetAll();
        pendingPauseTap = false;
        pendingStoryTap = false;
        pendingPauseOption = -1;
        touchOverlay.reloadFromSave(game.save);
        touchOverlay.layoutForViewport(renderer.uiViewport.getWorldWidth(), renderer.uiViewport.getWorldHeight());
        LevelRegistry.Entry entry = LevelRegistry.LEVELS[currentLevel];
        game.assets.setBiomeMusic(entry.biome, entry.isBossRoom);
    }

    @Override
    public void hide() {
        if (Gdx.input.getInputProcessor() == inputProcessor) {
            Gdx.input.setInputProcessor(null);
        }
        touchOverlay.clearTouches();
    }

    private void loadLevelIndex(int index) {
        int count = LevelRegistry.LEVELS.length;
        currentLevel = ((index % count) + count) % count;
        LevelRegistry.Entry entry = LevelRegistry.LEVELS[currentLevel];
        world.shieldUnlocked = entry.shieldUnlocked;
        world.upParryUnlocked = entry.upParryUnlocked;
        world.pogoUnlocked = entry.pogoUnlocked;
        world.glideUnlocked = entry.glideUnlocked;
        touchOverlay.setUnlockedAbilities(entry.shieldUnlocked, entry.upParryUnlocked);
        touchOverlay.layoutForViewport(renderer.uiViewport.getWorldWidth(), renderer.uiViewport.getWorldHeight());
        touchOverlay.clearTouches();
        input.resetAll();
        world.loadLevel(LevelLoader.load(entry.path));
        game.assets.setBiomeMusic(entry.biome, entry.isBossRoom);
        paused = false;

        String prefix = (entry.locationIndex >= 2) ? "v5_" : "v4_";
        String sKey = prefix + entry.id;
        String[] lines = entry.getStoryLines(touchOverlay.visible);
        if (lines != null && lines.length > 0 && !game.save.hasSeenStory(sKey)) {
            storySpeaker = entry.speaker;
            storyLines = lines;
            storyIndex = 0;
            storyKey = sKey;
            storyOpenTimer = 0f;
        } else {
            clearStory();
        }
    }

    private void clearStory() {
        storySpeaker = null;
        storyLines = null;
        storyIndex = 0;
        storyKey = null;
        storyOpenTimer = 0f;
    }

    @Override
    public void render(float delta) {
        handleGlobalHotkeys();
        if (disposed) return;

        if (paused) {
            handlePauseInput();
            if (disposed) return;
        } else if (storyLines != null) {
            storyOpenTimer += Math.min(delta, 0.05f);
            handleStoryInput();
        } else {
            if (pendingPauseTap) {
                pendingPauseTap = false;
                paused = true;
                pauseSelected = 0;
                touchOverlay.clearTouches();
                input.resetAll();
                game.assets.play(game.assets.sfxUiClick, 0.65f, 1.0f);
            } else {
                pollGameplayInput();
                world.update(delta, input);
                syncStatsToSave();

                if (world.levelCompleted) {
                    onLevelCompleted();
                    return;
                }
            }
        }

        Gdx.gl.glClearColor(0.36f, 0.23f, 0.14f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        String activeLine = (storyLines != null && storyIndex < storyLines.length) ? storyLines[storyIndex] : null;
        boolean hasMore = (storyLines != null && storyIndex + 1 < storyLines.length);
        String[] pauseLabels = {
            "ПРОДОЛЖИТЬ",
            "ЗАНОВО",
            "ПОДСКАЗКА",
            "УРОВНИ",
            "КНОПКИ",
            game.assets.soundEnabled ? "ЗВУК: ВКЛ" : "ЗВУК: ВЫКЛ",
            "В МЕНЮ"
        };

        renderer.render(world, input, touchOverlay, currentLevel, LevelRegistry.LEVELS.length,
                        storySpeaker, activeLine, hasMore,
                        paused, pauseButtons, pauseLabels, pauseSelected);
    }

    private void syncStatsToSave() {
        while (syncedParries < world.totalParries) {
            syncedParries++;
            game.save.addParry();
        }
        while (syncedDeaths < world.totalDeaths) {
            syncedDeaths++;
            game.save.addDeath();
        }
    }

    private void onLevelCompleted() {
        LevelRegistry.Entry entry = LevelRegistry.LEVELS[currentLevel];
        game.save.markLevelCleared(entry.id, currentLevel, LevelRegistry.LEVELS.length);

        LevelRegistry.LocationInfo loc = LevelRegistry.LOCATIONS[entry.locationIndex];
        boolean isLastOfLocation = (currentLevel == loc.startLevelIndex + loc.count - 1);
        if (isLastOfLocation) {
            game.setScreen(new VictoryScreen(game, entry.locationIndex));
            dispose();
        } else {
            loadLevelIndex(currentLevel + 1);
        }
    }

    private void handleGlobalHotkeys() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) || Gdx.input.isKeyJustPressed(Input.Keys.BACK)) {
            if (storyLines != null) {
                finishStory();
            } else {
                paused = !paused;
                pauseSelected = 0;
                touchOverlay.clearTouches();
                input.resetAll();
                game.assets.play(game.assets.sfxUiClick, 0.65f, 1.0f);
            }
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.M)) {
            toggleSound();
        }
        if (paused || storyLines != null) return;

        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            world.loadLevel(world.level);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.N)) {
            loadLevelIndex(currentLevel + 1);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.P)) {
            loadLevelIndex(currentLevel - 1);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F1)) {
            touchOverlay.visible = !touchOverlay.visible;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F2)) {
            renderer.debugBox2d = !renderer.debugBox2d;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F3)) {
            loadLevelIndex(currentLevel);
        }
    }

    private void handleStoryInput() {
        boolean advance = pendingStoryTap
                       || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)
                       || Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
                       || Gdx.input.isKeyJustPressed(Input.Keys.E);
        pendingStoryTap = false;
        if (advance) {
            game.assets.play(game.assets.sfxUiClick, 0.6f, 1.05f);
            storyIndex++;
            if (storyIndex >= storyLines.length) {
                finishStory();
            }
        }
    }

    private void finishStory() {
        if (storyKey != null) {
            game.save.markStorySeen(storyKey);
        }
        clearStory();
        touchOverlay.clearTouches();
        input.resetAll();
    }

    private void handlePauseInput() {
        if (pendingPauseOption >= 0) {
            int idx = pendingPauseOption;
            pendingPauseOption = -1;
            activatePauseOption(idx);
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W)) {
            pauseSelected = (pauseSelected + pauseButtons.length - 1) % pauseButtons.length;
            game.assets.play(game.assets.sfxUiClick, 0.55f, 1.05f);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S)) {
            pauseSelected = (pauseSelected + 1) % pauseButtons.length;
            game.assets.play(game.assets.sfxUiClick, 0.55f, 0.95f);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            activatePauseOption(pauseSelected);
        }
    }

    private void activatePauseOption(int index) {
        game.assets.play(game.assets.sfxUiClick, 0.7f, 1.0f);
        switch (index) {
            case 0:
                paused = false;
                touchOverlay.clearTouches();
                input.resetAll();
                break;
            case 1:
                paused = false;
                touchOverlay.clearTouches();
                input.resetAll();
                world.loadLevel(world.level);
                break;
            case 2: {
                LevelRegistry.Entry guide = LevelRegistry.getGuideEntry(currentLevel);
                storySpeaker = guide.speaker;
                storyLines = guide.getStoryLines(touchOverlay.visible);
                storyIndex = 0;
                storyKey = null;
                storyOpenTimer = 0f;
                paused = false;
                break;
            }
            case 3:
                game.setScreen(new LevelSelectScreen(game, LevelRegistry.getLocationForLevel(currentLevel)));
                dispose();
                break;
            case 4:
                game.setScreen(new ControlsSettingsScreen(game, this, () -> {
                    touchOverlay.reloadFromSave(game.save);
                    touchOverlay.layoutForViewport(renderer.uiViewport.getWorldWidth(), renderer.uiViewport.getWorldHeight());
                }));
                break;
            case 5:
                toggleSound();
                break;
            case 6:
                game.setScreen(new MenuScreen(game));
                dispose();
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

    private void pollGameplayInput() {
        input.clearRaw();

        if (Gdx.input.isKeyPressed(Input.Keys.A) || Gdx.input.isKeyPressed(Input.Keys.LEFT)) {
            input.left = true;
            if (game.isWeb()) game.assets.ensureMusicPlaying();
        }
        if (Gdx.input.isKeyPressed(Input.Keys.D) || Gdx.input.isKeyPressed(Input.Keys.RIGHT)) {
            input.right = true;
            if (game.isWeb()) game.assets.ensureMusicPlaying();
        }
        if (Gdx.input.isKeyPressed(Input.Keys.W) || Gdx.input.isKeyPressed(Input.Keys.UP)) {
            input.up = true;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.SPACE) || Gdx.input.isKeyPressed(Input.Keys.Z)) {
            input.jumpHeld = true;
            if (game.isWeb()) game.assets.ensureMusicPlaying();
        }
        if (Gdx.input.isKeyPressed(Input.Keys.J)
                || Gdx.input.isKeyPressed(Input.Keys.K)
                || Gdx.input.isKeyPressed(Input.Keys.X)
                || Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT)
                || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT)
                || (!touchOverlay.visible && Gdx.input.isButtonPressed(Input.Buttons.LEFT))) {
            input.shieldHeld = true;
        }

        touchOverlay.pollInto(input, renderer.uiViewport);
        input.finalizeEdges();
    }

    @Override
    public void resize(int width, int height) {
        renderer.resize(width, height);
        layoutPauseButtons();
        touchOverlay.layoutForViewport(renderer.uiViewport.getWorldWidth(), renderer.uiViewport.getWorldHeight());
    }

    @Override
    public void dispose() {
        disposed = true;
        if (Gdx.input.getInputProcessor() == inputProcessor) {
            Gdx.input.setInputProcessor(null);
        }
        world.dispose();
        renderer.dispose();
    }
}

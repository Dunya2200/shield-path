package com.shieldpath.desktop;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.shieldpath.ShieldPathGame;
import com.shieldpath.screen.ControlsSettingsScreen;
import com.shieldpath.screen.MenuScreen;
import com.shieldpath.screen.PlayScreen;
import com.shieldpath.world.LevelRegistry;

import java.io.File;

/**
 * Automated REAL OpenGL screenshot runner (invoked only via DesktopLauncher --capture=<dir>).
 */
public class ScreenshotRunnerScreen extends ScreenAdapter {
    private final ShieldPathGame game;
    private final File outDir;

    private static final String[] STAGE_NAMES = {
        "v22_touch_ingame_20_9.png",
        "v22_controls_settings.png",
        "v22_loc3_01_geysers.png",
        "v22_loc3_02_cascade.png",
        "v22_loc3_10_finale.png",
        "v22_loc5_08_guards.png",
        "v22_loc5_09_new_trial.png",
        "v22_loc5_10_boss_arena.png",
        "v22_menu_screen.png"
    };

    private int stage = 0;
    private int frameCounter = 0;
    private Screen activeTarget;

    public ScreenshotRunnerScreen(ShieldPathGame game, String outDirPath) {
        this.game = game;
        this.outDir = new File(outDirPath);
        this.outDir.mkdirs();
        game.save.clearAll();
        game.save.unlockAllForTesting(LevelRegistry.LEVELS.length);
        for (LevelRegistry.Entry e : LevelRegistry.LEVELS) {
            game.save.markStorySeen("v4_" + e.id);
            game.save.markStorySeen("v5_" + e.id);
        }
        setupStage();
    }

    private void setupStage() {
        if (activeTarget != null) {
            activeTarget.dispose();
            activeTarget = null;
        }
        frameCounter = 0;
        switch (stage) {
            case 0: activeTarget = new PlayScreen(game, 20, true); break;   // 3-1 with touch controls visible!
            case 1: activeTarget = new ControlsSettingsScreen(game, null, null); break;
            case 2: activeTarget = new PlayScreen(game, 20, false); break;  // 3-1
            case 3: activeTarget = new PlayScreen(game, 21, false); break;  // 3-2
            case 4: activeTarget = new PlayScreen(game, 29, false); break;  // 3-10
            case 5: activeTarget = new PlayScreen(game, 47, false); break;  // 5-8
            case 6: activeTarget = new PlayScreen(game, 48, false); break;  // 5-9 NEW!
            case 7: activeTarget = new PlayScreen(game, 49, false); break;  // 5-10 BOSS!
            case 8: activeTarget = new MenuScreen(game); break;             // Menu
            default:
                Gdx.app.exit();
                return;
        }
        activeTarget.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    @Override
    public void render(float delta) {
        if (activeTarget == null) return;
        activeTarget.render(1f / 60f);
        frameCounter++;
        if (frameCounter >= 24) {
            captureFramebuffer(new File(outDir, STAGE_NAMES[stage]));
            stage++;
            setupStage();
        }
    }

    private void captureFramebuffer(File target) {
        int w = Gdx.graphics.getBackBufferWidth();
        int h = Gdx.graphics.getBackBufferHeight();
        Pixmap raw = Pixmap.createFromFrameBuffer(0, 0, w, h);
        Pixmap flipped = new Pixmap(w, h, raw.getFormat());
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                flipped.drawPixel(x, h - 1 - y, raw.getPixel(x, y));
            }
        }
        PixmapIO.writePNG(new FileHandle(target), flipped);
        raw.dispose();
        flipped.dispose();
    }

    @Override
    public void dispose() {
        if (activeTarget != null) {
            activeTarget.dispose();
            activeTarget = null;
        }
    }
}

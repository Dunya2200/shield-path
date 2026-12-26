package com.shieldpath;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.shieldpath.assets.Assets;
import com.shieldpath.data.SaveManager;
import com.shieldpath.screen.MenuScreen;
import com.shieldpath.screen.ScreenshotRunnerScreen;

/**
 * Main LibGDX entry point shared across Desktop (LWJGL3) and Android.
 */
public class ShieldPathGame extends Game {
    public Assets assets;
    public SaveManager save;
    private final String captureDir;

    public ShieldPathGame() {
        this(null);
    }

    public ShieldPathGame(String captureDir) {
        this.captureDir = captureDir;
    }

    @Override
    public void create() {
        Gdx.input.setCatchKey(com.badlogic.gdx.Input.Keys.BACK, true);
        assets = new Assets();
        assets.load();
        // Isolate automated screenshot captures so they NEVER overwrite the player's real save/tutorials!
        save = (captureDir != null) ? new SaveManager("shield_path_capture_tmp") : new SaveManager();
        assets.setSoundEnabled(captureDir == null && save.isSoundEnabled());
        if (captureDir != null) {
            setScreen(new ScreenshotRunnerScreen(this, captureDir));
        } else {
            setScreen(new MenuScreen(this));
        }
    }

    @Override
    public void dispose() {
        super.dispose();
        if (assets != null) {
            assets.dispose();
        }
    }
}

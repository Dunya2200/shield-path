package com.shieldpath;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.shieldpath.assets.Assets;
import com.shieldpath.data.SaveManager;
import com.shieldpath.screen.MenuScreen;

/**
 * Main LibGDX entry point shared across Desktop (LWJGL3), Android, and Web (TeaVM).
 */
public class ShieldPathGame extends Game {
    public interface PlatformHooks {
        PlatformHooks DEFAULT = new PlatformHooks() {};

        default boolean isTouchDevice() { return false; }
        default boolean canToggleFullscreen() { return false; }
        default boolean isFullscreen() { return false; }
        default void toggleFullscreen() {}
        default boolean isCaptureMode() { return false; }
        default Screen createInitialScreen(ShieldPathGame game) { return null; }
    }

    private static boolean touchEnvironment = false;

    public final PlatformHooks hooks;
    public Assets assets;
    public SaveManager save;

    public ShieldPathGame() {
        this(PlatformHooks.DEFAULT);
    }

    public ShieldPathGame(PlatformHooks hooks) {
        this.hooks = (hooks != null) ? hooks : PlatformHooks.DEFAULT;
    }

    public boolean isWeb() {
        return Gdx.app != null && Gdx.app.getType() == Application.ApplicationType.WebGL;
    }

    public boolean isTouchDevice() {
        if (Gdx.app != null && (Gdx.app.getType() == Application.ApplicationType.Android
                             || Gdx.app.getType() == Application.ApplicationType.iOS)) {
            return true;
        }
        return hooks.isTouchDevice();
    }

    public static boolean isTouchEnvironment() {
        if (touchEnvironment) return true;
        return Gdx.app != null && (Gdx.app.getType() == Application.ApplicationType.Android
                                || Gdx.app.getType() == Application.ApplicationType.iOS);
    }

    @Override
    public void create() {
        touchEnvironment = isTouchDevice();
        if (!isWeb()) {
            Gdx.input.setCatchKey(com.badlogic.gdx.Input.Keys.BACK, true);
        }
        assets = new Assets();
        assets.load();
        boolean captureMode = hooks.isCaptureMode();
        // Isolate automated screenshot captures so they NEVER overwrite the player's real save/tutorials!
        save = captureMode ? new SaveManager("shield_path_capture_tmp") : new SaveManager();
        assets.setSoundEnabled(!captureMode && save.isSoundEnabled());
        Screen initial = hooks.createInitialScreen(this);
        if (initial != null) {
            setScreen(initial);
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

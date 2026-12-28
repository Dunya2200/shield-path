package com.shieldpath.desktop;

import com.badlogic.gdx.Screen;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.shieldpath.ShieldPathGame;

/**
 * Launches Shield Path natively in a crisp resizable desktop window on Windows/macOS/Linux.
 * Supports --capture=<dir> for automated real-OpenGL visual verification screenshots.
 */
public class DesktopLauncher {
    public static void main(String[] args) {
        String captureDirArg = null;
        for (String arg : args) {
            if (arg.startsWith("--capture=")) {
                captureDirArg = arg.substring("--capture=".length());
            }
        }
        final String captureDir = captureDirArg;
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Путь Щитоносца v2.3.1");
        config.setWindowIcon("sprites/icon_128.png", "sprites/icon_64.png", "sprites/icon_32.png");
        if (captureDir != null) {
            // Wide 20:9 test frame matching modern phones (1200x540) to inspect edge-to-edge layout!
            config.setWindowedMode(1200, 540);
            config.useVsync(false);
            config.setForegroundFPS(0);
        } else {
            config.setWindowedMode(1280, 720);
            config.useVsync(true);
            config.setForegroundFPS(60);
        }
        config.setResizable(true);
        ShieldPathGame.PlatformHooks hooks = (captureDir == null)
            ? ShieldPathGame.PlatformHooks.DEFAULT
            : new ShieldPathGame.PlatformHooks() {
                @Override
                public boolean isCaptureMode() {
                    return true;
                }

                @Override
                public Screen createInitialScreen(ShieldPathGame game) {
                    return new ScreenshotRunnerScreen(game, captureDir);
                }
            };
        new Lwjgl3Application(new ShieldPathGame(hooks), config);
    }
}

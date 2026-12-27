package com.shieldpath.teavm;

import com.github.xpenatan.gdx.teavm.backends.web.WebApplication;
import com.github.xpenatan.gdx.teavm.backends.web.WebApplicationConfiguration;
import com.shieldpath.ShieldPathGame;
import org.teavm.jso.JSBody;

/**
 * WebGL/JS launcher for PC browsers, Android Chrome, and iPhone Safari / PWA.
 */
public final class TeaVMLauncher {
    public static void main(String[] args) {
        WebApplicationConfiguration config = new WebApplicationConfiguration("canvas");
        config.width = 0;
        config.height = 0;
        config.usePhysicalPixels = true;
        config.useGL30 = true;
        config.antialiasing = false;
        config.storagePrefix = "shield_path_";
        config.showDownloadLogs = false;

        ShieldPathGame.PlatformHooks webHooks = new ShieldPathGame.PlatformHooks() {
            @Override
            public boolean isTouchDevice() {
                return jsIsTouchDevice();
            }

            @Override
            public boolean canToggleFullscreen() {
                return jsCanToggleFullscreen();
            }

            @Override
            public boolean isFullscreen() {
                return jsIsFullscreen();
            }

            @Override
            public void toggleFullscreen() {
                jsToggleFullscreen();
            }
        };

        new WebApplication(new ShieldPathGame(webHooks) {
            @Override
            public void create() {
                super.create();
                jsNotifyReady();
            }
        }, config);
    }

    @JSBody(script =
        "var ua = navigator.userAgent || '';" +
        "var isIOS = /iPhone|iPad|iPod/i.test(ua) || (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1);" +
        "var isAndroid = /Android/i.test(ua);" +
        "var coarse = !!(window.matchMedia && window.matchMedia('(pointer: coarse)').matches);" +
        "return isIOS || isAndroid || coarse;"
    )
    private static native boolean jsIsTouchDevice();

    @JSBody(script =
        "var ua = navigator.userAgent || '';" +
        "var isIOS = /iPhone|iPad|iPod/i.test(ua) || (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1);" +
        "var isAndroid = /Android/i.test(ua);" +
        "var coarse = !!(window.matchMedia && window.matchMedia('(pointer: coarse)').matches);" +
        "if (isIOS || isAndroid || coarse) return false;" +
        "var el = document.documentElement;" +
        "return !!(el && (el.requestFullscreen || el.webkitRequestFullscreen));"
    )
    private static native boolean jsCanToggleFullscreen();

    @JSBody(script =
        "return !!(document.fullscreenElement || document.webkitFullscreenElement);"
    )
    private static native boolean jsIsFullscreen();

    @JSBody(script =
        "try {" +
        "  if (document.fullscreenElement || document.webkitFullscreenElement) {" +
        "    if (document.exitFullscreen) document.exitFullscreen();" +
        "    else if (document.webkitExitFullscreen) document.webkitExitFullscreen();" +
        "  } else {" +
        "    var el = document.documentElement;" +
        "    if (el.requestFullscreen) el.requestFullscreen({ navigationUI: 'hide' });" +
        "    else if (el.webkitRequestFullscreen) el.webkitRequestFullscreen();" +
        "  }" +
        "} catch (e) {}"
    )
    private static native void jsToggleFullscreen();

    @JSBody(script = "if (window.__shieldPathReady) window.__shieldPathReady();")
    private static native void jsNotifyReady();
}

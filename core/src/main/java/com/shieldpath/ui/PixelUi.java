package com.shieldpath.ui;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.shieldpath.assets.Assets;

/**
 * Shared adaptive 1:1 pixel-art UI drawing primitives with exact pixel-accurate text centering
 * and safe horizontal margin for Android camera cutouts.
 */
public final class PixelUi {
    private PixelUi() {}

    public static final Color OUTLINE     = c(0x1E1A2B, 1f);
    public static final Color PANEL_BG    = c(0x23293D, 0.94f);
    public static final Color PANEL_HI    = c(0x526185, 1f);
    public static final Color PANEL_LO    = c(0x151826, 1f);
    public static final Color GOLD_BG     = c(0xA67022, 1f);
    public static final Color GOLD_HI     = c(0xF5D261, 1f);
    public static final Color GOLD_LO     = c(0x633E11, 1f);
    public static final Color GOLD_HOV    = c(0xCC8F2D, 1f);
    public static final Color STONE_BG    = c(0x3B455E, 1f);
    public static final Color STONE_HI    = c(0x6B7D9E, 1f);
    public static final Color STONE_LO    = c(0x232A3B, 1f);
    public static final Color STONE_HOV   = c(0x526285, 1f);
    public static final Color GREEN_BG    = c(0x2F7044, 1f);
    public static final Color GREEN_HI    = c(0x6ED47E, 1f);
    public static final Color GREEN_LO    = c(0x1B4529, 1f);
    public static final Color GREEN_HOV   = c(0x3E8F58, 1f);
    public static final Color LOCKED_BG   = c(0x2A2D38, 0.92f);
    public static final Color LOCKED_HI   = c(0x414657, 1f);
    public static final Color LOCKED_LO   = c(0x191B24, 1f);
    public static final Color SHADOW      = new Color(0.05f, 0.04f, 0.09f, 0.55f);
    public static final Color TEXT_GOLD   = c(0xFFE787, 1f);
    public static final Color TEXT_MUTED  = c(0xAAB7CF, 1f);
    public static final Color TEXT_LOCKED = c(0x6D7487, 1f);

    public static Color c(int rgb, float a) {
        return new Color(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f, a);
    }

    /** Generous padded hit test for responsive mobile/desktop UI buttons */
    public static boolean hit(Rectangle r, float x, float y, float padX, float padY) {
        return x >= r.x - padX && x <= r.x + r.width + padX
            && y >= r.y - padY && y <= r.y + r.height + padY;
    }

    /** Safe side inset so HUD/buttons clear camera cutouts & rounded corners on phones */
    public static float safeInsetX() {
        boolean isMobile = Gdx.app != null && (Gdx.app.getType() == Application.ApplicationType.Android
                                            || Gdx.app.getType() == Application.ApplicationType.iOS);
        return isMobile ? 18f : 8f;
    }

    /** Non-linear 2D hash for organic earth tile distribution (zero diagonal striping!) */
    public static int dirtVariant(int x, int y) {
        int h = (x * 374761393) ^ (y * 668265263);
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= (h >>> 16);
        int m = Math.abs(h) % 10;
        if (m == 0) return 1;      // rare pebbles (10%)
        if (m == 1 || m == 2) return 2; // subtle flecks (20%)
        return 0;                  // warm clean dirt (70%)
    }

    public static void drawSunlitBackdrop(SpriteBatch batch, Assets assets, float vw, float vh, float time, boolean showHero) {
        drawBackdrop(batch, assets, Assets.Biome.FOREST, vw, vh, time, showHero);
    }

    public static void drawBackdrop(SpriteBatch batch, Assets assets, Assets.Biome biome,
                                    float vw, float vh, float time, boolean showHero) {
        batch.setColor(Color.WHITE);
        batch.draw(assets.getSkyTex(biome), 0, 0, vw, vh);

        float layerW = 480f;
        float layerH = 270f;
        float mtnOff = (time * 6f) % layerW;
        for (float x = -mtnOff; x < vw + layerW; x += layerW) {
            batch.draw(assets.getMountainsTex(biome), x, 0, layerW, Math.max(layerH, vh));
        }

        float farOff = (time * 14f) % layerW;
        for (float x = -farOff; x < vw + layerW; x += layerW) {
            batch.draw(assets.getFarTex(biome), x, 0, layerW, layerH);
        }

        com.badlogic.gdx.graphics.g2d.TextureRegion[][] t = assets.getTiles(biome);
        int cols = (int) Math.ceil(vw / 16f) + 1;
        for (int x = 0; x < cols; x++) {
            float px = x * 16f;
            batch.draw(t[0][dirtVariant(x, 0)], px, 0f);
            batch.draw(t[0][dirtVariant(x, 1)], px, 16f);
            batch.draw(t[0][3], px, 16f);
            if ((x * 7) % 3 == 0) {
                batch.draw(t[3][2], px, 32f);
            }
        }

        float cx = vw * 0.5f;
        batch.draw(t[1][2], Math.round(cx - 208f), 32f);
        batch.draw(t[3][0], Math.round(cx - 142f), 32f);
        batch.draw(t[2][7], Math.round(cx + 136f), 32f);
        batch.draw(t[1][2], Math.round(cx + 158f), 32f);

        if (showHero) {
            float bob = (float) Math.round(Math.sin(time * 2.5f) * 0.5f);
            batch.draw(assets.heroFrames[0], Math.round(cx - 178f), 30f + bob, 28f, 28f);
            batch.draw(assets.exitGateTex, Math.round(cx + 178f), 32f, 28f, 32f);
        }
    }

    public static void drawPanel(SpriteBatch batch, Assets assets, float x, float y, float w, float h) {
        x = Math.round(x); y = Math.round(y); w = Math.round(w); h = Math.round(h);
        batch.setColor(SHADOW);
        batch.draw(assets.whitePixel, x + 2, y - 2, w, h);
        batch.setColor(OUTLINE);
        batch.draw(assets.whitePixel, x, y, w, h);
        batch.setColor(PANEL_BG);
        batch.draw(assets.whitePixel, x + 1, y + 1, w - 2, h - 2);
        batch.setColor(PANEL_HI);
        batch.draw(assets.whitePixel, x + 2, y + h - 2, w - 4, 1);
        batch.draw(assets.whitePixel, x + 1, y + 2, 1, h - 4);
        batch.setColor(PANEL_LO);
        batch.draw(assets.whitePixel, x + 2, y + 1, w - 4, 1);
        batch.draw(assets.whitePixel, x + w - 2, y + 2, 1, h - 4);
        batch.setColor(GOLD_HI);
        batch.draw(assets.whitePixel, x + 3, y + h - 4, 2, 2);
        batch.draw(assets.whitePixel, x + w - 5, y + h - 4, 2, 2);
        batch.draw(assets.whitePixel, x + 3, y + 3, 2, 2);
        batch.draw(assets.whitePixel, x + w - 5, y + 3, 2, 2);
        batch.setColor(Color.WHITE);
    }

    public enum Style { STONE, GOLD, GREEN, LOCKED }

    public static void drawButton(SpriteBatch batch, Assets assets, GlyphLayout layout,
                                  Rectangle r, String label, boolean selected, Style style) {
        float x = Math.round(r.x), y = Math.round(r.y);
        float w = Math.round(r.width), h = Math.round(r.height);

        Color bg, hi, lo;
        switch (style) {
            case GOLD:   bg = selected ? GOLD_HOV : GOLD_BG;   hi = GOLD_HI;   lo = GOLD_LO;   break;
            case GREEN:  bg = selected ? GREEN_HOV : GREEN_BG; hi = GREEN_HI;  lo = GREEN_LO;  break;
            case LOCKED: bg = LOCKED_BG;                       hi = LOCKED_HI; lo = LOCKED_LO; break;
            default:     bg = selected ? STONE_HOV : STONE_BG; hi = STONE_HI;  lo = STONE_LO;  break;
        }

        batch.setColor(SHADOW);
        batch.draw(assets.whitePixel, x + 1, y - 2, w, h);
        batch.setColor(selected && style != Style.LOCKED ? GOLD_HI : OUTLINE);
        batch.draw(assets.whitePixel, x, y, w, h);
        batch.setColor(bg);
        batch.draw(assets.whitePixel, x + 1, y + 1, w - 2, h - 2);
        batch.setColor(hi);
        batch.draw(assets.whitePixel, x + 1, y + h - 2, w - 2, 1);
        batch.draw(assets.whitePixel, x + 1, y + 1, 1, h - 2);
        batch.setColor(lo);
        batch.draw(assets.whitePixel, x + 1, y + 1, w - 2, 1);
        batch.draw(assets.whitePixel, x + w - 2, y + 1, 1, h - 2);

        batch.setColor(Color.WHITE);
        if (label != null && !label.isEmpty()) {
            drawCenteredInRect(batch, assets, layout, label, r, 1f,
                style == Style.LOCKED ? TEXT_LOCKED : Color.WHITE, 0f);
        }
    }

    /** Pixel-accurate centering inside any rectangle (handles both 1x and scaled pixel text!) */
    public static void drawCenteredInRect(SpriteBatch batch, Assets assets, GlyphLayout layout,
                                          String text, Rectangle r, float scale, Color color, float offsetY) {
        assets.font.getData().setScale(scale);
        layout.setText(assets.font, text);
        // Tahoma 11 Bold pixel font (height=12, base=11) -> crisp vertical centering
        float tx = Math.round(r.x + (r.width - layout.width) * 0.5f);
        float ty = Math.round(r.y + (r.height + layout.height) * 0.5f + 1.0f * scale + offsetY);
        if (scale > 1.05f) {
            assets.font.setColor(OUTLINE);
            assets.font.draw(batch, text, tx + 1f, ty - 1f);
        }
        assets.font.setColor(color);
        assets.font.draw(batch, text, tx, ty);
        assets.font.setColor(Color.WHITE);
        assets.font.getData().setScale(1f);
    }

    public static void drawCheckIcon(SpriteBatch batch, Assets assets, float x, float y) {
        x = Math.round(x); y = Math.round(y);
        batch.setColor(OUTLINE);
        batch.draw(assets.whitePixel, x - 1, y + 1, 3, 3);
        batch.draw(assets.whitePixel, x + 1, y - 1, 3, 3);
        batch.draw(assets.whitePixel, x + 3, y + 1, 3, 3);
        batch.draw(assets.whitePixel, x + 5, y + 3, 3, 3);
        batch.setColor(GOLD_HI);
        batch.draw(assets.whitePixel, x,     y + 2, 2, 2);
        batch.draw(assets.whitePixel, x + 2, y,     2, 2);
        batch.draw(assets.whitePixel, x + 4, y + 2, 2, 2);
        batch.draw(assets.whitePixel, x + 6, y + 4, 2, 2);
        batch.setColor(Color.WHITE);
    }

    public static void drawLockIcon(SpriteBatch batch, Assets assets, float x, float y) {
        x = Math.round(x); y = Math.round(y);
        batch.setColor(OUTLINE);
        batch.draw(assets.whitePixel, x + 1, y + 4, 5, 4);
        batch.draw(assets.whitePixel, x, y, 7, 5);
        batch.setColor(TEXT_LOCKED);
        batch.draw(assets.whitePixel, x + 2, y + 5, 3, 2);
        batch.draw(assets.whitePixel, x + 1, y + 1, 5, 3);
        batch.setColor(OUTLINE);
        batch.draw(assets.whitePixel, x + 3, y + 5, 1, 1);
        batch.draw(assets.whitePixel, x + 3, y + 2, 1, 2);
        batch.setColor(Color.WHITE);
    }

    public static void drawCenteredTitle(SpriteBatch batch, Assets assets, GlyphLayout layout,
                                         String text, float centerX, float y, float scale, Color color) {
        assets.font.getData().setScale(scale);
        layout.setText(assets.font, text);
        float tx = Math.round(centerX - layout.width * 0.5f);
        float ty = Math.round(y);
        assets.font.setColor(OUTLINE);
        assets.font.draw(batch, text, tx + 2f, ty - 2f);
        assets.font.setColor(color);
        assets.font.draw(batch, text, tx, ty);
        assets.font.setColor(Color.WHITE);
        assets.font.getData().setScale(1f);
    }

    public static void drawCenteredText(SpriteBatch batch, Assets assets, GlyphLayout layout,
                                        String text, float centerX, float y, Color color) {
        assets.font.setColor(color);
        layout.setText(assets.font, text);
        assets.font.draw(batch, text, Math.round(centerX - layout.width * 0.5f), Math.round(y));
        assets.font.setColor(Color.WHITE);
    }
}

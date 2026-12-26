package com.shieldpath.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.Body;
import com.badlogic.gdx.physics.box2d.Box2DDebugRenderer;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.shieldpath.assets.Assets;
import com.shieldpath.config.GameConfig;
import com.shieldpath.input.InputState;
import com.shieldpath.input.TouchControlsOverlay;
import com.shieldpath.ui.PixelUi;
import com.shieldpath.world.*;

/**
 * Adaptive 1:1 pixel-density renderer supporting both Forest & Red Quarry biomes:
 * - Zero empty bars on any screen aspect ratio (16:9, 20:9, 21:9, edge-to-edge cutout phones)
 * - Biome-switched tileset, parallax, and solid outer earth backing
 * - Real Box2D RevoluteJoint suspension bridges, rotating boulders, horned rams, and underfoot Shield Pogo!
 */
public class WorldRenderer implements Disposable {
    private final Assets assets;
    public final OrthographicCamera worldCam;
    public final ExtendViewport worldViewport;
    public final OrthographicCamera uiCam;
    public final ExtendViewport uiViewport;

    private final SpriteBatch batch;
    private final Box2DDebugRenderer debugRenderer;
    private final Matrix4 debugMatrix = new Matrix4();
    private final GlyphLayout layout = new GlyphLayout();

    private int lastScreenW = GameConfig.VIEWPORT_WIDTH;
    private int lastScreenH = GameConfig.VIEWPORT_HEIGHT;
    private boolean lastTouchMode = false;

    public boolean debugBox2d = false;
    public final Rectangle pauseHudButton = new Rectangle();
    public final Rectangle pauseHitRect = new Rectangle();

    private static final Color EDGE_OUTLINE     = new Color(0x1E / 255f, 0x1A / 255f, 0x2B / 255f, 1f);
    private static final Color EDGE_SHADOW      = new Color(0x42 / 255f, 0x28 / 255f, 0x1A / 255f, 0.72f);
    private static final Color EDGE_HILITE      = new Color(0xA6 / 255f, 0x74 / 255f, 0x49 / 255f, 0.55f);
    private static final Color EARTH_BACK       = new Color(0x6E / 255f, 0x49 / 255f, 0x30 / 255f, 1f);
    private static final Color QUARRY_BACK      = new Color(0x8A / 255f, 0x48 / 255f, 0x2B / 255f, 1f);
    private static final Color QUARRY_HILITE    = new Color(0xE0 / 255f, 0x96 / 255f, 0x43 / 255f, 0.55f);
    private static final Color FALLS_BACK       = new Color(0x36 / 255f, 0x54 / 255f, 0x5E / 255f, 1f);
    private static final Color FALLS_HILITE     = new Color(0x63 / 255f, 0xD9 / 255f, 0xB8 / 255f, 0.55f);
    private static final Color WIND_BACK        = new Color(0x5E / 255f, 0x4E / 255f, 0x43 / 255f, 1f);
    private static final Color WIND_HILITE      = new Color(0xE8 / 255f, 0xC9 / 255f, 0x74 / 255f, 0.55f);
    private static final Color TOWER_BACK       = new Color(0x5E / 255f, 0x54 / 255f, 0x66 / 255f, 1f);
    private static final Color TOWER_HILITE     = new Color(0xF5 / 255f, 0xD2 / 255f, 0x61 / 255f, 0.58f);
    private static final Color ROPE_COLOR       = new Color(0xD9 / 255f, 0x9E / 255f, 0x59 / 255f, 0.92f);
    private static final Color WATER_BODY       = new Color(0x28 / 255f, 0xB8 / 255f, 0xC8 / 255f, 0.62f);
    private static final Color WATER_CORE       = new Color(0x74 / 255f, 0xEE / 255f, 0xF5 / 255f, 0.78f);
    private static final Color WATER_FOAM       = new Color(0xEE / 255f, 0xFD / 255f, 0xFF / 255f, 0.94f);

    public WorldRenderer(Assets assets) {
        this.assets = assets;
        worldCam = new OrthographicCamera();
        worldViewport = new ExtendViewport(GameConfig.VIEWPORT_WIDTH, GameConfig.VIEWPORT_HEIGHT, worldCam);
        uiCam = new OrthographicCamera();
        uiViewport = new ExtendViewport(GameConfig.VIEWPORT_WIDTH, GameConfig.VIEWPORT_HEIGHT, uiCam);

        batch = new SpriteBatch();
        debugRenderer = new Box2DDebugRenderer();
        updateUiLayout();
    }

    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) return;
        lastScreenW = width;
        lastScreenH = height;
        worldViewport.update(width, height, false);
        uiViewport.update(width, height, true);
        updateUiLayout();
    }

    private void syncWorldViewportForMode(boolean touchVisible) {
        if (touchVisible == lastTouchMode) return;
        lastTouchMode = touchVisible;
        if (touchVisible) {
            worldViewport.setMinWorldWidth(576f);
            worldViewport.setMinWorldHeight(320f);
        } else {
            worldViewport.setMinWorldWidth(GameConfig.VIEWPORT_WIDTH);
            worldViewport.setMinWorldHeight(GameConfig.VIEWPORT_HEIGHT);
        }
        worldViewport.update(lastScreenW, lastScreenH, false);
    }

    private void updateUiLayout() {
        float vw = uiViewport.getWorldWidth();
        float vh = uiViewport.getWorldHeight();
        float safeX = PixelUi.safeInsetX();
        uiCam.position.set(vw * 0.5f, vh * 0.5f, 0f);
        uiCam.update();
        pauseHudButton.set(vw - safeX - 26f, vh - 18f, 26f, 16f);
        pauseHitRect.set(vw - safeX - 44f, vh - 36f, safeX + 44f, 36f);
    }

    public void render(GameWorld gw, InputState input, TouchControlsOverlay touchOverlay,
                       int levelIndex, int levelCount,
                       String storySpeaker, String storyLine, boolean storyHasMore,
                       boolean paused, Rectangle[] pauseBtns, String[] pauseLabels, int pauseSelected) {
        syncWorldViewportForMode(touchOverlay.visible);
        updateUiLayout();
        updateCamera(gw, touchOverlay.visible);

        float vw = uiViewport.getWorldWidth();
        float vh = uiViewport.getWorldHeight();

        // 1. Seamless biome parallax background
        uiViewport.apply();
        batch.setProjectionMatrix(uiCam.combined);
        batch.begin();
        drawParallax(gw.level.biome, vw, vh);
        batch.end();

        // 2. World pass
        worldViewport.apply();
        batch.setProjectionMatrix(worldCam.combined);
        batch.begin();
        drawTerrainAndDecor(gw);
        drawWaterGeysers(gw);
        drawWindRings(gw);
        drawSunPrisms(gw);
        drawCrumblePlatforms(gw);
        drawInteractiveObjects(gw);
        drawMovingPlatforms(gw);
        drawSwingBridges(gw);
        drawBoulderSpawnersAndBoulders(gw);
        drawArchers(gw);
        drawRams(gw);
        drawBoss(gw);
        drawArrows(gw);
        drawPlayer(gw);
        gw.particles.render(batch, assets);
        batch.end();

        if (debugBox2d && gw.box2d != null) {
            debugMatrix.set(worldCam.combined).scale(GameConfig.PPM, GameConfig.PPM, 1f);
            debugRenderer.render(gw.box2d, debugMatrix);
        }

        // 3. Adaptive HUD, customizable touch buttons, story & pause
        uiViewport.apply();
        batch.setProjectionMatrix(uiCam.combined);
        batch.begin();
        drawHud(gw, vw, vh, levelIndex, levelCount);
        if (!paused && storyLine == null) {
            touchOverlay.render(batch, assets, input, vw, vh);
        }
        if (storyLine != null) {
            drawStoryBox(vw, storySpeaker, storyLine, storyHasMore);
        }
        if (paused) {
            drawPauseOverlay(vw, vh, pauseBtns, pauseLabels, pauseSelected);
        }
        batch.end();
    }

    private void updateCamera(GameWorld gw, boolean touchVisible) {
        float ppm = GameConfig.PPM;
        float levelPxW = gw.level.width * ppm;
        float levelPxH = gw.level.height * ppm;
        float viewW = worldViewport.getWorldWidth();
        float viewH = worldViewport.getWorldHeight();
        float halfW = viewW * 0.5f;
        float halfH = viewH * 0.5f;

        float targetX = gw.player.getX() * ppm + gw.player.facing * 18f;
        float targetY = gw.player.getY() * ppm + 14f;

        if (levelPxW <= viewW) {
            targetX = levelPxW * 0.5f;
        } else {
            float sidePad = touchVisible ? 38f : 0f;
            targetX = MathUtils.clamp(targetX, halfW - sidePad, levelPxW - halfW + sidePad);
        }

        if (levelPxH <= viewH) {
            // In touch mode, tuck the room neatly right under the top HUD bar to maximize bottom & side control space!
            float hudWorldH = touchVisible ? (16f * (viewH / Math.max(1f, uiViewport.getWorldHeight()))) : 0f;
            float topAlignY = levelPxH + hudWorldH - halfH;
            targetY = touchVisible ? topAlignY : (levelPxH * 0.5f);
        } else {
            targetY = MathUtils.clamp(targetY, halfH - (touchVisible ? 24f : 0f), levelPxH - halfH);
        }

        if (worldCam.position.x == 0f && worldCam.position.y == 0f) {
            worldCam.position.set(targetX, targetY, 0f);
        } else {
            worldCam.position.x = MathUtils.lerp(worldCam.position.x, targetX, 0.14f);
            worldCam.position.y = MathUtils.lerp(worldCam.position.y, targetY, 0.14f);
        }

        float shakeX = 0f, shakeY = 0f;
        if (gw.screenShake > 0.05f) {
            shakeX = MathUtils.random(-gw.screenShake, gw.screenShake);
            shakeY = MathUtils.random(-gw.screenShake, gw.screenShake);
        }

        worldCam.position.set(Math.round(worldCam.position.x + shakeX), Math.round(worldCam.position.y + shakeY), 0f);
        worldCam.update();
    }

    private void drawParallax(Assets.Biome biome, float vw, float vh) {
        float camX = worldCam.position.x;
        float layerW = 480f;

        batch.setColor(Color.WHITE);
        batch.draw(assets.getSkyTex(biome), 0, 0, vw, vh);

        float mtnOffset = (camX * 0.14f) % layerW;
        if (mtnOffset < 0) mtnOffset += layerW;
        for (float x = -mtnOffset; x < vw + layerW; x += layerW) {
            batch.draw(assets.getMountainsTex(biome), x, 0, layerW, Math.max(270f, vh));
        }

        float farOffset = (camX * 0.30f) % layerW;
        if (farOffset < 0) farOffset += layerW;
        for (float x = -farOffset; x < vw + layerW; x += layerW) {
            batch.draw(assets.getFarTex(biome), x, 0, layerW, 270f);
        }
    }

    private void drawTerrainAndDecor(GameWorld gw) {
        LevelData lv = gw.level;
        TextureRegion[][] tileSet = assets.getTiles(lv.biome);
        float ts = GameConfig.TILE_SIZE;

        int minX = (int) Math.floor((worldCam.position.x - worldViewport.getWorldWidth() * 0.5f) / ts) - 1;
        int maxX = (int) Math.ceil((worldCam.position.x + worldViewport.getWorldWidth() * 0.5f) / ts) + 1;
        int minY = (int) Math.floor((worldCam.position.y - worldViewport.getWorldHeight() * 0.5f) / ts) - 1;
        int maxY = (int) Math.ceil((worldCam.position.y + worldViewport.getWorldHeight() * 0.5f) / ts) + 1;

        float roomW = lv.width * ts;
        float roomH = lv.height * ts;
        float camMinX = minX * ts;
        float camMaxX = (maxX + 1) * ts;
        float camMinY = minY * ts;
        float camMaxY = (maxY + 1) * ts;
        Color backColor;
        Color hilite;
        switch (lv.biome) {
            case QUARRY: backColor = QUARRY_BACK; hilite = QUARRY_HILITE; break;
            case FALLS:  backColor = FALLS_BACK;  hilite = FALLS_HILITE;  break;
            case WIND:   backColor = WIND_BACK;   hilite = WIND_HILITE;   break;
            case TOWER:  backColor = TOWER_BACK;  hilite = TOWER_HILITE;  break;
            default:     backColor = EARTH_BACK;  hilite = EDGE_HILITE;   break;
        }
        batch.setColor(backColor);
        if (camMinX < ts) batch.draw(assets.whitePixel, camMinX, camMinY, ts - camMinX, camMaxY - camMinY);
        if (camMaxX > roomW - ts) batch.draw(assets.whitePixel, roomW - ts, camMinY, camMaxX - (roomW - ts), camMaxY - camMinY);
        if (camMinY < ts) batch.draw(assets.whitePixel, camMinX, camMinY, camMaxX - camMinX, ts - camMinY);
        if (camMaxY > roomH - ts) batch.draw(assets.whitePixel, camMinX, roomH - ts, camMaxX - camMinX, camMaxY - (roomH - ts));
        batch.setColor(Color.WHITE);

        // Pass 1: Background walls ('w', '|', 'H'), solid terrain ('#', 'S', '='), and arch corbels
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                float px = x * ts;
                float py = y * ts;

                if (x < 0 || x >= lv.width || y < 0 || y >= lv.height) {
                    batch.setColor(Color.WHITE);
                    int sv = surfaceDirtVariant(x, y);
                    batch.draw(sv == 3 ? tileSet[1][7] : tileSet[0][sv], px, py);
                    continue;
                }

                char c = lv.tileAt(x, y);

                if (c == 'w' || ((c == 'E' || c == 'D' || c == 'L')
                        && (lv.tileAt(x - 1, y) == 'w' || lv.tileAt(x + 1, y) == 'w' || lv.tileAt(x, y + 1) == 'w'))) {
                    batch.draw(tileSet[2][6], px, py);
                }

                switch (c) {
                    case '#': {
                        char above = lv.tileAt(x, y + 1);
                        boolean topOpen    = (above != '#' && above != 'S');
                        boolean bottomOpen = !lv.isSolidTerrain(x, y - 1);
                        boolean leftOpen   = !lv.isSolidTerrain(x - 1, y);
                        boolean rightOpen  = !lv.isSolidTerrain(x + 1, y);

                        batch.setColor(Color.WHITE);
                        int sv = surfaceDirtVariant(x, y);
                        batch.draw(sv == 3 ? tileSet[1][7] : tileSet[0][sv], px, py);

                        if (bottomOpen) {
                            batch.draw(tileSet[0][4], px, py);
                        }
                        if (topOpen) {
                            if (above == '^') {
                                batch.draw(tileSet[3][5], px, py);
                            } else {
                                batch.draw(tileSet[0][3], px, py);
                                if (above == '.' && PixelUi.dirtVariant(x, y + 9) == 2) {
                                    batch.draw(tileSet[3][2], px, py + ts);
                                }
                            }
                        }
                        if (leftOpen) {
                            batch.setColor(hilite);
                            batch.draw(assets.whitePixel, px + 1f, py + (bottomOpen ? 1f : 0f), 1f, ts - (bottomOpen ? 1f : 0f) - (topOpen ? 1f : 0f));
                            batch.setColor(EDGE_OUTLINE);
                            batch.draw(assets.whitePixel, px, py, 1f, ts);
                        }
                        if (rightOpen) {
                            batch.setColor(EDGE_SHADOW);
                            batch.draw(assets.whitePixel, px + ts - 2f, py + (bottomOpen ? 1f : 0f), 1f, ts - (bottomOpen ? 1f : 0f) - (topOpen ? 1f : 0f));
                            batch.setColor(EDGE_OUTLINE);
                            batch.draw(assets.whitePixel, px + ts - 1f, py, 1f, ts);
                        }
                        batch.setColor(Color.WHITE);
                        break;
                    }
                    case 'S': {
                        boolean topOpen    = !lv.isSolidTerrain(x, y + 1);
                        boolean bottomOpen = !lv.isSolidTerrain(x, y - 1);
                        boolean leftOpen   = !lv.isSolidTerrain(x - 1, y);
                        boolean rightOpen  = !lv.isSolidTerrain(x + 1, y);

                        boolean weathered = (PixelUi.dirtVariant(x + 3, y + 7) == 1);
                        batch.draw(weathered ? tileSet[1][0] : tileSet[0][6], px, py);
                        if (bottomOpen) batch.draw(tileSet[1][1], px, py);
                        if (topOpen) batch.draw(tileSet[0][7], px, py);

                        batch.setColor(EDGE_OUTLINE);
                        if (leftOpen)  batch.draw(assets.whitePixel, px, py, 1f, ts);
                        if (rightOpen) batch.draw(assets.whitePixel, px + ts - 1f, py, 1f, ts);
                        batch.setColor(Color.WHITE);
                        break;
                    }
                    case '=': {
                        batch.draw(tileSet[0][5], px, py);
                        batch.setColor(EDGE_OUTLINE);
                        if (lv.tileAt(x - 1, y) != '=') batch.draw(assets.whitePixel, px, py + 8f, 1f, 8f);
                        if (lv.tileAt(x + 1, y) != '=') batch.draw(assets.whitePixel, px + ts - 1f, py + 8f, 1f, 8f);
                        batch.setColor(Color.WHITE);
                        break;
                    }
                    case '|':
                        batch.draw(tileSet[2][4], px, py);
                        break;
                    case 'H':
                        batch.draw(tileSet[2][5], px, py);
                        break;
                    case '.':
                        if (y < lv.height - 2 && lv.isSolidTerrain(x, y + 1)) {
                            if (lv.isSolidTerrain(x - 1, y) && !lv.isSolidTerrain(x + 1, y)) {
                                batch.draw(tileSet[3][3], px, py);
                            } else if (lv.isSolidTerrain(x + 1, y) && !lv.isSolidTerrain(x - 1, y)) {
                                batch.draw(tileSet[3][4], px, py);
                            }
                        }
                        break;
                    default:
                        break;
                }
            }
        }

        // Pass 2: Foreground props, spikes, lanterns, and Exit Gate 'E' (STRICTLY in front of 'w' walls!)
        for (int y = Math.max(0, minY); y <= Math.min(lv.height - 1, maxY); y++) {
            for (int x = Math.max(0, minX); x <= Math.min(lv.width - 1, maxX); x++) {
                float px = x * ts;
                float py = y * ts;
                char c = lv.tileAt(x, y);
                switch (c) {
                    case 'L': {
                        float glow = 0.94f + 0.06f * MathUtils.sin(gw.worldTime * 4.5f + x);
                        batch.setColor(1f, glow, 0.92f, 1f);
                        batch.draw(tileSet[2][7], px, py);
                        batch.setColor(Color.WHITE);
                        break;
                    }
                    case 'F':
                        batch.draw(tileSet[3][0], px, py);
                        break;
                    case '^':
                        batch.draw(tileSet[2][0], px, py);
                        break;
                    case 'v':
                        batch.draw(tileSet[2][1], px, py);
                        break;
                    case '<':
                        batch.draw(tileSet[2][2], px, py);
                        break;
                    case '>':
                        batch.draw(tileSet[2][3], px, py);
                        break;
                    case 'B':
                        batch.draw(tileSet[1][2], px, py);
                        break;
                    case '!':
                        batch.draw(tileSet[1][3], px, py);
                        break;
                    case 'E':
                        batch.draw(assets.exitGateTex, px - 6f, py, 28f, 32f);
                        if (gw.boss != null) {
                            float bob = MathUtils.sin(gw.worldTime * 3.5f) * 2.5f;
                            batch.draw(assets.sunLanternTex, Math.round(px - 4f), Math.round(py + 30f + bob), 24f, 28f);
                        }
                        break;
                    default:
                        break;
                }
            }
        }
    }

    private int surfaceDirtVariant(int x, int y) {
        int h = (x * 374761393) ^ (y * 668265263);
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= (h >>> 16);
        int m = Math.abs(h) % 10;
        if (m == 0) return 1;
        if (m <= 3) return 0;
        if (m <= 6) return 2;
        return 3;
    }

    private void drawWaterGeysers(GameWorld gw) {
        float ppm = GameConfig.PPM;
        for (WaterGeyser g : gw.geysers) {
            float cx = g.spoutX * ppm;
            float baseY = g.baseY * ppm;
            float colH = g.columnHeight * ppm;

            // Animated sparkling turquoise upward jet
            float sway = MathUtils.sin(gw.worldTime * 7f + g.gx) * 1f;
            batch.setColor(WATER_BODY);
            batch.draw(assets.whitePixel, Math.round(cx - 6f + sway * 0.3f), baseY + 6f, 12f, colH - 6f);
            batch.setColor(WATER_CORE);
            batch.draw(assets.whitePixel, Math.round(cx - 3f + sway * 0.5f), baseY + 6f, 6f, colH - 4f);

            // Rising foam streaks inside the stream
            batch.setColor(WATER_FOAM);
            int stripes = Math.max(3, (int) (colH / 12f));
            for (int i = 0; i < stripes; i++) {
                float phase = ((gw.worldTime * 42f + i * 13f + g.gx * 7f) % Math.max(8f, colH - 10f));
                float sy = baseY + 8f + phase;
                float sx = cx + ((i % 2 == 0) ? -4f : 1f);
                batch.draw(assets.whitePixel, Math.round(sx), Math.round(sy), 3f, 5f);
            }
            // Bubbling foam cap at top of column
            float capY = baseY + colH - 3f + MathUtils.sin(gw.worldTime * 11f + g.gx) * 1.5f;
            batch.draw(assets.whitePixel, Math.round(cx - 7f), Math.round(capY), 14f, 4f);
            batch.draw(assets.whitePixel, Math.round(cx - 5f), Math.round(capY + 3f), 10f, 2f);

            // Stone spout base
            batch.setColor(Color.WHITE);
            batch.draw(assets.geyserBaseTex, Math.round(cx - 9f), Math.round(baseY), 18f, 10f);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawMovingPlatforms(GameWorld gw) {
        float ppm = GameConfig.PPM;
        for (MovingPlatform mp : gw.movingPlatforms) {
            // Subtle guide rail dots showing platform path cleanly
            batch.setColor(0.32f, 0.85f, 0.90f, 0.28f);
            if (!mp.vertical) {
                float x0 = (mp.minCoord - MovingPlatform.WIDTH * 0.35f) * ppm;
                float x1 = (mp.maxCoord + MovingPlatform.WIDTH * 0.35f) * ppm;
                float ry = mp.getY() * ppm - 1f;
                for (float rx = x0; rx <= x1; rx += 6f) {
                    batch.draw(assets.whitePixel, Math.round(rx), Math.round(ry), 3f, 2f);
                }
            } else {
                float y0 = mp.minCoord * ppm;
                float y1 = mp.maxCoord * ppm;
                float rx = mp.getX() * ppm - 1f;
                for (float ry = y0; ry <= y1; ry += 6f) {
                    batch.draw(assets.whitePixel, Math.round(rx), Math.round(ry), 2f, 3f);
                }
            }
            batch.setColor(Color.WHITE);
            float px = Math.round(mp.getX() * ppm - 24f);
            float py = Math.round(mp.getY() * ppm - 5f);
            batch.draw(assets.movingPlatformTex, px, py, 48f, 10f);
        }
    }

    private void drawWindRings(GameWorld gw) {
        float ppm = GameConfig.PPM;
        for (WindRing wr : gw.windRings) {
            float bob = MathUtils.sin(gw.worldTime * 4.5f + wr.gx) * 1.5f;
            float scale = (wr.pulseTimer > 0f) ? (1.28f) : 1.0f;
            float sz = 22f * scale;
            if (wr.cooldown > 0f && wr.pulseTimer <= 0f) {
                batch.setColor(1f, 1f, 1f, 0.42f);
            } else {
                batch.setColor(Color.WHITE);
            }
            batch.draw(assets.windRingTex, Math.round(wr.cx * ppm - sz * 0.5f), Math.round(wr.cy * ppm - sz * 0.5f + bob), sz, sz);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawSunPrisms(GameWorld gw) {
        float ts = GameConfig.TILE_SIZE;
        for (SunPrism sp : gw.prisms) {
            if (sp.flashTimer > 0f) {
                batch.setColor(1f, 0.98f, 0.72f, 1f);
            } else {
                batch.setColor(Color.WHITE);
            }
            batch.draw(sp.slash ? assets.prismSlashTex : assets.prismBackslashTex,
                       sp.gx * ts - 1f, sp.gy * ts - 1f, 18f, 18f);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawCrumblePlatforms(GameWorld gw) {
        float ts = GameConfig.TILE_SIZE;
        for (CrumblePlatform cp : gw.crumblePlatforms) {
            if (cp.state == CrumblePlatform.State.BROKEN) {
                // Faint dashed ghost outline while regenerating
                batch.setColor(0.85f, 0.80f, 0.72f, 0.25f);
                for (int x = cp.x0; x <= cp.x1; x++) {
                    batch.draw(assets.whitePixel, x * ts + 2f, cp.gy * ts + 10f, 12f, 3f);
                }
                continue;
            }
            float jx = 0f, jy = 0f;
            if (cp.state == CrumblePlatform.State.SHAKING) {
                jx = MathUtils.sin(gw.worldTime * 55f) * 1.6f;
                jy = MathUtils.cos(gw.worldTime * 48f) * 0.8f;
                batch.setColor(1f, 0.86f, 0.72f, 1f);
            } else {
                batch.setColor(Color.WHITE);
            }
            for (int x = cp.x0; x <= cp.x1; x++) {
                batch.draw(assets.crumblePlankTex, Math.round(x * ts + jx), Math.round(cp.gy * ts + 6f + jy), 16f, 10f);
            }
        }
        batch.setColor(Color.WHITE);
    }

    private void drawBoss(GameWorld gw) {
        BossEnemy b = gw.boss;
        if (b == null || b.defeated) return;
        float ppm = GameConfig.PPM;
        TextureRegion frame = assets.bossFrames[b.getAnimFrame()];
        float drawW = 48f, drawH = 48f;
        float px = Math.round(b.getX() * ppm);
        float py = Math.round(b.getY() * ppm - 22f);

        if (b.flashTimer > 0f && ((int) (gw.worldTime * 30f) % 2 == 0)) {
            batch.setColor(1f, 0.96f, 0.65f, 1f);
        } else if (b.invulnTimer > 0f && ((int) (gw.worldTime * 18f) % 2 == 0)) {
            batch.setColor(1f, 1f, 1f, 0.65f);
        } else {
            batch.setColor(Color.WHITE);
        }

        if (b.facing < 0) {
            batch.draw(frame, px - drawW * 0.5f, py, drawW, drawH);
        } else {
            batch.draw(frame, px + drawW * 0.5f, py, -drawW, drawH);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawInteractiveObjects(GameWorld gw) {
        float ts = GameConfig.TILE_SIZE;
        TextureRegion[][] tileSet = assets.getTiles(gw.level.biome);

        for (Door d : gw.doors) {
            if (d.open) {
                batch.draw(tileSet[1][6], d.gx * ts, d.gy * ts);
            } else {
                boolean hasDoorAbove = gw.level.tileAt(d.gx, d.gy + 1) == 'D';
                TextureRegion tr = hasDoorAbove ? tileSet[1][5] : tileSet[1][4];
                batch.draw(tr, d.gx * ts, d.gy * ts);
            }
        }

        for (TargetButton tb : gw.targets) {
            batch.draw(tb.activated ? assets.targetActiveTex : assets.targetIdleTex,
                       tb.gx * ts - 1f, tb.gy * ts - 1f, 18f, 18f);
        }

        float pulse = 0.92f + 0.08f * MathUtils.sin(gw.worldTime * 5f);
        for (FragileCrystal fc : gw.crystals) {
            if (fc.shattered) continue;
            batch.setColor(pulse, 1f, 1f, 1f);
            batch.draw(assets.crystalTex, fc.gx * ts - 1f, fc.gy * ts - 1f, 18f, 18f);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawSwingBridges(GameWorld gw) {
        float ppm = GameConfig.PPM;
        for (SwingBridge br : gw.bridges) {
            // Subtle wooden anchor posts & rope railing
            float lx = br.leftAnchorX * ppm;
            float ly = br.leftAnchorY * ppm;
            float rx = br.rightAnchorX * ppm;
            float ry = br.rightAnchorY * ppm;

            batch.setColor(EDGE_OUTLINE);
            batch.draw(assets.whitePixel, lx - 3f, ly - 1f, 4f, 12f);
            batch.draw(assets.whitePixel, rx - 1f, ry - 1f, 4f, 12f);
            batch.setColor(ROPE_COLOR);
            batch.draw(assets.whitePixel, lx - 2f, ly, 2f, 10f);
            batch.draw(assets.whitePixel, rx, ry, 2f, 10f);

            // Draw pixel rope cable connecting anchor -> planks -> anchor
            float prevX = lx, prevY = ly + 9f;
            for (Body plank : br.planks) {
                Vector2 pos = plank.getPosition();
                float px = pos.x * ppm;
                float py = pos.y * ppm + 7f;
                drawPixelRopeSegment(prevX, prevY, px, py);
                prevX = px;
                prevY = py;
            }
            drawPixelRopeSegment(prevX, prevY, rx, ry + 9f);
            batch.setColor(Color.WHITE);

            // Draw real Box2D rotating suspension planks
            for (Body plank : br.planks) {
                Vector2 pos = plank.getPosition();
                float px = pos.x * ppm - 9f;
                float py = pos.y * ppm - 4f;
                float deg = (float) Math.toDegrees(plank.getAngle());
                batch.draw(assets.bridgePlankTex, px, py, 9f, 4f, 18f, 8f, 1f, 1f, deg,
                           0, 0, 18, 8, false, false);
            }
        }
    }

    private void drawPixelRopeSegment(float x0, float y0, float x1, float y1) {
        int steps = Math.max(2, (int) Math.ceil(Math.hypot(x1 - x0, y1 - y0) / 2f));
        for (int i = 0; i <= steps; i++) {
            float t = (float) i / steps;
            float x = Math.round(MathUtils.lerp(x0, x1, t));
            float y = Math.round(MathUtils.lerp(y0, y1, t));
            batch.setColor(EDGE_OUTLINE);
            batch.draw(assets.whitePixel, x, y - 1f, 2f, 2f);
            batch.setColor(ROPE_COLOR);
            batch.draw(assets.whitePixel, x, y, 2f, 1f);
        }
    }

    private void drawBoulderSpawnersAndBoulders(GameWorld gw) {
        float ts = GameConfig.TILE_SIZE;
        float ppm = GameConfig.PPM;

        for (BoulderSpawner sp : gw.boulderSpawners) {
            batch.setColor(Color.WHITE);
            batch.draw(assets.boulderChuteTex, sp.gx * ts - 1f, sp.gy * ts - 1f, 18f, 18f);
        }

        for (RollingBoulder b : gw.boulders) {
            if (b.markedForRemoval) continue;
            if (b.parried) {
                batch.setColor(1f, 0.94f, 0.55f, 1f);
            } else {
                batch.setColor(Color.WHITE);
            }
            float px = b.getX() * ppm - 10f;
            float py = b.getY() * ppm - 10f;
            batch.draw(assets.boulderTex, px, py, 10f, 10f, 20f, 20f, 1f, 1f, b.getAngleDeg(),
                       0, 0, 20, 20, false, false);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawArchers(GameWorld gw) {
        float ppm = GameConfig.PPM;
        for (ArcherEnemy a : gw.archers) {
            if (!a.alive) continue;
            TextureRegion frame = assets.archerFrames[a.getAnimFrame()];
            float drawW = 28f;
            float drawH = 28f;
            float px = Math.round(a.getX() * ppm);
            float py = Math.round(a.getY() * ppm - 10.5f);

            if (a.facing < 0) {
                batch.draw(frame, px + drawW * 0.5f, py, -drawW, drawH);
            } else {
                batch.draw(frame, px - drawW * 0.5f, py, drawW, drawH);
            }
        }
    }

    private void drawRams(GameWorld gw) {
        float ppm = GameConfig.PPM;
        for (RamEnemy r : gw.rams) {
            if (!r.alive) continue;
            TextureRegion frame = assets.ramFrames[r.getAnimFrame()];
            float drawW = 28f;
            float drawH = 28f;
            float px = Math.round(r.getX() * ppm);
            float py = Math.round(r.getY() * ppm - 8f);

            if (r.facing < 0) {
                batch.draw(frame, px + drawW * 0.5f, py, -drawW, drawH);
            } else {
                batch.draw(frame, px - drawW * 0.5f, py, drawW, drawH);
            }
        }
    }

    private void drawArrows(GameWorld gw) {
        float ppm = GameConfig.PPM;
        for (ArrowProjectile arr : gw.arrows) {
            TextureRegion tr = arr.parried ? assets.arrowParried : assets.arrowEnemy;
            float px = arr.getX() * ppm - 8f;
            float py = arr.getY() * ppm - 8f;
            batch.draw(tr, px, py, 8f, 8f, 16f, 16f, 1f, 1f, arr.getAngleDeg());
        }
    }

    private void drawPlayer(GameWorld gw) {
        Player p = gw.player;
        if (!p.alive) return;

        float ppm = GameConfig.PPM;
        Vector2 vel = p.body.getLinearVelocity();

        boolean showUnderfootShield = p.shield.isPogoVisualActive()
            || (p.isPogoReady(gw.pogoUnlocked) && vel.y <= 0.8f);

        TextureRegion frame;
        float bobY = 0f;
        if (showUnderfootShield) {
            frame = assets.heroFrames[3];
            bobY = 2f;
        } else if (p.shield.isActive()) {
            frame = (p.shield.aim == ShieldController.AimDir.UP) ? assets.heroFrames[5] : assets.heroFrames[4];
        } else if (!p.isGrounded()) {
            frame = assets.heroFrames[3];
        } else if (Math.abs(vel.x) > 0.6f) {
            int step = ((int) (p.animTimer * 10f)) % 4;
            if (step == 0) { frame = assets.heroFrames[1]; bobY = 1f; }
            else if (step == 1) { frame = assets.heroFrames[0]; bobY = 0f; }
            else if (step == 2) { frame = assets.heroFrames[2]; bobY = 1f; }
            else { frame = assets.heroFrames[0]; bobY = 0f; }
        } else {
            frame = assets.heroFrames[0];
        }

        float drawW = 28f;
        float drawH = 28f;
        float px = Math.round(p.getX() * ppm);
        float py = Math.round(p.getY() * ppm - 10.5f + bobY);

        if (p.shield.isParryFlashing()) {
            batch.setColor(1f, 0.96f, 0.72f, 1f);
        }

        if (p.facing < 0) {
            batch.draw(frame, px + drawW * 0.5f, py, -drawW, drawH);
        } else {
            batch.draw(frame, px - drawW * 0.5f, py, drawW, drawH);
        }
        batch.setColor(Color.WHITE);

        // Shield Glide canopy / Underfoot Pogo visual / Parry flash
        if (p.isGliding) {
            batch.setColor(Color.WHITE);
            batch.draw(assets.shieldGlideTex, px - 13f, py + 22f, 26f, 10f);
        } else if (showUnderfootShield) {
            batch.draw(assets.shieldPogoTex, px - 10f, py - 4f, 20f, 8f);
            if (p.shield.isParryFlashing()) {
                batch.setColor(1f, 0.94f, 0.42f, 0.85f);
                batch.draw(assets.whitePixel, px - 10f, py - 6f, 20f, 2f);
                batch.setColor(Color.WHITE);
            }
        } else if (p.shield.isParrying()) {
            batch.setColor(1f, 0.94f, 0.42f, 0.85f);
            if (p.shield.aim == ShieldController.AimDir.UP) {
                batch.draw(assets.whitePixel, px - 10f, py + 25f, 20f, 3f);
            } else {
                float sx = p.facing > 0 ? px + 10f : px - 13f;
                batch.draw(assets.whitePixel, sx, py + 4f, 3f, 16f);
            }
            batch.setColor(Color.WHITE);
        }
    }

    private void drawHud(GameWorld gw, float vw, float vh, int levelIndex, int levelCount) {
        float safeX = PixelUi.safeInsetX();

        batch.setColor(0.08f, 0.10f, 0.16f, 0.68f);
        batch.draw(assets.whitePixel, 0, vh - 18f, vw, 18f);
        batch.setColor(Color.WHITE);

        int locIdx = LevelRegistry.getLocationForLevel(levelIndex);
        LevelRegistry.LocationInfo loc = LevelRegistry.LOCATIONS[locIdx];
        int localNum = (levelIndex - loc.startLevelIndex) + 1;
        String title = (locIdx + 1) + "-" + localNum + "  " + gw.level.name;
        assets.font.draw(batch, title, safeX, vh - 4f);

        PixelUi.drawButton(batch, assets, layout, pauseHudButton, null, false, PixelUi.Style.STONE);
        batch.setColor(Color.WHITE);
        batch.draw(assets.whitePixel, pauseHudButton.x + 9f, pauseHudButton.y + 4f, 3f, 8f);
        batch.draw(assets.whitePixel, pauseHudButton.x + 14f, pauseHudButton.y + 4f, 3f, 8f);

        // Final Boss Health Bar (dynamic pips for 9 HP, crisp top-center!)
        if (gw.boss != null && !gw.boss.defeated) {
            float pipW = 14f, pipGap = 3f;
            float totalPipsW = gw.boss.maxHp * pipW + (gw.boss.maxHp - 1) * pipGap;
            float barW = totalPipsW + 18f, barH = 18f;
            float bx = Math.round((vw - barW) * 0.5f);
            float by = vh - 39f;
            PixelUi.drawPanel(batch, assets, bx, by, barW, barH);
            float px0 = Math.round(bx + (barW - totalPipsW) * 0.5f);
            for (int i = 0; i < gw.boss.maxHp; i++) {
                float px = px0 + i * (pipW + pipGap);
                batch.setColor(PixelUi.OUTLINE);
                batch.draw(assets.whitePixel, px, by + 5f, pipW, 8f);
                if (i < gw.boss.hp) {
                    batch.setColor(i < 3 ? new Color(0.95f, 0.35f, 0.32f, 1f) : PixelUi.GOLD_HI);
                    batch.draw(assets.whitePixel, px + 1f, by + 6f, pipW - 2f, 6f);
                } else {
                    batch.setColor(0.18f, 0.19f, 0.26f, 1f);
                    batch.draw(assets.whitePixel, px + 1f, by + 6f, pipW - 2f, 6f);
                }
            }
            batch.setColor(Color.WHITE);
        }

        if (gw.levelClearTimer > 0f) {
            String msg = "ПРОЙДЕНО!";
            layout.setText(assets.font, msg);
            float bw = layout.width + 28f;
            Rectangle r = new Rectangle((vw - bw) * 0.5f, vh * 0.5f - 15f, bw, 30f);
            PixelUi.drawPanel(batch, assets, r.x, r.y, r.width, r.height);
            PixelUi.drawCenteredInRect(batch, assets, layout, msg, r, 1f, PixelUi.TEXT_GOLD, 0f);
        }

        if (gw.respawnTimer > 0f) {
            float alpha = MathUtils.clamp(gw.respawnTimer / GameConfig.RESPAWN_DELAY, 0f, 1f) * 0.35f;
            batch.setColor(0.95f, 0.25f, 0.25f, alpha);
            batch.draw(assets.whitePixel, 0, 0, vw, vh);
            batch.setColor(Color.WHITE);
        }
    }

    private void drawStoryBox(float vw, String speaker, String line, boolean hasMore) {
        boolean isAbilityUnlock = speaker != null
            && (speaker.startsWith("НОВЫЙ НАВЫК") || speaker.startsWith("МЕХАНИКА")
                || speaker.startsWith("ОСНОВЫ") || speaker.startsWith("ФИНАЛЬНЫЙ")
                || speaker.startsWith("ВЕРШИНА"));
        float bw = Math.min(436f, vw - PixelUi.safeInsetX() * 2f - 8f);
        float bx = Math.round((vw - bw) * 0.5f);
        float by = 12f, bh = 66f;
        if (isAbilityUnlock) {
            batch.setColor(PixelUi.GOLD_HI);
            batch.draw(assets.whitePixel, bx - 2f, by - 2f, bw + 4f, bh + 4f);
            batch.setColor(Color.WHITE);
        }
        PixelUi.drawPanel(batch, assets, bx, by, bw, bh);

        PixelUi.drawPanel(batch, assets, bx + 8f, by + 15f, 36f, 36f);
        batch.setColor(Color.WHITE);
        batch.draw(assets.heroFrames[isAbilityUnlock ? 4 : 0], bx + 12f, by + 18f, 28f, 28f);

        assets.font.setColor(PixelUi.TEXT_GOLD);
        assets.font.draw(batch, speaker != null ? speaker : "Щитоносец", bx + 52f, by + bh - 6f);
        assets.font.setColor(Color.WHITE);
        assets.font.draw(batch, line, bx + 52f, by + bh - 21f, bw - 62f, -1, true);

        String prompt = hasMore ? "[Далее >]" : "[Понятно!]";
        layout.setText(assets.font, prompt);
        assets.font.setColor(PixelUi.TEXT_MUTED);
        assets.font.draw(batch, prompt, bx + bw - layout.width - 10f, by + 12f);
        assets.font.setColor(Color.WHITE);
    }

    private void drawPauseOverlay(float vw, float vh, Rectangle[] btns, String[] labels, int selected) {
        batch.setColor(0.05f, 0.06f, 0.11f, 0.68f);
        batch.draw(assets.whitePixel, 0, 0, vw, vh);
        batch.setColor(Color.WHITE);

        float pw = 216f, ph = 224f;
        float px = Math.round((vw - pw) * 0.5f);
        float py = Math.round((vh - ph) * 0.5f);
        PixelUi.drawPanel(batch, assets, px, py, pw, ph);

        Rectangle titleRect = new Rectangle(px, py + ph - 28f, pw, 22f);
        PixelUi.drawCenteredInRect(batch, assets, layout, "ПАУЗА", titleRect, 1.5f, PixelUi.TEXT_GOLD, 0f);

        for (int i = 0; i < btns.length; i++) {
            PixelUi.Style st = (i == 0) ? PixelUi.Style.GOLD : PixelUi.Style.STONE;
            PixelUi.drawButton(batch, assets, layout, btns[i], labels[i], selected == i, st);
        }
    }

    @Override
    public void dispose() {
        batch.dispose();
        debugRenderer.dispose();
    }
}

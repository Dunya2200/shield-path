package com.shieldpath.assets;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;

/**
 * Loads and manages unified 1:1 pixel-art textures for all 5 sunlit adventure biomes
 * (Forest, Quarry, Falls, Wind Pass, Tower Summit), Final Boss & Sun Lantern,
 * readable Cyrillic font, WAV SFX, and per-location + boss music.
 */
public class Assets implements Disposable {
    public enum Biome { FOREST, QUARRY, FALLS, WIND, TOWER }
    public enum MusicMode { MENU, BIOME, BOSS, VICTORY }

    // Location 1: Sunlit Forest
    public Texture tilesetTex, bgSkyTex, bgMountainsTex, bgTreesFarTex;
    // Location 2: Red Quarry
    public Texture tilesetQuarryTex, bgQuarrySkyTex, bgQuarryMountainsTex, bgQuarryFarTex;
    // Location 3: Turquoise Falls
    public Texture tilesetFallsTex, bgFallsSkyTex, bgFallsMountainsTex, bgFallsFarTex;
    // Location 4: Wind Pass
    public Texture tilesetWindTex, bgWindSkyTex, bgWindMountainsTex, bgWindFarTex;
    // Location 5: Tower Summit
    public Texture tilesetTowerTex, bgTowerSkyTex, bgTowerMountainsTex, bgTowerFarTex;

    // Shared characters, enemies, boss & mechanics
    public Texture heroTex;
    public Texture archerTex;
    public Texture ramTex;
    public Texture bossTex;
    public Texture sunLanternTex;
    public Texture arrowTex;
    public Texture exitGateTex;
    public Texture crystalTex;
    public Texture targetIdleTex;
    public Texture targetActiveTex;
    public Texture uiButtonsTex;
    public Texture uiDpadTex;
    public Texture shieldPogoTex;
    public Texture boulderTex;
    public Texture boulderChuteTex;
    public Texture bridgePlankTex;
    public Texture movingPlatformTex;
    public Texture geyserBaseTex;
    public Texture shieldGlideTex;
    public Texture crumblePlankTex;
    public Texture windRingTex;
    public Texture prismSlashTex;
    public Texture prismBackslashTex;
    public Texture whitePixel;

    public TextureRegion[][] tiles;
    public TextureRegion[][] tilesQuarry;
    public TextureRegion[][] tilesFalls;
    public TextureRegion[][] tilesWind;
    public TextureRegion[][] tilesTower;
    public TextureRegion[] heroFrames;     // 6 frames of 28x28
    public TextureRegion[] archerFrames;   // 4 frames of 28x28
    public TextureRegion[] ramFrames;      // 4 frames of 28x28
    public TextureRegion[] bossFrames;     // 4 frames of 48x48
    public TextureRegion[][] uiButtons;    // 2x7 frames of 22x22
    public TextureRegion[] uiDpad;         // 5 frames of 44x44
    public TextureRegion arrowEnemy;
    public TextureRegion arrowParried;

    public BitmapFont font;

    public Sound sfxJump, sfxWallJump, sfxLand;
    public Sound sfxBlock, sfxParry, sfxPogo, sfxDash, sfxGeyser, sfxWindWhoosh;
    public Sound sfxBoulderHit, sfxRamStun, sfxArrowShoot, sfxEnemyHit;
    public Sound sfxBossHit, sfxBossRoar;
    public Sound sfxCrystalBreak, sfxButtonHit, sfxDeath, sfxLevelClear, sfxUiClick;
    public Sound sfxDoorOpen, sfxPrism, sfxGlide, sfxCrumble;

    public Music bgmMenu, bgmForest, bgmQuarry, bgmFalls, bgmWind, bgmTower, bgmBoss, bgmVictory;
    private MusicMode activeMusicMode = MusicMode.MENU;
    private Biome activeMusicBiome = Biome.FOREST;

    public boolean soundEnabled = true;

    public void load() {
        tilesetTex = loadPixelTexture("sprites/tiles_forest.png");
        bgSkyTex = loadPixelTexture("sprites/bg_sky.png");
        bgMountainsTex = loadPixelTexture("sprites/bg_mountains.png");
        bgTreesFarTex = loadPixelTexture("sprites/bg_trees_far.png");

        tilesetQuarryTex = loadPixelTexture("sprites/tiles_quarry.png");
        bgQuarrySkyTex = loadPixelTexture("sprites/bg_quarry_sky.png");
        bgQuarryMountainsTex = loadPixelTexture("sprites/bg_quarry_mountains.png");
        bgQuarryFarTex = loadPixelTexture("sprites/bg_quarry_far.png");

        tilesetFallsTex = loadPixelTexture("sprites/tiles_falls.png");
        bgFallsSkyTex = loadPixelTexture("sprites/bg_falls_sky.png");
        bgFallsMountainsTex = loadPixelTexture("sprites/bg_falls_mountains.png");
        bgFallsFarTex = loadPixelTexture("sprites/bg_falls_far.png");

        tilesetWindTex = loadPixelTexture("sprites/tiles_wind.png");
        bgWindSkyTex = loadPixelTexture("sprites/bg_wind_sky.png");
        bgWindMountainsTex = loadPixelTexture("sprites/bg_wind_mountains.png");
        bgWindFarTex = loadPixelTexture("sprites/bg_wind_far.png");

        tilesetTowerTex = loadPixelTexture("sprites/tiles_tower.png");
        bgTowerSkyTex = loadPixelTexture("sprites/bg_tower_sky.png");
        bgTowerMountainsTex = loadPixelTexture("sprites/bg_tower_mountains.png");
        bgTowerFarTex = loadPixelTexture("sprites/bg_tower_far.png");

        heroTex = loadPixelTexture("sprites/hero_hd.png");
        archerTex = loadPixelTexture("sprites/archer_hd.png");
        ramTex = loadPixelTexture("sprites/ram_hd.png");
        bossTex = loadPixelTexture("sprites/boss_guardian.png");
        sunLanternTex = loadPixelTexture("sprites/sun_lantern.png");
        arrowTex = loadPixelTexture("sprites/arrow.png");
        exitGateTex = loadPixelTexture("sprites/exit_gate.png");
        crystalTex = loadPixelTexture("sprites/crystal_hd.png");
        targetIdleTex = loadPixelTexture("sprites/target_idle.png");
        targetActiveTex = loadPixelTexture("sprites/target_active.png");
        uiButtonsTex = loadPixelTexture("sprites/ui_buttons.png");
        uiDpadTex = loadPixelTexture("sprites/ui_dpad.png");
        shieldPogoTex = loadPixelTexture("sprites/shield_pogo.png");
        boulderTex = loadPixelTexture("sprites/boulder.png");
        boulderChuteTex = loadPixelTexture("sprites/boulder_chute.png");
        bridgePlankTex = loadPixelTexture("sprites/bridge_plank.png");
        movingPlatformTex = loadPixelTexture("sprites/moving_platform.png");
        geyserBaseTex = loadPixelTexture("sprites/geyser_base.png");
        shieldGlideTex = loadPixelTexture("sprites/shield_glide.png");
        crumblePlankTex = loadPixelTexture("sprites/crumble_plank.png");
        windRingTex = loadPixelTexture("sprites/wind_ring.png");
        prismSlashTex = loadPixelTexture("sprites/prism_slash.png");
        prismBackslashTex = loadPixelTexture("sprites/prism_backslash.png");

        // Keep ClampToEdge (never GL_REPEAT on NPOT 480x270 textures, which renders black in WebGL 1)
        // Parallax layers are already tiled horizontally in WorldRenderer & PixelUi.
        tiles = splitTiles(tilesetTex);
        tilesQuarry = splitTiles(tilesetQuarryTex);
        tilesFalls = splitTiles(tilesetFallsTex);
        tilesWind = splitTiles(tilesetWindTex);
        tilesTower = splitTiles(tilesetTowerTex);

        heroFrames = TextureRegion.split(heroTex, 28, 28)[0];
        archerFrames = TextureRegion.split(archerTex, 28, 28)[0];
        ramFrames = TextureRegion.split(ramTex, 28, 28)[0];
        bossFrames = TextureRegion.split(bossTex, 48, 48)[0];
        uiButtons = TextureRegion.split(uiButtonsTex, 22, 22);
        uiDpad = TextureRegion.split(uiDpadTex, 44, 44)[0];

        TextureRegion[][] arrowGrid = TextureRegion.split(arrowTex, 16, 16);
        arrowEnemy = arrowGrid[0][0];
        arrowParried = arrowGrid[0][1];

        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE);
        pm.fill();
        whitePixel = new Texture(pm);
        pm.dispose();

        font = new BitmapFont(Gdx.files.internal("fonts/pixel_ru.fnt"));
        font.getRegion().getTexture().setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        font.setUseIntegerPositions(true);

        sfxJump = Gdx.audio.newSound(Gdx.files.internal("sfx/jump.wav"));
        sfxWallJump = Gdx.audio.newSound(Gdx.files.internal("sfx/wall_jump.wav"));
        sfxLand = Gdx.audio.newSound(Gdx.files.internal("sfx/land.wav"));
        sfxBlock = Gdx.audio.newSound(Gdx.files.internal("sfx/block.wav"));
        sfxParry = Gdx.audio.newSound(Gdx.files.internal("sfx/parry.wav"));
        sfxPogo = Gdx.audio.newSound(Gdx.files.internal("sfx/pogo.wav"));
        sfxDash = Gdx.audio.newSound(Gdx.files.internal("sfx/dash.wav"));
        sfxGeyser = Gdx.audio.newSound(Gdx.files.internal("sfx/geyser.wav"));
        sfxWindWhoosh = Gdx.audio.newSound(Gdx.files.internal("sfx/wind_whoosh.wav"));
        sfxBoulderHit = Gdx.audio.newSound(Gdx.files.internal("sfx/boulder_hit.wav"));
        sfxRamStun = Gdx.audio.newSound(Gdx.files.internal("sfx/ram_stun.wav"));
        sfxArrowShoot = Gdx.audio.newSound(Gdx.files.internal("sfx/arrow_shoot.wav"));
        sfxEnemyHit = Gdx.audio.newSound(Gdx.files.internal("sfx/enemy_hit.wav"));
        sfxBossHit = Gdx.audio.newSound(Gdx.files.internal("sfx/boss_hit.wav"));
        sfxBossRoar = Gdx.audio.newSound(Gdx.files.internal("sfx/boss_roar.wav"));
        sfxCrystalBreak = Gdx.audio.newSound(Gdx.files.internal("sfx/crystal_break.wav"));
        sfxButtonHit = Gdx.audio.newSound(Gdx.files.internal("sfx/button_hit.wav"));
        sfxDeath = Gdx.audio.newSound(Gdx.files.internal("sfx/death.wav"));
        sfxLevelClear = Gdx.audio.newSound(Gdx.files.internal("sfx/level_clear.wav"));
        sfxUiClick = Gdx.audio.newSound(Gdx.files.internal("sfx/ui_click.wav"));
        sfxDoorOpen = Gdx.audio.newSound(Gdx.files.internal("sfx/door_open.wav"));
        sfxPrism = Gdx.audio.newSound(Gdx.files.internal("sfx/prism_ping.wav"));
        sfxGlide = Gdx.audio.newSound(Gdx.files.internal("sfx/glide_open.wav"));
        sfxCrumble = Gdx.audio.newSound(Gdx.files.internal("sfx/crumble_break.wav"));

        bgmMenu    = loadLoopMusic("sfx/bgm_menu.ogg",    0.34f);
        bgmForest  = loadLoopMusic("sfx/bgm_forest.ogg",  0.34f);
        bgmQuarry  = loadLoopMusic("sfx/bgm_quarry.ogg",  0.34f);
        bgmFalls   = loadLoopMusic("sfx/bgm_falls.ogg",   0.34f);
        bgmWind    = loadLoopMusic("sfx/bgm_wind.ogg",    0.34f);
        bgmTower   = loadLoopMusic("sfx/bgm_tower.ogg",   0.34f);
        bgmBoss    = loadLoopMusic("sfx/bgm_boss.ogg",    0.38f);
        bgmVictory = loadLoopMusic("sfx/bgm_victory.ogg", 0.36f);
    }

    private Music loadLoopMusic(String path, float vol) {
        String actualPath = path;
        if (Gdx.app != null && Gdx.app.getType() == Application.ApplicationType.WebGL && path.endsWith(".ogg")) {
            String mp3Path = path.substring(0, path.length() - 4) + ".mp3";
            FileHandle mp3 = Gdx.files.internal(mp3Path);
            if (mp3.exists()) {
                actualPath = mp3Path;
            }
        }
        try {
            Music m = Gdx.audio.newMusic(Gdx.files.internal(actualPath));
            m.setLooping(true);
            m.setVolume(vol);
            return m;
        } catch (Exception e) {
            Gdx.app.error("Assets", "Failed to load music: " + actualPath, e);
            return null;
        }
    }

    public TextureRegion[][] getTiles(Biome biome) {
        switch (biome) {
            case QUARRY: return tilesQuarry;
            case FALLS:  return tilesFalls;
            case WIND:   return tilesWind;
            case TOWER:  return tilesTower;
            default:     return tiles;
        }
    }

    public Texture getSkyTex(Biome biome) {
        switch (biome) {
            case QUARRY: return bgQuarrySkyTex;
            case FALLS:  return bgFallsSkyTex;
            case WIND:   return bgWindSkyTex;
            case TOWER:  return bgTowerSkyTex;
            default:     return bgSkyTex;
        }
    }

    public Texture getMountainsTex(Biome biome) {
        switch (biome) {
            case QUARRY: return bgQuarryMountainsTex;
            case FALLS:  return bgFallsMountainsTex;
            case WIND:   return bgWindMountainsTex;
            case TOWER:  return bgTowerMountainsTex;
            default:     return bgMountainsTex;
        }
    }

    public Texture getFarTex(Biome biome) {
        switch (biome) {
            case QUARRY: return bgQuarryFarTex;
            case FALLS:  return bgFallsFarTex;
            case WIND:   return bgWindFarTex;
            case TOWER:  return bgTowerFarTex;
            default:     return bgTreesFarTex;
        }
    }

    public void setMenuMusic() {
        switchMusic(MusicMode.MENU, activeMusicBiome);
    }

    public void setVictoryMusic() {
        switchMusic(MusicMode.VICTORY, activeMusicBiome);
    }

    public void setBiomeMusic(Biome biome) {
        setBiomeMusic(biome, false);
    }

    public void setBiomeMusic(Biome biome, boolean isBoss) {
        if (biome == null) biome = Biome.FOREST;
        switchMusic(isBoss ? MusicMode.BOSS : MusicMode.BIOME, biome);
    }

    private void switchMusic(MusicMode mode, Biome biome) {
        Music prev = activeMusic();
        activeMusicMode = mode;
        activeMusicBiome = biome;
        Music next = activeMusic();
        if (prev == next) {
            ensureMusicPlaying();
            return;
        }
        stopAllMusic();
        ensureMusicPlaying();
    }

    private Music activeMusic() {
        if (activeMusicMode == MusicMode.MENU) return bgmMenu;
        if (activeMusicMode == MusicMode.VICTORY) return bgmVictory;
        if (activeMusicMode == MusicMode.BOSS) return bgmBoss;
        switch (activeMusicBiome) {
            case QUARRY: return bgmQuarry;
            case FALLS:  return bgmFalls;
            case WIND:   return bgmWind;
            case TOWER:  return bgmTower;
            default:     return bgmForest;
        }
    }

    private Music[] allMusic() {
        return new Music[] { bgmMenu, bgmForest, bgmQuarry, bgmFalls, bgmWind, bgmTower, bgmBoss, bgmVictory };
    }

    private void pauseAllMusic() {
        for (Music m : allMusic()) {
            if (m != null && m.isPlaying()) m.pause();
        }
    }

    private void stopAllMusic() {
        for (Music m : allMusic()) {
            if (m != null) m.stop();
        }
    }

    public void setSoundEnabled(boolean enabled) {
        this.soundEnabled = enabled;
        if (enabled) ensureMusicPlaying();
        else pauseAllMusic();
    }

    public void ensureMusicPlaying() {
        if (!soundEnabled) return;
        Music cur = activeMusic();
        for (Music m : allMusic()) {
            if (m != cur && m != null && m.isPlaying()) m.stop();
        }
        if (cur != null && !cur.isPlaying()) {
            try {
                cur.play();
            } catch (Exception ignored) {
                // Browsers (especially iOS Safari) may defer audio until first user gesture.
            }
        }
    }

    private TextureRegion[][] splitTiles(Texture tex) {
        TextureRegion[][] grid = TextureRegion.split(tex, 16, 16);
        // Tiny sub-texel inset eliminates 1px WebGL seam bleeding on fractional viewport scales
        float epsU = 0.05f / tex.getWidth();
        float epsV = 0.05f / tex.getHeight();
        for (TextureRegion[] row : grid) {
            for (TextureRegion r : row) {
                r.setU(r.getU() + epsU);
                r.setU2(r.getU2() - epsU);
                r.setV(r.getV() + epsV);
                r.setV2(r.getV2() - epsV);
            }
        }
        return grid;
    }

    private Texture loadPixelTexture(String path) {
        Texture tex = new Texture(Gdx.files.internal(path));
        tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return tex;
    }

    public void play(Sound sound) {
        play(sound, 0.75f, 1.0f);
    }

    public void play(Sound sound, float volume, float pitch) {
        if (soundEnabled && sound != null) {
            sound.play(volume, pitch, 0f);
        }
    }

    @Override
    public void dispose() {
        Disposable[] all = {
            tilesetTex, bgSkyTex, bgMountainsTex, bgTreesFarTex,
            tilesetQuarryTex, bgQuarrySkyTex, bgQuarryMountainsTex, bgQuarryFarTex,
            tilesetFallsTex, bgFallsSkyTex, bgFallsMountainsTex, bgFallsFarTex,
            tilesetWindTex, bgWindSkyTex, bgWindMountainsTex, bgWindFarTex,
            tilesetTowerTex, bgTowerSkyTex, bgTowerMountainsTex, bgTowerFarTex,
            heroTex, archerTex, ramTex, bossTex, sunLanternTex, arrowTex, exitGateTex,
            crystalTex, targetIdleTex, targetActiveTex, uiButtonsTex, uiDpadTex,
            shieldPogoTex, boulderTex, boulderChuteTex, bridgePlankTex,
            movingPlatformTex, geyserBaseTex, shieldGlideTex, crumblePlankTex,
            windRingTex, prismSlashTex, prismBackslashTex, whitePixel, font,
            sfxJump, sfxWallJump, sfxLand, sfxBlock, sfxParry, sfxPogo, sfxDash,
            sfxGeyser, sfxWindWhoosh, sfxBoulderHit, sfxRamStun, sfxArrowShoot,
            sfxEnemyHit, sfxBossHit, sfxBossRoar, sfxCrystalBreak, sfxButtonHit,
            sfxDeath, sfxLevelClear, sfxUiClick,
            sfxDoorOpen, sfxPrism, sfxGlide, sfxCrumble,
            bgmMenu, bgmForest, bgmQuarry, bgmFalls, bgmWind, bgmTower, bgmBoss, bgmVictory
        };
        for (Disposable d : all) {
            if (d != null) d.dispose();
        }
    }
}

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Generates cohesive 16-bit sunlit pixel-art tileset (with seamless 4-neighbor autotiling
 * edges, undersides, corners, and continuous tall doors), forged spikes, sleek arrows,
 * warm parallax sky/mountains, Cyrillic pixel BitmapFont, and WAV SFX.
 */
public class AssetGenerator {
    private static final File ASSETS_DIR = new File("assets");
    private static final File SPRITES_DIR = new File(ASSETS_DIR, "sprites");
    private static final File SFX_DIR = new File(ASSETS_DIR, "sfx");
    private static final File FONTS_DIR = new File(ASSETS_DIR, "fonts");

    // Unified warm sunlit 16-bit palette (matching Nano Banana Knight/Archer/Gate!)
    private static final Color OUTLINE     = c(0x1E1A2B);
    private static final Color GRASS_HI    = c(0x98DC5C);
    private static final Color GRASS_LIGHT = c(0x6DB840);
    private static final Color GRASS_MID   = c(0x478A32);
    private static final Color GRASS_DARK  = c(0x2B5929);

    private static final Color DIRT_HI     = c(0xA67449);
    private static final Color DIRT_MID    = c(0x825534);
    private static final Color DIRT_DARK   = c(0x5E3B24);
    private static final Color DIRT_DEEP   = c(0x42281A);

    private static final Color STONE_HI    = c(0xB8B5A8); // Warm limestone matching the Exit Gate!
    private static final Color STONE_MID   = c(0x8C897E);
    private static final Color STONE_DARK  = c(0x5D5B57);
    private static final Color STONE_DEEP  = c(0x3B393B);

    private static final Color WOOD_HI     = c(0xD49755);
    private static final Color WOOD_MID    = c(0x9E6433);
    private static final Color WOOD_DARK   = c(0x693E20);

    private static final Color IRON_HI     = c(0xD8E0EB);
    private static final Color IRON_MID    = c(0x8B96A8);
    private static final Color IRON_DARK   = c(0x4C5466);

    private static final Color GOLD_BRIGHT = c(0xFFF07C);
    private static final Color GOLD_MID    = c(0xE8AD30);
    private static final Color CYAN_BRIGHT = c(0xA8FAFF);
    private static final Color CYAN_MID    = c(0x38C6E8);
    private static final Color RED_BRIGHT  = c(0xE84848);
    private static final Color RED_DARK    = c(0x94242C);

    private static Color c(int rgb) {
        return new Color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, 255);
    }

    public static void main(String[] args) throws Exception {
        SPRITES_DIR.mkdirs();
        SFX_DIR.mkdirs();
        FONTS_DIR.mkdirs();

        generateTileset();
        generateExitGate();
        generateArrowSheet();
        generateSkyAndMountains();
        generateCyrillicPixelFont();
        generateAllSfx();

        System.out.println("Cohesive autotiled tileset, arrows, parallax sky/mountains, font, and SFX generated!");
    }

    // -------------------------------------------------------------------------
    // 1. COHESIVE 16x16 FOREST TILESET (128x64 = 8 cols x 4 rows)
    //    Row 0: Earth/Grass base variants + edge overlays
    //      [0][0] seamless interior dirt A
    //      [0][1] seamless interior dirt B (subtle pebbles)
    //      [0][2] seamless interior dirt C (subtle roots/strata)
    //      [0][3] grass top cap overlay (transparent below blades!)
    //      [0][4] earth underside bevel overlay (for floating ledges & ceilings!)
    //      [0][5] wooden bridge/platform (seamless)
    //      [0][6] warm stone wall brick A (matches Exit Gate limestone!)
    //      [0][7] warm stone wall mossy cap overlay
    //    Row 1: Walls, decor, continuous doors
    //      [1][0] warm stone wall brick B (cracked/weathered)
    //      [1][1] stone underside bevel overlay
    //      [1][2] outlined woodland bush with flowers
    //      [1][3] outlined wooden signpost
    //      [1][4] continuous door TOP segment (closed)
    //      [1][5] continuous door BOTTOM/MID segment (closed)
    //      [1][6] door frame (open, recessed stone sides)
    //      [1][7] grass/earth left+right subtle bevel helper (unused — drawn cleanly in renderer)
    //    Row 2: Forged iron spikes (4 directions)
    //      [2][0] spikes UP
    //      [2][1] spikes DOWN
    //      [2][2] spikes LEFT
    //      [2][3] spikes RIGHT
    // -------------------------------------------------------------------------
    private static void generateTileset() throws Exception {
        BufferedImage img = new BufferedImage(128, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();

        // Row 0: seamless dirt interiors + overlays
        drawSeamlessDirt(g, 0, 0, 0);
        drawSeamlessDirt(g, 16, 0, 1);
        drawSeamlessDirt(g, 32, 0, 2);
        drawGrassCapOverlay(g, 48, 0);
        drawEarthUndersideOverlay(g, 64, 0);
        drawWoodPlatform(g, 80, 0);
        drawSeamlessStone(g, 96, 0, false);
        drawStoneMossCapOverlay(g, 112, 0);

        // Row 1: stone variant, decor, seamless tall doors
        drawSeamlessStone(g, 0, 16, true);
        drawStoneUndersideOverlay(g, 16, 16);
        drawDecorBush(g, 32, 16);
        drawSignpost(g, 48, 16);
        drawDoorSegment(g, 64, 16, true);   // Door TOP
        drawDoorSegment(g, 80, 16, false);  // Door MID/BOTTOM
        drawDoorOpenFrame(g, 96, 16);
        drawSeamlessDirt(g, 112, 16, 3);    // [1][7] 4th organic surface dirt variant

        // Row 2: forged iron spikes + background architecture (wood beams, pillars, ruin wall, lantern)
        drawSpikes(g, 0, 32, 0);
        drawSpikes(g, 16, 32, 1);
        drawSpikes(g, 32, 32, 2);
        drawSpikes(g, 48, 32, 3);
        drawWoodSupportPost(g, 64, 32);    // [2][4] '|' wooden support beam
        drawBgStonePillar(g, 80, 32);      // [2][5] 'H' background stone ruin pillar
        drawBgRuinWall(g, 96, 32);         // [2][6] 'w' recessed sanctuary wall
        drawSunLantern(g, 112, 32);        // [2][7] 'L' warm sunlit lantern post

        // Row 3: organic meadow details + calm deep interior earth
        drawFlowerPatch(g, 0, 48);         // [3][0] 'F' woodland flowers & tall grass
        drawHangingRoots(g, 16, 48);       // [3][1] auto hanging roots/vines under ledges
        drawGrassTuftsAuto(g, 32, 48);     // [3][2] auto subtle grass blades on top of turf
        drawStoneArchCorner(g, 48, 48, true);  // [3][3] subtle arch bracket left
        drawStoneArchCorner(g, 64, 48, false); // [3][4] subtle arch bracket right
        drawSpikeBedCap(g, 80, 48);        // [3][5] dark stone cap under iron spikes
        drawDeepEarth(g, 96, 48, 0);       // [3][6] calm deep interior soil A
        drawDeepEarth(g, 112, 48, 1);      // [3][7] calm deep interior soil B

        g.dispose();
        ImageIO.write(img, "png", new File(SPRITES_DIR, "tiles_forest.png"));
    }

    private static void drawSeamlessDirt(Graphics2D g, int ox, int oy, int variant) {
        // Unified, calm, warm forest earth (4 subtle organic variations — zero striping, zero harsh patches!)
        Color base   = c(0x6E4930);
        Color softLo = c(0x634029);
        Color softHi = c(0x7A5337);
        Color speck  = c(0x523421);
        g.setColor(base);
        g.fillRect(ox, oy, 16, 16);

        if (variant == 0) {
            g.setColor(softLo);
            g.fillRect(ox + 2, oy + 5, 5, 3);
            g.fillRect(ox + 10, oy + 11, 4, 2);
            g.setColor(softHi);
            g.fillRect(ox + 9, oy + 3, 4, 2);
        } else if (variant == 1) {
            g.setColor(softLo);
            g.fillRect(ox + 7, oy + 3, 5, 2);
            g.fillRect(ox + 1, oy + 11, 4, 3);
            g.setColor(softHi);
            g.fillRect(ox + 2, oy + 4, 3, 2);
            // Subtle warm earth pebble
            g.setColor(speck);
            g.fillRect(ox + 10, oy + 9, 3, 2);
            g.setColor(c(0x8A7C6E));
            g.fillRect(ox + 10, oy + 9, 2, 1);
        } else if (variant == 2) {
            g.setColor(softLo);
            g.fillRect(ox + 1, oy + 2, 4, 2);
            g.fillRect(ox + 8, oy + 8, 5, 3);
            g.setColor(softHi);
            g.fillRect(ox + 5, oy + 13, 4, 2);
        } else {
            g.setColor(softLo);
            g.fillRect(ox + 4, oy + 9, 5, 3);
            g.fillRect(ox + 11, oy + 2, 4, 2);
            g.setColor(softHi);
            g.fillRect(ox + 1, oy + 7, 3, 2);
            g.setColor(speck);
            g.fillRect(ox + 12, oy + 12, 2, 1);
        }
    }

    private static void drawDeepEarth(Graphics2D g, int ox, int oy, int variant) {
        // Same hue as surface earth, just a hair calmer for deep outer frame (zero jarring step!)
        drawSeamlessDirt(g, ox, oy, variant == 0 ? 0 : 2);
    }

    private static void drawStoneArchCorner(Graphics2D g, int ox, int oy, boolean leftCorner) {
        // Soft curved stone corbel under ceiling-wall junctions (organic ruin look!)
        Color edge = new Color(64, 60, 58, 175);
        Color fill = new Color(118, 114, 106, 185);
        if (leftCorner) {
            g.setColor(edge);
            g.fillRect(ox, oy, 8, 2);
            g.fillRect(ox, oy + 2, 5, 2);
            g.fillRect(ox, oy + 4, 3, 3);
            g.setColor(fill);
            g.fillRect(ox, oy, 6, 2);
            g.fillRect(ox, oy + 2, 4, 2);
            g.fillRect(ox, oy + 4, 2, 2);
        } else {
            g.setColor(edge);
            g.fillRect(ox + 8, oy, 8, 2);
            g.fillRect(ox + 11, oy + 2, 5, 2);
            g.fillRect(ox + 13, oy + 4, 3, 3);
            g.setColor(fill);
            g.fillRect(ox + 10, oy, 6, 2);
            g.fillRect(ox + 12, oy + 2, 4, 2);
            g.fillRect(ox + 14, oy + 4, 2, 2);
        }
    }

    private static void drawGrassCapOverlay(Graphics2D g, int ox, int oy) {
        // Crisp sunlit grass turf cap drawn over any earth block exposed to air above
        g.setColor(OUTLINE);
        g.fillRect(ox, oy, 16, 1);
        g.setColor(GRASS_HI);
        g.fillRect(ox, oy + 1, 16, 1);
        g.setColor(GRASS_LIGHT);
        g.fillRect(ox, oy + 2, 16, 2);
        g.setColor(GRASS_MID);
        g.fillRect(ox, oy + 4, 16, 1);

        // Organic overhanging turf tufts + subtle drop shadow on dirt below
        int[] tufts = {2, 3, 1, 2, 3, 2, 1, 2, 3, 2, 1, 3, 2, 1, 2, 2};
        for (int x = 0; x < 16; x++) {
            int len = tufts[x];
            g.setColor(GRASS_MID);
            g.fillRect(ox + x, oy + 5, 1, Math.max(1, len - 1));
            g.setColor(GRASS_DARK);
            g.fillRect(ox + x, oy + 4 + len, 1, 1);
            g.setColor(DIRT_DEEP);
            g.fillRect(ox + x, oy + 5 + len, 1, 1);
        }
        // Bright sunlit pixel blades
        g.setColor(c(0xC0F280));
        g.fillRect(ox + 2, oy + 1, 2, 1);
        g.fillRect(ox + 8, oy + 1, 3, 1);
        g.fillRect(ox + 13, oy + 2, 2, 1);
    }

    private static void drawEarthUndersideOverlay(Graphics2D g, int ox, int oy) {
        // Shaded rocky underside + crisp 1px bottom outline for floating ledges & ceilings
        g.setColor(DIRT_DARK);
        g.fillRect(ox, oy + 12, 16, 2);
        g.setColor(DIRT_DEEP);
        g.fillRect(ox, oy + 14, 16, 1);
        // Subtle jagged underside pixels
        int[] teeth = {1, 0, 1, 1, 0, 1, 0, 1, 1, 0, 1, 1, 0, 1, 0, 1};
        for (int x = 0; x < 16; x++) {
            if (teeth[x] == 1) {
                g.setColor(DIRT_DEEP);
                g.fillRect(ox + x, oy + 13, 1, 1);
            }
        }
        g.setColor(OUTLINE);
        g.fillRect(ox, oy + 15, 16, 1);
    }

    private static void drawSeamlessStone(Graphics2D g, int ox, int oy, boolean weathered) {
        // Warm carved limestone matching the Exit Gate!
        g.setColor(STONE_DEEP);
        g.fillRect(ox, oy, 16, 16);

        // Seamless staggered ashlar stone courses (no hard outer box!)
        g.setColor(STONE_MID);
        g.fillRect(ox, oy + 1, 7, 6);
        g.fillRect(ox + 8, oy + 1, 8, 6);
        g.fillRect(ox, oy + 8, 3, 7);
        g.fillRect(ox + 4, oy + 8, 9, 7);
        g.fillRect(ox + 14, oy + 8, 2, 7);

        // Top-left sunlit bevel highlights
        g.setColor(STONE_HI);
        g.fillRect(ox, oy + 1, 7, 1);
        g.fillRect(ox + 8, oy + 1, 8, 1);
        g.fillRect(ox + 4, oy + 8, 9, 1);
        g.fillRect(ox, oy + 8, 3, 1);

        // Bottom-right block shading
        g.setColor(STONE_DARK);
        g.fillRect(ox, oy + 6, 7, 1);
        g.fillRect(ox + 8, oy + 6, 8, 1);
        g.fillRect(ox + 4, oy + 14, 9, 1);

        if (weathered) {
            g.setColor(STONE_DEEP);
            g.fillRect(ox + 9, oy + 3, 2, 1);
            g.fillRect(ox + 10, oy + 4, 1, 2);
            g.fillRect(ox + 6, oy + 11, 2, 1);
        }
    }

    private static void drawStoneMossCapOverlay(Graphics2D g, int ox, int oy) {
        g.setColor(OUTLINE);
        g.fillRect(ox, oy, 16, 1);
        g.setColor(GRASS_LIGHT);
        g.fillRect(ox + 1, oy + 1, 5, 2);
        g.fillRect(ox + 9, oy + 1, 6, 2);
        g.setColor(GRASS_MID);
        g.fillRect(ox + 2, oy + 3, 3, 1);
        g.fillRect(ox + 10, oy + 3, 4, 1);
        g.setColor(GRASS_DARK);
        g.fillRect(ox + 11, oy + 4, 2, 1);
    }

    private static void drawStoneUndersideOverlay(Graphics2D g, int ox, int oy) {
        g.setColor(STONE_DEEP);
        g.fillRect(ox, oy + 13, 16, 2);
        g.setColor(OUTLINE);
        g.fillRect(ox, oy + 15, 16, 1);
    }

    private static void drawWoodPlatform(Graphics2D g, int ox, int oy) {
        // Sleek 8px oak bridge plank with beveled timber grain & iron rivets (sits cleanly in upper half of tile!)
        g.setColor(OUTLINE);
        g.fillRect(ox, oy, 16, 8);
        g.setColor(WOOD_HI);
        g.fillRect(ox, oy + 1, 16, 2);
        g.setColor(WOOD_MID);
        g.fillRect(ox, oy + 3, 16, 2);
        g.setColor(WOOD_DARK);
        g.fillRect(ox, oy + 5, 16, 2);
        // Plank joints & rivets
        g.setColor(OUTLINE);
        g.fillRect(ox + 7, oy + 1, 1, 6);
        g.setColor(IRON_HI);
        g.fillRect(ox + 2, oy + 2, 1, 1);
        g.fillRect(ox + 13, oy + 2, 1, 1);
        // Under-plank shadow beam
        g.setColor(new Color(30, 26, 43, 150));
        g.fillRect(ox, oy + 8, 16, 1);
    }

    private static void drawDecorBush(Graphics2D g, int ox, int oy) {
        // Outlined charming pixel bush matching character 1px #1E1A2B outlines!
        g.setColor(OUTLINE);
        g.fillRect(ox + 2, oy + 7, 12, 9);
        g.fillRect(ox + 1, oy + 9, 14, 7);
        g.fillRect(ox + 4, oy + 5, 8, 4);

        g.setColor(GRASS_DARK);
        g.fillRect(ox + 2, oy + 10, 12, 5);
        g.setColor(GRASS_MID);
        g.fillRect(ox + 2, oy + 8, 12, 5);
        g.fillRect(ox + 5, oy + 6, 6, 4);
        g.setColor(GRASS_LIGHT);
        g.fillRect(ox + 5, oy + 6, 5, 2);
        g.fillRect(ox + 3, oy + 8, 4, 2);
        g.setColor(GRASS_HI);
        g.fillRect(ox + 6, oy + 6, 2, 1);

        // Little warm flowers
        g.setColor(GOLD_BRIGHT);
        g.fillRect(ox + 4, oy + 11, 2, 2);
        g.fillRect(ox + 11, oy + 10, 2, 2);
        g.setColor(RED_BRIGHT);
        g.fillRect(ox + 8, oy + 8, 2, 2);
    }

    private static void drawSignpost(Graphics2D g, int ox, int oy) {
        g.setColor(OUTLINE);
        g.fillRect(ox + 6, oy + 9, 4, 7);
        g.fillRect(ox + 1, oy + 2, 14, 8);
        g.setColor(WOOD_DARK);
        g.fillRect(ox + 7, oy + 10, 2, 6);
        g.setColor(WOOD_MID);
        g.fillRect(ox + 2, oy + 3, 12, 6);
        g.setColor(WOOD_HI);
        g.fillRect(ox + 2, oy + 3, 12, 2);
        g.setColor(WOOD_DARK);
        g.fillRect(ox + 4, oy + 5, 8, 1);
        g.fillRect(ox + 4, oy + 7, 6, 1);
        // Cute little iron nail
        g.setColor(IRON_HI);
        g.fillRect(ox + 7, oy + 3, 2, 1);
    }

    private static void drawDoorSegment(Graphics2D g, int ox, int oy, boolean isTop) {
        // Continuous vertical medieval oak & wrought-iron gate (no broken seams between tiles!)
        g.setColor(OUTLINE);
        g.fillRect(ox + 2, oy, 12, 16);
        g.setColor(WOOD_DARK);
        g.fillRect(ox + 3, oy, 10, 16);
        g.setColor(WOOD_MID);
        g.fillRect(ox + 4, oy, 3, 16);
        g.fillRect(ox + 8, oy, 4, 16);
        g.setColor(WOOD_HI);
        g.fillRect(ox + 4, oy, 1, 16);
        g.fillRect(ox + 8, oy, 1, 16);

        // Heavy wrought-iron horizontal strap
        int strapY = isTop ? oy + 3 : oy + 10;
        g.setColor(OUTLINE);
        g.fillRect(ox + 2, strapY - 1, 12, 4);
        g.setColor(IRON_DARK);
        g.fillRect(ox + 3, strapY, 10, 2);
        g.setColor(IRON_MID);
        g.fillRect(ox + 3, strapY, 10, 1);
        g.setColor(IRON_HI);
        g.fillRect(ox + 4, strapY, 1, 1);
        g.fillRect(ox + 11, strapY, 1, 1);

        if (isTop) {
            // Golden seal lock crest near center of gate
            g.setColor(OUTLINE);
            g.fillRect(ox + 6, oy + 11, 4, 5);
            g.setColor(GOLD_MID);
            g.fillRect(ox + 7, oy + 12, 2, 3);
            g.setColor(GOLD_BRIGHT);
            g.fillRect(ox + 7, oy + 12, 1, 2);
        }
    }

    private static void drawDoorOpenFrame(Graphics2D g, int ox, int oy) {
        g.setColor(OUTLINE);
        g.fillRect(ox + 1, oy, 3, 16);
        g.fillRect(ox + 12, oy, 3, 16);
        g.setColor(STONE_DARK);
        g.fillRect(ox + 2, oy, 1, 16);
        g.fillRect(ox + 13, oy, 1, 16);
    }

    private static void drawWoodSupportPost(Graphics2D g, int ox, int oy) {
        // Subtle recessed timber support beam (soft contrast so foreground stays crystal clear!)
        Color beamEdge = new Color(68, 44, 28, 200);
        Color beamDark = new Color(92, 58, 34, 215);
        Color beamMid  = new Color(116, 76, 44, 215);
        g.setColor(beamEdge);
        g.fillRect(ox + 5, oy, 6, 16);
        g.setColor(beamDark);
        g.fillRect(ox + 6, oy, 4, 16);
        g.setColor(beamMid);
        g.fillRect(ox + 7, oy, 2, 16);
        // Subtle dark cross peg
        g.setColor(beamEdge);
        g.fillRect(ox + 6, oy + 7, 4, 1);
    }

    private static void drawBgStonePillar(Graphics2D g, int ox, int oy) {
        // Soft atmospheric background limestone pillar (narrower & muted so it never looks solid like 'S'!)
        Color bgEdge = new Color(64, 62, 66, 175);
        Color bgMid  = new Color(108, 106, 100, 185);
        Color bgHi   = new Color(132, 129, 120, 185);
        Color bgDark = new Color(84, 83, 80, 185);
        g.setColor(bgEdge);
        g.fillRect(ox + 4, oy, 8, 16);
        g.setColor(bgMid);
        g.fillRect(ox + 5, oy, 6, 16);
        g.setColor(bgHi);
        g.fillRect(ox + 5, oy, 2, 16);
        g.setColor(bgDark);
        g.fillRect(ox + 9, oy, 2, 16);
        g.setColor(bgEdge);
        g.fillRect(ox + 5, oy + 7, 6, 1);
    }

    private static void drawBgRuinWall(Graphics2D g, int ox, int oy) {
        // Warm, soft recessed limestone interior wall matching the Exit Gate palette
        Color mortar  = new Color(62, 58, 56, 205);
        Color brickA  = new Color(92, 88, 82, 195);
        Color brickB  = new Color(100, 96, 89, 195);
        Color brickHi = new Color(114, 109, 100, 195);
        g.setColor(mortar);
        g.fillRect(ox, oy, 16, 16);
        g.setColor(brickA);
        g.fillRect(ox, oy + 1, 7, 6);
        g.fillRect(ox + 8, oy + 1, 8, 6);
        g.setColor(brickB);
        g.fillRect(ox, oy + 8, 3, 7);
        g.fillRect(ox + 4, oy + 8, 9, 7);
        g.fillRect(ox + 14, oy + 8, 2, 7);
        g.setColor(brickHi);
        g.fillRect(ox, oy + 1, 7, 1);
        g.fillRect(ox + 4, oy + 8, 9, 1);
    }

    private static void drawSpikeBedCap(Graphics2D g, int ox, int oy) {
        // Compact dark stone plinth under spikes so green grass doesn't grow inside spike pits!
        g.setColor(OUTLINE);
        g.fillRect(ox, oy, 16, 1);
        g.setColor(STONE_DARK);
        g.fillRect(ox, oy + 1, 16, 3);
        g.setColor(STONE_MID);
        g.fillRect(ox + 1, oy + 1, 6, 1);
        g.fillRect(ox + 9, oy + 1, 6, 1);
        g.setColor(DIRT_DEEP);
        g.fillRect(ox, oy + 4, 16, 1);
    }

    private static void drawSunLantern(Graphics2D g, int ox, int oy) {
        // Warm golden aura behind lantern
        g.setColor(new Color(255, 228, 115, 55));
        g.fillOval(ox + 1, oy - 1, 14, 14);
        // Wooden post + iron hook
        g.setColor(OUTLINE);
        g.fillRect(ox + 6, oy + 8, 4, 8);
        g.setColor(WOOD_DARK);
        g.fillRect(ox + 7, oy + 9, 2, 7);
        g.setColor(WOOD_MID);
        g.fillRect(ox + 7, oy + 9, 1, 7);
        // Iron lantern cage
        g.setColor(OUTLINE);
        g.fillRect(ox + 4, oy + 1, 8, 9);
        g.fillRect(ox + 6, oy, 4, 2);
        g.setColor(IRON_DARK);
        g.fillRect(ox + 5, oy + 2, 6, 7);
        // Glowing Sun Lantern core!
        g.setColor(GOLD_MID);
        g.fillRect(ox + 6, oy + 3, 4, 5);
        g.setColor(GOLD_BRIGHT);
        g.fillRect(ox + 6, oy + 4, 4, 3);
        g.setColor(Color.WHITE);
        g.fillRect(ox + 7, oy + 4, 2, 2);
    }

    private static void drawFlowerPatch(Graphics2D g, int ox, int oy) {
        // Lush grass blades + sunlit wildflowers
        g.setColor(GRASS_DARK);
        g.fillRect(ox + 2, oy + 12, 2, 4);
        g.fillRect(ox + 7, oy + 11, 2, 5);
        g.fillRect(ox + 12, oy + 12, 2, 4);
        g.setColor(GRASS_LIGHT);
        g.fillRect(ox + 3, oy + 11, 1, 5);
        g.fillRect(ox + 5, oy + 13, 1, 3);
        g.fillRect(ox + 8, oy + 10, 1, 6);
        g.fillRect(ox + 11, oy + 11, 1, 5);
        // Little blossom heads
        g.setColor(OUTLINE);
        g.fillRect(ox + 2, oy + 9, 3, 3);
        g.fillRect(ox + 7, oy + 8, 3, 3);
        g.fillRect(ox + 11, oy + 10, 3, 3);
        g.setColor(GOLD_BRIGHT);
        g.fillRect(ox + 3, oy + 10, 1, 1);
        g.setColor(Color.WHITE);
        g.fillRect(ox + 8, oy + 9, 1, 1);
        g.setColor(RED_BRIGHT);
        g.fillRect(ox + 12, oy + 11, 1, 1);
    }

    private static void drawHangingRoots(Graphics2D g, int ox, int oy) {
        // Organic hanging vines & roots automatically drawn under floating dirt overhangs
        g.setColor(DIRT_DEEP);
        g.fillRect(ox + 3, oy, 2, 5);
        g.fillRect(ox + 4, oy + 5, 1, 3);
        g.fillRect(ox + 11, oy, 2, 4);
        g.fillRect(ox + 12, oy + 4, 1, 2);
        g.setColor(GRASS_DARK);
        g.fillRect(ox + 7, oy, 2, 4);
        g.setColor(GRASS_MID);
        g.fillRect(ox + 7, oy + 1, 1, 4);
        g.fillRect(ox + 8, oy + 4, 1, 3);
    }

    private static void drawGrassTuftsAuto(Graphics2D g, int ox, int oy) {
        // Subtle 2-3px pixel blades sitting on top of grass turf
        g.setColor(GRASS_MID);
        g.fillRect(ox + 3, oy + 14, 1, 2);
        g.fillRect(ox + 10, oy + 13, 1, 3);
        g.setColor(GRASS_HI);
        g.fillRect(ox + 4, oy + 13, 1, 3);
        g.fillRect(ox + 11, oy + 14, 1, 2);
    }

    private static void drawWoodBracketLeft(Graphics2D g, int ox, int oy) {
        g.setColor(OUTLINE);
        g.fillRect(ox + 10, oy, 6, 3);
        g.fillRect(ox + 12, oy + 3, 4, 3);
        g.setColor(WOOD_DARK);
        g.fillRect(ox + 11, oy, 4, 2);
        g.fillRect(ox + 13, oy + 2, 2, 3);
    }

    private static void drawWoodBracketRight(Graphics2D g, int ox, int oy) {
        g.setColor(OUTLINE);
        g.fillRect(ox, oy, 6, 3);
        g.fillRect(ox, oy + 3, 4, 3);
        g.setColor(WOOD_DARK);
        g.fillRect(ox + 1, oy, 4, 2);
        g.fillRect(ox + 1, oy + 2, 2, 3);
    }

    private static void drawSpikes(Graphics2D g, int ox, int oy, int dir) {
        // Chunky forged iron spikes with solid base bar & bright specular steel edge
        if (dir == 0) { // UP
            g.setColor(OUTLINE);
            g.fillRect(ox, oy + 13, 16, 3);
            g.setColor(IRON_DARK);
            g.fillRect(ox + 1, oy + 14, 14, 1);
            for (int i = 0; i < 3; i++) {
                int bx = ox + 1 + i * 5;
                drawTriangleSpike(g, new int[]{bx, bx + 2, bx + 4}, new int[]{oy + 13, oy + 5, oy + 13}, true);
            }
        } else if (dir == 1) { // DOWN
            g.setColor(OUTLINE);
            g.fillRect(ox, oy, 16, 3);
            g.setColor(IRON_DARK);
            g.fillRect(ox + 1, oy + 1, 14, 1);
            for (int i = 0; i < 3; i++) {
                int bx = ox + 1 + i * 5;
                drawTriangleSpike(g, new int[]{bx, bx + 2, bx + 4}, new int[]{oy + 2, oy + 10, oy + 2}, true);
            }
        } else if (dir == 2) { // LEFT
            g.setColor(OUTLINE);
            g.fillRect(ox + 13, oy, 3, 16);
            for (int i = 0; i < 3; i++) {
                int by = oy + 1 + i * 5;
                drawTriangleSpike(g, new int[]{ox + 13, ox + 5, ox + 13}, new int[]{by, by + 2, by + 4}, false);
            }
        } else { // RIGHT
            g.setColor(OUTLINE);
            g.fillRect(ox, oy, 3, 16);
            for (int i = 0; i < 3; i++) {
                int by = oy + 1 + i * 5;
                drawTriangleSpike(g, new int[]{ox + 2, ox + 10, ox + 2}, new int[]{by, by + 2, by + 4}, false);
            }
        }
    }

    private static void drawTriangleSpike(Graphics2D g, int[] xs, int[] ys, boolean vertical) {
        // Dark outline silhouette
        g.setColor(OUTLINE);
        g.fillPolygon(xs, ys, 3);
        g.drawPolygon(xs, ys, 3);
        // Steel mid-tone fill
        g.setColor(IRON_MID);
        g.drawLine(xs[0] + (vertical ? 1 : 0), ys[0], xs[1], ys[1] + (vertical ? (ys[1] < ys[0] ? 1 : -1) : 0));
        // Bright gleaming edge
        g.setColor(IRON_HI);
        g.drawLine(xs[0] + (vertical ? 1 : 0), ys[0], xs[1], ys[1] + (vertical ? (ys[1] < ys[0] ? 2 : -2) : 0));
        g.fillRect(xs[1], ys[1], 1, 1);
    }

    // -------------------------------------------------------------------------
    // 1B. COMPACT 28x32 PIXEL EXIT ARCHWAY (fits 100% inside 2-tile corridors!)
    //     Uses exact same limestone, moss, gold & #1E1A2B outline palette as tileset.
    // -------------------------------------------------------------------------
    private static void generateExitGate() throws Exception {
        BufferedImage img = new BufferedImage(28, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();

        // Outer crisp #1E1A2B silhouette (fits cleanly within 32px = 2 tiles!)
        g.setColor(OUTLINE);
        g.fillRect(2, 8, 24, 24);
        g.fillRect(4, 4, 20, 28);
        g.fillRect(6, 2, 16, 30);
        g.fillRect(9, 1, 10, 31);

        // Warm limestone arch stones (matching 'S' walls!)
        g.setColor(STONE_MID);
        g.fillRect(3, 9, 22, 22);
        g.fillRect(5, 5, 18, 26);
        g.fillRect(7, 3, 14, 28);
        g.fillRect(10, 2, 8, 29);

        // Top-left sunlit highlights & carved pillar bevels
        g.setColor(STONE_HI);
        g.fillRect(10, 2, 8, 1);
        g.fillRect(7, 3, 4, 2);
        g.fillRect(5, 5, 3, 4);
        g.fillRect(3, 9, 3, 21);
        g.fillRect(22, 9, 2, 21);

        // Bottom/right depth & brick seam lines
        g.setColor(STONE_DARK);
        g.fillRect(23, 9, 2, 22);
        g.fillRect(3, 29, 22, 2);
        g.fillRect(3, 15, 4, 1);
        g.fillRect(3, 22, 4, 1);
        g.fillRect(21, 15, 4, 1);
        g.fillRect(21, 22, 4, 1);

        // Cute moss accents on arch shoulder (tying into grass tiles!)
        g.setColor(GRASS_MID);
        g.fillRect(4, 6, 4, 2);
        g.fillRect(20, 7, 4, 2);
        g.setColor(GRASS_LIGHT);
        g.fillRect(5, 6, 3, 1);
        g.fillRect(20, 7, 3, 1);

        // Keystone golden sun crest
        g.setColor(OUTLINE);
        g.fillRect(11, 3, 6, 5);
        g.setColor(GOLD_MID);
        g.fillRect(12, 4, 4, 3);
        g.setColor(GOLD_BRIGHT);
        g.fillRect(13, 4, 2, 2);

        // Warm glowing sunlit doorway interior
        g.setColor(OUTLINE);
        g.fillRect(7, 10, 14, 22);
        g.fillRect(9, 8, 10, 24);
        g.setColor(GOLD_MID);
        g.fillRect(8, 11, 12, 20);
        g.fillRect(10, 9, 8, 22);
        g.setColor(GOLD_BRIGHT);
        g.fillRect(9, 12, 10, 19);
        g.fillRect(11, 10, 6, 21);
        g.setColor(c(0xFFFBE0));
        g.fillRect(11, 14, 6, 17);
        g.setColor(Color.WHITE);
        g.fillRect(12, 17, 4, 14);

        // Threshold stone step
        g.setColor(OUTLINE);
        g.fillRect(1, 31, 26, 1);

        g.dispose();
        ImageIO.write(img, "png", new File(SPRITES_DIR, "exit_gate.png"));
    }

    // -------------------------------------------------------------------------
    // 2. SLEEK 16-BIT ARROWS (32x16 = enemy wooden arrow + blazing parried arrow)
    // -------------------------------------------------------------------------
    private static void generateArrowSheet() throws Exception {
        BufferedImage img = new BufferedImage(32, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();

        // Frame 0: Crisp medieval archer arrow (pointing RIGHT, slim & sharp!)
        // Dark outline
        g.setColor(OUTLINE);
        g.fillRect(2, 6, 11, 4);          // shaft outline
        g.fillRect(1, 5, 4, 6);           // fletching outline
        g.fillRect(11, 5, 3, 6);          // arrowhead base outline
        g.fillRect(14, 6, 2, 4);          // arrowhead tip outline
        // Crimson feathered fletching
        g.setColor(RED_DARK);
        g.fillRect(2, 6, 2, 4);
        g.setColor(RED_BRIGHT);
        g.fillRect(2, 6, 2, 2);
        g.fillRect(1, 6, 1, 1);
        g.fillRect(1, 9, 1, 1);
        // Warm wooden shaft
        g.setColor(WOOD_MID);
        g.fillRect(4, 7, 7, 2);
        g.setColor(WOOD_HI);
        g.fillRect(4, 7, 7, 1);
        // Glinting steel broadhead
        g.setColor(IRON_MID);
        g.fillRect(11, 6, 3, 4);
        g.setColor(IRON_HI);
        g.fillRect(11, 6, 3, 2);
        g.setColor(Color.WHITE);
        g.fillRect(13, 7, 2, 2);

        // Frame 1: Empowered PARRIED arrow (golden core + cyan energy streak!)
        int ox = 16;
        g.setColor(new Color(56, 198, 232, 150));
        g.fillRect(ox + 0, 5, 14, 6);
        g.fillRect(ox + 3, 4, 10, 8);
        g.setColor(CYAN_BRIGHT);
        g.fillRect(ox + 1, 6, 13, 4);
        g.setColor(GOLD_BRIGHT);
        g.fillRect(ox + 3, 6, 11, 4);
        g.setColor(Color.WHITE);
        g.fillRect(ox + 5, 7, 10, 2);

        g.dispose();
        ImageIO.write(img, "png", new File(SPRITES_DIR, "arrow.png"));
    }

    // -------------------------------------------------------------------------
    // 3. WARM SUNLIT PIXEL SKY & MOUNTAINS (rounded organic clouds, soft sun!)
    // -------------------------------------------------------------------------
    private static void generateSkyAndMountains() throws Exception {
        BufferedImage sky = new BufferedImage(480, 270, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sky.createGraphics();
        Color[] bands = {
            c(0x528FD6), c(0x619FE1), c(0x74AFEA), c(0x8AC1F2),
            c(0xA4D2F7), c(0xC2E3FA), c(0xDFF0FA), c(0xF6F0D8)
        };
        int bandH = 270 / bands.length + 1;
        for (int i = 0; i < bands.length; i++) {
            g.setColor(bands[i]);
            g.fillRect(0, i * bandH, 480, bandH);
        }
        // Soft sunlit disk (no jagged ring!)
        g.setColor(new Color(255, 245, 190, 90));
        g.fillOval(360, 22, 56, 56);
        g.setColor(c(0xFFF6C2));
        g.fillOval(370, 32, 36, 36);
        g.setColor(Color.WHITE);
        g.fillOval(376, 38, 24, 24);

        // Organic 16-bit RPG puffy clouds with cool sky-blue underbelly
        drawPuffyCloud(g, 36, 42, 1.0f);
        drawPuffyCloud(g, 192, 26, 1.25f);
        drawPuffyCloud(g, 316, 66, 0.85f);
        drawPuffyCloud(g, 118, 84, 0.75f);
        g.dispose();
        ImageIO.write(sky, "png", new File(SPRITES_DIR, "bg_sky.png"));

        BufferedImage mtn = new BufferedImage(480, 270, BufferedImage.TYPE_INT_ARGB);
        g = mtn.createGraphics();
        drawMountainRange(g, c(0x88ABC9), c(0xA4C2DC), 168, 52, 7);
        drawMountainRange(g, c(0x6D91B2), c(0x83A6C4), 192, 40, 13);
        g.dispose();
        ImageIO.write(mtn, "png", new File(SPRITES_DIR, "bg_mountains.png"));
    }

    private static void drawPuffyCloud(Graphics2D g, int x, int y, float sc) {
        int[] ox = {0, 12, 26, 40, 16};
        int[] oy = {6, 2, 0, 6, 8};
        int[] rw = {20, 22, 24, 18, 36};
        int[] rh = {12, 14, 16, 12, 10};

        // Cool blue underside shadow
        g.setColor(c(0xCFE4F5));
        for (int i = 0; i < ox.length; i++) {
            g.fillOval(x + Math.round(ox[i] * sc), y + Math.round((oy[i] + 3) * sc),
                       Math.round(rw[i] * sc), Math.round(rh[i] * sc));
        }
        // Warm cream-white main body
        g.setColor(c(0xF5F8FC));
        for (int i = 0; i < ox.length; i++) {
            g.fillOval(x + Math.round(ox[i] * sc), y + Math.round(oy[i] * sc),
                       Math.round(rw[i] * sc), Math.round(rh[i] * sc));
        }
        // Bright top highlight puffs
        g.setColor(Color.WHITE);
        g.fillOval(x + Math.round(14 * sc), y + Math.round(2 * sc), Math.round(18 * sc), Math.round(9 * sc));
        g.fillOval(x + Math.round(28 * sc), y + Math.round(1 * sc), Math.round(18 * sc), Math.round(10 * sc));
    }

    private static void drawMountainRange(Graphics2D g, Color body, Color litSlope, int baseY, int amp, int seed) {
        int[] xs = new int[482];
        int[] ys = new int[482];
        xs[0] = 0; ys[0] = 270;
        for (int x = 0; x < 480; x++) {
            double v = Math.sin((x + seed * 23) * 0.017) * 0.5
                     + Math.sin((x + seed * 7) * 0.041) * 0.3
                     + Math.cos(x * 0.009) * 0.2;
            int y = baseY - (int) (Math.abs(v) * amp);
            y = (y / 2) * 2;
            xs[x + 1] = x;
            ys[x + 1] = y;
        }
        xs[481] = 480; ys[481] = 270;
        g.setColor(body);
        g.fillPolygon(xs, ys, 482);
        // Subtle sunlit ridge line on top edge
        g.setColor(litSlope);
        for (int x = 1; x < 479; x++) {
            if (ys[x + 1] <= ys[x]) {
                g.fillRect(xs[x], ys[x], 1, 3);
            }
        }
    }

    // -------------------------------------------------------------------------
    // 4. CRISP CYRILLIC + LATIN PIXEL BITMAP FONT (.fnt + .png)
    // -------------------------------------------------------------------------
    private static void generateCyrillicPixelFont() throws Exception {
        StringBuilder chars = new StringBuilder();
        for (char ch = 32; ch <= 126; ch++) chars.append(ch);
        for (char ch = 0x0410; ch <= 0x044F; ch++) chars.append(ch);
        chars.append('\u0401').append('\u0451');
        chars.append('\u00AB').append('\u00BB').append('\u2014').append('\u2116');

        int cellW = 12, cellH = 12, cols = 16;
        int rows = (chars.length() + cols - 1) / cols;
        int imgW = cols * cellW, imgH = rows * cellH;

        BufferedImage atlas = new BufferedImage(imgW, imgH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = atlas.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        Font font = new Font(Font.MONOSPACED, Font.BOLD, 10);
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();

        // Draw each glyph into a tight cell so cap-top is at y=0..1 and centering is 100% pixel-accurate!
        StringBuilder fnt = new StringBuilder();
        fnt.append("info face=\"PixelRu\" size=10 bold=1 italic=0 charset=\"\" unicode=1 stretchH=100 smooth=0 aa=0 padding=0,0,0,0 spacing=1,1\n");
        fnt.append("common lineHeight=11 base=8 scaleW=").append(imgW).append(" scaleH=").append(imgH).append(" pages=1 packed=0\n");
        fnt.append("page id=0 file=\"pixel_ru.png\"\n");
        fnt.append("chars count=").append(chars.length()).append("\n");

        for (int i = 0; i < chars.length(); i++) {
            char ch = chars.charAt(i);
            int x = (i % cols) * cellW;
            int y = (i / cols) * cellH;
            int adv = Math.max(4, fm.charWidth(ch));
            String s = String.valueOf(ch);

            // Baseline at y + 8 puts uppercase letters & digits tightly in rows [1..8] (height ~8px)
            g.setColor(new Color(20, 16, 30, 225));
            g.drawString(s, x + 2, y + 9);
            g.setColor(Color.WHITE);
            g.drawString(s, x + 1, y + 8);

            // Measure tight vertical crop for this glyph? Use unified y+1..y+10 (height=10) so capHeight=8 sits flush at top!
            fnt.append(String.format(Locale.US,
                "char id=%d x=%d y=%d width=%d height=%d xoffset=0 yoffset=0 xadvance=%d page=0 chnl=15\n",
                (int) ch, x, y + 1, Math.min(cellW, adv + 3), 10, adv + 1));
        }
        g.dispose();

        ImageIO.write(atlas, "png", new File(FONTS_DIR, "pixel_ru.png"));
        try (Writer w = new OutputStreamWriter(new FileOutputStream(new File(FONTS_DIR, "pixel_ru.fnt")), StandardCharsets.UTF_8)) {
            w.write(fnt.toString());
        }
    }

    // -------------------------------------------------------------------------
    // 5. WAV SOUND EFFECTS (keep existing SFX generation)
    // -------------------------------------------------------------------------
    private static final int SR = 44100;

    private static void generateAllSfx() throws Exception {
        writeWav("jump.wav", synthSweep(0.11, 210, 490, 0.35, "triangle"));
        writeWav("wall_jump.wav", synthSweep(0.11, 290, 640, 0.35, "triangle"));
        writeWav("land.wav", synthNoiseDecay(0.06, 0.25, 160));
        writeWav("block.wav", mix(synthSweep(0.10, 220, 95, 0.45, "square"), synthNoiseDecay(0.07, 0.30, 600)));
        writeWav("parry.wav", synthParryChime());
        writeWav("arrow_shoot.wav", mix(synthSweep(0.09, 520, 180, 0.25, "triangle"), synthNoiseDecay(0.05, 0.18, 2200)));
        writeWav("enemy_hit.wav", mix(synthSweep(0.16, 360, 110, 0.40, "square"), synthNoiseDecay(0.10, 0.30, 900)));
        writeWav("crystal_break.wav", synthCrystalShatter());
        writeWav("button_hit.wav", synthTwoTone(0.24, 587.33, 880.0, 0.38));
        writeWav("death.wav", mix(synthSweep(0.18, 200, 65, 0.40, "saw"), synthNoiseDecay(0.14, 0.28, 400)));
        writeWav("level_clear.wav", synthArpeggio(new double[]{523.25, 659.25, 783.99, 1046.5}, 0.085, 0.35));
        writeWav("ui_click.wav", synthSweep(0.045, 520, 740, 0.28, "triangle"));
        writeWav("bgm_forest.wav", synthForestBgm());
    }

    /**
     * Warm, sunlit 16-bit adventure loop (8 bars at 112 BPM ~= 17.14 sec seamless loop).
     * Gentle triangle flute melody + warm sine/triangle bass + soft plucked arpeggio.
     */
    private static double[] synthForestBgm() {
        double bpm = 112.0;
        double stepSec = 60.0 / bpm / 2.0; // eighth note
        int totalSteps = 64; // 8 bars of 8 eighth notes
        int stepSamples = (int) Math.round(stepSec * SR);
        int totalSamples = totalSteps * stepSamples;
        double[] out = new double[totalSamples];

        // MIDI note numbers (0 = rest) for a cheerful sunlit adventure theme in G major / E minor
        int[] melody = {
            // Bar 1 (G)        Bar 2 (D)
            67, 0, 71, 74,  76, 0, 74, 71,   69, 0, 71, 69,  66, 0, 62, 0,
            // Bar 3 (Em)       Bar 4 (C -> D)
            64, 0, 67, 71,  74, 0, 71, 67,   72, 0, 71, 69,  69, 0, 0,  0,
            // Bar 5 (G)        Bar 6 (Bm)
            74, 0, 76, 79,  78, 0, 74, 71,   71, 0, 74, 71,  66, 0, 69, 0,
            // Bar 7 (C)        Bar 8 (D -> G pickup)
            72, 0, 74, 76,  74, 72, 71, 69,  67, 0, 69, 71,  67, 0, 0,  0
        };

        // 8 bars chord roots (bass) and triad arpeggio notes
        int[] bassRoots = { 43, 38, 40, 36, 43, 47, 36, 38 }; // G2, D2, E2, C2, G2, B2, C2, D2
        int[][] chords = {
            {55, 59, 62, 67}, // G
            {50, 54, 57, 62}, // D
            {52, 55, 59, 64}, // Em
            {48, 52, 55, 60}, // C
            {55, 59, 62, 67}, // G
            {54, 59, 62, 66}, // Bm
            {48, 52, 55, 60}, // C
            {50, 54, 57, 62}  // D
        };

        for (int step = 0; step < totalSteps; step++) {
            int bar = step / 8;
            int beatInBar = step % 8;
            int start = step * stepSamples;

            // 1. Melody flute (soft triangle + gentle 2nd harmonic)
            int mNote = melody[step];
            if (mNote > 0) {
                int lenSteps = 1;
                if (step + 1 < totalSteps && melody[step + 1] == 0) lenSteps = 2;
                int noteSamples = (int) (lenSteps * stepSamples * 0.94);
                double freq = midiToFreq(mNote);
                for (int i = 0; i < noteSamples && start + i < totalSamples; i++) {
                    double t = (double) i / SR;
                    double env = Math.min(1.0, i / 420.0) * Math.exp(-t * 2.2)
                               * Math.min(1.0, (noteSamples - i) / 500.0);
                    double vib = 1.0 + 0.003 * Math.sin(2.0 * Math.PI * 5.2 * t);
                    double ph = 2.0 * Math.PI * freq * vib * t;
                    double tri = 2.0 / Math.PI * Math.asin(Math.sin(ph));
                    double sine = Math.sin(ph);
                    out[start + i] += (tri * 0.55 + sine * 0.45) * env * 0.24;
                }
            }

            // 2. Warm acoustic-like lute arpeggio on every eighth note
            int[] ch = chords[bar];
            int arpNote = ch[beatInBar % 4];
            double arpFreq = midiToFreq(arpNote);
            int arpSamples = (int) (stepSamples * 0.90);
            for (int i = 0; i < arpSamples && start + i < totalSamples; i++) {
                double t = (double) i / SR;
                double env = Math.min(1.0, i / 140.0) * Math.exp(-t * 6.5);
                double ph = 2.0 * Math.PI * arpFreq * t;
                double s = Math.sin(ph) * 0.72 + Math.sin(2.0 * ph) * 0.22 + Math.sin(3.0 * ph) * 0.06;
                out[start + i] += s * env * 0.12;
            }

            // 3. Soft pulsing bass on beats 0 and 4 of each bar
            if (beatInBar == 0 || beatInBar == 4) {
                int bassNote = bassRoots[bar] + (beatInBar == 4 ? 7 : 0);
                double bassFreq = midiToFreq(bassNote);
                int bassSamples = stepSamples * 3;
                for (int i = 0; i < bassSamples && start + i < totalSamples; i++) {
                    double t = (double) i / SR;
                    double env = Math.min(1.0, i / 300.0) * Math.exp(-t * 2.8)
                               * Math.min(1.0, (bassSamples - i) / 400.0);
                    double ph = 2.0 * Math.PI * bassFreq * t;
                    double s = Math.sin(ph) * 0.8 + (2.0 / Math.PI * Math.asin(Math.sin(ph))) * 0.2;
                    out[start + i] += s * env * 0.18;
                }
            }
        }
        return out;
    }

    private static double midiToFreq(int midi) {
        return 440.0 * Math.pow(2.0, (midi - 69) / 12.0);
    }

    private static double[] synthSweep(double dur, double f0, double f1, double vol, String wave) {
        int n = (int) (dur * SR);
        double[] out = new double[n];
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = (double) i / n;
            phase += 2.0 * Math.PI * (f0 + (f1 - f0) * t) / SR;
            double env = Math.min(1.0, i / 120.0) * Math.pow(1.0 - t, 1.4);
            double s = "square".equals(wave) ? (Math.sin(phase) >= 0 ? 1.0 : -1.0)
                     : "saw".equals(wave) ? (2.0 * ((phase / (2.0 * Math.PI)) % 1.0) - 1.0)
                     : (2.0 / Math.PI * Math.asin(Math.sin(phase)));
            out[i] = s * env * vol;
        }
        return out;
    }

    private static double[] synthNoiseDecay(double dur, double vol, double cutoffHz) {
        int n = (int) (dur * SR);
        double[] out = new double[n];
        Random r = new Random(12345);
        double lp = 0, alpha = Math.min(1.0, (2.0 * Math.PI * cutoffHz) / SR);
        for (int i = 0; i < n; i++) {
            lp += alpha * ((r.nextDouble() * 2.0 - 1.0) - lp);
            out[i] = lp * Math.pow(1.0 - (double) i / n, 1.8) * vol;
        }
        return out;
    }

    private static double[] synthParryChime() {
        int n = (int) (0.34 * SR);
        double[] out = new double[n];
        double[] freqs = {1046.5, 1568.0, 2637.0, 3520.0};
        double[] amps  = {0.36, 0.26, 0.18, 0.10};
        double[] decs  = {2.2, 3.0, 4.5, 6.0};
        for (int i = 0; i < n; i++) {
            double t = (double) i / SR;
            double s = 0;
            for (int k = 0; k < freqs.length; k++)
                s += Math.sin(2.0 * Math.PI * freqs[k] * t) * amps[k] * Math.exp(-t * decs[k] * 4.0);
            if (i < 160) s += (Math.sin(2.0 * Math.PI * 4200 * t) * 0.25) * (1.0 - i / 160.0);
            out[i] = s * Math.min(1.0, i / 40.0);
        }
        return out;
    }

    private static double[] synthCrystalShatter() {
        int n = (int) (0.28 * SR);
        double[] out = synthNoiseDecay(0.28, 0.22, 5000);
        double[] notes = {1760, 2349, 2793, 3520};
        for (int k = 0; k < notes.length; k++) {
            int start = (int) (k * 0.025 * SR);
            for (int i = start; i < n; i++) {
                double t = (double) (i - start) / SR;
                out[i] += Math.sin(2.0 * Math.PI * notes[k] * t) * 0.16 * Math.exp(-t * 18.0);
            }
        }
        return out;
    }

    private static double[] synthTwoTone(double dur, double f1, double f2, double vol) {
        int n = (int) (dur * SR), half = n / 3;
        double[] out = new double[n];
        for (int i = 0; i < n; i++) {
            double t = (double) i / SR;
            double freq = i < half ? f1 : f2;
            double env = Math.exp(-((i < half ? i : i - half) / (double) SR) * 10.0);
            out[i] = (Math.sin(2.0 * Math.PI * freq * t) * 0.7 + Math.sin(4.0 * Math.PI * freq * t) * 0.3) * env * vol;
        }
        return out;
    }

    private static double[] synthArpeggio(double[] freqs, double stepDur, double vol) {
        int stepN = (int) (stepDur * SR), tailN = (int) (0.28 * SR);
        int total = stepN * freqs.length + tailN;
        double[] out = new double[total];
        for (int k = 0; k < freqs.length; k++) {
            int start = k * stepN;
            int len = (k == freqs.length - 1) ? stepN + tailN : stepN + 1200;
            for (int i = 0; i < len && start + i < total; i++) {
                double t = (double) i / SR;
                double env = Math.min(1.0, i / 80.0) * Math.exp(-t * (k == freqs.length - 1 ? 6.0 : 12.0));
                out[start + i] += (2.0 / Math.PI * Math.asin(Math.sin(2.0 * Math.PI * freqs[k] * t))) * env * vol;
            }
        }
        return out;
    }

    private static double[] mix(double[] a, double[] b) {
        int n = Math.max(a.length, b.length);
        double[] out = new double[n];
        for (int i = 0; i < n; i++) out[i] = (i < a.length ? a[i] : 0) + (i < b.length ? b[i] : 0);
        return out;
    }

    private static void writeWav(String name, double[] samples) throws Exception {
        File f = new File(SFX_DIR, name);
        int dataLen = samples.length * 2;
        try (DataOutputStream dos = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(f)))) {
            dos.writeBytes("RIFF"); writeIntLE(dos, 36 + dataLen);
            dos.writeBytes("WAVEfmt "); writeIntLE(dos, 16);
            writeShortLE(dos, 1); writeShortLE(dos, 1);
            writeIntLE(dos, SR); writeIntLE(dos, SR * 2);
            writeShortLE(dos, 2); writeShortLE(dos, 16);
            dos.writeBytes("data"); writeIntLE(dos, dataLen);
            for (double s : samples) {
                writeShortLE(dos, (short) (Math.max(-1.0, Math.min(1.0, s)) * 32767.0));
            }
        }
    }

    private static void writeIntLE(DataOutputStream dos, int v) throws IOException {
        dos.write(v & 0xFF); dos.write((v >> 8) & 0xFF); dos.write((v >> 16) & 0xFF); dos.write((v >> 24) & 0xFF);
    }

    private static void writeShortLE(DataOutputStream dos, int v) throws IOException {
        dos.write(v & 0xFF); dos.write((v >> 8) & 0xFF);
    }
}

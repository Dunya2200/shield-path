import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;

/**
 * Generates cohesive 1:1 pixel-art assets for Location 3 ("Бирюзовые водопады") and v1.2.0:
 *  - tiles_falls.png (128x64, exact same 8x4 tile-slot layout as tiles_forest & tiles_quarry!)
 *  - bg_falls_sky.png, bg_falls_mountains.png, bg_falls_far.png (480x270 sunlit waterfall parallax)
 *  - ui_buttons.png (154x44 = 7 cols x 2 rows of 22x22: Left, Right, Up, Down, Shield, Jump, Dash!)
 *  - moving_platform.png (48x10 ancient aqueduct sliding platform)
 *  - geyser_base.png (18x10 carved turquoise water spout)
 *  - dash.wav, geyser.wav, bgm_falls.wav
 */
public class FallsAssetGenerator {
    private static final File SPRITES_DIR = new File("assets/sprites");
    private static final File SFX_DIR = new File("assets/sfx");
    private static final int SR = 44100;

    private static final Color OUTLINE     = c(0x1E1A2B);

    // Cool sunlit mossy slate-jade earth (warm-balanced sunlit adventure, zero gloomy dark!)
    private static final Color F_EARTH     = c(0x3D5E63);
    private static final Color F_EARTH_LO  = c(0x345157);
    private static final Color F_EARTH_HI  = c(0x4B7075);
    private static final Color F_EARTH_DK  = c(0x284047);
    private static final Color F_EARTH_DP  = c(0x1D2E36);

    // Sunlit turquoise-emerald moss turf cap
    private static final Color MOSS_HI     = c(0x7CF0C2);
    private static final Color MOSS_LIGHT  = c(0x4AD4A2);
    private static final Color MOSS_MID    = c(0x2EA682);
    private static final Color MOSS_DARK   = c(0x1D705C);

    // Sunlit pale-aqua aqueduct stone bricks ('S')
    private static final Color FSTONE_HI   = c(0xCFE8E5);
    private static final Color FSTONE_MID  = c(0x9BBFBF);
    private static final Color FSTONE_DARK = c(0x6B8F94);
    private static final Color FSTONE_DEEP = c(0x46636B);

    // Cedar bridge timber & iron
    private static final Color WOOD_HI     = c(0xD9A46C);
    private static final Color WOOD_MID    = c(0xA66E41);
    private static final Color WOOD_DARK   = c(0x6E4528);

    private static final Color IRON_HI     = c(0xD8E0EB);
    private static final Color IRON_MID    = c(0x8B96A8);
    private static final Color IRON_DARK   = c(0x4C5466);

    private static final Color AQUA_BRIGHT = c(0xA8FAFF);
    private static final Color AQUA_MID    = c(0x38C6E8);
    private static final Color GOLD_BRIGHT = c(0xFFF07C);
    private static final Color GOLD_MID    = c(0xE8AD30);

    private static Color c(int rgb) {
        return new Color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, 255);
    }

    private static Color ca(int rgb, int a) {
        return new Color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, a);
    }

    public static void main(String[] args) throws Exception {
        SPRITES_DIR.mkdirs();
        SFX_DIR.mkdirs();

        generateFallsTileset();
        generateFallsParallax();
        generatePixelTouchButtons7();
        generateMovingPlatformAndGeyser();
        generateFallsAudio();

        System.out.println("All Location 3 Turquoise Falls sprites, 7-button UI sheet, and audio generated cleanly!");
    }

    // -------------------------------------------------------------------------
    // 1. FALLS 16x16 TILESET (128x64 = 8x4, exact slot parity!)
    // -------------------------------------------------------------------------
    private static void generateFallsTileset() throws Exception {
        BufferedImage img = new BufferedImage(128, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        // Row 0
        drawFallsEarth(g, 0, 0, 0);
        drawFallsEarth(g, 16, 0, 1);
        drawFallsEarth(g, 32, 0, 2);
        drawTurquoiseMossCap(g, 48, 0);
        drawFallsUnderside(g, 64, 0);
        drawCedarPlatform(g, 80, 0);
        drawAqueductStone(g, 96, 0, false);
        drawAqueductCap(g, 112, 0);

        // Row 1
        drawAqueductStone(g, 0, 16, true);
        drawAqueductUnderside(g, 16, 16);
        drawWaterfallFern(g, 32, 16);      // 'B'
        drawFallsSignpost(g, 48, 16);      // '!'
        drawFallsDoor(g, 64, 16, true);    // Door TOP
        drawFallsDoor(g, 80, 16, false);   // Door MID/BOT
        drawDoorOpenFrame(g, 96, 16);
        drawFallsEarth(g, 112, 16, 3);     // [1][7] 4th organic earth variant

        // Row 2
        drawSpikes(g, 0, 32, 0);
        drawSpikes(g, 16, 32, 1);
        drawSpikes(g, 32, 32, 2);
        drawSpikes(g, 48, 32, 3);
        drawWoodSupportPost(g, 64, 32);    // '|'
        drawBgAqueductPillar(g, 80, 32);   // 'H'
        drawBgAqueductWall(g, 96, 32);     // 'w'
        drawAquaLantern(g, 112, 32);       // 'L'

        // Row 3
        drawWaterLilies(g, 0, 48);         // 'F'
        drawFallsUnderside(g, 16, 48);
        drawMossTuftsAuto(g, 32, 48);      // [3][2]
        drawStoneArchCorner(g, 48, 48, true);
        drawStoneArchCorner(g, 64, 48, false);
        drawSpikeBedCap(g, 80, 48);        // [3][5]
        drawFallsEarth(g, 96, 48, 0);
        drawFallsEarth(g, 112, 48, 2);

        g.dispose();
        ImageIO.write(img, "png", new File(SPRITES_DIR, "tiles_falls.png"));
    }

    private static void drawFallsEarth(Graphics2D g, int ox, int oy, int variant) {
        g.setColor(F_EARTH);
        g.fillRect(ox, oy, 16, 16);

        if (variant == 0) {
            g.setColor(F_EARTH_LO);
            g.fillRect(ox + 2, oy + 5, 5, 3);
            g.fillRect(ox + 10, oy + 11, 4, 2);
            g.setColor(F_EARTH_HI);
            g.fillRect(ox + 9, oy + 3, 4, 2);
        } else if (variant == 1) {
            g.setColor(F_EARTH_LO);
            g.fillRect(ox + 7, oy + 3, 5, 2);
            g.fillRect(ox + 1, oy + 11, 4, 3);
            g.setColor(F_EARTH_HI);
            g.fillRect(ox + 2, oy + 4, 3, 2);
            g.setColor(F_EARTH_DK);
            g.fillRect(ox + 10, oy + 9, 3, 2);
            g.setColor(FSTONE_MID);
            g.fillRect(ox + 10, oy + 9, 2, 1);
        } else if (variant == 2) {
            g.setColor(F_EARTH_LO);
            g.fillRect(ox + 1, oy + 2, 4, 2);
            g.fillRect(ox + 8, oy + 8, 5, 3);
            g.setColor(F_EARTH_HI);
            g.fillRect(ox + 5, oy + 13, 4, 2);
        } else {
            g.setColor(F_EARTH_LO);
            g.fillRect(ox + 4, oy + 9, 5, 3);
            g.fillRect(ox + 11, oy + 2, 4, 2);
            g.setColor(F_EARTH_HI);
            g.fillRect(ox + 1, oy + 7, 3, 2);
            g.setColor(F_EARTH_DK);
            g.fillRect(ox + 12, oy + 12, 2, 1);
        }
    }

    private static void drawTurquoiseMossCap(Graphics2D g, int ox, int oy) {
        g.setColor(OUTLINE);
        g.fillRect(ox, oy, 16, 1);
        g.setColor(MOSS_HI);
        g.fillRect(ox, oy + 1, 16, 1);
        g.setColor(MOSS_LIGHT);
        g.fillRect(ox, oy + 2, 16, 2);
        g.setColor(MOSS_MID);
        g.fillRect(ox, oy + 4, 16, 1);

        int[] tufts = {2, 3, 1, 2, 3, 2, 1, 2, 3, 2, 1, 3, 2, 1, 2, 2};
        for (int x = 0; x < 16; x++) {
            int len = tufts[x];
            g.setColor(MOSS_MID);
            g.fillRect(ox + x, oy + 5, 1, Math.max(1, len - 1));
            g.setColor(MOSS_DARK);
            g.fillRect(ox + x, oy + 4 + len, 1, 1);
            g.setColor(F_EARTH_DP);
            g.fillRect(ox + x, oy + 5 + len, 1, 1);
        }
        g.setColor(AQUA_BRIGHT);
        g.fillRect(ox + 3, oy + 1, 2, 1);
        g.fillRect(ox + 10, oy + 1, 3, 1);
    }

    private static void drawFallsUnderside(Graphics2D g, int ox, int oy) {
        g.setColor(F_EARTH_DK);
        g.fillRect(ox, oy + 12, 16, 2);
        g.setColor(F_EARTH_DP);
        g.fillRect(ox, oy + 14, 16, 1);
        int[] teeth = {1, 0, 1, 1, 0, 1, 0, 1, 1, 0, 1, 1, 0, 1, 0, 1};
        for (int x = 0; x < 16; x++) {
            if (teeth[x] == 1) {
                g.setColor(F_EARTH_DP);
                g.fillRect(ox + x, oy + 13, 1, 1);
            }
        }
        g.setColor(OUTLINE);
        g.fillRect(ox, oy + 15, 16, 1);
    }

    private static void drawAqueductStone(Graphics2D g, int ox, int oy, boolean weathered) {
        g.setColor(FSTONE_DEEP);
        g.fillRect(ox, oy, 16, 16);
        g.setColor(FSTONE_MID);
        g.fillRect(ox, oy + 1, 7, 6);
        g.fillRect(ox + 8, oy + 1, 8, 6);
        g.fillRect(ox, oy + 8, 3, 7);
        g.fillRect(ox + 4, oy + 8, 9, 7);
        g.fillRect(ox + 14, oy + 8, 2, 7);
        g.setColor(FSTONE_HI);
        g.fillRect(ox, oy + 1, 7, 1);
        g.fillRect(ox + 8, oy + 1, 8, 1);
        g.fillRect(ox + 4, oy + 8, 9, 1);
        g.fillRect(ox, oy + 8, 3, 1);
        g.setColor(FSTONE_DARK);
        g.fillRect(ox, oy + 6, 7, 1);
        g.fillRect(ox + 8, oy + 6, 8, 1);
        g.fillRect(ox + 4, oy + 14, 9, 1);
        if (weathered) {
            g.setColor(FSTONE_DEEP);
            g.fillRect(ox + 9, oy + 3, 2, 1);
            g.fillRect(ox + 10, oy + 4, 1, 2);
            g.fillRect(ox + 6, oy + 11, 2, 1);
        }
    }

    private static void drawAqueductCap(Graphics2D g, int ox, int oy) {
        g.setColor(OUTLINE);
        g.fillRect(ox, oy, 16, 1);
        g.setColor(MOSS_LIGHT);
        g.fillRect(ox + 1, oy + 1, 5, 2);
        g.fillRect(ox + 9, oy + 1, 6, 2);
        g.setColor(MOSS_MID);
        g.fillRect(ox + 2, oy + 3, 3, 1);
        g.fillRect(ox + 10, oy + 3, 4, 1);
    }

    private static void drawAqueductUnderside(Graphics2D g, int ox, int oy) {
        g.setColor(FSTONE_DEEP);
        g.fillRect(ox, oy + 13, 16, 2);
        g.setColor(OUTLINE);
        g.fillRect(ox, oy + 15, 16, 1);
    }

    private static void drawCedarPlatform(Graphics2D g, int ox, int oy) {
        g.setColor(OUTLINE);
        g.fillRect(ox, oy, 16, 8);
        g.setColor(WOOD_HI);
        g.fillRect(ox, oy + 1, 16, 2);
        g.setColor(WOOD_MID);
        g.fillRect(ox, oy + 3, 16, 2);
        g.setColor(WOOD_DARK);
        g.fillRect(ox, oy + 5, 16, 2);
        g.setColor(OUTLINE);
        g.fillRect(ox + 7, oy + 1, 1, 6);
        g.setColor(AQUA_BRIGHT);
        g.fillRect(ox + 2, oy + 2, 1, 1);
        g.fillRect(ox + 13, oy + 2, 1, 1);
        g.setColor(new Color(30, 26, 43, 150));
        g.fillRect(ox, oy + 8, 16, 1);
    }

    private static void drawWaterfallFern(Graphics2D g, int ox, int oy) {
        g.setColor(OUTLINE);
        g.fillRect(ox + 2, oy + 7, 12, 9);
        g.fillRect(ox + 1, oy + 9, 14, 7);
        g.fillRect(ox + 4, oy + 5, 8, 4);
        g.setColor(MOSS_DARK);
        g.fillRect(ox + 2, oy + 10, 12, 5);
        g.setColor(MOSS_MID);
        g.fillRect(ox + 2, oy + 8, 12, 5);
        g.fillRect(ox + 5, oy + 6, 6, 4);
        g.setColor(MOSS_LIGHT);
        g.fillRect(ox + 5, oy + 6, 5, 2);
        g.fillRect(ox + 3, oy + 8, 4, 2);
        g.setColor(AQUA_BRIGHT);
        g.fillRect(ox + 4, oy + 11, 2, 2);
        g.fillRect(ox + 11, oy + 10, 2, 2);
        g.setColor(GOLD_BRIGHT);
        g.fillRect(ox + 8, oy + 8, 2, 2);
    }

    private static void drawFallsSignpost(Graphics2D g, int ox, int oy) {
        g.setColor(OUTLINE);
        g.fillRect(ox + 6, oy + 9, 4, 7);
        g.fillRect(ox + 1, oy + 2, 14, 8);
        g.setColor(WOOD_DARK);
        g.fillRect(ox + 7, oy + 10, 2, 6);
        g.setColor(WOOD_MID);
        g.fillRect(ox + 2, oy + 3, 12, 6);
        g.setColor(WOOD_HI);
        g.fillRect(ox + 2, oy + 3, 12, 2);
        g.setColor(AQUA_BRIGHT);
        g.fillRect(ox + 4, oy + 5, 8, 1);
        g.setColor(WOOD_DARK);
        g.fillRect(ox + 4, oy + 7, 6, 1);
    }

    private static void drawFallsDoor(Graphics2D g, int ox, int oy, boolean isTop) {
        g.setColor(OUTLINE);
        g.fillRect(ox + 2, oy, 12, 16);
        g.setColor(FSTONE_DEEP);
        g.fillRect(ox + 3, oy, 10, 16);
        g.setColor(FSTONE_DARK);
        g.fillRect(ox + 4, oy, 8, 16);
        g.setColor(FSTONE_MID);
        g.fillRect(ox + 5, oy, 2, 16);
        g.fillRect(ox + 9, oy, 2, 16);

        int strapY = isTop ? oy + 3 : oy + 10;
        g.setColor(OUTLINE);
        g.fillRect(ox + 2, strapY - 1, 12, 4);
        g.setColor(IRON_DARK);
        g.fillRect(ox + 3, strapY, 10, 2);
        g.setColor(AQUA_MID);
        g.fillRect(ox + 4, strapY, 8, 1);

        if (isTop) {
            g.setColor(OUTLINE);
            g.fillRect(ox + 6, oy + 11, 4, 5);
            g.setColor(AQUA_MID);
            g.fillRect(ox + 7, oy + 12, 2, 3);
            g.setColor(AQUA_BRIGHT);
            g.fillRect(ox + 7, oy + 12, 1, 2);
        }
    }

    private static void drawDoorOpenFrame(Graphics2D g, int ox, int oy) {
        g.setColor(OUTLINE);
        g.fillRect(ox + 1, oy, 3, 16);
        g.fillRect(ox + 12, oy, 3, 16);
        g.setColor(FSTONE_DARK);
        g.fillRect(ox + 2, oy, 1, 16);
        g.fillRect(ox + 13, oy, 1, 16);
    }

    private static void drawWoodSupportPost(Graphics2D g, int ox, int oy) {
        Color e = new Color(46, 70, 76, 205);
        Color d = new Color(76, 104, 110, 215);
        Color m = new Color(108, 140, 144, 215);
        g.setColor(e); g.fillRect(ox + 5, oy, 6, 16);
        g.setColor(d); g.fillRect(ox + 6, oy, 4, 16);
        g.setColor(m); g.fillRect(ox + 7, oy, 2, 16);
    }

    private static void drawBgAqueductPillar(Graphics2D g, int ox, int oy) {
        g.setColor(new Color(52, 74, 82, 180)); g.fillRect(ox + 4, oy, 8, 16);
        g.setColor(new Color(98, 134, 138, 185)); g.fillRect(ox + 5, oy, 6, 16);
        g.setColor(new Color(132, 168, 170, 185)); g.fillRect(ox + 5, oy, 2, 16);
    }

    private static void drawBgAqueductWall(Graphics2D g, int ox, int oy) {
        Color mortar = new Color(48, 66, 74, 205);
        Color brickA = new Color(78, 108, 114, 195);
        Color brickB = new Color(86, 118, 124, 195);
        Color brickHi = new Color(104, 138, 144, 195);
        g.setColor(mortar); g.fillRect(ox, oy, 16, 16);
        g.setColor(brickA); g.fillRect(ox, oy + 1, 7, 6); g.fillRect(ox + 8, oy + 1, 8, 6);
        g.setColor(brickB); g.fillRect(ox, oy + 8, 3, 7); g.fillRect(ox + 4, oy + 8, 9, 7); g.fillRect(ox + 14, oy + 8, 2, 7);
        g.setColor(brickHi); g.fillRect(ox, oy + 1, 7, 1); g.fillRect(ox + 4, oy + 8, 9, 1);
    }

    private static void drawAquaLantern(Graphics2D g, int ox, int oy) {
        g.setColor(new Color(120, 245, 255, 60));
        g.fillOval(ox + 1, oy - 1, 14, 14);
        g.setColor(OUTLINE);
        g.fillRect(ox + 6, oy + 8, 4, 8);
        g.setColor(FSTONE_DARK);
        g.fillRect(ox + 7, oy + 9, 2, 7);
        g.setColor(OUTLINE);
        g.fillRect(ox + 4, oy + 1, 8, 9);
        g.fillRect(ox + 6, oy, 4, 2);
        g.setColor(IRON_DARK);
        g.fillRect(ox + 5, oy + 2, 6, 7);
        g.setColor(AQUA_MID);
        g.fillRect(ox + 6, oy + 3, 4, 5);
        g.setColor(AQUA_BRIGHT);
        g.fillRect(ox + 6, oy + 4, 4, 3);
        g.setColor(Color.WHITE);
        g.fillRect(ox + 7, oy + 4, 2, 2);
    }

    private static void drawWaterLilies(Graphics2D g, int ox, int oy) {
        g.setColor(MOSS_DARK);
        g.fillRect(ox + 2, oy + 12, 2, 4);
        g.fillRect(ox + 7, oy + 11, 2, 5);
        g.fillRect(ox + 12, oy + 12, 2, 4);
        g.setColor(MOSS_HI);
        g.fillRect(ox + 3, oy + 11, 1, 5);
        g.fillRect(ox + 8, oy + 10, 1, 6);
        g.setColor(OUTLINE);
        g.fillRect(ox + 2, oy + 9, 3, 3);
        g.fillRect(ox + 7, oy + 8, 3, 3);
        g.fillRect(ox + 11, oy + 10, 3, 3);
        g.setColor(AQUA_BRIGHT);
        g.fillRect(ox + 3, oy + 10, 1, 1);
        g.setColor(Color.WHITE);
        g.fillRect(ox + 8, oy + 9, 1, 1);
        g.setColor(GOLD_BRIGHT);
        g.fillRect(ox + 12, oy + 11, 1, 1);
    }

    private static void drawMossTuftsAuto(Graphics2D g, int ox, int oy) {
        g.setColor(MOSS_MID);
        g.fillRect(ox + 3, oy + 14, 1, 2);
        g.fillRect(ox + 10, oy + 13, 1, 3);
        g.setColor(MOSS_HI);
        g.fillRect(ox + 4, oy + 13, 1, 3);
        g.fillRect(ox + 11, oy + 14, 1, 2);
    }

    private static void drawStoneArchCorner(Graphics2D g, int ox, int oy, boolean leftCorner) {
        Color edge = new Color(52, 74, 82, 175);
        Color fill = new Color(128, 166, 168, 185);
        if (leftCorner) {
            g.setColor(edge); g.fillRect(ox, oy, 8, 2); g.fillRect(ox, oy + 2, 5, 2); g.fillRect(ox, oy + 4, 3, 3);
            g.setColor(fill); g.fillRect(ox, oy, 6, 2); g.fillRect(ox, oy + 2, 4, 2); g.fillRect(ox, oy + 4, 2, 2);
        } else {
            g.setColor(edge); g.fillRect(ox + 8, oy, 8, 2); g.fillRect(ox + 11, oy + 2, 5, 2); g.fillRect(ox + 13, oy + 4, 3, 3);
            g.setColor(fill); g.fillRect(ox + 10, oy, 6, 2); g.fillRect(ox + 12, oy + 2, 4, 2); g.fillRect(ox + 14, oy + 4, 2, 2);
        }
    }

    private static void drawSpikeBedCap(Graphics2D g, int ox, int oy) {
        g.setColor(OUTLINE); g.fillRect(ox, oy, 16, 1);
        g.setColor(IRON_DARK); g.fillRect(ox, oy + 1, 16, 3);
        g.setColor(IRON_MID); g.fillRect(ox + 1, oy + 1, 6, 1); g.fillRect(ox + 9, oy + 1, 6, 1);
        g.setColor(F_EARTH_DP); g.fillRect(ox, oy + 4, 16, 1);
    }

    private static void drawSpikes(Graphics2D g, int ox, int oy, int dir) {
        if (dir == 0) {
            g.setColor(OUTLINE); g.fillRect(ox, oy + 13, 16, 3);
            g.setColor(IRON_DARK); g.fillRect(ox + 1, oy + 14, 14, 1);
            for (int i = 0; i < 3; i++) {
                int bx = ox + 1 + i * 5;
                drawTriangleSpike(g, new int[]{bx, bx + 2, bx + 4}, new int[]{oy + 13, oy + 5, oy + 13}, true);
            }
        } else if (dir == 1) {
            g.setColor(OUTLINE); g.fillRect(ox, oy, 16, 3);
            g.setColor(IRON_DARK); g.fillRect(ox + 1, oy + 1, 14, 1);
            for (int i = 0; i < 3; i++) {
                int bx = ox + 1 + i * 5;
                drawTriangleSpike(g, new int[]{bx, bx + 2, bx + 4}, new int[]{oy + 2, oy + 10, oy + 2}, true);
            }
        } else if (dir == 2) {
            g.setColor(OUTLINE); g.fillRect(ox + 13, oy, 3, 16);
            for (int i = 0; i < 3; i++) {
                int by = oy + 1 + i * 5;
                drawTriangleSpike(g, new int[]{ox + 13, ox + 5, ox + 13}, new int[]{by, by + 2, by + 4}, false);
            }
        } else {
            g.setColor(OUTLINE); g.fillRect(ox, oy, 3, 16);
            for (int i = 0; i < 3; i++) {
                int by = oy + 1 + i * 5;
                drawTriangleSpike(g, new int[]{ox + 2, ox + 10, ox + 2}, new int[]{by, by + 2, by + 4}, false);
            }
        }
    }

    private static void drawTriangleSpike(Graphics2D g, int[] xs, int[] ys, boolean vertical) {
        g.setColor(OUTLINE); g.fillPolygon(xs, ys, 3); g.drawPolygon(xs, ys, 3);
        g.setColor(IRON_MID);
        g.drawLine(xs[0] + (vertical ? 1 : 0), ys[0], xs[1], ys[1] + (vertical ? (ys[1] < ys[0] ? 1 : -1) : 0));
        g.setColor(IRON_HI);
        g.drawLine(xs[0] + (vertical ? 1 : 0), ys[0], xs[1], ys[1] + (vertical ? (ys[1] < ys[0] ? 2 : -2) : 0));
        g.fillRect(xs[1], ys[1], 1, 1);
    }

    // -------------------------------------------------------------------------
    // 2. SUNLIT TURQUOISE WATERFALLS PARALLAX (480x270)
    // -------------------------------------------------------------------------
    private static void generateFallsParallax() throws Exception {
        // Bright sunlit aqua-cerulean sky
        BufferedImage sky = new BufferedImage(480, 270, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sky.createGraphics();
        Color[] bands = {
            c(0x3E96C9), c(0x4FAAD6), c(0x66BFE0), c(0x82D2E8),
            c(0xA3E2EF), c(0xC4EFF4), c(0xDDF7F7), c(0xEFFCF8)
        };
        int bandH = 270 / bands.length + 1;
        for (int i = 0; i < bands.length; i++) {
            g.setColor(bands[i]);
            g.fillRect(0, i * bandH, 480, bandH);
        }
        g.setColor(new Color(235, 255, 250, 95));
        g.fillOval(350, 20, 58, 58);
        g.setColor(c(0xFFFBE0));
        g.fillOval(361, 31, 36, 36);
        g.setColor(Color.WHITE);
        g.fillOval(367, 37, 24, 24);

        drawPuffyCloud(g, 42, 34, 1.0f);
        drawPuffyCloud(g, 198, 22, 1.2f);
        drawPuffyCloud(g, 118, 76, 0.78f);
        g.dispose();
        ImageIO.write(sky, "png", new File(SPRITES_DIR, "bg_falls_sky.png"));

        // Misty emerald-teal cliffs with gleaming sunlit waterfalls!
        BufferedImage mtn = new BufferedImage(480, 270, BufferedImage.TYPE_INT_ARGB);
        g = mtn.createGraphics();
        drawPeriodicRange(g, c(0x5EA8AC), c(0x80C7C9), 160, 50, 5);
        drawPeriodicRange(g, c(0x458A94), c(0x64AEB5), 188, 38, 14);
        // Sparkling distant pixel waterfalls streaming down the cliffs!
        int[] wfXs = {68, 212, 344, 438};
        int[] wfWs = {14, 18, 12, 16};
        int[] wfYs = {146, 134, 152, 142};
        for (int i = 0; i < wfXs.length; i++) {
            int wx = wfXs[i], ww = wfWs[i], wy = wfYs[i];
            g.setColor(c(0x8EE8F5));
            g.fillRect(wx, wy, ww, 270 - wy);
            g.setColor(c(0xD4FAFF));
            g.fillRect(wx + 2, wy, Math.max(2, ww / 3), 270 - wy);
            g.fillRect(wx + ww - 4, wy + 6, 2, 270 - wy);
            g.setColor(Color.WHITE);
            g.fillRect(wx + 3, wy, 2, 270 - wy);
        }
        g.dispose();
        ImageIO.write(mtn, "png", new File(SPRITES_DIR, "bg_falls_mountains.png"));

        // Distant ancient sunlit stone aqueduct arches + waterfall mist
        BufferedImage far = new BufferedImage(480, 270, BufferedImage.TYPE_INT_ARGB);
        g = far.createGraphics();
        g.setColor(c(0x2F6E78));
        g.fillRect(0, 224, 480, 46);
        g.setColor(c(0x3D848C));
        g.fillRect(0, 198, 480, 28);
        g.setColor(c(0x68B3B5));
        g.fillRect(0, 196, 480, 3);
        // Cutaway aqueduct arches (seamless 480px repeat = 10 arches of 48px!)
        g.setComposite(AlphaComposite.Clear);
        for (int x = 10; x < 480; x += 48) {
            g.fillRect(x, 210, 28, 26);
            g.fillRect(x + 4, 205, 20, 6);
        }
        g.setComposite(AlphaComposite.SrcOver);
        // Soft waterfall spray mist along the base
        g.setColor(new Color(210, 250, 255, 85));
        for (int x = 0; x < 480; x += 32) {
            g.fillOval(x - 6, 232, 44, 24);
        }
        g.dispose();
        ImageIO.write(far, "png", new File(SPRITES_DIR, "bg_falls_far.png"));
    }

    private static void drawPuffyCloud(Graphics2D g, int x, int y, float sc) {
        int[] ox = {0, 12, 26, 40, 16};
        int[] oy = {6, 2, 0, 6, 8};
        int[] rw = {20, 22, 24, 18, 36};
        int[] rh = {12, 14, 16, 12, 10};
        g.setColor(c(0xCBEFF5));
        for (int i = 0; i < ox.length; i++) {
            g.fillOval(x + Math.round(ox[i] * sc), y + Math.round((oy[i] + 3) * sc),
                       Math.round(rw[i] * sc), Math.round(rh[i] * sc));
        }
        g.setColor(c(0xF5FCFD));
        for (int i = 0; i < ox.length; i++) {
            g.fillOval(x + Math.round(ox[i] * sc), y + Math.round(oy[i] * sc),
                       Math.round(rw[i] * sc), Math.round(rh[i] * sc));
        }
    }

    private static void drawPeriodicRange(Graphics2D g, Color body, Color lit, int baseY, int amp, int seed) {
        int[] ys = new int[480];
        for (int x = 0; x < 480; x++) {
            double a = (2.0 * Math.PI * (x + seed * 19)) / 480.0;
            double v = Math.sin(a * 2.0) * 0.48 + Math.sin(a * 5.0 + 0.8) * 0.32 + Math.cos(a * 3.0) * 0.20;
            int y = baseY - (int) (Math.abs(v) * amp);
            ys[x] = (y / 2) * 2;
        }
        for (int x = 0; x < 480; x++) {
            g.setColor(body);
            g.fillRect(x, ys[x], 1, 270 - ys[x]);
            g.setColor(lit);
            g.fillRect(x, ys[x], 1, 3);
        }
    }

    // -------------------------------------------------------------------------
    // 3. 7-BUTTON PIXEL-ART TOUCH SHEET (154x44 = 7 cols x 2 rows of 22x22)
    //    Cols: 0=LEFT, 1=RIGHT, 2=UP, 3=DOWN, 4=SHIELD, 5=JUMP, 6=DASH (cyan!)
    // -------------------------------------------------------------------------
    private static void generatePixelTouchButtons7() throws Exception {
        final int S = 22;
        final int COLS = 7;
        BufferedImage img = new BufferedImage(S * COLS, S * 2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        Color outline = new Color(24, 20, 34, 240);
        Color[] body  = { ca(0x3B465E, 215), ca(0x3B465E, 215), ca(0x3B465E, 210), ca(0x3B465E, 210), ca(0x9C6B21, 225), ca(0x2F7A47, 225), ca(0x217D99, 225) };
        Color[] hi    = { ca(0x6D7E9E, 235), ca(0x6D7E9E, 235), ca(0x6D7E9E, 235), ca(0x6D7E9E, 235), ca(0xF5CE5B, 245), ca(0x73D47E, 245), ca(0x7CEEFF, 245) };
        Color[] lo    = { ca(0x232A3B, 235), ca(0x232A3B, 235), ca(0x232A3B, 235), ca(0x232A3B, 235), ca(0x5E3D12, 240), ca(0x1D4D2D, 240), ca(0x124B61, 240) };
        Color[] bodyP = { ca(0x5B6E94, 245), ca(0x5B6E94, 245), ca(0x5B6E94, 245), ca(0x5B6E94, 245), ca(0xD99E2B, 250), ca(0x47AD62, 250), ca(0x38B4D6, 250) };

        for (int row = 0; row < 2; row++) {
            boolean pressed = (row == 1);
            for (int col = 0; col < COLS; col++) {
                int ox = col * S;
                int oy = row * S;
                int shift = pressed ? 1 : 0;

                if (!pressed) {
                    g.setColor(new Color(14, 12, 22, 165));
                    drawPixelRoundedBox(g, ox + 1, oy + 2, 20, 19);
                }
                g.setColor(outline);
                drawPixelRoundedBox(g, ox + 1, oy + 1 + shift, 20, 19);

                g.setColor(pressed ? bodyP[col] : body[col]);
                g.fillRect(ox + 2, oy + 2 + shift, 18, 17);

                g.setColor(pressed ? lo[col] : hi[col]);
                g.fillRect(ox + 3, oy + 2 + shift, 16, 1);
                g.fillRect(ox + 2, oy + 3 + shift, 1, 15);

                g.setColor(pressed ? hi[col] : lo[col]);
                g.fillRect(ox + 3, oy + 18 + shift, 16, 1);
                g.fillRect(ox + 19, oy + 3 + shift, 1, 15);

                g.setColor(outline);
                g.fillRect(ox + 2, oy + 2 + shift, 1, 1);
                g.fillRect(ox + 19, oy + 2 + shift, 1, 1);
                g.fillRect(ox + 2, oy + 18 + shift, 1, 1);
                g.fillRect(ox + 19, oy + 18 + shift, 1, 1);

                drawChunkyPixelIcon(g, col, ox + 11, oy + 10 + shift, pressed);
            }
        }
        g.dispose();
        ImageIO.write(img, "png", new File(SPRITES_DIR, "ui_buttons.png"));
    }

    private static void drawPixelRoundedBox(Graphics2D g, int x, int y, int w, int h) {
        g.fillRect(x + 2, y, w - 4, h);
        g.fillRect(x + 1, y + 1, w - 2, h - 2);
        g.fillRect(x, y + 2, w, h - 4);
    }

    private static void drawChunkyPixelIcon(Graphics2D g, int col, int cx, int cy, boolean pressed) {
        Color sh = new Color(24, 20, 34, 220);
        Color fg = pressed ? Color.WHITE : ca(0xF5F2E6, 255);

        if (col == 0) { // LEFT
            g.setColor(sh);
            for (int i = 0; i < 5; i++) g.fillRect(cx - 4 + i, cy - i + 1, 1, i * 2 + 1);
            g.fillRect(cx + 1, cy - 1, 3, 4);
            g.setColor(fg);
            for (int i = 0; i < 5; i++) g.fillRect(cx - 4 + i, cy - i, 1, i * 2 + 1);
            g.fillRect(cx + 1, cy - 2, 3, 4);
        } else if (col == 1) { // RIGHT
            g.setColor(sh);
            for (int i = 0; i < 5; i++) g.fillRect(cx + 3 - i, cy - i + 1, 1, i * 2 + 1);
            g.fillRect(cx - 4, cy - 1, 3, 4);
            g.setColor(fg);
            for (int i = 0; i < 5; i++) g.fillRect(cx + 3 - i, cy - i, 1, i * 2 + 1);
            g.fillRect(cx - 4, cy - 2, 3, 4);
        } else if (col == 2) { // UP
            g.setColor(sh);
            for (int i = 0; i < 5; i++) g.fillRect(cx - i, cy - 3 + i + 1, i * 2 + 1, 1);
            g.fillRect(cx - 1, cy + 2, 3, 3);
            g.setColor(fg);
            for (int i = 0; i < 5; i++) g.fillRect(cx - i, cy - 3 + i, i * 2 + 1, 1);
            g.fillRect(cx - 1, cy + 1, 3, 3);
        } else if (col == 3) { // DOWN
            g.setColor(sh);
            g.fillRect(cx - 1, cy - 3, 3, 4);
            for (int i = 0; i < 5; i++) g.fillRect(cx - i, cy + 5 - i, i * 2 + 1, 1);
            g.setColor(fg);
            g.fillRect(cx - 1, cy - 4, 3, 4);
            for (int i = 0; i < 5; i++) g.fillRect(cx - i, cy + 4 - i, i * 2 + 1, 1);
        } else if (col == 4) { // SHIELD
            int sx = cx - 5, sy = cy - 5;
            g.setColor(sh);
            g.fillRect(sx, sy, 10, 7); g.fillRect(sx + 1, sy + 7, 8, 2); g.fillRect(sx + 2, sy + 9, 6, 2); g.fillRect(sx + 4, sy + 11, 2, 1);
            g.setColor(ca(0xFFF07C, 255));
            g.fillRect(sx + 1, sy + 1, 8, 6); g.fillRect(sx + 2, sy + 7, 6, 2); g.fillRect(sx + 3, sy + 9, 4, 1);
            g.setColor(ca(0x3D6CB9, 255));
            g.fillRect(sx + 2, sy + 2, 6, 5); g.fillRect(sx + 3, sy + 7, 4, 2);
            g.setColor(ca(0xFFF07C, 255));
            g.fillRect(sx + 4, sy + 2, 2, 7); g.fillRect(sx + 2, sy + 4, 6, 2);
        } else if (col == 5) { // JUMP (double UP chevron)
            for (int k = 0; k < 2; k++) {
                int by = cy - 4 + k * 5;
                for (int i = 0; i < 4; i++) {
                    g.setColor(sh);
                    g.fillRect(cx - i - 1, by + i + 1, 2, 2); g.fillRect(cx + i, by + i + 1, 2, 2);
                    g.setColor(fg);
                    g.fillRect(cx - i - 1, by + i, 2, 2); g.fillRect(cx + i, by + i, 2, 2);
                }
            }
        } else if (col == 6) { // DASH (double RIGHT speed chevrons!)
            for (int k = 0; k < 2; k++) {
                int bx = cx - 4 + k * 5;
                g.setColor(sh);
                for (int i = 0; i < 4; i++) {
                    g.fillRect(bx + i, cy - 3 + i + 1, 2, 2);
                    g.fillRect(bx + i, cy + 3 - i + 1, 2, 2);
                }
                g.setColor(fg);
                for (int i = 0; i < 4; i++) {
                    g.fillRect(bx + i, cy - 3 + i, 2, 2);
                    g.fillRect(bx + i, cy + 3 - i, 2, 2);
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // 4. MOVING AQUEDUCT PLATFORM (48x10) & WATER GEYSER BASE (18x10)
    // -------------------------------------------------------------------------
    private static void generateMovingPlatformAndGeyser() throws Exception {
        BufferedImage mp = new BufferedImage(48, 10, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = mp.createGraphics();
        g.setColor(OUTLINE);
        g.fillRect(0, 0, 48, 10);
        g.setColor(FSTONE_HI);
        g.fillRect(1, 1, 46, 2);
        g.setColor(FSTONE_MID);
        g.fillRect(1, 3, 46, 4);
        g.setColor(FSTONE_DARK);
        g.fillRect(1, 7, 46, 2);
        // Brass end caps + glowing turquoise rune center
        g.setColor(GOLD_MID);
        g.fillRect(2, 2, 4, 6);
        g.fillRect(42, 2, 4, 6);
        g.setColor(GOLD_BRIGHT);
        g.fillRect(2, 2, 4, 2);
        g.fillRect(42, 2, 4, 2);
        g.setColor(OUTLINE);
        g.fillRect(20, 2, 8, 6);
        g.setColor(AQUA_MID);
        g.fillRect(21, 3, 6, 4);
        g.setColor(AQUA_BRIGHT);
        g.fillRect(22, 3, 4, 2);
        g.dispose();
        ImageIO.write(mp, "png", new File(SPRITES_DIR, "moving_platform.png"));

        BufferedImage gy = new BufferedImage(18, 10, BufferedImage.TYPE_INT_ARGB);
        g = gy.createGraphics();
        g.setColor(OUTLINE);
        g.fillRect(1, 2, 16, 8);
        g.fillRect(3, 0, 12, 10);
        g.setColor(FSTONE_DARK);
        g.fillRect(2, 3, 14, 6);
        g.setColor(FSTONE_MID);
        g.fillRect(4, 1, 10, 8);
        g.setColor(FSTONE_HI);
        g.fillRect(4, 1, 10, 2);
        g.setColor(AQUA_MID);
        g.fillRect(5, 1, 8, 3);
        g.setColor(AQUA_BRIGHT);
        g.fillRect(6, 0, 6, 2);
        g.dispose();
        ImageIO.write(gy, "png", new File(SPRITES_DIR, "geyser_base.png"));
    }

    // -------------------------------------------------------------------------
    // 5. WATERFALL SFX + SPARKLING 16-BIT WATER TEMPLE THEME (bgm_falls.wav)
    // -------------------------------------------------------------------------
    private static void generateFallsAudio() throws Exception {
        writeWav("dash.wav", mix(
            synthSweep(0.16, 680, 240, 0.34, "triangle"),
            synthNoiseDecay(0.14, 0.28, 3200)
        ));
        writeWav("geyser.wav", mix(
            synthSweep(0.22, 280, 740, 0.26, "sine"),
            synthNoiseDecay(0.20, 0.20, 2400)
        ));
        writeWav("bgm_falls.wav", synthFallsBgm());
    }

    private static double[] synthFallsBgm() {
        double bpm = 114.0;
        double stepSec = 60.0 / bpm / 2.0;
        int totalSteps = 64;
        int stepSamples = (int) Math.round(stepSec * SR);
        int totalSamples = totalSteps * stepSamples;
        double[] out = new double[totalSamples];

        // Sparkling water-temple theme in F Major / D Minor (F G A Bb C D E)
        int[] melody = {
            // Bar 1 (F)             Bar 2 (C)
            69, 0, 72, 74,   77, 0, 76, 72,    74, 0, 72, 69,   67, 0, 64, 0,
            // Bar 3 (Dm)            Bar 4 (Bb -> C)
            62, 0, 65, 69,   72, 0, 69, 65,    70, 0, 69, 67,   67, 0, 0,  0,
            // Bar 5 (F)             Bar 6 (Am)
            77, 0, 79, 81,   79, 0, 77, 74,    76, 0, 72, 69,   72, 0, 69, 0,
            // Bar 7 (Bb)            Bar 8 (C -> F)
            70, 0, 74, 77,   76, 74, 72, 70,   69, 0, 67, 65,   65, 0, 0,  0
        };

        int[] bassRoots = { 41, 36, 38, 46, 41, 45, 46, 36 }; // F2, C2, D2, Bb2, F2, A2, Bb2, C2
        int[][] chords = {
            {53, 57, 60, 65}, // F
            {48, 52, 55, 60}, // C
            {50, 53, 57, 62}, // Dm
            {58, 62, 65, 70}, // Bb
            {53, 57, 60, 65}, // F
            {57, 60, 64, 69}, // Am
            {58, 62, 65, 70}, // Bb
            {48, 52, 55, 60}  // C
        };

        for (int step = 0; step < totalSteps; step++) {
            int bar = step / 8;
            int beat = step % 8;
            int start = step * stepSamples;

            // 1. Airy crystal flute melody
            int mNote = melody[step];
            if (mNote > 0) {
                int len = (step + 1 < totalSteps && melody[step + 1] == 0) ? 2 : 1;
                int nSamp = (int) (len * stepSamples * 0.94);
                double freq = midiToFreq(mNote);
                for (int i = 0; i < nSamp && start + i < totalSamples; i++) {
                    double t = (double) i / SR;
                    double env = Math.min(1.0, i / 400.0) * Math.exp(-t * 2.1)
                               * Math.min(1.0, (nSamp - i) / 480.0);
                    double vib = 1.0 + 0.003 * Math.sin(2.0 * Math.PI * 5.0 * t);
                    double ph = 2.0 * Math.PI * freq * vib * t;
                    out[start + i] += (Math.sin(ph) * 0.68 + Math.sin(2 * ph) * 0.22 + Math.sin(3 * ph) * 0.10) * env * 0.22;
                }
            }

            // 2. Sparkling harp arpeggio (cascading water feel!)
            int[] ch = chords[bar];
            int arpNote = ch[(beat < 4) ? beat : (7 - beat)] + (beat >= 4 ? 12 : 0);
            double arpFreq = midiToFreq(arpNote);
            int arpLen = (int) (stepSamples * 1.35);
            for (int i = 0; i < arpLen && start + i < totalSamples; i++) {
                double t = (double) i / SR;
                double env = Math.min(1.0, i / 90.0) * Math.exp(-t * 5.8);
                double ph = 2.0 * Math.PI * arpFreq * t;
                out[start + i] += (Math.sin(ph) * 0.78 + Math.sin(2 * ph) * 0.22) * env * 0.11;
            }

            // 3. Soft warm bass on beats 0 and 4
            if (beat == 0 || beat == 4) {
                int bNote = bassRoots[bar] + (beat == 4 ? 7 : 0);
                double bFreq = midiToFreq(bNote);
                int bLen = stepSamples * 3;
                for (int i = 0; i < bLen && start + i < totalSamples; i++) {
                    double t = (double) i / SR;
                    double env = Math.min(1.0, i / 300.0) * Math.exp(-t * 2.6)
                               * Math.min(1.0, (bLen - i) / 400.0);
                    double ph = 2.0 * Math.PI * bFreq * t;
                    out[start + i] += Math.sin(ph) * env * 0.17;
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
            double env = Math.min(1.0, i / 90.0) * Math.pow(1.0 - t, 1.35);
            double s = "sine".equals(wave) ? Math.sin(phase)
                     : (2.0 / Math.PI * Math.asin(Math.sin(phase)));
            out[i] = s * env * vol;
        }
        return out;
    }

    private static double[] synthNoiseDecay(double dur, double vol, double cutoffHz) {
        int n = (int) (dur * SR);
        double[] out = new double[n];
        Random r = new Random(9911);
        double lp = 0, alpha = Math.min(1.0, (2.0 * Math.PI * cutoffHz) / SR);
        for (int i = 0; i < n; i++) {
            lp += alpha * ((r.nextDouble() * 2.0 - 1.0) - lp);
            out[i] = lp * Math.pow(1.0 - (double) i / n, 1.7) * vol;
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

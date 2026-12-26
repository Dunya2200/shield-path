import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;

/**
 * Generates cohesive 1:1 pixel-art assets for Location 2 ("Рыжая каменоломня") and v1.1.0:
 *  - tiles_quarry.png (128x64, exact same 8x4 tile-slot layout as tiles_forest.png!)
 *  - bg_quarry_sky.png, bg_quarry_mountains.png, bg_quarry_far.png (480x270 sunlit canyon parallax)
 *  - ui_buttons.png (132x44 = 6 cols x 2 rows of 22x22: Left, Right, Up, Down, Shield, Jump)
 *  - shield_pogo.png (20x8 underfoot pixel shield for Shield Bounce / Pogo)
 *  - boulder.png (20x20 rotating sandstone quarry boulder) & boulder_chute.png (18x18 dispenser)
 *  - bridge_plank.png (18x8 timber plank for RevoluteJoint suspension bridges)
 *  - ram_hd.png (112x28 = 4 frames of 28x28 horned quarry ram-goblin enemy)
 *  - pogo.wav, boulder_hit.wav, ram_stun.wav, bgm_quarry.wav
 */
public class QuarryAssetGenerator {
    private static final File SPRITES_DIR = new File("assets/sprites");
    private static final File SFX_DIR = new File("assets/sfx");
    private static final int SR = 44100;

    // Unified 1px outline & warm sunlit Red Quarry / Ochre Canyon palette
    private static final Color OUTLINE     = c(0x1E1A2B);

    // Warm terracotta / red-ochre quarry earth (calm, unified, zero harsh patches!)
    private static final Color Q_EARTH     = c(0x8A482B);
    private static final Color Q_EARTH_LO  = c(0x7C3F25);
    private static final Color Q_EARTH_HI  = c(0x985333);
    private static final Color Q_EARTH_DK  = c(0x63301C);
    private static final Color Q_EARTH_DP  = c(0x472114);

    // Sunlit golden-ochre sandstone crust (replaces green grass in Quarry!)
    private static final Color CRUST_HI    = c(0xF5BE6B);
    private static final Color CRUST_LIGHT = c(0xE09643);
    private static final Color CRUST_MID   = c(0xBD6E2C);
    private static final Color CRUST_DARK  = c(0x8C4A1F);

    // Carved warm red-sandstone ashlar bricks ('S')
    private static final Color QSTONE_HI   = c(0xD9A273);
    private static final Color QSTONE_MID  = c(0xB37448);
    private static final Color QSTONE_DARK = c(0x824D2E);
    private static final Color QSTONE_DEEP = c(0x542F1E);

    // Quarry mine timber & iron
    private static final Color WOOD_HI     = c(0xD99E59);
    private static final Color WOOD_MID    = c(0xA36634);
    private static final Color WOOD_DARK   = c(0x6B3F20);

    private static final Color IRON_HI     = c(0xD8E0EB);
    private static final Color IRON_MID    = c(0x8B96A8);
    private static final Color IRON_DARK   = c(0x4C5466);

    private static final Color GOLD_BRIGHT = c(0xFFF07C);
    private static final Color GOLD_MID    = c(0xE8AD30);
    private static final Color TEAL_HI     = c(0x7AD49A);
    private static final Color TEAL_MID    = c(0x43996A);
    private static final Color TEAL_DARK   = c(0x286349);
    private static final Color RED_BRIGHT  = c(0xE8563F);

    private static Color c(int rgb) {
        return new Color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, 255);
    }

    private static Color ca(int rgb, int a) {
        return new Color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, a);
    }

    public static void main(String[] args) throws Exception {
        SPRITES_DIR.mkdirs();
        SFX_DIR.mkdirs();

        generateQuarryTileset();
        generateQuarryParallax();
        generatePixelTouchButtons6();
        generatePixelDpad();
        generateShieldPogo();
        generateBoulderAndChute();
        generateBridgePlank();
        generateRamEnemy();
        generateQuarryAudio();

        System.out.println("All Location 2 Quarry sprites, 6-button UI sheet, and audio generated cleanly!");
    }

    // -------------------------------------------------------------------------
    // 1. QUARRY 16x16 TILESET (128x64 = 8x4, exact slot parity with tiles_forest.png)
    // -------------------------------------------------------------------------
    private static void generateQuarryTileset() throws Exception {
        BufferedImage img = new BufferedImage(128, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        // Row 0
        drawQuarryEarth(g, 0, 0, 0);
        drawQuarryEarth(g, 16, 0, 1);
        drawQuarryEarth(g, 32, 0, 2);
        drawSandstoneCap(g, 48, 0);
        drawQuarryUnderside(g, 64, 0);
        drawMineWoodPlatform(g, 80, 0);
        drawQuarryStone(g, 96, 0, false);
        drawQuarryStoneCap(g, 112, 0);

        // Row 1
        drawQuarryStone(g, 0, 16, true);
        drawQuarryStoneUnderside(g, 16, 16);
        drawCanyonAgave(g, 32, 16);        // 'B' desert scrub/agave
        drawMineSignpost(g, 48, 16);       // '!' wooden quarry sign
        drawQuarryDoor(g, 64, 16, true);   // Door TOP
        drawQuarryDoor(g, 80, 16, false);  // Door MID/BOT
        drawDoorOpenFrame(g, 96, 16);
        drawQuarryEarth(g, 112, 16, 3);    // [1][7] 4th organic earth variant

        // Row 2: spikes + background quarry props
        drawSpikes(g, 0, 32, 0);
        drawSpikes(g, 16, 32, 1);
        drawSpikes(g, 32, 32, 2);
        drawSpikes(g, 48, 32, 3);
        drawWoodSupportPost(g, 64, 32);    // '|'
        drawBgQuarryPillar(g, 80, 32);     // 'H'
        drawBgQuarryWall(g, 96, 32);       // 'w'
        drawMineLantern(g, 112, 32);       // 'L'

        // Row 3: canyon pebbles/crystals, brackets, spike plinth, deep earth
        drawCanyonFlora(g, 0, 48);         // 'F' amber rock flowers/pebbles
        drawQuarryUnderside(g, 16, 48);
        drawCrustPebblesAuto(g, 32, 48);   // [3][2] subtle pebbles on sandstone crust
        drawStoneArchCorner(g, 48, 48, true);
        drawStoneArchCorner(g, 64, 48, false);
        drawSpikeBedCap(g, 80, 48);        // [3][5] dark basalt plinth under spikes
        drawQuarryEarth(g, 96, 48, 0);
        drawQuarryEarth(g, 112, 48, 2);

        g.dispose();
        ImageIO.write(img, "png", new File(SPRITES_DIR, "tiles_quarry.png"));
    }

    private static void drawQuarryEarth(Graphics2D g, int ox, int oy, int variant) {
        g.setColor(Q_EARTH);
        g.fillRect(ox, oy, 16, 16);

        if (variant == 0) {
            g.setColor(Q_EARTH_LO);
            g.fillRect(ox + 2, oy + 5, 5, 3);
            g.fillRect(ox + 10, oy + 11, 4, 2);
            g.setColor(Q_EARTH_HI);
            g.fillRect(ox + 9, oy + 3, 4, 2);
        } else if (variant == 1) {
            g.setColor(Q_EARTH_LO);
            g.fillRect(ox + 7, oy + 3, 5, 2);
            g.fillRect(ox + 1, oy + 11, 4, 3);
            g.setColor(Q_EARTH_HI);
            g.fillRect(ox + 2, oy + 4, 3, 2);
            // Warm ochre pebble
            g.setColor(Q_EARTH_DK);
            g.fillRect(ox + 10, oy + 9, 3, 2);
            g.setColor(CRUST_LIGHT);
            g.fillRect(ox + 10, oy + 9, 2, 1);
        } else if (variant == 2) {
            g.setColor(Q_EARTH_LO);
            g.fillRect(ox + 1, oy + 2, 4, 2);
            g.fillRect(ox + 8, oy + 8, 5, 3);
            g.setColor(Q_EARTH_HI);
            g.fillRect(ox + 5, oy + 13, 4, 2);
        } else {
            g.setColor(Q_EARTH_LO);
            g.fillRect(ox + 4, oy + 9, 5, 3);
            g.fillRect(ox + 11, oy + 2, 4, 2);
            g.setColor(Q_EARTH_HI);
            g.fillRect(ox + 1, oy + 7, 3, 2);
            g.setColor(Q_EARTH_DK);
            g.fillRect(ox + 12, oy + 12, 2, 1);
        }
    }

    private static void drawSandstoneCap(Graphics2D g, int ox, int oy) {
        g.setColor(OUTLINE);
        g.fillRect(ox, oy, 16, 1);
        g.setColor(CRUST_HI);
        g.fillRect(ox, oy + 1, 16, 1);
        g.setColor(CRUST_LIGHT);
        g.fillRect(ox, oy + 2, 16, 2);
        g.setColor(CRUST_MID);
        g.fillRect(ox, oy + 4, 16, 1);

        int[] lip = {2, 2, 1, 2, 3, 2, 1, 2, 2, 3, 2, 1, 2, 2, 1, 2};
        for (int x = 0; x < 16; x++) {
            int len = lip[x];
            g.setColor(CRUST_MID);
            g.fillRect(ox + x, oy + 5, 1, Math.max(1, len - 1));
            g.setColor(CRUST_DARK);
            g.fillRect(ox + x, oy + 4 + len, 1, 1);
            g.setColor(Q_EARTH_DP);
            g.fillRect(ox + x, oy + 5 + len, 1, 1);
        }
        // Sunlit ochre highlights
        g.setColor(GOLD_BRIGHT);
        g.fillRect(ox + 2, oy + 1, 3, 1);
        g.fillRect(ox + 10, oy + 1, 2, 1);
    }

    private static void drawQuarryUnderside(Graphics2D g, int ox, int oy) {
        g.setColor(Q_EARTH_DK);
        g.fillRect(ox, oy + 12, 16, 2);
        g.setColor(Q_EARTH_DP);
        g.fillRect(ox, oy + 14, 16, 1);
        int[] teeth = {1, 0, 1, 1, 0, 1, 0, 1, 1, 0, 1, 1, 0, 1, 0, 1};
        for (int x = 0; x < 16; x++) {
            if (teeth[x] == 1) {
                g.setColor(Q_EARTH_DP);
                g.fillRect(ox + x, oy + 13, 1, 1);
            }
        }
        g.setColor(OUTLINE);
        g.fillRect(ox, oy + 15, 16, 1);
    }

    private static void drawQuarryStone(Graphics2D g, int ox, int oy, boolean weathered) {
        g.setColor(QSTONE_DEEP);
        g.fillRect(ox, oy, 16, 16);

        g.setColor(QSTONE_MID);
        g.fillRect(ox, oy + 1, 7, 6);
        g.fillRect(ox + 8, oy + 1, 8, 6);
        g.fillRect(ox, oy + 8, 3, 7);
        g.fillRect(ox + 4, oy + 8, 9, 7);
        g.fillRect(ox + 14, oy + 8, 2, 7);

        g.setColor(QSTONE_HI);
        g.fillRect(ox, oy + 1, 7, 1);
        g.fillRect(ox + 8, oy + 1, 8, 1);
        g.fillRect(ox + 4, oy + 8, 9, 1);
        g.fillRect(ox, oy + 8, 3, 1);

        g.setColor(QSTONE_DARK);
        g.fillRect(ox, oy + 6, 7, 1);
        g.fillRect(ox + 8, oy + 6, 8, 1);
        g.fillRect(ox + 4, oy + 14, 9, 1);

        if (weathered) {
            g.setColor(QSTONE_DEEP);
            g.fillRect(ox + 9, oy + 3, 2, 1);
            g.fillRect(ox + 10, oy + 4, 1, 2);
            g.fillRect(ox + 6, oy + 11, 2, 1);
        }
    }

    private static void drawQuarryStoneCap(Graphics2D g, int ox, int oy) {
        g.setColor(OUTLINE);
        g.fillRect(ox, oy, 16, 1);
        g.setColor(CRUST_HI);
        g.fillRect(ox + 1, oy + 1, 6, 1);
        g.fillRect(ox + 9, oy + 1, 6, 1);
        g.setColor(CRUST_LIGHT);
        g.fillRect(ox + 2, oy + 2, 4, 1);
        g.fillRect(ox + 10, oy + 2, 4, 1);
    }

    private static void drawQuarryStoneUnderside(Graphics2D g, int ox, int oy) {
        g.setColor(QSTONE_DEEP);
        g.fillRect(ox, oy + 13, 16, 2);
        g.setColor(OUTLINE);
        g.fillRect(ox, oy + 15, 16, 1);
    }

    private static void drawMineWoodPlatform(Graphics2D g, int ox, int oy) {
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
        g.setColor(GOLD_BRIGHT);
        g.fillRect(ox + 2, oy + 2, 1, 1);
        g.fillRect(ox + 13, oy + 2, 1, 1);
        g.setColor(new Color(30, 26, 43, 150));
        g.fillRect(ox, oy + 8, 16, 1);
    }

    private static void drawCanyonAgave(Graphics2D g, int ox, int oy) {
        // Outlined desert teal agave / canyon shrub with warm blossom
        g.setColor(OUTLINE);
        g.fillRect(ox + 2, oy + 8, 12, 8);
        g.fillRect(ox + 5, oy + 5, 6, 4);
        g.fillRect(ox + 1, oy + 10, 14, 6);

        g.setColor(TEAL_DARK);
        g.fillRect(ox + 2, oy + 11, 12, 4);
        g.setColor(TEAL_MID);
        g.fillRect(ox + 3, oy + 9, 10, 5);
        g.fillRect(ox + 6, oy + 6, 4, 4);
        g.setColor(TEAL_HI);
        g.fillRect(ox + 7, oy + 6, 2, 3);
        g.fillRect(ox + 3, oy + 9, 3, 2);
        g.fillRect(ox + 10, oy + 9, 3, 2);

        // Warm ochre flower tips
        g.setColor(GOLD_BRIGHT);
        g.fillRect(ox + 7, oy + 5, 2, 1);
        g.setColor(RED_BRIGHT);
        g.fillRect(ox + 4, oy + 11, 2, 2);
        g.fillRect(ox + 11, oy + 11, 2, 2);
    }

    private static void drawMineSignpost(Graphics2D g, int ox, int oy) {
        g.setColor(OUTLINE);
        g.fillRect(ox + 6, oy + 9, 4, 7);
        g.fillRect(ox + 1, oy + 2, 14, 8);
        g.setColor(WOOD_DARK);
        g.fillRect(ox + 7, oy + 10, 2, 6);
        g.setColor(WOOD_MID);
        g.fillRect(ox + 2, oy + 3, 12, 6);
        g.setColor(WOOD_HI);
        g.fillRect(ox + 2, oy + 3, 12, 2);
        g.setColor(GOLD_BRIGHT);
        g.fillRect(ox + 4, oy + 5, 8, 1);
        g.setColor(WOOD_DARK);
        g.fillRect(ox + 4, oy + 7, 6, 1);
        g.setColor(IRON_HI);
        g.fillRect(ox + 7, oy + 3, 2, 1);
    }

    private static void drawQuarryDoor(Graphics2D g, int ox, int oy, boolean isTop) {
        g.setColor(OUTLINE);
        g.fillRect(ox + 2, oy, 12, 16);
        g.setColor(IRON_DARK);
        g.fillRect(ox + 3, oy, 10, 16);
        g.setColor(WOOD_DARK);
        g.fillRect(ox + 4, oy, 8, 16);
        g.setColor(WOOD_MID);
        g.fillRect(ox + 5, oy, 2, 16);
        g.fillRect(ox + 9, oy, 2, 16);

        int strapY = isTop ? oy + 3 : oy + 10;
        g.setColor(OUTLINE);
        g.fillRect(ox + 2, strapY - 1, 12, 4);
        g.setColor(IRON_DARK);
        g.fillRect(ox + 3, strapY, 10, 2);
        g.setColor(IRON_MID);
        g.fillRect(ox + 3, strapY, 10, 1);
        g.setColor(GOLD_BRIGHT);
        g.fillRect(ox + 4, strapY, 1, 1);
        g.fillRect(ox + 11, strapY, 1, 1);

        if (isTop) {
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
        g.setColor(QSTONE_DARK);
        g.fillRect(ox + 2, oy, 1, 16);
        g.fillRect(ox + 13, oy, 1, 16);
    }

    private static void drawWoodSupportPost(Graphics2D g, int ox, int oy) {
        Color beamEdge = new Color(68, 40, 24, 205);
        Color beamDark = new Color(96, 56, 30, 215);
        Color beamMid  = new Color(122, 74, 40, 215);
        g.setColor(beamEdge);
        g.fillRect(ox + 5, oy, 6, 16);
        g.setColor(beamDark);
        g.fillRect(ox + 6, oy, 4, 16);
        g.setColor(beamMid);
        g.fillRect(ox + 7, oy, 2, 16);
        g.setColor(beamEdge);
        g.fillRect(ox + 6, oy + 7, 4, 1);
    }

    private static void drawBgQuarryPillar(Graphics2D g, int ox, int oy) {
        Color bgEdge = new Color(74, 42, 28, 175);
        Color bgMid  = new Color(138, 86, 56, 185);
        Color bgHi   = new Color(164, 108, 72, 185);
        Color bgDark = new Color(108, 64, 40, 185);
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

    private static void drawBgQuarryWall(Graphics2D g, int ox, int oy) {
        Color mortar  = new Color(72, 42, 30, 205);
        Color brickA  = new Color(118, 72, 48, 195);
        Color brickB  = new Color(128, 80, 54, 195);
        Color brickHi = new Color(148, 96, 66, 195);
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

    private static void drawMineLantern(Graphics2D g, int ox, int oy) {
        g.setColor(new Color(255, 215, 110, 60));
        g.fillOval(ox + 1, oy - 1, 14, 14);
        g.setColor(OUTLINE);
        g.fillRect(ox + 6, oy + 8, 4, 8);
        g.setColor(WOOD_DARK);
        g.fillRect(ox + 7, oy + 9, 2, 7);
        g.setColor(WOOD_MID);
        g.fillRect(ox + 7, oy + 9, 1, 7);
        g.setColor(OUTLINE);
        g.fillRect(ox + 4, oy + 1, 8, 9);
        g.fillRect(ox + 6, oy, 4, 2);
        g.setColor(IRON_DARK);
        g.fillRect(ox + 5, oy + 2, 6, 7);
        g.setColor(c(0xFF9C38));
        g.fillRect(ox + 6, oy + 3, 4, 5);
        g.setColor(GOLD_BRIGHT);
        g.fillRect(ox + 6, oy + 4, 4, 3);
        g.setColor(Color.WHITE);
        g.fillRect(ox + 7, oy + 4, 2, 2);
    }

    private static void drawCanyonFlora(Graphics2D g, int ox, int oy) {
        // Warm amber crystal-cluster pebbles & desert tufts
        g.setColor(OUTLINE);
        g.fillRect(ox + 2, oy + 11, 5, 5);
        g.fillRect(ox + 9, oy + 10, 5, 6);
        g.setColor(CRUST_MID);
        g.fillRect(ox + 3, oy + 12, 3, 3);
        g.setColor(GOLD_MID);
        g.fillRect(ox + 10, oy + 11, 3, 4);
        g.setColor(GOLD_BRIGHT);
        g.fillRect(ox + 10, oy + 11, 2, 2);
        g.fillRect(ox + 3, oy + 12, 2, 1);
    }

    private static void drawCrustPebblesAuto(Graphics2D g, int ox, int oy) {
        g.setColor(CRUST_MID);
        g.fillRect(ox + 3, oy + 14, 2, 2);
        g.fillRect(ox + 11, oy + 14, 2, 2);
        g.setColor(CRUST_HI);
        g.fillRect(ox + 3, oy + 14, 1, 1);
        g.fillRect(ox + 11, oy + 14, 1, 1);
    }

    private static void drawStoneArchCorner(Graphics2D g, int ox, int oy, boolean leftCorner) {
        Color edge = new Color(84, 47, 30, 175);
        Color fill = new Color(160, 102, 66, 185);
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

    private static void drawSpikeBedCap(Graphics2D g, int ox, int oy) {
        g.setColor(OUTLINE);
        g.fillRect(ox, oy, 16, 1);
        g.setColor(IRON_DARK);
        g.fillRect(ox, oy + 1, 16, 3);
        g.setColor(IRON_MID);
        g.fillRect(ox + 1, oy + 1, 6, 1);
        g.fillRect(ox + 9, oy + 1, 6, 1);
        g.setColor(Q_EARTH_DP);
        g.fillRect(ox, oy + 4, 16, 1);
    }

    private static void drawSpikes(Graphics2D g, int ox, int oy, int dir) {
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
        g.setColor(OUTLINE);
        g.fillPolygon(xs, ys, 3);
        g.drawPolygon(xs, ys, 3);
        g.setColor(IRON_MID);
        g.drawLine(xs[0] + (vertical ? 1 : 0), ys[0], xs[1], ys[1] + (vertical ? (ys[1] < ys[0] ? 1 : -1) : 0));
        g.setColor(IRON_HI);
        g.drawLine(xs[0] + (vertical ? 1 : 0), ys[0], xs[1], ys[1] + (vertical ? (ys[1] < ys[0] ? 2 : -2) : 0));
        g.fillRect(xs[1], ys[1], 1, 1);
    }

    // -------------------------------------------------------------------------
    // 2. SUNLIT RED QUARRY PARALLAX (sky, layered mesas, distant arches/cranes)
    // -------------------------------------------------------------------------
    private static void generateQuarryParallax() throws Exception {
        // Warm golden afternoon canyon sky
        BufferedImage sky = new BufferedImage(480, 270, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sky.createGraphics();
        Color[] bands = {
            c(0x4E88C7), c(0x699FD4), c(0x8BB7DE), c(0xB4CFE0),
            c(0xDFDEC8), c(0xF5D9A6), c(0xF7C986), c(0xF5B971)
        };
        int bandH = 270 / bands.length + 1;
        for (int i = 0; i < bands.length; i++) {
            g.setColor(bands[i]);
            g.fillRect(0, i * bandH, 480, bandH);
        }
        // Bright warm sun
        g.setColor(new Color(255, 240, 175, 95));
        g.fillOval(342, 26, 62, 62);
        g.setColor(c(0xFFF2B2));
        g.fillOval(353, 37, 40, 40);
        g.setColor(Color.WHITE);
        g.fillOval(360, 44, 26, 26);

        drawWarmCloud(g, 48, 40, 1.0f);
        drawWarmCloud(g, 200, 24, 1.15f);
        drawWarmCloud(g, 130, 78, 0.78f);
        g.dispose();
        ImageIO.write(sky, "png", new File(SPRITES_DIR, "bg_quarry_sky.png"));

        // Stepped ochre canyon mesas (seamless 480px repeat!)
        BufferedImage mtn = new BufferedImage(480, 270, BufferedImage.TYPE_INT_ARGB);
        g = mtn.createGraphics();
        drawMesaRange(g, c(0xC98D63), c(0xE0A87B), 160, 44, 3);
        drawMesaRange(g, c(0xB06E46), c(0xCC895C), 186, 36, 11);
        g.dispose();
        ImageIO.write(mtn, "png", new File(SPRITES_DIR, "bg_quarry_mountains.png"));

        // Distant quarry cliffs & stone arches (bottom ~90px band, seamless repeat!)
        BufferedImage far = new BufferedImage(480, 270, BufferedImage.TYPE_INT_ARGB);
        g = far.createGraphics();
        Color farDark = c(0x8C4E32);
        Color farMid  = c(0xA15E3D);
        Color farHi   = c(0xBD7750);

        // Low terraced canyon base
        g.setColor(farDark);
        g.fillRect(0, 224, 480, 46);
        g.setColor(farMid);
        g.fillRect(0, 218, 480, 8);

        // Repeating stepped quarry buttresses & sunlit stone arches
        int[] xs = {18, 128, 250, 368};
        int[] ws = {64, 52, 72, 58};
        int[] hs = {44, 32, 48, 36};
        for (int i = 0; i < xs.length; i++) {
            int bx = xs[i], bw = ws[i], bh = hs[i], by = 224 - bh;
            g.setColor(farMid);
            g.fillRect(bx, by, bw, bh + 6);
            g.setColor(farHi);
            g.fillRect(bx, by, bw, 3);
            g.fillRect(bx + 6, by - 8, bw - 14, 8);
            g.setColor(farMid);
            g.fillRect(bx + 6, by - 6, bw - 14, 6);
            // Cutaway quarry arch on taller buttresses
            if (bw >= 60) {
                g.setComposite(AlphaComposite.Clear);
                g.fillRect(bx + bw / 2 - 10, by + 16, 20, 24);
                g.fillRect(bx + bw / 2 - 7, by + 12, 14, 6);
                g.setComposite(AlphaComposite.SrcOver);
            }
        }
        // Subtle wooden quarry crane silhouettes
        for (int cx : new int[]{96, 336}) {
            g.setColor(c(0x733C24));
            g.fillRect(cx, 178, 4, 46);
            g.fillRect(cx - 10, 182, 28, 3);
            g.fillRect(cx + 14, 185, 1, 14);
            g.fillRect(cx + 12, 199, 5, 4);
        }
        g.dispose();
        ImageIO.write(far, "png", new File(SPRITES_DIR, "bg_quarry_far.png"));
    }

    private static void drawWarmCloud(Graphics2D g, int x, int y, float sc) {
        int[] ox = {0, 12, 26, 40, 16};
        int[] oy = {6, 2, 0, 6, 8};
        int[] rw = {20, 22, 24, 18, 36};
        int[] rh = {12, 14, 16, 12, 10};
        g.setColor(c(0xE8D2B5));
        for (int i = 0; i < ox.length; i++) {
            g.fillOval(x + Math.round(ox[i] * sc), y + Math.round((oy[i] + 3) * sc),
                       Math.round(rw[i] * sc), Math.round(rh[i] * sc));
        }
        g.setColor(c(0xFFF6E8));
        for (int i = 0; i < ox.length; i++) {
            g.fillOval(x + Math.round(ox[i] * sc), y + Math.round(oy[i] * sc),
                       Math.round(rw[i] * sc), Math.round(rh[i] * sc));
        }
    }

    private static void drawMesaRange(Graphics2D g, Color body, Color litTop, int baseY, int amp, int seed) {
        // Periodic flat-topped canyon mesas (exact period 480 so wrap has zero seam!)
        int[] ys = new int[480];
        for (int x = 0; x < 480; x++) {
            double a1 = (2.0 * Math.PI * (x + seed * 17)) / 480.0;
            double v = Math.sin(a1 * 2.0) * 0.50 + Math.sin(a1 * 5.0 + 1.1) * 0.30 + Math.cos(a1 * 3.0) * 0.20;
            // Flatten peaks into canyon mesas!
            double clamped = Math.min(0.68, Math.abs(v));
            int y = baseY - (int) (clamped * amp * 1.35);
            ys[x] = (y / 4) * 4;
        }
        for (int x = 0; x < 480; x++) {
            g.setColor(body);
            g.fillRect(x, ys[x], 1, 270 - ys[x]);
            g.setColor(litTop);
            g.fillRect(x, ys[x], 1, 3);
        }
    }

    // -------------------------------------------------------------------------
    // 3. 6-BUTTON PIXEL-ART TOUCH SHEET (132x44 = 6 cols x 2 rows of 22x22)
    //    Cols: 0=LEFT, 1=RIGHT, 2=UP, 3=DOWN, 4=SHIELD, 5=JUMP
    // -------------------------------------------------------------------------
    private static void generatePixelTouchButtons6() throws Exception {
        final int S = 22;
        final int COLS = 6;
        BufferedImage img = new BufferedImage(S * COLS, S * 2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        Color outline = new Color(24, 20, 34, 240);
        Color[] body  = { ca(0x3B465E, 215), ca(0x3B465E, 215), ca(0x3B465E, 210), ca(0x3B465E, 210), ca(0x9C6B21, 225), ca(0x2F7A47, 225) };
        Color[] hi    = { ca(0x6D7E9E, 235), ca(0x6D7E9E, 235), ca(0x6D7E9E, 235), ca(0x6D7E9E, 235), ca(0xF5CE5B, 245), ca(0x73D47E, 245) };
        Color[] lo    = { ca(0x232A3B, 235), ca(0x232A3B, 235), ca(0x232A3B, 235), ca(0x232A3B, 235), ca(0x5E3D12, 240), ca(0x1D4D2D, 240) };
        Color[] bodyP = { ca(0x5B6E94, 245), ca(0x5B6E94, 245), ca(0x5B6E94, 245), ca(0x5B6E94, 245), ca(0xD99E2B, 250), ca(0x47AD62, 250) };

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
            for (int i = 0; i < 5; i++) {
                g.setColor(sh); g.fillRect(cx - 4 + i, cy - i + 1, 1, i * 2 + 1);
                g.setColor(fg); g.fillRect(cx - 4 + i, cy - i, 1, i * 2 + 1);
            }
            g.setColor(sh); g.fillRect(cx + 1, cy - 1, 3, 4);
            g.setColor(fg); g.fillRect(cx + 1, cy - 2, 3, 4);
        } else if (col == 1) { // RIGHT
            for (int i = 0; i < 5; i++) {
                g.setColor(sh); g.fillRect(cx + 3 - i, cy - i + 1, 1, i * 2 + 1);
                g.setColor(fg); g.fillRect(cx + 3 - i, cy - i, 1, i * 2 + 1);
            }
            g.setColor(sh); g.fillRect(cx - 4, cy - 1, 3, 4);
            g.setColor(fg); g.fillRect(cx - 4, cy - 2, 3, 4);
        } else if (col == 2) { // UP
            for (int i = 0; i < 5; i++) {
                g.setColor(sh); g.fillRect(cx - i, cy - 3 + i + 1, i * 2 + 1, 1);
                g.setColor(fg); g.fillRect(cx - i, cy - 3 + i, i * 2 + 1, 1);
            }
            g.setColor(sh); g.fillRect(cx - 1, cy + 2, 3, 3);
            g.setColor(fg); g.fillRect(cx - 1, cy + 1, 3, 3);
        } else if (col == 3) { // DOWN (for Shield Bounce / Pogo!)
            // Draw shadow pass first, then crisp foreground pass so shadow never covers arrow head!
            g.setColor(sh);
            g.fillRect(cx - 1, cy - 3, 3, 4);
            for (int i = 0; i < 5; i++) {
                g.fillRect(cx - i, cy + 5 - i, i * 2 + 1, 1);
            }
            g.setColor(fg);
            g.fillRect(cx - 1, cy - 4, 3, 4);
            for (int i = 0; i < 5; i++) {
                g.fillRect(cx - i, cy + 4 - i, i * 2 + 1, 1);
            }
        } else if (col == 4) { // SHIELD
            int sx = cx - 5, sy = cy - 5;
            g.setColor(sh);
            g.fillRect(sx, sy, 10, 7);
            g.fillRect(sx + 1, sy + 7, 8, 2);
            g.fillRect(sx + 2, sy + 9, 6, 2);
            g.fillRect(sx + 4, sy + 11, 2, 1);
            g.setColor(ca(0xFFF07C, 255));
            g.fillRect(sx + 1, sy + 1, 8, 6);
            g.fillRect(sx + 2, sy + 7, 6, 2);
            g.fillRect(sx + 3, sy + 9, 4, 1);
            g.setColor(ca(0x3D6CB9, 255));
            g.fillRect(sx + 2, sy + 2, 6, 5);
            g.fillRect(sx + 3, sy + 7, 4, 2);
            g.setColor(ca(0xFFF07C, 255));
            g.fillRect(sx + 4, sy + 2, 2, 7);
            g.fillRect(sx + 2, sy + 4, 6, 2);
        } else if (col == 5) { // JUMP
            for (int k = 0; k < 2; k++) {
                int by = cy - 4 + k * 5;
                for (int i = 0; i < 4; i++) {
                    g.setColor(sh);
                    g.fillRect(cx - i - 1, by + i + 1, 2, 2);
                    g.fillRect(cx + i, by + i + 1, 2, 2);
                    g.setColor(fg);
                    g.fillRect(cx - i - 1, by + i, 2, 2);
                    g.fillRect(cx + i, by + i, 2, 2);
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // 3B. 1:1 PIXEL-ART RETRO GAMEPAD D-PAD (220x44 = 5 frames of 44x44)
    //     Frame 0: Neutral sculpted cross with 4 crisp directional arrows
    //     Frame 1: LEFT arm pressed overlay (supports simultaneous diagonals!)
    //     Frame 2: RIGHT arm pressed overlay
    //     Frame 3: UP arm pressed overlay
    //     Frame 4: DOWN arm pressed overlay
    // -------------------------------------------------------------------------
    private static void generatePixelDpad() throws Exception {
        final int S = 44;
        BufferedImage img = new BufferedImage(S * 5, S, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        Color outline = new Color(24, 20, 34, 242);
        Color shadow  = new Color(14, 12, 22, 165);
        Color body    = ca(0x3B465E, 225);
        Color hi      = ca(0x6D7E9E, 240);
        Color lo      = ca(0x232A3B, 240);
        Color center  = ca(0x2E374C, 235);
        Color arrowFg = ca(0xF5F2E6, 255);
        Color arrowSh = new Color(24, 20, 34, 225);
        Color pressBg = ca(0x5B6E94, 248);
        Color pressHi = ca(0x98AED4, 250);

        // Cross geometry inside 44x44:
        // Vertical bar: x=15..28 (w=14), y=2..41 (h=40)
        // Horizontal bar: x=2..41 (w=40), y=15..28 (h=14)
        int vx = 15, vw = 14, vy = 2, vh = 40;
        int hx = 2, hw = 40, hy = 15, hh = 14;

        // --- Frame 0: Base D-pad ---
        // Soft drop shadow
        g.setColor(shadow);
        g.fillRect(vx, vy + 1, vw, vh);
        g.fillRect(hx, hy + 1, hw, hh);

        // 1px outer dark outline
        g.setColor(outline);
        g.fillRect(vx + 1, vy, vw - 2, vh);
        g.fillRect(vx, vy + 1, vw, vh - 2);
        g.fillRect(hx + 1, hy, hw - 2, hh);
        g.fillRect(hx, hy + 1, hw, hh - 2);

        // Main slate-blue cross body
        g.setColor(body);
        g.fillRect(vx + 1, vy + 1, vw - 2, vh - 2);
        g.fillRect(hx + 1, hy + 1, hw - 2, hh - 2);

        // Crisp top/left bevel highlights
        g.setColor(hi);
        g.fillRect(vx + 2, vy + 1, vw - 4, 1);      // top arm top
        g.fillRect(vx + 1, vy + 2, 1, hy - vy - 1); // top arm left
        g.fillRect(hx + 2, hy + 1, vx - hx, 1);     // left arm top
        g.fillRect(hx + 1, hy + 2, 1, hh - 4);      // left arm left
        g.fillRect(vx + vw - 1, hy + 1, hx + hw - (vx + vw) - 1, 1); // right arm top
        g.fillRect(vx + 1, hy + hh - 1, 1, vy + vh - (hy + hh) - 1); // bottom arm left

        // Crisp bottom/right bevel shadows
        g.setColor(lo);
        g.fillRect(vx + 2, vy + vh - 2, vw - 4, 1); // bottom arm bottom
        g.fillRect(vx + vw - 2, hy + hh - 1, 1, vy + vh - (hy + hh) - 1); // bottom arm right
        g.fillRect(hx + 2, hy + hh - 2, vx - hx, 1); // left arm bottom
        g.fillRect(vx + vw - 1, hy + hh - 2, hx + hw - (vx + vw) - 1, 1); // right arm bottom
        g.fillRect(hx + hw - 2, hy + 2, 1, hh - 4); // right arm right
        g.fillRect(vx + vw - 2, vy + 2, 1, hy - vy - 1); // top arm right

        // Center thumb pivot dimple (classic gamepad look!)
        g.setColor(lo);
        g.fillRect(19, 19, 6, 6);
        g.setColor(center);
        g.fillRect(20, 20, 4, 4);
        g.setColor(hi);
        g.fillRect(20, 23, 4, 1);
        g.fillRect(23, 20, 1, 4);

        // Directional arrows on the 4 arms
        drawDpadArmArrow(g, 0, 8, 22, arrowSh, arrowFg);   // LEFT
        drawDpadArmArrow(g, 1, 35, 22, arrowSh, arrowFg);  // RIGHT
        drawDpadArmArrow(g, 2, 22, 8, arrowSh, arrowFg);   // UP
        drawDpadArmArrow(g, 3, 22, 35, arrowSh, arrowFg);  // DOWN

        // --- Frames 1..4: Pressed arm highlight overlays (combinable for diagonals!) ---
        // Frame 1: LEFT arm
        int f1 = S;
        g.setColor(pressBg);
        g.fillRect(f1 + hx + 1, hy + 1, 14, hh - 2);
        g.setColor(pressHi);
        g.fillRect(f1 + hx + 2, hy + 1, 13, 1);
        g.fillRect(f1 + hx + 1, hy + 2, 1, hh - 4);
        drawDpadArmArrow(g, 0, f1 + 8, 22, arrowSh, Color.WHITE);

        // Frame 2: RIGHT arm
        int f2 = S * 2;
        g.setColor(pressBg);
        g.fillRect(f2 + vx + vw - 1, hy + 1, 14, hh - 2);
        g.setColor(pressHi);
        g.fillRect(f2 + vx + vw - 1, hy + 1, 13, 1);
        drawDpadArmArrow(g, 1, f2 + 35, 22, arrowSh, Color.WHITE);

        // Frame 3: UP arm
        int f3 = S * 3;
        g.setColor(pressBg);
        g.fillRect(f3 + vx + 1, vy + 1, vw - 2, 14);
        g.setColor(pressHi);
        g.fillRect(f3 + vx + 2, vy + 1, vw - 4, 1);
        g.fillRect(f3 + vx + 1, vy + 2, 1, 13);
        drawDpadArmArrow(g, 2, f3 + 22, 8, arrowSh, Color.WHITE);

        // Frame 4: DOWN arm
        int f4 = S * 4;
        g.setColor(pressBg);
        g.fillRect(f4 + vx + 1, hy + hh - 1, vw - 2, 14);
        g.setColor(pressHi);
        g.fillRect(f4 + vx + 1, hy + hh - 1, 1, 13);
        drawDpadArmArrow(g, 3, f4 + 22, 35, arrowSh, Color.WHITE);

        g.dispose();
        ImageIO.write(img, "png", new File(SPRITES_DIR, "ui_dpad.png"));
    }

    private static void drawDpadArmArrow(Graphics2D g, int dir, int cx, int cy, Color sh, Color fg) {
        if (dir == 0) { // LEFT triangle
            g.setColor(sh);
            for (int i = 0; i < 4; i++) g.fillRect(cx - 2 + i, cy - i + 1, 1, i * 2 + 1);
            g.setColor(fg);
            for (int i = 0; i < 4; i++) g.fillRect(cx - 2 + i, cy - i, 1, i * 2 + 1);
        } else if (dir == 1) { // RIGHT triangle
            g.setColor(sh);
            for (int i = 0; i < 4; i++) g.fillRect(cx + 2 - i, cy - i + 1, 1, i * 2 + 1);
            g.setColor(fg);
            for (int i = 0; i < 4; i++) g.fillRect(cx + 2 - i, cy - i, 1, i * 2 + 1);
        } else if (dir == 2) { // UP triangle
            g.setColor(sh);
            for (int i = 0; i < 4; i++) g.fillRect(cx - i, cy - 2 + i + 1, i * 2 + 1, 1);
            g.setColor(fg);
            for (int i = 0; i < 4; i++) g.fillRect(cx - i, cy - 2 + i, i * 2 + 1, 1);
        } else { // DOWN triangle
            g.setColor(sh);
            for (int i = 0; i < 4; i++) g.fillRect(cx - i, cy + 3 - i, i * 2 + 1, 1);
            g.setColor(fg);
            for (int i = 0; i < 4; i++) g.fillRect(cx - i, cy + 2 - i, i * 2 + 1, 1);
        }
    }

    // -------------------------------------------------------------------------
    // 4. SHIELD POGO UNDERFOOT SPRITE (20x8, 1:1 pixel art matching hero shield!)
    // -------------------------------------------------------------------------
    private static void generateShieldPogo() throws Exception {
        BufferedImage img = new BufferedImage(20, 8, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        // Horizontal kite shield held flat beneath the hero's boots
        g.setColor(OUTLINE);
        g.fillRect(1, 1, 18, 5);
        g.fillRect(3, 0, 14, 7);
        g.fillRect(6, 7, 8, 1);

        g.setColor(GOLD_MID);
        g.fillRect(2, 2, 16, 3);
        g.fillRect(4, 1, 12, 5);
        g.setColor(GOLD_BRIGHT);
        g.fillRect(4, 1, 12, 2);
        g.setColor(c(0x3D6CB9));
        g.fillRect(4, 3, 12, 2);
        g.setColor(GOLD_BRIGHT);
        g.fillRect(9, 2, 2, 4);
        g.setColor(Color.WHITE);
        g.fillRect(6, 1, 3, 1);
        g.dispose();
        ImageIO.write(img, "png", new File(SPRITES_DIR, "shield_pogo.png"));
    }

    // -------------------------------------------------------------------------
    // 5. ROLLING BOULDER (20x20) + QUARRY BOULDER CHUTE (18x18)
    // -------------------------------------------------------------------------
    private static void generateBoulderAndChute() throws Exception {
        BufferedImage b = new BufferedImage(20, 20, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = b.createGraphics();
        // Octagonal rocky boulder so rotation is immediately visible!
        for (int y = 0; y < 20; y++) {
            for (int x = 0; x < 20; x++) {
                double dx = x - 9.5, dy = y - 9.5;
                double d = Math.hypot(dx, dy);
                if (d > 9.2) continue;
                if (d > 8.1) {
                    b.setRGB(x, y, OUTLINE.getRGB());
                } else {
                    Color col = QSTONE_MID;
                    if (dx + dy < -3.0) col = QSTONE_HI;
                    else if (dx + dy > 3.5) col = QSTONE_DARK;
                    if (dx + dy > 6.0) col = QSTONE_DEEP;
                    b.setRGB(x, y, col.getRGB());
                }
            }
        }
        // Faceted rock cracks & golden ore vein (makes rolling spin super readable!)
        g.setColor(QSTONE_DEEP);
        g.fillRect(5, 8, 5, 1);
        g.fillRect(9, 9, 2, 3);
        g.fillRect(11, 12, 4, 1);
        g.fillRect(6, 13, 3, 2);
        g.setColor(CRUST_HI);
        g.fillRect(6, 4, 4, 2);
        g.fillRect(4, 6, 2, 2);
        g.setColor(GOLD_BRIGHT);
        g.fillRect(12, 5, 2, 2);
        g.fillRect(13, 7, 1, 1);
        g.dispose();
        ImageIO.write(b, "png", new File(SPRITES_DIR, "boulder.png"));

        // Carved stone boulder chute arch (18x18)
        BufferedImage ch = new BufferedImage(18, 18, BufferedImage.TYPE_INT_ARGB);
        g = ch.createGraphics();
        g.setColor(OUTLINE);
        g.fillRect(1, 1, 16, 16);
        g.setColor(QSTONE_DARK);
        g.fillRect(2, 2, 14, 14);
        g.setColor(QSTONE_MID);
        g.fillRect(2, 2, 14, 3);
        g.fillRect(2, 2, 3, 14);
        g.fillRect(13, 2, 3, 14);
        g.setColor(QSTONE_HI);
        g.fillRect(3, 2, 12, 1);
        // Dark tunnel mouth
        g.setColor(OUTLINE);
        g.fillRect(5, 5, 8, 11);
        g.setColor(c(0x2A1A18));
        g.fillRect(6, 6, 6, 10);
        // Riveted iron warning bracket
        g.setColor(GOLD_MID);
        g.fillRect(7, 3, 4, 2);
        g.dispose();
        ImageIO.write(ch, "png", new File(SPRITES_DIR, "boulder_chute.png"));
    }

    // -------------------------------------------------------------------------
    // 6. SWINGING SUSPENSION BRIDGE PLANK (18x8)
    // -------------------------------------------------------------------------
    private static void generateBridgePlank() throws Exception {
        BufferedImage img = new BufferedImage(18, 8, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(OUTLINE);
        g.fillRect(0, 1, 18, 7);
        g.setColor(WOOD_HI);
        g.fillRect(1, 2, 16, 2);
        g.setColor(WOOD_MID);
        g.fillRect(1, 4, 16, 2);
        g.setColor(WOOD_DARK);
        g.fillRect(1, 6, 16, 1);
        // Rope lashing & iron rings at plank ends
        g.setColor(CRUST_HI);
        g.fillRect(2, 1, 2, 6);
        g.fillRect(14, 1, 2, 6);
        g.setColor(CRUST_DARK);
        g.fillRect(3, 2, 1, 5);
        g.fillRect(15, 2, 1, 5);
        g.dispose();
        ImageIO.write(img, "png", new File(SPRITES_DIR, "bridge_plank.png"));
    }

    // -------------------------------------------------------------------------
    // 7. HORNED QUARRY RAM ENEMY (112x28 = 4 frames of 28x28, facing RIGHT!)
    //    Frame 0: patrol A, Frame 1: patrol B, Frame 2: charge/telegraph, Frame 3: stunned!
    // -------------------------------------------------------------------------
    private static void generateRamEnemy() throws Exception {
        final int F = 28;
        BufferedImage sheet = new BufferedImage(F * 4, F, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sheet.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        for (int f = 0; f < 4; f++) {
            int ox = f * F;
            int bob = (f == 1) ? -1 : (f == 2 ? 1 : 0);
            int lean = (f == 2) ? 2 : 0;

            // Body colors: warm russet-brown fur + forged iron horned miner helmet!
            Color furDark = c(0x5E2E1F);
            Color furMid  = c(0x8C482E);
            Color furHi   = c(0xB86A44);
            Color hornHi  = c(0xFFF2C2);
            Color hornMid = c(0xD9B568);

            // Sturdy squat ram-beetle torso
            int bx = ox + 5 + lean;
            int by = 12 + bob;
            g.setColor(furDark);
            g.fillRect(bx, by + 5, 14, 6);
            g.setColor(furMid);
            g.fillRect(bx + 1, by + 2, 13, 8);
            g.setColor(furHi);
            g.fillRect(bx + 2, by + 2, 9, 3);

            // Armored iron saddle plate on back (clear visual cue: bounceable with Pogo!)
            g.setColor(IRON_DARK);
            g.fillRect(bx + 2, by, 10, 4);
            g.setColor(IRON_MID);
            g.fillRect(bx + 3, by, 8, 3);
            g.setColor(IRON_HI);
            g.fillRect(bx + 4, by, 6, 1);
            g.setColor(GOLD_BRIGHT);
            g.fillRect(bx + 6, by + 1, 2, 1);

            // Legs (animated trot)
            int leg1 = (f == 1) ? 1 : 0;
            int leg2 = (f == 1) ? 0 : 1;
            g.setColor(furDark);
            g.fillRect(bx + 2, 22 - leg1, 3, 4 + leg1);
            g.fillRect(bx + 10, 22 - leg2, 3, 4 + leg2);
            g.setColor(IRON_DARK);
            g.fillRect(bx + 2, 25 - leg1, 3, 1);
            g.fillRect(bx + 10, 25 - leg2, 3, 1);

            // Iron battering-ram helmet + curved golden-ivory horns pointing RIGHT
            int hx = bx + 11;
            int hy = by + 1 + (f == 2 ? 2 : 0);
            g.setColor(IRON_DARK);
            g.fillRect(hx, hy, 7, 8);
            g.setColor(IRON_MID);
            g.fillRect(hx + 1, hy, 6, 6);
            g.setColor(IRON_HI);
            g.fillRect(hx + 2, hy, 4, 2);

            // Fierce glowing eye (or X/dizzy when stunned)
            if (f == 3) {
                g.setColor(c(0x9BA4B5));
                g.fillRect(hx + 4, hy + 4, 2, 2);
                // Dizzy golden stars overhead!
                g.setColor(GOLD_BRIGHT);
                g.fillRect(ox + 9, 5, 2, 2);
                g.fillRect(ox + 15, 3, 2, 2);
                g.fillRect(ox + 20, 6, 2, 2);
            } else {
                g.setColor(f == 2 ? GOLD_BRIGHT : RED_BRIGHT);
                g.fillRect(hx + 4, hy + 4, 2, 2);
            }

            // Curved forward horns
            g.setColor(hornMid);
            g.fillRect(hx + 6, hy + 2, 4, 3);
            g.fillRect(hx + 8, hy, 3, 3);
            g.setColor(hornHi);
            g.fillRect(hx + 7, hy + 2, 3, 1);
            g.fillRect(hx + 9, hy, 2, 2);

            // Charge telegraph glint on frame 2
            if (f == 2) {
                g.setColor(GOLD_BRIGHT);
                g.fillRect(hx + 8, hy - 3, 2, 2);
                g.fillRect(hx + 10, hy - 1, 2, 2);
            }

            // Crisp 1px #1E1A2B outline around frame
            addPixelOutline(sheet, ox, 0, F, F);
        }

        g.dispose();
        ImageIO.write(sheet, "png", new File(SPRITES_DIR, "ram_hd.png"));
    }

    private static void addPixelOutline(BufferedImage img, int ox, int oy, int cw, int ch) {
        boolean[][] opaque = new boolean[ch][cw];
        for (int y = 0; y < ch; y++)
            for (int x = 0; x < cw; x++)
                opaque[y][x] = ((img.getRGB(ox + x, oy + y) >>> 24) & 0xFF) > 128;

        int outlineRgb = OUTLINE.getRGB();
        int[] dx = {1, -1, 0, 0};
        int[] dy = {0, 0, 1, -1};
        for (int y = 0; y < ch; y++) {
            for (int x = 0; x < cw; x++) {
                if (opaque[y][x]) continue;
                for (int d = 0; d < 4; d++) {
                    int nx = x + dx[d], ny = y + dy[d];
                    if (nx >= 0 && nx < cw && ny >= 0 && ny < ch && opaque[ny][nx]) {
                        img.setRGB(ox + x, oy + y, outlineRgb);
                        break;
                    }
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // 8. QUARRY SFX + WARM 16-BIT CANYON ADVENTURE MELODY (bgm_quarry.wav)
    // -------------------------------------------------------------------------
    private static void generateQuarryAudio() throws Exception {
        // Springy metallic shield pogo bounce
        writeWav("pogo.wav", mix(
            synthSweep(0.16, 310, 880, 0.36, "triangle"),
            synthSweep(0.09, 1180, 1760, 0.20, "sine")
        ));
        // Heavy stony boulder impact
        writeWav("boulder_hit.wav", mix(
            synthSweep(0.14, 150, 58, 0.45, "triangle"),
            synthNoiseDecay(0.12, 0.35, 520)
        ));
        // Ram stun clang + dizzy ping
        writeWav("ram_stun.wav", mix(
            synthSweep(0.14, 240, 110, 0.40, "square"),
            synthSweep(0.22, 660, 990, 0.25, "sine")
        ));
        // Warm rhythmic 16-bit Red Quarry theme (8 bars, 118 BPM, D Mixolydian / D Major)
        writeWav("bgm_quarry.wav", synthQuarryBgm());
    }

    private static double[] synthQuarryBgm() {
        double bpm = 118.0;
        double stepSec = 60.0 / bpm / 2.0; // eighth note
        int totalSteps = 64; // 8 bars
        int stepSamples = (int) Math.round(stepSec * SR);
        int totalSamples = totalSteps * stepSamples;
        double[] out = new double[totalSamples];

        // Sunlit adventure canyon melody in D Mixolydian (D E F# G A B C)
        int[] melody = {
            // Bar 1 (D)            Bar 2 (C)
            62, 0, 66, 69,   74, 0, 72, 69,    72, 0, 71, 69,   67, 0, 64, 0,
            // Bar 3 (G)            Bar 4 (A -> D)
            67, 0, 69, 71,   74, 0, 71, 69,    69, 0, 67, 66,   64, 0, 0,  0,
            // Bar 5 (D)            Bar 6 (C)
            74, 0, 76, 74,   72, 0, 69, 66,    72, 0, 74, 72,   71, 0, 67, 0,
            // Bar 7 (G -> A)       Bar 8 (D cadence)
            67, 0, 71, 74,   76, 74, 72, 71,   69, 0, 66, 69,   62, 0, 0,  0
        };

        int[] bassRoots = { 38, 36, 43, 45, 38, 36, 43, 38 }; // D2, C2, G2, A2, D2, C2, G2, D2
        int[][] chords = {
            {50, 54, 57, 62}, // D
            {48, 52, 55, 60}, // C
            {55, 59, 62, 67}, // G
            {57, 61, 64, 69}, // A
            {50, 54, 57, 62}, // D
            {48, 52, 55, 60}, // C
            {55, 59, 62, 67}, // G
            {50, 54, 57, 62}  // D
        };

        Random rng = new Random(77);
        for (int step = 0; step < totalSteps; step++) {
            int bar = step / 8;
            int beat = step % 8;
            int start = step * stepSamples;

            // 1. Warm pan-flute / ocarina lead
            int mNote = melody[step];
            if (mNote > 0) {
                int len = (step + 1 < totalSteps && melody[step + 1] == 0) ? 2 : 1;
                int nSamp = (int) (len * stepSamples * 0.92);
                double freq = midiToFreq(mNote);
                for (int i = 0; i < nSamp && start + i < totalSamples; i++) {
                    double t = (double) i / SR;
                    double env = Math.min(1.0, i / 360.0) * Math.exp(-t * 2.5)
                               * Math.min(1.0, (nSamp - i) / 420.0);
                    double ph = 2.0 * Math.PI * freq * t;
                    double tri = 2.0 / Math.PI * Math.asin(Math.sin(ph));
                    out[start + i] += (tri * 0.50 + Math.sin(ph) * 0.42 + Math.sin(2 * ph) * 0.08) * env * 0.23;
                }
            }

            // 2. Rhythmic wooden marimba arpeggio (classic sunlit canyon feel!)
            int[] ch = chords[bar];
            int arpIdx = (beat == 0 || beat == 3 || beat == 6) ? 0 : (beat % 4);
            double arpFreq = midiToFreq(ch[arpIdx]);
            int arpLen = (int) (stepSamples * 0.72);
            for (int i = 0; i < arpLen && start + i < totalSamples; i++) {
                double t = (double) i / SR;
                double env = Math.min(1.0, i / 90.0) * Math.exp(-t * 10.5);
                double ph = 2.0 * Math.PI * arpFreq * t;
                double s = Math.sin(ph) * 0.80 + Math.sin(3.98 * ph) * 0.20 * Math.exp(-t * 28.0);
                out[start + i] += s * env * 0.14;
            }

            // 3. Steady warm bass pulse on beats 0, 3, 6
            if (beat == 0 || beat == 3 || beat == 6) {
                int bNote = bassRoots[bar] + (beat == 3 ? 7 : 0);
                double bFreq = midiToFreq(bNote);
                int bLen = stepSamples * 2;
                for (int i = 0; i < bLen && start + i < totalSamples; i++) {
                    double t = (double) i / SR;
                    double env = Math.min(1.0, i / 250.0) * Math.exp(-t * 3.5)
                               * Math.min(1.0, (bLen - i) / 300.0);
                    double ph = 2.0 * Math.PI * bFreq * t;
                    out[start + i] += Math.sin(ph) * env * 0.19;
                }
            }

            // 4. Subtle wooden shaker on off-beats
            if (beat % 2 == 1) {
                int shLen = (int) (0.035 * SR);
                for (int i = 0; i < shLen && start + i < totalSamples; i++) {
                    double env = Math.pow(1.0 - (double) i / shLen, 2.2);
                    out[start + i] += (rng.nextDouble() * 2.0 - 1.0) * env * 0.025;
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
            double env = Math.min(1.0, i / 100.0) * Math.pow(1.0 - t, 1.35);
            double s = "square".equals(wave) ? (Math.sin(phase) >= 0 ? 1.0 : -1.0)
                     : "sine".equals(wave) ? Math.sin(phase)
                     : (2.0 / Math.PI * Math.asin(Math.sin(phase)));
            out[i] = s * env * vol;
        }
        return out;
    }

    private static double[] synthNoiseDecay(double dur, double vol, double cutoffHz) {
        int n = (int) (dur * SR);
        double[] out = new double[n];
        Random r = new Random(54321);
        double lp = 0, alpha = Math.min(1.0, (2.0 * Math.PI * cutoffHz) / SR);
        for (int i = 0; i < n; i++) {
            lp += alpha * ((r.nextDouble() * 2.0 - 1.0) - lp);
            out[i] = lp * Math.pow(1.0 - (double) i / n, 1.8) * vol;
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

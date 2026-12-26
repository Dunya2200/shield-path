import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;

/**
 * Generates unified 1:1 pixel-art assets & audio for:
 *  - Location 4 ("Ветреный перевал"): tiles_wind.png, bg_wind_*.png, wind_whoosh.wav, bgm_wind.wav
 *  - Location 5 ("Вершина Башни"): tiles_tower.png, bg_tower_*.png, bgm_tower.wav
 *  - Final Boss ("Страж Затмения"): boss_guardian.png (192x48 = 4 frames x 48x48),
 *    sun_lantern.png (24x28), boss_hit.wav, boss_roar.wav, bgm_boss.wav
 */
public class World45AssetGenerator {
    private static final File SPRITES_DIR = new File("assets/sprites");
    private static final File SFX_DIR = new File("assets/sfx");
    private static final int SR = 44100;
    private static final Color OUTLINE = c(0x1E1A2B);

    private static Color c(int rgb) {
        return new Color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, 255);
    }

    private static Color ca(int rgb, int a) {
        return new Color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, a);
    }

    public static void main(String[] args) throws Exception {
        SPRITES_DIR.mkdirs();
        SFX_DIR.mkdirs();

        generateWindTileset();
        generateWindParallax();
        generateTowerTileset();
        generateTowerParallax();
        generateBossSpriteSheet();
        generateSunLantern();
        generateNewMechanicSprites();
        generateAudio();

        System.out.println("All Location 4 (Wind Pass), Location 5 (Tower Summit), Final Boss & new mechanic assets generated!");
    }

    // =========================================================================
    // 1. LOCATION 4: WIND PASS TILESET (128x64, exact 8x4 slot layout)
    // =========================================================================
    private static void generateWindTileset() throws Exception {
        Color earth   = c(0x69594D);
        Color earthLo = c(0x57483E);
        Color earthHi = c(0x7D6B5D);
        Color earthDk = c(0x40342D);
        Color earthDp = c(0x2D231E);

        Color capHi   = c(0xF2DB83); // sunlit golden alpine grass
        Color capLt   = c(0xD4B24E);
        Color capMid  = c(0xA68535);
        Color capDk   = c(0x735922);

        Color stHi    = c(0xEDE0CC);
        Color stMid   = c(0xC7B49B);
        Color stDk    = c(0x948069);
        Color stDp    = c(0x635444);

        BufferedImage img = buildBiomeTileset(
            earth, earthLo, earthHi, earthDk, earthDp,
            capHi, capLt, capMid, capDk,
            stHi, stMid, stDk, stDp,
            c(0xFFE985), c(0xE89B35), c(0xD94C4C)
        );
        ImageIO.write(img, "png", new File(SPRITES_DIR, "tiles_wind.png"));
    }

    // =========================================================================
    // 2. LOCATION 5: TOWER SUMMIT TILESET (128x64, exact 8x4 slot layout)
    // =========================================================================
    private static void generateTowerTileset() throws Exception {
        Color earth   = c(0x6D6373); // sunlit warm royal-marble stone interior
        Color earthLo = c(0x5A5061);
        Color earthHi = c(0x82778A);
        Color earthDk = c(0x453C4D);
        Color earthDp = c(0x2E2736);

        Color capHi   = c(0xFFF099); // royal gold-trimmed ivory-crimson summit floor
        Color capLt   = c(0xE8B944);
        Color capMid  = c(0xC2444B);
        Color capDk   = c(0x852935);

        Color stHi    = c(0xFFF6E0); // radiant marble column blocks
        Color stMid   = c(0xDFD0B8);
        Color stDk    = c(0xA8967E);
        Color stDp    = c(0x736455);

        BufferedImage img = buildBiomeTileset(
            earth, earthLo, earthHi, earthDk, earthDp,
            capHi, capLt, capMid, capDk,
            stHi, stMid, stDk, stDp,
            c(0xFFF280), c(0xF5A82E), c(0x61D6FF)
        );
        ImageIO.write(img, "png", new File(SPRITES_DIR, "tiles_tower.png"));
    }

    private static BufferedImage buildBiomeTileset(
            Color e, Color eLo, Color eHi, Color eDk, Color eDp,
            Color cHi, Color cLt, Color cMid, Color cDk,
            Color sHi, Color sMid, Color sDk, Color sDp,
            Color glowBright, Color glowMid, Color accent) {

        BufferedImage img = new BufferedImage(128, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        // Row 0: earth variants (0..2), top cap (3), underside (4), wood platform (5), stone S (6), stone cap (7)
        for (int v = 0; v < 3; v++) drawEarth(g, v * 16, 0, v, e, eLo, eHi, eDk, sMid);
        drawTopCap(g, 48, 0, cHi, cLt, cMid, cDk, eDp);
        drawUnderside(g, 64, 0, eDk, eDp);
        drawPlatform(g, 80, 0, c(0xE0AE72), c(0xAD7340), c(0x704625));
        drawStoneBrick(g, 96, 0, false, sHi, sMid, sDk, sDp);
        drawStoneCap(g, 112, 0, cHi, cLt, cMid);

        // Row 1: weathered stone (0), stone underside (1), bush/banner B (2), sign ! (3), door top (4), door mid (5), open door (6), 4th earth (7)
        drawStoneBrick(g, 0, 16, true, sHi, sMid, sDk, sDp);
        g.setColor(sDp); g.fillRect(16, 29, 16, 2);
        g.setColor(OUTLINE); g.fillRect(16, 31, 16, 1);
        drawBannerProp(g, 32, 16, accent, cHi);
        drawSignpost(g, 48, 16);
        drawDoor(g, 64, 16, true, sHi, sMid, sDk, glowBright, glowMid);
        drawDoor(g, 80, 16, false, sHi, sMid, sDk, glowBright, glowMid);
        drawDoorOpen(g, 96, 16, sDk, sDp);
        drawEarth(g, 112, 16, 3, e, eLo, eHi, eDk, sMid);

        // Row 2: spikes ^ v < > (0..3), wood post | (4), pillar H (5), bg wall w (6), lantern L (7)
        for (int d = 0; d < 4; d++) drawSpikes(g, d * 16, 32, d);
        drawPost(g, 64, 32);
        drawBgPillar(g, 80, 32, sDk, sDp);
        drawBgWall(g, 96, 32, eDk, eDp, sDp);
        drawLantern(g, 112, 32, glowBright, glowMid);

        // Row 3: flowers/crystals F (0), underside (1), auto tuft (2), arch corners (3..4), spike bed (5), extra earth (6..7)
        drawFlowers(g, 0, 48, accent, cHi, cLt);
        drawUnderside(g, 16, 48, eDk, eDp);
        drawTufts(g, 32, 48, cLt, cMid);
        drawArchCorner(g, 48, 48, true, sMid, sDk);
        drawArchCorner(g, 64, 48, false, sMid, sDk);
        drawSpikeBed(g, 80, 48, sMid, sDk, sDp);
        drawEarth(g, 96, 48, 0, e, eLo, eHi, eDk, sMid);
        drawEarth(g, 112, 48, 2, e, eLo, eHi, eDk, sMid);

        g.dispose();
        return img;
    }

    private static void drawEarth(Graphics2D g, int ox, int oy, int v, Color e, Color lo, Color hi, Color dk, Color peb) {
        g.setColor(e);
        g.fillRect(ox, oy, 16, 16);
        if (v == 0) {
            g.setColor(lo); g.fillRect(ox + 2, oy + 5, 5, 3); g.fillRect(ox + 10, oy + 11, 4, 2);
            g.setColor(hi); g.fillRect(ox + 9, oy + 3, 4, 2);
        } else if (v == 1) {
            g.setColor(lo); g.fillRect(ox + 7, oy + 3, 5, 2); g.fillRect(ox + 1, oy + 11, 4, 3);
            g.setColor(hi); g.fillRect(ox + 2, oy + 4, 3, 2);
            g.setColor(dk); g.fillRect(ox + 10, oy + 9, 3, 2);
            g.setColor(peb); g.fillRect(ox + 10, oy + 9, 2, 1);
        } else if (v == 2) {
            g.setColor(lo); g.fillRect(ox + 1, oy + 2, 4, 2); g.fillRect(ox + 8, oy + 8, 5, 3);
            g.setColor(hi); g.fillRect(ox + 5, oy + 13, 4, 2);
        } else {
            g.setColor(lo); g.fillRect(ox + 4, oy + 9, 5, 3); g.fillRect(ox + 11, oy + 2, 4, 2);
            g.setColor(hi); g.fillRect(ox + 1, oy + 7, 3, 2);
            g.setColor(dk); g.fillRect(ox + 12, oy + 12, 2, 1);
        }
    }

    private static void drawTopCap(Graphics2D g, int ox, int oy, Color hi, Color lt, Color mid, Color dk, Color dp) {
        g.setColor(OUTLINE); g.fillRect(ox, oy, 16, 1);
        g.setColor(hi);      g.fillRect(ox, oy + 1, 16, 1);
        g.setColor(lt);      g.fillRect(ox, oy + 2, 16, 2);
        g.setColor(mid);     g.fillRect(ox, oy + 4, 16, 1);
        int[] tufts = {2, 3, 1, 2, 3, 2, 1, 2, 3, 2, 1, 3, 2, 1, 2, 2};
        for (int x = 0; x < 16; x++) {
            int len = tufts[x];
            g.setColor(mid); g.fillRect(ox + x, oy + 5, 1, Math.max(1, len - 1));
            g.setColor(dk);  g.fillRect(ox + x, oy + 4 + len, 1, 1);
            g.setColor(dp);  g.fillRect(ox + x, oy + 5 + len, 1, 1);
        }
    }

    private static void drawUnderside(Graphics2D g, int ox, int oy, Color dk, Color dp) {
        g.setColor(dk); g.fillRect(ox, oy + 12, 16, 2);
        g.setColor(dp); g.fillRect(ox, oy + 14, 16, 1);
        g.setColor(OUTLINE); g.fillRect(ox, oy + 15, 16, 1);
    }

    private static void drawPlatform(Graphics2D g, int ox, int oy, Color hi, Color mid, Color dk) {
        g.setColor(OUTLINE); g.fillRect(ox, oy, 16, 8);
        g.setColor(hi);      g.fillRect(ox, oy + 1, 16, 1);
        g.setColor(mid);     g.fillRect(ox, oy + 2, 16, 3);
        g.setColor(dk);      g.fillRect(ox, oy + 5, 16, 2);
        g.setColor(OUTLINE); g.fillRect(ox + 7, oy + 1, 1, 6);
        g.setColor(c(0xF5D261)); g.fillRect(ox + 2, oy + 3, 2, 1); g.fillRect(ox + 12, oy + 3, 2, 1);
    }

    private static void drawStoneBrick(Graphics2D g, int ox, int oy, boolean w, Color hi, Color mid, Color dk, Color dp) {
        g.setColor(dp); g.fillRect(ox, oy, 16, 16);
        g.setColor(mid);
        g.fillRect(ox, oy + 1, 7, 6); g.fillRect(ox + 8, oy + 1, 8, 6);
        g.fillRect(ox, oy + 8, 3, 7); g.fillRect(ox + 4, oy + 8, 9, 7); g.fillRect(ox + 14, oy + 8, 2, 7);
        g.setColor(hi);
        g.fillRect(ox, oy + 1, 7, 1); g.fillRect(ox + 8, oy + 1, 8, 1);
        g.fillRect(ox + 4, oy + 8, 9, 1); g.fillRect(ox, oy + 8, 3, 1);
        g.setColor(dk);
        g.fillRect(ox, oy + 6, 7, 1); g.fillRect(ox + 8, oy + 6, 8, 1); g.fillRect(ox + 4, oy + 14, 9, 1);
        if (w) {
            g.setColor(dp);
            g.fillRect(ox + 9, oy + 3, 2, 1); g.fillRect(ox + 10, oy + 4, 1, 2); g.fillRect(ox + 6, oy + 11, 2, 1);
        }
    }

    private static void drawStoneCap(Graphics2D g, int ox, int oy, Color hi, Color lt, Color mid) {
        g.setColor(OUTLINE); g.fillRect(ox, oy, 16, 1);
        g.setColor(hi);      g.fillRect(ox + 1, oy + 1, 14, 1);
        g.setColor(lt);      g.fillRect(ox + 1, oy + 2, 14, 1);
        g.setColor(mid);     g.fillRect(ox + 2, oy + 3, 12, 1);
    }

    private static void drawBannerProp(Graphics2D g, int ox, int oy, Color accent, Color trim) {
        g.setColor(OUTLINE); g.fillRect(ox + 6, oy + 2, 4, 14); g.fillRect(ox + 4, oy + 3, 8, 9);
        g.setColor(c(0x9E6B40)); g.fillRect(ox + 7, oy + 3, 2, 13);
        g.setColor(accent); g.fillRect(ox + 5, oy + 4, 6, 7);
        g.setColor(trim);   g.fillRect(ox + 6, oy + 5, 4, 1); g.fillRect(ox + 7, oy + 7, 2, 2);
    }

    private static void drawSignpost(Graphics2D g, int ox, int oy) {
        g.setColor(OUTLINE); g.fillRect(ox + 6, oy + 7, 4, 9); g.fillRect(ox + 2, oy + 2, 12, 7);
        g.setColor(c(0xA66E41)); g.fillRect(ox + 7, oy + 8, 2, 8);
        g.setColor(c(0xD9A46C)); g.fillRect(ox + 3, oy + 3, 10, 5);
        g.setColor(c(0x6E4528)); g.fillRect(ox + 5, oy + 5, 6, 1);
    }

    private static void drawDoor(Graphics2D g, int ox, int oy, boolean top, Color hi, Color mid, Color dk, Color gb, Color gm) {
        g.setColor(OUTLINE); g.fillRect(ox + 3, oy, 10, 16);
        g.setColor(dk);      g.fillRect(ox + 4, oy, 8, 16);
        g.setColor(mid);     g.fillRect(ox + 5, oy, 6, 16);
        g.setColor(hi);      g.fillRect(ox + 5, oy, 2, 16);
        g.setColor(OUTLINE); g.fillRect(ox + 4, oy + 5, 8, 1); g.fillRect(ox + 4, oy + 11, 8, 1);
        if (top) {
            g.setColor(OUTLINE); g.fillRect(ox + 6, oy + 6, 4, 5);
            g.setColor(gm);      g.fillRect(ox + 7, oy + 7, 2, 3);
            g.setColor(gb);      g.fillRect(ox + 7, oy + 7, 1, 2);
        }
    }

    private static void drawDoorOpen(Graphics2D g, int ox, int oy, Color dk, Color dp) {
        g.setColor(OUTLINE); g.fillRect(ox + 3, oy, 2, 16); g.fillRect(ox + 11, oy, 2, 16);
        g.setColor(dp);      g.fillRect(ox + 4, oy, 1, 16); g.fillRect(ox + 11, oy, 1, 16);
    }

    private static void drawSpikes(Graphics2D g, int ox, int oy, int dir) {
        Color iHi = c(0xDCE4F0), iMid = c(0x8D98AB), iDk = c(0x4D5566);
        if (dir == 0) {
            for (int k = 0; k < 3; k++) {
                int sx = ox + 1 + k * 5;
                drawTri(g, sx, oy + 15, sx + 2, oy + 5, sx + 4, oy + 15, OUTLINE);
                g.setColor(iMid); g.fillRect(sx + 1, oy + 10, 2, 5);
                g.setColor(iHi);  g.fillRect(sx + 2, oy + 7, 1, 7);
                g.setColor(iDk);  g.fillRect(sx + 3, oy + 12, 1, 3);
            }
            g.setColor(OUTLINE); g.fillRect(ox, oy + 14, 16, 2);
        } else if (dir == 1) {
            for (int k = 0; k < 3; k++) {
                int sx = ox + 1 + k * 5;
                drawTri(g, sx, oy, sx + 2, oy + 10, sx + 4, oy, OUTLINE);
                g.setColor(iMid); g.fillRect(sx + 1, oy + 1, 2, 5);
                g.setColor(iHi);  g.fillRect(sx + 2, oy + 2, 1, 7);
            }
            g.setColor(OUTLINE); g.fillRect(ox, oy, 16, 2);
        } else if (dir == 2) {
            for (int k = 0; k < 3; k++) {
                int sy = oy + 1 + k * 5;
                drawTri(g, ox + 15, sy, ox + 5, sy + 2, ox + 15, sy + 4, OUTLINE);
                g.setColor(iMid); g.fillRect(ox + 10, sy + 1, 5, 2);
                g.setColor(iHi);  g.fillRect(ox + 7, sy + 2, 7, 1);
            }
            g.setColor(OUTLINE); g.fillRect(ox + 14, oy, 2, 16);
        } else {
            for (int k = 0; k < 3; k++) {
                int sy = oy + 1 + k * 5;
                drawTri(g, ox, sy, ox + 10, sy + 2, ox, sy + 4, OUTLINE);
                g.setColor(iMid); g.fillRect(ox + 1, sy + 1, 5, 2);
                g.setColor(iHi);  g.fillRect(ox + 2, sy + 2, 7, 1);
            }
            g.setColor(OUTLINE); g.fillRect(ox, oy, 2, 16);
        }
    }

    private static void drawTri(Graphics2D g, int x0, int y0, int x1, int y1, int x2, int y2, Color col) {
        g.setColor(col);
        g.fillPolygon(new int[]{x0, x1, x2}, new int[]{y0, y1, y2}, 3);
    }

    private static void drawPost(Graphics2D g, int ox, int oy) {
        g.setColor(OUTLINE); g.fillRect(ox + 5, oy, 6, 16);
        g.setColor(c(0xA66E41)); g.fillRect(ox + 6, oy, 4, 16);
        g.setColor(c(0xD9A46C)); g.fillRect(ox + 6, oy, 1, 16);
    }

    private static void drawBgPillar(Graphics2D g, int ox, int oy, Color dk, Color dp) {
        g.setColor(dp); g.fillRect(ox + 3, oy, 10, 16);
        g.setColor(dk); g.fillRect(ox + 4, oy, 8, 16);
    }

    private static void drawBgWall(Graphics2D g, int ox, int oy, Color dk, Color dp, Color sdp) {
        g.setColor(dp); g.fillRect(ox, oy, 16, 16);
        g.setColor(dk); g.fillRect(ox + 1, oy + 1, 6, 6); g.fillRect(ox + 9, oy + 1, 6, 6);
        g.fillRect(ox + 4, oy + 9, 8, 6);
        g.setColor(sdp); g.fillRect(ox + 1, oy + 1, 6, 1); g.fillRect(ox + 4, oy + 9, 8, 1);
    }

    private static void drawLantern(Graphics2D g, int ox, int oy, Color gb, Color gm) {
        g.setColor(OUTLINE); g.fillRect(ox + 6, oy + 9, 4, 7); g.fillRect(ox + 4, oy + 2, 8, 8);
        g.setColor(c(0x4C5466)); g.fillRect(ox + 7, oy + 10, 2, 6);
        g.setColor(gm); g.fillRect(ox + 5, oy + 3, 6, 6);
        g.setColor(gb); g.fillRect(ox + 6, oy + 4, 4, 4);
        g.setColor(Color.WHITE); g.fillRect(ox + 7, oy + 5, 2, 2);
    }

    private static void drawFlowers(Graphics2D g, int ox, int oy, Color accent, Color hi, Color lt) {
        g.setColor(OUTLINE);
        g.fillRect(ox + 3, oy + 10, 2, 6); g.fillRect(ox + 10, oy + 9, 2, 7);
        g.setColor(lt); g.fillRect(ox + 3, oy + 11, 1, 5); g.fillRect(ox + 10, oy + 10, 1, 6);
        g.setColor(accent); g.fillRect(ox + 2, oy + 9, 3, 3); g.fillRect(ox + 9, oy + 8, 3, 3);
        g.setColor(hi); g.fillRect(ox + 3, oy + 10, 1, 1); g.fillRect(ox + 10, oy + 9, 1, 1);
    }

    private static void drawTufts(Graphics2D g, int ox, int oy, Color lt, Color mid) {
        g.setColor(mid); g.fillRect(ox + 3, oy + 14, 2, 2); g.fillRect(ox + 10, oy + 13, 2, 3);
        g.setColor(lt);  g.fillRect(ox + 3, oy + 13, 1, 2); g.fillRect(ox + 11, oy + 12, 1, 2);
    }

    private static void drawArchCorner(Graphics2D g, int ox, int oy, boolean left, Color mid, Color dk) {
        g.setColor(OUTLINE);
        for (int y = 0; y < 6; y++) {
            int w = 6 - y;
            int x = left ? ox : (ox + 16 - w);
            g.fillRect(x, oy + y, w, 1);
        }
        g.setColor(mid);
        for (int y = 0; y < 4; y++) {
            int w = 4 - y;
            int x = left ? ox : (ox + 16 - w);
            g.fillRect(x, oy + y, w, 1);
        }
        g.setColor(dk);
        g.fillRect(left ? ox : ox + 14, oy + 3, 2, 1);
    }

    private static void drawSpikeBed(Graphics2D g, int ox, int oy, Color mid, Color dk, Color dp) {
        g.setColor(OUTLINE); g.fillRect(ox, oy, 16, 1);
        g.setColor(mid);     g.fillRect(ox, oy + 1, 16, 2);
        g.setColor(dk);      g.fillRect(ox, oy + 3, 16, 2);
        g.setColor(dp);      g.fillRect(ox, oy + 5, 16, 1);
    }

    // =========================================================================
    // 3. PARALLAX BACKGROUNDS (480x270)
    // =========================================================================
    private static void generateWindParallax() throws Exception {
        // Sky: crisp sunlit golden-alpine blue with bright warm sun and sweeping clouds
        BufferedImage sky = new BufferedImage(480, 270, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sky.createGraphics();
        Color[] bands = { c(0x478AC9), c(0x63A6DE), c(0x88C2EB), c(0xB8DBF2), c(0xE8E2C8), c(0xF7DFAA) };
        int bh = 270 / bands.length + 1;
        for (int i = 0; i < bands.length; i++) {
            g.setColor(bands[i]);
            g.fillRect(0, i * bh, 480, bh);
        }
        drawSun(g, 388, 52, c(0xFFFCE0), c(0xFFE787));
        drawWindCloud(g, 42, 46, 78);
        drawWindCloud(g, 195, 32, 92);
        drawWindCloud(g, 290, 74, 68);
        g.dispose();
        ImageIO.write(sky, "png", new File(SPRITES_DIR, "bg_wind_sky.png"));

        // Mountains: layered sunlit amber-slate peaks
        BufferedImage mtn = new BufferedImage(480, 270, BufferedImage.TYPE_INT_ARGB);
        g = mtn.createGraphics();
        drawPeakLayer(g, 155, 65, c(0x9BAAC4), c(0xC2D1E8), 0);
        drawPeakLayer(g, 185, 55, c(0x78829E), c(0x9AA5C2), 37);
        g.dispose();
        ImageIO.write(mtn, "png", new File(SPRITES_DIR, "bg_wind_mountains.png"));

        // Far silhouettes: high mountain pass viaduct + fluttering crimson wind banners!
        BufferedImage far = new BufferedImage(480, 270, BufferedImage.TYPE_INT_ARGB);
        g = far.createGraphics();
        drawPeakLayer(g, 210, 36, c(0x695958), c(0x8C7870), 91);
        for (int x = 36; x < 460; x += 110) {
            g.setColor(c(0x52454A));
            g.fillRect(x, 178, 12, 92);
            g.fillRect(x - 4, 174, 20, 6);
            // Fluttering red-gold wind banner
            g.setColor(c(0xC9444B));
            g.fillRect(x + 12, 180, 22, 7);
            g.fillRect(x + 24, 183, 14, 5);
            g.setColor(c(0xF5D261));
            g.fillRect(x + 12, 182, 18, 2);
        }
        g.dispose();
        ImageIO.write(far, "png", new File(SPRITES_DIR, "bg_wind_far.png"));
    }

    private static void generateTowerParallax() throws Exception {
        // Sky: radiant golden sunrise above the clouds!
        BufferedImage sky = new BufferedImage(480, 270, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sky.createGraphics();
        Color[] bands = { c(0x4E68B5), c(0x7586CC), c(0xA89CD9), c(0xE0B4B8), c(0xF7D09C), c(0xFFF0BE) };
        int bh = 270 / bands.length + 1;
        for (int i = 0; i < bands.length; i++) {
            g.setColor(bands[i]);
            g.fillRect(0, i * bh, 480, bh);
        }
        drawSun(g, 240, 68, c(0xFFFFF0), c(0xFFE066));
        drawWindCloud(g, 48, 54, 72);
        drawWindCloud(g, 342, 48, 84);
        g.dispose();
        ImageIO.write(sky, "png", new File(SPRITES_DIR, "bg_tower_sky.png"));

        // Mountains: golden cloud sea & distant celestial citadel spires
        BufferedImage mtn = new BufferedImage(480, 270, BufferedImage.TYPE_INT_ARGB);
        g = mtn.createGraphics();
        // Distant sunlit cloud bank
        g.setColor(c(0xFFF4D9));
        for (int x = 0; x < 480; x += 28) {
            int r = 18 + (x * 7 % 14);
            g.fillOval(x - 10, 198 - r / 2, r * 2, r + 60);
        }
        // Soaring pale-gold spires
        for (int i = 0; i < 4; i++) {
            int sx = 55 + i * 115;
            int sh = (i % 2 == 0) ? 105 : 85;
            g.setColor(c(0xB8A7C9));
            g.fillRect(sx, 220 - sh, 26, sh + 50);
            drawTri(g, sx - 3, 220 - sh, sx + 13, 220 - sh - 28, sx + 29, 220 - sh, c(0xD99652));
            g.setColor(c(0xFFE999));
            g.fillRect(sx + 10, 220 - sh + 14, 6, 14);
        }
        g.dispose();
        ImageIO.write(mtn, "png", new File(SPRITES_DIR, "bg_tower_mountains.png"));

        // Far: closer golden-marble colonnade & warm cloud billows
        BufferedImage far = new BufferedImage(480, 270, BufferedImage.TYPE_INT_ARGB);
        g = far.createGraphics();
        g.setColor(c(0x8E7D9E));
        g.fillRect(0, 214, 480, 56);
        for (int x = 16; x < 480; x += 48) {
            g.setColor(c(0xA696B5));
            g.fillRect(x, 168, 12, 102);
            g.setColor(c(0xD6C7E0));
            g.fillRect(x + 1, 168, 3, 102);
            g.setColor(c(0xE8B944));
            g.fillRect(x - 2, 166, 16, 4);
        }
        g.dispose();
        ImageIO.write(far, "png", new File(SPRITES_DIR, "bg_tower_far.png"));
    }

    private static void drawSun(Graphics2D g, int cx, int cy, Color core, Color halo) {
        g.setColor(ca(halo.getRGB() & 0xFFFFFF, 70));
        g.fillOval(cx - 32, cy - 32, 64, 64);
        g.setColor(ca(halo.getRGB() & 0xFFFFFF, 145));
        g.fillOval(cx - 21, cy - 21, 42, 42);
        g.setColor(core);
        g.fillOval(cx - 14, cy - 14, 28, 28);
    }

    private static void drawWindCloud(Graphics2D g, int x, int y, int w) {
        g.setColor(c(0xDCEAF5));
        g.fillRect(x + 4, y + 6, w - 8, 9);
        g.setColor(Color.WHITE);
        g.fillRect(x + 8, y + 2, w - 16, 9);
        g.fillRect(x + 16, y - 2, w - 34, 6);
        g.fillRect(x, y + 7, w, 6);
    }

    private static void drawPeakLayer(Graphics2D g, int baseY, int amp, Color fill, Color lit, int seed) {
        double phase = seed * 0.13;
        for (int x = 0; x < 480; x++) {
            double t = (2.0 * Math.PI * x) / 480.0;
            double p1 = Math.sin(t * 2.0 + phase) * 0.55 + Math.sin(t * 5.0 + phase * 1.7) * 0.30 + Math.cos(t * 3.0 - phase) * 0.15;
            int y = baseY - (int) (Math.abs(p1) * amp);
            g.setColor(lit);
            g.fillRect(x, y, 1, 5);
            g.setColor(fill);
            g.fillRect(x, y + 5, 1, 270 - y);
        }
    }

    // =========================================================================
    // 4. FINAL BOSS: "СТРАЖ ЗАТМЕНИЯ" (192x48 = 4 crisp 1:1 frames of 48x48)
    // =========================================================================
    private static void generateBossSpriteSheet() throws Exception {
        BufferedImage img = new BufferedImage(192, 48, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        for (int f = 0; f < 4; f++) {
            drawBossFrame(g, f * 48, 0, f);
        }
        g.dispose();
        ImageIO.write(img, "png", new File(SPRITES_DIR, "boss_guardian.png"));
    }

    private static void drawBossFrame(Graphics2D g, int ox, int oy, int frame) {
        // frame 0=idle/float, 1=telegraph bow charge, 2=slam/charge, 3=stunned
        int bob = (frame == 0) ? 1 : (frame == 2 ? 0 : (frame == 3 ? 2 : 1));
        int y = oy + bob;

        Color capeDk  = c(0x5E1E36);
        Color capeMid = c(0x9C2B46);
        Color capeHi  = c(0xD4485A);
        Color armDk   = c(0x36324A);
        Color armMid  = c(0x5B5578);
        Color armHi   = c(0x8D86B0);
        Color goldDk  = c(0xA66E1E);
        Color goldMid = c(0xE8B238);
        Color goldHi  = c(0xFFF08A);

        // Billowing royal crimson cloak behind torso
        int capeSpread = (frame == 2) ? 4 : 0;
        g.setColor(OUTLINE);
        g.fillRect(ox + 9 - capeSpread, y + 16, 30 + capeSpread * 2, 26);
        g.setColor(capeDk);
        g.fillRect(ox + 10 - capeSpread, y + 17, 28 + capeSpread * 2, 24);
        g.setColor(capeMid);
        g.fillRect(ox + 12 - capeSpread, y + 17, 24 + capeSpread * 2, 21);
        g.setColor(capeHi);
        g.fillRect(ox + 13 - capeSpread, y + 18, 4, 16);

        // Armored boots
        g.setColor(OUTLINE);
        g.fillRect(ox + 15, y + 36, 7, 10);
        g.fillRect(ox + 26, y + 36, 7, 10);
        g.setColor(armMid);
        g.fillRect(ox + 16, y + 37, 5, 8);
        g.fillRect(ox + 27, y + 37, 5, 8);
        g.setColor(goldMid);
        g.fillRect(ox + 16, y + 37, 5, 2);
        g.fillRect(ox + 27, y + 37, 5, 2);

        // Broad armored chestplate & golden belt
        g.setColor(OUTLINE);
        g.fillRect(ox + 12, y + 17, 24, 21);
        g.setColor(armDk);
        g.fillRect(ox + 13, y + 18, 22, 19);
        g.setColor(armMid);
        g.fillRect(ox + 14, y + 18, 20, 15);
        g.setColor(armHi);
        g.fillRect(ox + 15, y + 19, 18, 4);
        // Sun-emblem chest crest
        g.setColor(goldDk);  g.fillRect(ox + 20, y + 23, 8, 8);
        g.setColor(goldMid); g.fillRect(ox + 21, y + 24, 6, 6);
        g.setColor(goldHi);  g.fillRect(ox + 22, y + 25, 4, 4);
        // Belt
        g.setColor(goldMid); g.fillRect(ox + 13, y + 33, 22, 3);
        g.setColor(goldHi);  g.fillRect(ox + 22, y + 33, 4, 3);

        // Massive horned pauldrons
        g.setColor(OUTLINE);
        g.fillRect(ox + 7, y + 15, 9, 10);
        g.fillRect(ox + 32, y + 15, 9, 10);
        g.setColor(goldMid);
        g.fillRect(ox + 8, y + 16, 7, 8);
        g.fillRect(ox + 33, y + 16, 7, 8);
        g.setColor(goldHi);
        g.fillRect(ox + 9, y + 17, 5, 2);
        g.fillRect(ox + 34, y + 17, 5, 2);

        // Helmet & Sun-Crown
        int hx = ox + (frame == 3 ? 17 : 15);
        g.setColor(OUTLINE); g.fillRect(hx, y + 5, 18, 14);
        g.setColor(armMid);  g.fillRect(hx + 1, y + 6, 16, 12);
        g.setColor(armHi);   g.fillRect(hx + 2, y + 7, 14, 3);
        // Golden 3-spike crown
        g.setColor(OUTLINE);
        g.fillRect(hx + 1, y + 1, 4, 6);
        g.fillRect(hx + 7, y,     4, 7);
        g.fillRect(hx + 13, y + 1, 4, 6);
        g.setColor(goldMid);
        g.fillRect(hx + 2, y + 2, 2, 5);
        g.fillRect(hx + 8, y + 1, 2, 6);
        g.fillRect(hx + 14, y + 2, 2, 5);
        g.setColor(goldHi);
        g.fillRect(hx + 8, y + 1, 2, 2);

        // Glowing visor eyes
        g.setColor(OUTLINE); g.fillRect(hx + 3, y + 11, 12, 4);
        Color eyeCol = (frame == 1) ? c(0xFF5533) : (frame == 3 ? c(0x88CCFF) : goldHi);
        g.setColor(eyeCol);
        g.fillRect(hx + 4, y + 12, 4, 2);
        g.fillRect(hx + 10, y + 12, 4, 2);

        // Weapon / Charge telegraph
        if (frame == 1) {
            // Glowing golden-red sun-bolt charging in front
            g.setColor(ca(0xFF8833, 180));
            g.fillOval(ox + 2, y + 18, 12, 12);
            g.setColor(goldHi);
            g.fillOval(ox + 5, y + 21, 6, 6);
        } else if (frame == 2) {
            // Shockwave golden aura beneath boots
            g.setColor(ca(0xFFD24C, 200));
            g.fillRect(ox + 8, y + 44, 32, 3);
        } else if (frame == 3) {
            // Stun stars circling crown
            g.setColor(goldHi);
            g.fillRect(ox + 10, y + 3, 3, 3);
            g.fillRect(ox + 35, y + 5, 3, 3);
            g.fillRect(ox + 22, y - 1, 3, 3);
        }
    }

    // =========================================================================
    // 5. SUN LANTERN ("СОЛНЕЧНЫЙ ФОНАРЬ", 24x28)
    // =========================================================================
    private static void generateSunLantern() throws Exception {
        BufferedImage img = new BufferedImage(24, 28, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        // Soft warm radiant aura
        g.setColor(ca(0xFFE066, 75));  g.fillOval(0, 2, 24, 24);
        g.setColor(ca(0xFFF499, 130)); g.fillOval(3, 5, 18, 18);

        // Ornate golden lantern frame
        g.setColor(OUTLINE);
        g.fillRect(9, 1, 6, 4);
        g.fillRect(6, 4, 12, 4);
        g.fillRect(5, 8, 14, 14);
        g.fillRect(7, 22, 10, 4);

        g.setColor(c(0xE8AD30));
        g.fillRect(10, 2, 4, 2);
        g.fillRect(7, 5, 10, 2);
        g.fillRect(6, 9, 12, 12);
        g.fillRect(8, 23, 8, 2);

        // Glowing sunlit core inside lantern
        g.setColor(c(0xFFF07C)); g.fillRect(8, 10, 8, 10);
        g.setColor(Color.WHITE); g.fillRect(9, 11, 6, 8);
        // Filigree bars
        g.setColor(c(0xB8771D)); g.fillRect(11, 10, 2, 10);

        g.dispose();
        ImageIO.write(img, "png", new File(SPRITES_DIR, "sun_lantern.png"));
    }

    // =========================================================================
    // 5b. NEW MECHANIC 1:1 SPRITES (Shield Glide, Wind Ring, Crumble, Prisms)
    // =========================================================================
    private static void generateNewMechanicSprites() throws Exception {
        // 1. shield_glide.png (26x10): radiant arched wind-shield wing held overhead while gliding!
        BufferedImage glide = new BufferedImage(26, 10, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = glide.createGraphics();
        g.setColor(OUTLINE);
        g.fillRect(3, 1, 20, 6);
        g.fillRect(1, 3, 24, 5);
        g.setColor(c(0xB8771D));
        g.fillRect(2, 4, 22, 3);
        g.setColor(c(0xE8B238));
        g.fillRect(4, 2, 18, 4);
        g.setColor(c(0xFFF08A));
        g.fillRect(6, 2, 14, 2);
        g.setColor(c(0x88F0FF));
        g.fillRect(11, 3, 4, 2);
        // Subtle sunlit wind wisps at wingtips
        g.setColor(ca(0xFFFFFF, 210));
        g.fillRect(0, 6, 3, 1);
        g.fillRect(23, 6, 3, 1);
        g.dispose();
        ImageIO.write(glide, "png", new File(SPRITES_DIR, "shield_glide.png"));

        // 2. crumble_plank.png (16x10): cracked weathered alpine stone slab ('X')
        BufferedImage cr = new BufferedImage(16, 10, BufferedImage.TYPE_INT_ARGB);
        g = cr.createGraphics();
        g.setColor(OUTLINE); g.fillRect(0, 0, 16, 10);
        g.setColor(c(0x9C8973)); g.fillRect(1, 1, 14, 7);
        g.setColor(c(0xD9C6AD)); g.fillRect(1, 1, 14, 2);
        g.setColor(c(0x6E5D4D)); g.fillRect(1, 6, 14, 3);
        // Deep jagged cracks so players instantly recognize crumbling slabs!
        g.setColor(OUTLINE);
        g.fillRect(5, 1, 1, 3); g.fillRect(6, 3, 1, 4); g.fillRect(5, 7, 1, 2);
        g.fillRect(11, 1, 1, 4); g.fillRect(10, 4, 1, 3);
        g.dispose();
        ImageIO.write(cr, "png", new File(SPRITES_DIR, "crumble_plank.png"));

        // 3. wind_ring.png (22x22): sunlit golden-white floating Wind Boost Ring ('@')
        BufferedImage ring = new BufferedImage(22, 22, BufferedImage.TYPE_INT_ARGB);
        g = ring.createGraphics();
        g.setColor(ca(0xFFF08A, 90));
        g.fillOval(1, 1, 20, 20);
        g.setColor(OUTLINE);
        g.drawOval(2, 2, 17, 17);
        g.drawOval(5, 5, 11, 11);
        g.setColor(c(0xE8B238));
        g.drawOval(3, 3, 15, 15);
        g.setColor(c(0xFFF499));
        g.drawOval(4, 4, 13, 13);
        // Bright wind-gust chevrons inside center
        g.setColor(Color.WHITE);
        g.fillRect(9, 8, 2, 2); g.fillRect(11, 10, 2, 2); g.fillRect(9, 12, 2, 2);
        g.dispose();
        ImageIO.write(ring, "png", new File(SPRITES_DIR, "wind_ring.png"));

        // 4. prism_slash.png ('/') & prism_backslash.png ('\') (18x18 golden sun-mirror prisms!)
        ImageIO.write(buildPrism(true), "png", new File(SPRITES_DIR, "prism_slash.png"));
        ImageIO.write(buildPrism(false), "png", new File(SPRITES_DIR, "prism_backslash.png"));
    }

    private static BufferedImage buildPrism(boolean slash) {
        BufferedImage img = new BufferedImage(18, 18, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        // Ornate golden corner brackets + crisp 45-degree reflective crystal mirror bar
        for (int i = 2; i <= 15; i++) {
            int x = slash ? i : (17 - i);
            int y = 17 - i;
            g.setColor(OUTLINE);
            g.fillRect(x - 2, y - 2, 5, 5);
        }
        for (int i = 2; i <= 15; i++) {
            int x = slash ? i : (17 - i);
            int y = 17 - i;
            g.setColor(c(0xE8B238));
            g.fillRect(x - 1, y - 1, 3, 3);
        }
        for (int i = 3; i <= 14; i++) {
            int x = slash ? i : (17 - i);
            int y = 17 - i;
            g.setColor(c(0x98F5FF));
            g.fillRect(x, y, 2, 2);
            g.setColor(Color.WHITE);
            g.fillRect(x, y, 1, 1);
        }
        // Golden end caps
        int x0 = slash ? 2 : 13, y0 = 13;
        int x1 = slash ? 13 : 2, y1 = 2;
        g.setColor(OUTLINE); g.fillRect(x0 - 1, y0 - 1, 5, 5); g.fillRect(x1 - 1, y1 - 1, 5, 5);
        g.setColor(c(0xFFF08A)); g.fillRect(x0, y0, 3, 3); g.fillRect(x1, y1, 3, 3);
        g.dispose();
        return img;
    }

    // =========================================================================
    // 6. AUDIO (WAV SFX & CHIRPY SUNLIT BIOME MELODIES)
    // =========================================================================
    private static void generateAudio() throws Exception {
        // wind_whoosh.wav (0.28s airy sweep)
        short[] wind = new short[(int) (SR * 0.28)];
        long seed = 918273645L;
        for (int i = 0; i < wind.length; i++) {
            double t = (double) i / SR;
            double env = Math.sin(Math.PI * i / wind.length) * 0.36;
            seed = seed * 6364136223846793005L + 1;
            double n = ((seed >> 33) / (double) Integer.MAX_VALUE);
            double whistle = Math.sin(2 * Math.PI * (340 + 420 * (t / 0.28)) * t) * 0.35;
            wind[i] = clamp((n * 0.35 + whistle) * env);
        }
        writeWav(new File(SFX_DIR, "wind_whoosh.wav"), wind);

        // boss_hit.wav (0.25s heroic metallic gong + crunch)
        short[] bhit = new short[(int) (SR * 0.25)];
        for (int i = 0; i < bhit.length; i++) {
            double t = (double) i / SR;
            double env = Math.exp(-t * 14.0);
            double s = Math.sin(2 * Math.PI * (220 - 110 * t) * t) * 0.6
                     + Math.sin(2 * Math.PI * 587 * t) * 0.4 * Math.exp(-t * 22.0);
            bhit[i] = clamp(s * env * 0.72);
        }
        writeWav(new File(SFX_DIR, "boss_hit.wav"), bhit);

        // boss_roar.wav (0.42s deep dramatic horn)
        short[] roar = new short[(int) (SR * 0.42)];
        for (int i = 0; i < roar.length; i++) {
            double t = (double) i / SR;
            double env = Math.min(1.0, t * 20.0) * Math.exp(-t * 4.5);
            double f = 140 - 45 * t;
            double s = Math.signum(Math.sin(2 * Math.PI * f * t)) * 0.35
                     + Math.sin(2 * Math.PI * (f * 1.5) * t) * 0.4;
            roar[i] = clamp(s * env * 0.65);
        }
        writeWav(new File(SFX_DIR, "boss_roar.wav"), roar);

        // bgm_wind.wav — bright soaring alpine adventure melody (G major)
        int[] windMel = { 67, 71, 74, 79, 78, 74, 71, 74, 69, 72, 76, 81, 79, 76, 74, 71 };
        int[] windBas = { 43, 43, 47, 47, 50, 50, 47, 47, 45, 45, 48, 48, 50, 50, 43, 43 };
        writeWav(new File(SFX_DIR, "bgm_wind.wav"), synthLoop(windMel, windBas, 0.24, true));

        // bgm_tower.wav — noble sunlit sky-citadel anthem (D major)
        int[] towMel  = { 62, 66, 69, 74, 73, 69, 71, 74, 76, 74, 73, 71, 69, 66, 67, 69 };
        int[] towBas  = { 38, 38, 42, 42, 45, 45, 47, 47, 40, 40, 45, 45, 42, 42, 45, 38 };
        writeWav(new File(SFX_DIR, "bgm_tower.wav"), synthLoop(towMel, towBas, 0.25, true));

        // bgm_boss.wav — energetic heroic duel theme (E minor / Dorian)
        int[] bosMel  = { 64, 67, 71, 76, 74, 71, 69, 71, 64, 67, 71, 79, 78, 76, 74, 71 };
        int[] bosBas  = { 40, 40, 40, 43, 45, 45, 47, 47, 40, 40, 40, 43, 47, 47, 45, 47 };
        writeWav(new File(SFX_DIR, "bgm_boss.wav"), synthLoop(bosMel, bosBas, 0.19, false));
    }

    private static short[] synthLoop(int[] mel, int[] bas, double stepSec, boolean bright) {
        int stepSamples = (int) (SR * stepSec);
        short[] out = new short[mel.length * stepSamples];
        for (int idx = 0; idx < mel.length; idx++) {
            double fm = 440.0 * Math.pow(2.0, (mel[idx] - 69) / 12.0);
            double fb = 440.0 * Math.pow(2.0, (bas[idx] - 69) / 12.0);
            for (int i = 0; i < stepSamples; i++) {
                double t = (double) i / SR;
                double envM = Math.min(1.0, t * 50.0) * Math.exp(-t * (bright ? 3.8 : 5.2));
                double envB = Math.min(1.0, t * 40.0) * Math.exp(-t * 2.5);
                double lead = bright
                    ? (Math.sin(2 * Math.PI * fm * t) * 0.65 + Math.sin(4 * Math.PI * fm * t) * 0.25)
                    : (Math.signum(Math.sin(2 * Math.PI * fm * t)) * 0.38 + Math.sin(2 * Math.PI * fm * t) * 0.35);
                double bass = Math.sin(2 * Math.PI * fb * t) * 0.45;
                out[idx * stepSamples + i] = clamp((lead * envM * 0.48 + bass * envB * 0.42));
            }
        }
        return out;
    }

    private static short clamp(double v) {
        int s = (int) (v * 32767.0);
        if (s > 32767) return 32767;
        if (s < -32768) return -32768;
        return (short) s;
    }

    private static void writeWav(File file, short[] samples) throws IOException {
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(file)))) {
            int dataLen = samples.length * 2;
            out.writeBytes("RIFF");
            writeLE(out, 36 + dataLen);
            out.writeBytes("WAVEfmt ");
            writeLE(out, 16);
            writeLEShort(out, (short) 1);
            writeLEShort(out, (short) 1);
            writeLE(out, SR);
            writeLE(out, SR * 2);
            writeLEShort(out, (short) 2);
            writeLEShort(out, (short) 16);
            out.writeBytes("data");
            writeLE(out, dataLen);
            for (short s : samples) writeLEShort(out, s);
        }
    }

    private static void writeLE(DataOutputStream out, int v) throws IOException {
        out.write(v & 0xFF); out.write((v >> 8) & 0xFF); out.write((v >> 16) & 0xFF); out.write((v >> 24) & 0xFF);
    }

    private static void writeLEShort(DataOutputStream out, short v) throws IOException {
        out.write(v & 0xFF); out.write((v >> 8) & 0xFF);
    }
}

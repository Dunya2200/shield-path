import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;

/**
 * Post-processes Nano Banana sprites into 1:1 true pixel-grid sizes matching 16x16 world tiles
 * (zero mixels!), plus draws 100% authentic chunky pixel-art touch buttons (no Flash-game gloss!).
 */
public class SpriteProcessor {
    private static final File SPRITES_DIR = new File("assets/sprites");

    public static void main(String[] args) throws Exception {
        if (args.length < 3) {
            System.out.println("Usage: SpriteProcessor <raw_hero.jpg> <raw_archer.jpg> <raw_props.jpg>");
            System.exit(1);
        }
        SPRITES_DIR.mkdirs();

        processHero(new File(args[0]));
        processArcher(new File(args[1]));
        processProps(new File(args[2]));
        generatePixelTouchButtons();

        System.out.println("1:1 true pixel-art sprites and chunky pixel UI buttons generated cleanly!");
    }

    // -------------------------------------------------------------------------
    // Chroma-key removal with flood-fill + anti-magenta fringe despill
    // -------------------------------------------------------------------------
    private static BufferedImage removeMagentaBackground(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        boolean[][] bg = new boolean[h][w];
        int[][] rgb = new int[h][w];

        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++)
                rgb[y][x] = src.getRGB(x, y);

        ArrayDeque<int[]> q = new ArrayDeque<>();
        for (int x = 0; x < w; x++) {
            if (isMagenta(rgb[0][x], 45)) { bg[0][x] = true; q.add(new int[]{x, 0}); }
            if (isMagenta(rgb[h - 1][x], 45)) { bg[h - 1][x] = true; q.add(new int[]{x, h - 1}); }
        }
        for (int y = 0; y < h; y++) {
            if (isMagenta(rgb[y][0], 45)) { bg[y][0] = true; q.add(new int[]{0, y}); }
            if (isMagenta(rgb[y][w - 1], 45)) { bg[y][w - 1] = true; q.add(new int[]{w - 1, y}); }
        }

        int[] dx = {1, -1, 0, 0};
        int[] dy = {0, 0, 1, -1};
        while (!q.isEmpty()) {
            int[] cur = q.poll();
            int cx = cur[0], cy = cur[1];
            for (int d = 0; d < 4; d++) {
                int nx = cx + dx[d], ny = cy + dy[d];
                if (nx >= 0 && nx < w && ny >= 0 && ny < h && !bg[ny][nx]) {
                    if (isMagenta(rgb[ny][nx], 58)) {
                        bg[ny][nx] = true;
                        q.add(new int[]{nx, ny});
                    }
                }
            }
        }

        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++)
                if (!bg[y][x] && isStrongMagenta(rgb[y][x])) bg[y][x] = true;

        boolean[][] fringe = new boolean[h][w];
        for (int y = 1; y < h - 1; y++) {
            for (int x = 1; x < w - 1; x++) {
                if (bg[y][x]) continue;
                boolean touchesBg = bg[y - 1][x] || bg[y + 1][x] || bg[y][x - 1] || bg[y][x + 1];
                if (touchesBg && isSlightlyMagenta(rgb[y][x])) fringe[y][x] = true;
            }
        }

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (bg[y][x] || fringe[y][x]) {
                    out.setRGB(x, y, 0);
                } else {
                    int p = rgb[y][x];
                    boolean touchesBg = (y > 0 && (bg[y - 1][x] || fringe[y - 1][x]))
                                     || (y < h - 1 && (bg[y + 1][x] || fringe[y + 1][x]))
                                     || (x > 0 && (bg[y][x - 1] || fringe[y][x - 1]))
                                     || (x < w - 1 && (bg[y][x + 1] || fringe[y][x + 1]));
                    if (touchesBg) {
                        int r = (p >> 16) & 0xFF, g = (p >> 8) & 0xFF, b = p & 0xFF;
                        if (r > g + 25 && b > g + 25) {
                            r = Math.min(r, Math.max(g + 8, 30));
                            b = Math.min(b, Math.max(g + 8, 38));
                            p = (0xFF << 24) | (r << 16) | (g << 8) | b;
                        }
                    }
                    out.setRGB(x, y, 0xFF000000 | (p & 0x00FFFFFF));
                }
            }
        }
        return out;
    }

    private static boolean isMagenta(int argb, int threshold) {
        int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
        return (Math.min(r, b) - g) > threshold && r > 120 && b > 120;
    }

    private static boolean isStrongMagenta(int argb) {
        int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
        return r > 180 && b > 180 && g < 110 && (Math.min(r, b) - g) > 85;
    }

    private static boolean isSlightlyMagenta(int argb) {
        int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
        return (Math.min(r, b) - g) > 22 && r > 90 && b > 90;
    }

    private static Rectangle findContentBounds(BufferedImage img, int x0, int y0, int cw, int ch) {
        int minX = cw, minY = ch, maxX = -1, maxY = -1;
        for (int y = 0; y < ch; y++) {
            for (int x = 0; x < cw; x++) {
                if (((img.getRGB(x0 + x, y0 + y) >>> 24) & 0xFF) > 128) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }
        if (maxX < minX) return new Rectangle(0, 0, 1, 1);
        return new Rectangle(x0 + minX, y0 + minY, maxX - minX + 1, maxY - minY + 1);
    }

    /** Crisp pixel-art downsample using area averaging + hard alpha + subtle color quantization */
    private static void blitPixel(BufferedImage dest, BufferedImage src, Rectangle b,
                                  int dx, int dy, int dw, int dh) {
        for (int py = 0; py < dh; py++) {
            int sy0 = b.y + (int) Math.floor(py * (double) b.height / dh);
            int sy1 = Math.max(sy0 + 1, b.y + (int) Math.floor((py + 1) * (double) b.height / dh));
            for (int px = 0; px < dw; px++) {
                int sx0 = b.x + (int) Math.floor(px * (double) b.width / dw);
                int sx1 = Math.max(sx0 + 1, b.x + (int) Math.floor((px + 1) * (double) b.width / dw));

                long rSum = 0, gSum = 0, bSum = 0;
                int opaque = 0, total = 0;
                for (int sy = sy0; sy < sy1 && sy < src.getHeight(); sy++) {
                    for (int sx = sx0; sx < sx1 && sx < src.getWidth(); sx++) {
                        int p = src.getRGB(sx, sy);
                        total++;
                        if (((p >>> 24) & 0xFF) > 128) {
                            opaque++;
                            rSum += (p >> 16) & 0xFF;
                            gSum += (p >> 8) & 0xFF;
                            bSum += p & 0xFF;
                        }
                    }
                }
                if (total > 0 && opaque * 2 >= total) {
                    int r = (int) (rSum / opaque);
                    int g = (int) (gSum / opaque);
                    int bl = (int) (bSum / opaque);
                    // Crisp 16-bit palette quantization (step 16) for unified retro punch!
                    r = Math.min(255, ((r + 8) / 16) * 16);
                    g = Math.min(255, ((g + 8) / 16) * 16);
                    bl = Math.min(255, ((bl + 8) / 16) * 16);
                    int tx = dx + px, ty = dy + py;
                    if (tx >= 0 && tx < dest.getWidth() && ty >= 0 && ty < dest.getHeight()) {
                        dest.setRGB(tx, ty, (0xFF << 24) | (r << 16) | (g << 8) | bl);
                    }
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // 1. HERO: True 28x28 crisp pixel-art sheet (1:1 match with 16x16 world tiles!)
    // -------------------------------------------------------------------------
    private static void processHero(File rawFile) throws Exception {
        BufferedImage clean = removeMagentaBackground(ImageIO.read(rawFile));
        int cellW = clean.getWidth() / 3;
        int cellH = clean.getHeight() / 2;

        final int F = 28;
        BufferedImage sheet = new BufferedImage(F * 6, F, BufferedImage.TYPE_INT_ARGB);

        Rectangle[] boxes = new Rectangle[6];
        int maxH = 1;
        for (int i = 0; i < 6; i++) {
            boxes[i] = findContentBounds(clean, (i % 3) * cellW, (i / 3) * cellH, cellW, cellH);
            if (i != 5 && boxes[i].height > maxH) maxH = boxes[i].height;
        }
        double baseScale = 23.0 / maxH;

        for (int i = 0; i < 6; i++) {
            Rectangle b = boxes[i];
            double s = baseScale;
            if (b.width * s > 24.0) s = 24.0 / b.width;
            if (b.height * s > 24.0) s = 24.0 / b.height;
            int dw = Math.max(1, (int) Math.round(b.width * s));
            int dh = Math.max(1, (int) Math.round(b.height * s));
            int dx = i * F + (F - dw) / 2;
            int dy = F - 2 - dh; // Exact pixel feet baseline with room for 1px bottom outline!
            blitPixel(sheet, clean, b, dx, dy, dw, dh);
            addPixelOutline(sheet, i * F, 0, F, F);
        }
        ImageIO.write(sheet, "png", new File(SPRITES_DIR, "hero_hd.png"));
    }

    // -------------------------------------------------------------------------
    // 2. GOBLIN ARCHER: True 28x28 crisp pixel-art sheet (1:1 match!)
    // -------------------------------------------------------------------------
    private static void processArcher(File rawFile) throws Exception {
        BufferedImage clean = removeMagentaBackground(ImageIO.read(rawFile));
        int cellW = clean.getWidth() / 4;
        int cellH = clean.getHeight();

        final int F = 28;
        BufferedImage sheet = new BufferedImage(F * 4, F, BufferedImage.TYPE_INT_ARGB);

        Rectangle[] boxes = new Rectangle[4];
        int maxH = 1;
        for (int i = 0; i < 4; i++) {
            boxes[i] = findContentBounds(clean, i * cellW, 0, cellW, cellH);
            if (boxes[i].height > maxH) maxH = boxes[i].height;
        }
        double baseScale = 22.0 / maxH;

        for (int i = 0; i < 4; i++) {
            Rectangle b = boxes[i];
            double s = baseScale;
            if (b.width * s > 24.0) s = 24.0 / b.width;
            int dw = Math.max(1, (int) Math.round(b.width * s));
            int dh = Math.max(1, (int) Math.round(b.height * s));
            int dx = i * F + (F - dw) / 2;
            int dy = F - 2 - dh;
            blitPixel(sheet, clean, b, dx, dy, dw, dh);
            addPixelOutline(sheet, i * F, 0, F, F);
        }
        ImageIO.write(sheet, "png", new File(SPRITES_DIR, "archer_hd.png"));
    }

    // -------------------------------------------------------------------------
    // 3. PROPS at exact 1:1 world pixel density: Gate 32x44, Crystal 18x18, Target 18x18
    // -------------------------------------------------------------------------
    private static void processProps(File rawFile) throws Exception {
        BufferedImage clean = removeMagentaBackground(ImageIO.read(rawFile));
        int cellW = clean.getWidth() / 3;
        int cellH = clean.getHeight();

        // Note: compact 28x32 exit_gate.png is owned exclusively by AssetGenerator.java

        // Crystal (18x18)
        Rectangle bCrys = findContentBounds(clean, cellW, 0, cellW, cellH);
        BufferedImage crys = new BufferedImage(18, 18, BufferedImage.TYPE_INT_ARGB);
        blitFit(crys, clean, bCrys, 18, 18, true);
        addPixelOutline(crys, 0, 0, 18, 18);
        ImageIO.write(crys, "png", new File(SPRITES_DIR, "crystal_hd.png"));

        // Target Medallion (18x18) — Idle (Ruby) & Active (Emerald)
        Rectangle bTarg = findContentBounds(clean, cellW * 2, 0, cellW, cellH);
        BufferedImage targIdle = new BufferedImage(18, 18, BufferedImage.TYPE_INT_ARGB);
        blitFit(targIdle, clean, bTarg, 18, 18, false);
        addPixelOutline(targIdle, 0, 0, 18, 18);
        ImageIO.write(targIdle, "png", new File(SPRITES_DIR, "target_idle.png"));

        BufferedImage targActive = new BufferedImage(18, 18, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 18; y++) {
            for (int x = 0; x < 18; x++) {
                int p = targIdle.getRGB(x, y);
                if (((p >>> 24) & 0xFF) == 0) continue;
                int r = (p >> 16) & 0xFF, g = (p >> 8) & 0xFF, b = p & 0xFF;
                if (Math.hypot(x - 8.5, y - 8.5) < 4.5 && r > g + 25) {
                    p = (0xFF << 24) | (Math.min(255, g + 30) << 16) | (Math.min(255, r + 25) << 8) | Math.min(255, b + 30);
                }
                targActive.setRGB(x, y, p);
            }
        }
        ImageIO.write(targActive, "png", new File(SPRITES_DIR, "target_active.png"));
    }

    private static void blitFit(BufferedImage dest, BufferedImage src, Rectangle b, int w, int h, boolean bottomAlign) {
        double s = Math.min((w - 3.0) / b.width, (h - 3.0) / b.height);
        int dw = Math.max(1, (int) Math.round(b.width * s));
        int dh = Math.max(1, (int) Math.round(b.height * s));
        int dx = (w - dw) / 2;
        int dy = bottomAlign ? (h - 2 - dh) : (h - dh) / 2;
        blitPixel(dest, src, b, dx, dy, dw, dh);
    }

    /** Adds a crisp 1px dark retro outline around opaque sprite pixels (Celeste/Shovel Knight style) */
    private static void addPixelOutline(BufferedImage img, int ox, int oy, int cw, int ch) {
        boolean[][] opaque = new boolean[ch][cw];
        for (int y = 0; y < ch; y++)
            for (int x = 0; x < cw; x++)
                opaque[y][x] = ((img.getRGB(ox + x, oy + y) >>> 24) & 0xFF) > 128;

        int outlineRgb = 0xFF1E1A2B;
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
    // 4. 100% AUTHENTIC PIXEL-ART TOUCH BUTTONS (110x44 = 5 cols x 2 rows of 22x22)
    //    NO antialiasing, NO gradients, NO Flash-game gloss! Pure crisp retro pixels!
    // -------------------------------------------------------------------------
    private static void generatePixelTouchButtons() throws Exception {
        final int S = 22;
        BufferedImage img = new BufferedImage(S * 5, S * 2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        Color outline   = new Color(24, 20, 34, 240);
        Color[] body    = { c(0x3B465E, 215), c(0x3B465E, 215), c(0x3B465E, 210), c(0x9C6B21, 225), c(0x2F7A47, 225) };
        Color[] hi      = { c(0x6D7E9E, 235), c(0x6D7E9E, 235), c(0x6D7E9E, 235), c(0xF5CE5B, 245), c(0x73D47E, 245) };
        Color[] lo      = { c(0x232A3B, 235), c(0x232A3B, 235), c(0x232A3B, 235), c(0x5E3D12, 240), c(0x1D4D2D, 240) };
        Color[] bodyP   = { c(0x5B6E94, 245), c(0x5B6E94, 245), c(0x5B6E94, 245), c(0xD99E2B, 250), c(0x47AD62, 250) };

        for (int row = 0; row < 2; row++) {
            boolean pressed = (row == 1);
            for (int col = 0; col < 5; col++) {
                int ox = col * S;
                int oy = row * S;
                int shift = pressed ? 1 : 0;

                // Pixel drop shadow (when unpressed)
                if (!pressed) {
                    g.setColor(new Color(14, 12, 22, 165));
                    drawPixelRoundedBox(g, ox + 1, oy + 2, 20, 19);
                }

                // 1px dark outer pixel border
                g.setColor(outline);
                drawPixelRoundedBox(g, ox + 1, oy + 1 + shift, 20, 19);

                // Main button face
                g.setColor(pressed ? bodyP[col] : body[col]);
                g.fillRect(ox + 2, oy + 2 + shift, 18, 17);

                // Crisp 1px pixel bevel (top/left highlight, bottom/right shade)
                g.setColor(pressed ? lo[col] : hi[col]);
                g.fillRect(ox + 3, oy + 2 + shift, 16, 1);
                g.fillRect(ox + 2, oy + 3 + shift, 1, 15);

                g.setColor(pressed ? hi[col] : lo[col]);
                g.fillRect(ox + 3, oy + 18 + shift, 16, 1);
                g.fillRect(ox + 19, oy + 3 + shift, 1, 15);

                // Corner accent pixels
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
        Color fg = pressed ? Color.WHITE : c(0xF5F2E6, 255);

        if (col == 0) { // Pixel LEFT triangle
            for (int i = 0; i < 5; i++) {
                g.setColor(sh); g.fillRect(cx - 4 + i, cy - i + 1, 1, i * 2 + 1);
                g.setColor(fg); g.fillRect(cx - 4 + i, cy - i, 1, i * 2 + 1);
            }
            g.setColor(sh); g.fillRect(cx + 1, cy - 1, 3, 4);
            g.setColor(fg); g.fillRect(cx + 1, cy - 2, 3, 4);
        } else if (col == 1) { // Pixel RIGHT triangle
            for (int i = 0; i < 5; i++) {
                g.setColor(sh); g.fillRect(cx + 3 - i, cy - i + 1, 1, i * 2 + 1);
                g.setColor(fg); g.fillRect(cx + 3 - i, cy - i, 1, i * 2 + 1);
            }
            g.setColor(sh); g.fillRect(cx - 4, cy - 1, 3, 4);
            g.setColor(fg); g.fillRect(cx - 4, cy - 2, 3, 4);
        } else if (col == 2) { // Pixel UP arrow
            for (int i = 0; i < 5; i++) {
                g.setColor(sh); g.fillRect(cx - i, cy - 3 + i + 1, i * 2 + 1, 1);
                g.setColor(fg); g.fillRect(cx - i, cy - 3 + i, i * 2 + 1, 1);
            }
            g.setColor(sh); g.fillRect(cx - 1, cy + 2, 3, 3);
            g.setColor(fg); g.fillRect(cx - 1, cy + 1, 3, 3);
        } else if (col == 3) { // Chunky Pixel SHIELD
            int sx = cx - 5, sy = cy - 5;
            g.setColor(sh);
            g.fillRect(sx, sy, 10, 7);
            g.fillRect(sx + 1, sy + 7, 8, 2);
            g.fillRect(sx + 2, sy + 9, 6, 2);
            g.fillRect(sx + 4, sy + 11, 2, 1);
            // Gold rim
            g.setColor(c(0xFFF07C, 255));
            g.fillRect(sx + 1, sy + 1, 8, 6);
            g.fillRect(sx + 2, sy + 7, 6, 2);
            g.fillRect(sx + 3, sy + 9, 4, 1);
            // Blue inner shield + gold cross
            g.setColor(c(0x3D6CB9, 255));
            g.fillRect(sx + 2, sy + 2, 6, 5);
            g.fillRect(sx + 3, sy + 7, 4, 2);
            g.setColor(c(0xFFF07C, 255));
            g.fillRect(sx + 4, sy + 2, 2, 7);
            g.fillRect(sx + 2, sy + 4, 6, 2);
        } else if (col == 4) { // Chunky Pixel JUMP (double pixel chevron)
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

    private static Color c(int rgb, int a) {
        return new Color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, a);
    }
}

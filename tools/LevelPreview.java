import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.List;

/**
 * Renders 1:1 visual previews of ALL 10 levels matching WorldRenderer's exact 2-pass order
 * (unified warm earth, thin wooden ledges '=', and Exit Gate 'E' strictly in front of 'w' walls).
 */
public class LevelPreview {
    public static void main(String[] args) throws Exception {
        File outDir = new File(args[0]);
        outDir.mkdirs();

        BufferedImage tiles = ImageIO.read(new File("assets/sprites/tiles_forest.png"));
        BufferedImage sky   = ImageIO.read(new File("assets/sprites/bg_sky.png"));
        BufferedImage mtn   = ImageIO.read(new File("assets/sprites/bg_mountains.png"));
        BufferedImage trees = ImageIO.read(new File("assets/sprites/bg_trees_far.png"));
        BufferedImage hero  = ImageIO.read(new File("assets/sprites/hero_hd.png"));
        BufferedImage arch  = ImageIO.read(new File("assets/sprites/archer_hd.png"));
        BufferedImage gate  = ImageIO.read(new File("assets/sprites/exit_gate.png"));
        BufferedImage crys  = ImageIO.read(new File("assets/sprites/crystal_hd.png"));
        BufferedImage targ  = ImageIO.read(new File("assets/sprites/target_idle.png"));

        for (int idx = 1; idx <= 10; idx++) {
            String name = String.format("loc1_%02d", idx);
            List<String> grid = parseGrid(new File("assets/levels/" + name + ".json"));
            int h = grid.size(), w = grid.get(0).length();
            int padX = 48;
            BufferedImage canvas = new BufferedImage(w * 16 + padX * 2, h * 16, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = canvas.createGraphics();
            g.drawImage(sky, 0, 0, canvas.getWidth(), canvas.getHeight(), null);
            g.drawImage(mtn, 0, 0, 480, 270, null);
            g.drawImage(mtn, 480, 0, 480, 270, null);
            g.drawImage(trees, 0, 0, 480, 270, null);
            g.drawImage(trees, 480, 0, 480, 270, null);

            // Outer unified earth border
            for (int ty = 0; ty < h; ty++) {
                for (int tx = -3; tx < w + 3; tx++) {
                    if (tx >= 0 && tx < w) continue;
                    int sv = surfaceVariant(tx, ty);
                    if (sv == 3) drawTile(g, tiles, 7, 1, padX + tx * 16, ty * 16);
                    else drawTile(g, tiles, sv, 0, padX + tx * 16, ty * 16);
                }
            }

            // PASS 1: Background walls ('w'), solid terrain ('#', 'S', '='), arch corbels
            for (int r = 0; r < h; r++) {
                for (int c = 0; c < w; c++) {
                    char ch = grid.get(r).charAt(c);
                    int px = padX + c * 16, py = r * 16;
                    if (ch == 'w' || ((ch == 'E' || ch == 'D' || ch == 'L')
                            && (at(grid, c - 1, r) == 'w' || at(grid, c + 1, r) == 'w' || at(grid, c, r - 1) == 'w'))) {
                        drawTile(g, tiles, 6, 2, px, py);
                    }
                    if (ch == '#') {
                        boolean topOpen = !solid(at(grid, c, r - 1));
                        boolean botOpen = !solid(at(grid, c, r + 1));
                        boolean lOpen = !solid(at(grid, c - 1, r));
                        boolean rOpen = !solid(at(grid, c + 1, r));
                        int sv = surfaceVariant(c, r);
                        if (sv == 3) drawTile(g, tiles, 7, 1, px, py);
                        else drawTile(g, tiles, sv, 0, px, py);
                        if (botOpen) drawTile(g, tiles, 4, 0, px, py);
                        if (topOpen) {
                            if (at(grid, c, r - 1) == '^') drawTile(g, tiles, 5, 3, px, py);
                            else drawTile(g, tiles, 3, 0, px, py);
                        }
                        g.setColor(new Color(0x1E, 0x1A, 0x2B));
                        if (lOpen) g.fillRect(px, py, 1, 16);
                        if (rOpen) g.fillRect(px + 15, py, 1, 16);
                    } else if (ch == 'S') {
                        drawTile(g, tiles, 6, 0, px, py);
                        if (!solid(at(grid, c, r + 1))) drawTile(g, tiles, 1, 1, px, py);
                        if (!solid(at(grid, c, r - 1))) drawTile(g, tiles, 7, 0, px, py);
                        g.setColor(new Color(0x1E, 0x1A, 0x2B));
                        if (!solid(at(grid, c - 1, r))) g.fillRect(px, py, 1, 16);
                        if (!solid(at(grid, c + 1, r))) g.fillRect(px + 15, py, 1, 16);
                    } else if (ch == '=') {
                        drawTile(g, tiles, 5, 0, px, py);
                        g.setColor(new Color(0x1E, 0x1A, 0x2B));
                        if (at(grid, c - 1, r) != '=') g.fillRect(px, py, 1, 8);
                        if (at(grid, c + 1, r) != '=') g.fillRect(px + 15, py, 1, 8);
                    } else if (ch == '.' && r > 1 && solid(at(grid, c, r - 1))) {
                        if (solid(at(grid, c - 1, r)) && !solid(at(grid, c + 1, r))) drawTile(g, tiles, 3, 3, px, py);
                        else if (solid(at(grid, c + 1, r)) && !solid(at(grid, c - 1, r))) drawTile(g, tiles, 4, 3, px, py);
                    }
                }
            }

            // PASS 2: Foreground props, spikes, doors, portal E, crystals, targets, characters
            for (int r = 0; r < h; r++) {
                for (int c = 0; c < w; c++) {
                    char ch = grid.get(r).charAt(c);
                    int px = padX + c * 16, py = r * 16;
                    if (ch == 'L') drawTile(g, tiles, 7, 2, px, py);
                    else if (ch == 'B') drawTile(g, tiles, 2, 1, px, py);
                    else if (ch == '!') drawTile(g, tiles, 3, 1, px, py);
                    else if (ch == 'F') drawTile(g, tiles, 0, 3, px, py);
                    else if (ch == '^') drawTile(g, tiles, 0, 2, px, py);
                    else if (ch == 'D') drawTile(g, tiles, at(grid, c, r - 1) == 'D' ? 5 : 4, 1, px, py);
                    else if (ch == 'E') g.drawImage(gate, px - 6, py - 16, null);
                    else if (ch == 'C') g.drawImage(crys, px - 1, py - 1, null);
                    else if (ch == 'T') g.drawImage(targ, px - 1, py - 1, null);
                    else if (ch == 'P') g.drawImage(hero, px - 6, py - 12, px + 22, py + 16, 0, 0, 28, 28, null);
                    else if (ch == 'A') g.drawImage(arch, px + 22, py - 12, px - 6, py + 16, 0, 0, 28, 28, null);
                    else if (ch == 'a') g.drawImage(arch, px - 6, py - 12, px + 22, py + 16, 0, 0, 28, 28, null);
                }
            }
            g.dispose();

            BufferedImage scaled = new BufferedImage(canvas.getWidth() * 2, canvas.getHeight() * 2, BufferedImage.TYPE_INT_ARGB);
            Graphics2D sg = scaled.createGraphics();
            sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            sg.drawImage(canvas, 0, 0, scaled.getWidth(), scaled.getHeight(), null);
            sg.dispose();
            ImageIO.write(scaled, "png", new File(outDir, "preview_" + name + ".png"));
        }
        System.out.println("All 10 level previews rendered!");
    }

    private static void drawTile(Graphics2D g, BufferedImage tiles, int col, int row, int dx, int dy) {
        g.drawImage(tiles, dx, dy, dx + 16, dy + 16, col * 16, row * 16, col * 16 + 16, row * 16 + 16, null);
    }

    private static char at(List<String> g, int c, int r) {
        if (r < 0 || r >= g.size() || c < 0 || c >= g.get(0).length()) return '#';
        return g.get(r).charAt(c);
    }

    private static boolean solid(char c) { return c == '#' || c == 'S' || c == '='; }

    private static int surfaceVariant(int x, int y) {
        int h = (x * 374761393) ^ (y * 668265263);
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= (h >>> 16);
        int m = Math.abs(h) % 10;
        if (m == 0) return 1;
        if (m <= 3) return 0;
        if (m <= 6) return 2;
        return 3;
    }

    private static List<String> parseGrid(File f) throws Exception {
        String content = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        int idx = content.indexOf("\"grid\"");
        int s = content.indexOf('[', idx);
        int e = content.indexOf(']', s);
        String body = content.substring(s + 1, e);
        List<String> rows = new ArrayList<>();
        int pos = 0;
        while (true) {
            int q1 = body.indexOf('"', pos);
            if (q1 < 0) break;
            int q2 = body.indexOf('"', q1 + 1);
            rows.add(body.substring(q1 + 1, q2));
            pos = q2 + 1;
        }
        return rows;
    }
}

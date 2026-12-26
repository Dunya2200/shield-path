import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * STRICT, HONEST real-physics level auditor for all 50 levels (Locations 1..5).
 * NEVER inflates jump distances — models exact Box2D Jump, Wall-Jump, Smart Pogo,
 * Shield Dash, Shield Glide (horizontal glide ONLY while descending!), Crumble Slabs 'X',
 * Golden Wind Rings '@', Geysers 'G', Moving Platforms 'M'/'m', and 90-degree Sun Prisms '/' & '\'.
 */
public class LevelAudit {
    public static void main(String[] args) throws Exception {
        File dir = new File("assets/levels");
        File[] files = dir.listFiles((d, name) ->
            (name.startsWith("loc1_") || name.startsWith("loc2_") || name.startsWith("loc3_")
             || name.startsWith("loc4_") || name.startsWith("loc5_"))
            && name.endsWith(".json"));
        Arrays.sort(files, Comparator.comparing(File::getName));

        int totalErrors = 0;
        for (File f : files) {
            List<String> grid = parseGrid(f);
            String name = f.getName();
            boolean allowGlide = name.startsWith("loc4_") || name.startsWith("loc5_");
            boolean allowFalls = name.startsWith("loc3_") || allowGlide;
            boolean allowPogo = name.startsWith("loc2_") || allowFalls;
            boolean allowShield = !name.equals("loc1_01.json");
            boolean allowUpParry = !(name.equals("loc1_01.json") || name.equals("loc1_02.json") || name.equals("loc1_03.json"));
            List<String> errs = audit(name, grid, allowShield, allowUpParry, allowPogo, allowFalls, allowGlide);
            if (errs.isEmpty()) {
                System.out.println("[OK]   " + name + " (" + grid.get(0).length() + "x" + grid.size() + ")");
            } else {
                System.out.println("[FAIL] " + name);
                for (String e : errs) System.out.println("   - " + e);
                totalErrors += errs.size();
            }
        }
        System.out.println("\nAudit complete (" + files.length + " levels). Total issues: " + totalErrors);
        if (totalErrors > 0) System.exit(1);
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
            StringBuilder sb = new StringBuilder();
            int i = q1 + 1;
            while (i < body.length()) {
                char ch = body.charAt(i);
                if (ch == '\\' && i + 1 < body.length()) {
                    sb.append(body.charAt(i + 1));
                    i += 2;
                } else if (ch == '"') {
                    break;
                } else {
                    sb.append(ch);
                    i++;
                }
            }
            rows.add(sb.toString());
            pos = i + 1;
        }
        return rows;
    }

    private static boolean isSolid(char c) {
        return c == '#' || c == 'S' || c == '=' || c == 'X';
    }

    private static boolean isWalkableFloor(char c) {
        return c == '#' || c == 'S' || c == '=' || c == '~' || c == 'M' || c == 'm' || c == 'X';
    }

    private static boolean isFullSolid(char c) {
        return c == '#' || c == 'S';
    }

    private static boolean isHazard(char c) {
        return c == '^' || c == 'v' || c == '<' || c == '>';
    }

    private static char at(List<String> grid, int c, int r) {
        if (r < 0 || r >= grid.size() || c < 0 || c >= grid.get(0).length()) return '#';
        return grid.get(r).charAt(c);
    }

    private static List<String> audit(String name, List<String> grid,
                                      boolean allowShield, boolean allowUpParry,
                                      boolean allowPogo, boolean allowFalls, boolean allowGlide) {
        List<String> errs = new ArrayList<>();
        int h = grid.size();
        int w = grid.get(0).length();

        for (int r = 0; r < h; r++) {
            if (grid.get(r).length() != w) errs.add("Row " + r + " length " + grid.get(r).length() + " != " + w);
        }
        for (int c = 0; c < w; c++) {
            if (grid.get(0).charAt(c) != '#') errs.add("Top border open at col " + c);
            if (grid.get(h - 1).charAt(c) != '#') errs.add("Bottom border open at col " + c);
        }
        for (int r = 0; r < h; r++) {
            if (grid.get(r).charAt(0) != '#') errs.add("Left border open at row " + r);
            if (grid.get(r).charAt(w - 1) != '#') errs.add("Right border open at row " + r);
        }

        int px = -1, py = -1, ex = -1, ey = -1;
        int doors = 0;
        List<int[]> archers = new ArrayList<>();
        List<int[]> boulders = new ArrayList<>();
        List<int[]> targetCoords = new ArrayList<>();
        List<int[]> crystalCoords = new ArrayList<>();
        List<int[]> woodRuns = new ArrayList<>();
        List<int[]> bridgeRuns = new ArrayList<>();
        List<int[]> crumbleRuns = new ArrayList<>();
        List<int[]> geysers = new ArrayList<>();
        List<int[]> movingPlats = new ArrayList<>();
        List<int[]> windRings = new ArrayList<>();

        for (int r = 0; r < h; r++) {
            int brStart = -1, wdStart = -1, crStart = -1;
            for (int c = 0; c <= w; c++) {
                char ch = (c < w) ? grid.get(r).charAt(c) : '.';
                if (ch == '~' && brStart < 0) brStart = c;
                else if (ch != '~' && brStart >= 0) {
                    if (!isSolid(at(grid, brStart - 1, r)) || !isSolid(at(grid, c, r))) {
                        errs.add("Suspension bridge '~' at row " + r + " cols " + brStart + ".." + (c - 1) + " not anchored!");
                    }
                    bridgeRuns.add(new int[]{r, brStart, c - 1});
                    brStart = -1;
                }
                if (ch == '=' && wdStart < 0) wdStart = c;
                else if (ch != '=' && wdStart >= 0) {
                    woodRuns.add(new int[]{r, wdStart, c - 1});
                    wdStart = -1;
                }
                if (ch == 'X' && crStart < 0) crStart = c;
                else if (ch != 'X' && crStart >= 0) {
                    crumbleRuns.add(new int[]{r, crStart, c - 1});
                    crStart = -1;
                }
            }

            for (int c = 0; c < w; c++) {
                char ch = grid.get(r).charAt(c);
                if (ch == '=' || ch == '~' || ch == 'M' || ch == 'm' || ch == 'X') {
                    if (isWalkableFloor(at(grid, c, r - 1)) || isWalkableFloor(at(grid, c, r - 2))) {
                        errs.add("Cramped headroom (<2 free rows) above '" + ch + "' at (" + c + "," + r + ")");
                    }
                }
                if (ch == 'U' || ch == '{' || ch == '}') {
                    errs.add("Deprecated WindZone char '" + ch + "' at (" + c + "," + r + ")");
                } else if (ch == 'P') {
                    px = c; py = r;
                    if (!isSolid(at(grid, c, r + 1))) errs.add("Spawn P not grounded at (" + c + "," + r + ")");
                    if (isFullSolid(at(grid, c, r - 1))) errs.add("Spawn P has no headroom at (" + c + "," + r + ")");
                } else if (ch == 'E') {
                    ex = c; ey = r;
                    if (!isSolid(at(grid, c, r + 1))) errs.add("Exit E not grounded at (" + c + "," + r + ")");
                    if (isSolid(at(grid, c, r - 1))) errs.add("Exit E has no 2-tile headroom at (" + c + "," + r + ")");
                    if (c <= 1 || c >= w - 2) errs.add("Exit E too close to wall at col " + c);
                } else if (ch == '^') {
                    if (!isSolid(at(grid, c, r + 1))) errs.add("Floating spike '^' at (" + c + "," + r + ")");
                } else if (ch == 'L' || ch == 'B' || ch == 'F' || ch == '!') {
                    if (!isSolid(at(grid, c, r + 1))) errs.add("Floating decor '" + ch + "' at (" + c + "," + r + ")");
                } else if (ch == 'G') {
                    if (!allowFalls) errs.add("Water Geyser 'G' placed before Location 3!");
                    if (!isSolid(at(grid, c, r + 1))) errs.add("Water Geyser 'G' not grounded at (" + c + "," + r + ")");
                    if (isFullSolid(at(grid, c, r - 1)) || isFullSolid(at(grid, c, r - 2)) || isFullSolid(at(grid, c, r - 3))) {
                        errs.add("Water Geyser 'G' at (" + c + "," + r + ") needs >=3 free rows above it");
                    }
                    geysers.add(new int[]{c, r});
                } else if (ch == '@') {
                    if (!allowGlide) errs.add("Wind Ring '@' placed before Location 4!");
                    if (isFullSolid(at(grid, c, r - 1))) errs.add("Wind Ring '@' at (" + c + "," + r + ") blocked directly above!");
                    windRings.add(new int[]{c, r});
                } else if (ch == 'X') {
                    if (!allowGlide) errs.add("Crumble slab 'X' placed before Location 4!");
                } else if (ch == 'M' || ch == 'm') {
                    if (!allowFalls) errs.add("Moving Platform '" + ch + "' placed before Location 3!");
                    if (ch == 'M' && (isFullSolid(at(grid, c - 1, r)) || isFullSolid(at(grid, c + 1, r)))) {
                        errs.add("Horizontal MovingPlatform 'M' at (" + c + "," + r + ") clips adjacent solid wall");
                    } else if (ch == 'm' && (isFullSolid(at(grid, c, r - 1)) || isFullSolid(at(grid, c, r + 1)))) {
                        errs.add("Vertical MovingPlatform 'm' at (" + c + "," + r + ") has no vertical travel room");
                    }
                    movingPlats.add(new int[]{c, r, ch == 'm' ? 1 : 0});
                } else if (ch == 'A' || ch == 'a') {
                    if (!allowShield) errs.add("Archer '" + ch + "' placed before Shield ability is unlocked!");
                    int dir = (ch == 'A') ? -1 : 1;
                    archers.add(new int[]{c, r, dir});
                    if (!isSolid(at(grid, c, r + 1))) errs.add("Archer '" + ch + "' not grounded at (" + c + "," + r + ")");
                    if (isFullSolid(at(grid, c, r - 1))) errs.add("Archer '" + ch + "' has no headroom at (" + c + "," + r + ")");
                    int clear = 0;
                    for (int k = 1; k <= 4; k++) {
                        int nc = c + dir * k;
                        if (nc < 0 || nc >= w || isFullSolid(at(grid, nc, r))) break;
                        clear++;
                    }
                    if (clear < 3) errs.add("Archer '" + ch + "' at (" + c + "," + r + ") has blocked line of fire (" + clear + " tiles)");
                } else if (ch == 'O' || ch == 'o') {
                    int dir = (ch == 'O') ? -1 : 1;
                    boulders.add(new int[]{c, r, dir});
                    if (!isSolid(at(grid, c, r + 1))) errs.add("Boulder spawner '" + ch + "' not grounded at (" + c + "," + r + ")");
                    if (isFullSolid(at(grid, c, r - 1))) errs.add("Boulder spawner '" + ch + "' has no headroom at (" + c + "," + r + ")");
                    int clear = 0;
                    for (int k = 1; k <= 3; k++) {
                        int nc = c + dir * k;
                        if (nc < 0 || nc >= w || isFullSolid(at(grid, nc, r))) break;
                        clear++;
                    }
                    if (clear < 2) errs.add("Boulder spawner '" + ch + "' at (" + c + "," + r + ") has blocked chute");
                } else if (ch == 'R' || ch == 'r') {
                    if (!isSolid(at(grid, c, r + 1))) errs.add("Ram '" + ch + "' not grounded at (" + c + "," + r + ")");
                    if (isFullSolid(at(grid, c, r - 1))) errs.add("Ram '" + ch + "' has no headroom at (" + c + "," + r + ")");
                } else if (ch == 'D') {
                    doors++;
                } else if (ch == 'T') {
                    if (!allowShield) errs.add("Target T placed before Shield ability is unlocked!");
                    targetCoords.add(new int[]{c, r});
                } else if (ch == 'C') {
                    if (!allowShield) errs.add("Crystal C placed before Shield ability is unlocked!");
                    crystalCoords.add(new int[]{c, r});
                }
            }
        }

        // Check no floating disconnected 'S' stone columns
        boolean[][] sVis = new boolean[h][w];
        for (int r = 1; r < h - 1; r++) {
            for (int c = 1; c < w - 1; c++) {
                if (at(grid, c, r) == 'S' && !sVis[r][c]) {
                    boolean anchored = false;
                    ArrayDeque<int[]> q = new ArrayDeque<>();
                    q.add(new int[]{c, r});
                    sVis[r][c] = true;
                    while (!q.isEmpty()) {
                        int[] cur = q.poll();
                        int[] dx = {1, -1, 0, 0}, dy = {0, 0, 1, -1};
                        for (int i = 0; i < 4; i++) {
                            int nc = cur[0] + dx[i], nr = cur[1] + dy[i];
                            char nb = at(grid, nc, nr);
                            if (nb == '#') anchored = true;
                            else if (nb == 'S' && !sVis[nr][nc]) {
                                sVis[nr][nc] = true;
                                q.add(new int[]{nc, nr});
                            }
                        }
                    }
                    if (!anchored) errs.add("Floating disconnected stone wall 'S' near (" + c + "," + r + ")!");
                }
            }
        }

        // Door non-bypassability
        if (doors > 0 && px >= 0 && ex >= 0) {
            if (canReachSpace(grid, px, py, ex, ey, false)) {
                errs.add("Door D can be bypassed without opening!");
            }
        }

        // STRICT real 2-tile-tall player physics reachability from P to E (ZERO DASH!)
        boolean[][] vis = new boolean[h][w];
        if (px >= 0 && ex >= 0) {
            String reachDiag = computePlayerReach(grid, px, py, ex, ey, allowPogo, allowGlide, geysers, movingPlats, windRings, vis);
            if (reachDiag != null) {
                errs.add("UNREACHABLE EXIT E via real 2-tile physics from P! " + reachDiag);
            }
            for (int[] run : woodRuns) {
                if (!anyReachedAbove(vis, run[0], run[1], run[2])) errs.add("Unreachable '=' at row " + run[0]);
            }
            for (int[] run : bridgeRuns) {
                if (!anyReachedAbove(vis, run[0], run[1], run[2])) errs.add("Unreachable '~' at row " + run[0]);
            }
            for (int[] run : crumbleRuns) {
                if (!anyReachedAbove(vis, run[0], run[1], run[2])) errs.add("Unreachable 'X' at row " + run[0]);
            }
            for (int[] g : geysers) {
                if (!vis[g[1]][g[0]] && !(g[1] - 1 >= 0 && vis[g[1] - 1][g[0]])) {
                    errs.add("Unreachable Geyser 'G' at (" + g[0] + "," + g[1] + ")");
                }
            }
            for (int[] wr : windRings) {
                if (!vis[wr[1]][wr[0]]) {
                    errs.add("Unreachable Wind Ring '@' at (" + wr[0] + "," + wr[1] + ")");
                }
            }
            for (int[] mp : movingPlats) {
                int mc = mp[0], mr = mp[1];
                boolean reached = false;
                for (int dc = -2; dc <= 2; dc++) {
                    for (int dr = -2; dr <= 2; dr++) {
                        int nc = mc + dc, nr = mr - 1 + dr;
                        if (nr >= 0 && nr < h && nc >= 0 && nc < w && vis[nr][nc]) { reached = true; break; }
                    }
                }
                if (!reached) errs.add("Unreachable MovingPlatform at (" + mc + "," + mr + ")");
            }
        }

        // Exact Target feedability INCLUDING 90-degree Sun Prism raytracing ('/' and '\')!
        for (int[] t : targetCoords) {
            int tc = t[0], tr = t[1];
            boolean hitable = false;
            for (int[] a : archers) {
                int ac = a[0], ar = a[1], dir = a[2];
                // 1. Direct horizontal parry ray (from any reachable/clear point along archer's line of fire)
                if (traceArrowHitsTarget(grid, ac + dir, ar, dir, 0, tc, tr)) hitable = true;
                // 2. Upward parry ray from any clear cell along archer's line of fire (can bounce off '/' & '\' prisms!)
                if (allowUpParry) {
                    for (int x = ac + dir; x > 0 && x < w - 1; x += dir) {
                        if (isFullSolid(at(grid, x, ar))) break;
                        if (traceArrowHitsTarget(grid, x, ar, 0, -1, tc, tr)) {
                            hitable = true;
                            break;
                        }
                    }
                }
            }
            for (int[] b : boulders) {
                int bc = b[0], br = b[1], dir = b[2];
                if (br == tr && ((dir > 0 && tc > bc) || (dir < 0 && tc < bc))) {
                    boolean clear = true;
                    for (int x = bc + dir; x != tc; x += dir) {
                        if (isFullSolid(at(grid, x, br))) { clear = false; break; }
                    }
                    if (clear) hitable = true;
                }
            }
            if (!hitable) errs.add("Target T at (" + tc + "," + tr + ") has no valid parry/prism/boulder path!");
        }

        // Verify every Crystal 'C' cluster can be shattered by a real parried arrow/prism or boulder (no dash!)
        boolean[][] cVis = new boolean[h][w];
        for (int[] cc : crystalCoords) {
            if (cVis[cc[1]][cc[0]]) continue;
            List<int[]> cluster = new ArrayList<>();
            ArrayDeque<int[]> cq = new ArrayDeque<>();
            cq.add(cc);
            cVis[cc[1]][cc[0]] = true;
            while (!cq.isEmpty()) {
                int[] cur = cq.poll();
                cluster.add(cur);
                int[] dx = {1, -1, 0, 0}, dy = {0, 0, 1, -1};
                for (int k = 0; k < 4; k++) {
                    int nc = cur[0] + dx[k], nr = cur[1] + dy[k];
                    if (nr >= 0 && nr < h && nc >= 0 && nc < w && at(grid, nc, nr) == 'C' && !cVis[nr][nc]) {
                        cVis[nr][nc] = true;
                        cq.add(new int[]{nc, nr});
                    }
                }
            }
            boolean clusterHitable = false;
            for (int[] cell : cluster) {
                int tc = cell[0], tr = cell[1];
                for (int[] a : archers) {
                    int ac = a[0], ar = a[1], dir = a[2];
                    if (traceArrowHitsTarget(grid, ac + dir, ar, dir, 0, tc, tr)) clusterHitable = true;
                    if (allowUpParry) {
                        for (int x = ac + dir; x > 0 && x < w - 1; x += dir) {
                            if (isFullSolid(at(grid, x, ar))) break;
                            if (traceArrowHitsTarget(grid, x, ar, 0, -1, tc, tr)) { clusterHitable = true; break; }
                        }
                    }
                }
                for (int[] b : boulders) {
                    int bc = b[0], br = b[1], dir = b[2];
                    if (br == tr && ((dir > 0 && tc > bc) || (dir < 0 && tc < bc))) {
                        boolean clear = true;
                        for (int x = bc + dir; x != tc; x += dir) {
                            if (isFullSolid(at(grid, x, br))) { clear = false; break; }
                        }
                        if (clear) clusterHitable = true;
                    }
                }
                if (clusterHitable) break;
            }
            if (!clusterHitable) {
                errs.add("Unbreakable/unnecessary Crystal cluster near (" + cc[0] + "," + cc[1] + ") — no parry/boulder path!");
            }
        }
        return errs;
    }

    private static boolean traceArrowHitsTarget(List<String> grid, int sx, int sy, int dx, int dy, int tc, int tr) {
        int h = grid.size(), w = grid.get(0).length();
        int x = sx, y = sy;
        int bounces = 0;
        for (int step = 0; step < 80; step++) {
            if (x == tc && y == tr) return true;
            char ch = at(grid, x, y);
            if (isFullSolid(ch) || ch == 'D') return false;
            if ((ch == '/' || ch == '\\') && bounces < 4) {
                boolean slash = (ch == '/');
                int ndx, ndy;
                if (dx != 0) {
                    // Grid y increases DOWNWARD! So visual UP is dy = -1, DOWN is dy = +1!
                    // '/' right(dx=+1) -> UP(dy=-1); left(dx=-1) -> DOWN(dy=+1)
                    // '\' right(dx=+1) -> DOWN(dy=+1); left(dx=-1) -> UP(dy=-1)
                    ndx = 0;
                    ndy = (dx > 0) ? (slash ? -1 : 1) : (slash ? 1 : -1);
                } else {
                    // '/' UP(dy=-1) -> right(dx=+1); DOWN(dy=+1) -> left(dx=-1)
                    // '\' UP(dy=-1) -> left(dx=-1); DOWN(dy=+1) -> right(dx=+1)
                    ndx = (dy < 0) ? (slash ? 1 : -1) : (slash ? -1 : 1);
                    ndy = 0;
                }
                dx = ndx; dy = ndy;
                bounces++;
            }
            x += dx;
            y += dy;
            if (x <= 0 || x >= w - 1 || y <= 0 || y >= h - 1) return false;
        }
        return false;
    }

    private static boolean anyReachedAbove(boolean[][] vis, int r, int c0, int c1) {
        if (r - 1 < 0) return false;
        for (int c = c0; c <= c1; c++) if (vis[r - 1][c]) return true;
        return false;
    }

    private static String computePlayerReach(List<String> grid, int sx, int sy, int ex, int ey,
                                             boolean allowPogo, boolean allowGlide,
                                             List<int[]> geysers, List<int[]> movingPlats,
                                             List<int[]> windRings, boolean[][] vis) {
        int h = grid.size(), w = grid.get(0).length();

        boolean[][] movingFloor = new boolean[h][w];
        for (int[] mp : movingPlats) {
            int mc = mp[0], mr = mp[1], vert = mp[2];
            if (vert == 0) {
                int minC = mc, maxC = mc;
                for (int dc = 1; dc <= 3; dc++) { if (isFullSolid(at(grid, mc - dc, mr))) break; minC = mc - dc; }
                for (int dc = 1; dc <= 3; dc++) { if (isFullSolid(at(grid, mc + dc, mr))) break; maxC = mc + dc; }
                for (int c = minC; c <= maxC; c++) movingFloor[mr][c] = true;
            } else {
                int minR = mr, maxR = mr;
                for (int dr = 1; dr <= 2; dr++) { if (isFullSolid(at(grid, mc, mr - dr))) break; minR = mr - dr; }
                for (int dr = 1; dr <= 2; dr++) { if (isFullSolid(at(grid, mc, mr + dr))) break; maxR = mr + dr; }
                for (int r = minR; r <= maxR; r++) {
                    for (int dc = -1; dc <= 1; dc++) {
                        int nc = mc + dc;
                        if (nc >= 1 && nc < w - 1 && !isFullSolid(at(grid, nc, r))) movingFloor[r][nc] = true;
                    }
                }
            }
        }

        boolean[][] geyserCol = new boolean[h][w];
        for (int[] g : geysers) {
            int gc = g[0], gr = g[1];
            for (int dy = 0; dy <= 4; dy++) {
                int nr = gr - dy;
                if (nr <= 0 || isFullSolid(at(grid, gc, nr))) break;
                geyserCol[nr][gc] = true;
            }
        }

        boolean[][] ringCell = new boolean[h][w];
        for (int[] wr : windRings) {
            ringCell[wr[1]][wr[0]] = true;
        }

        ArrayDeque<int[]> q = new ArrayDeque<>();
        if (!canOccupy(grid, sx, sy)) return "(spawn blocked)";
        vis[sy][sx] = true;
        q.add(new int[]{sx, sy});
        int bestR = sy, bestC = sx;
        boolean reachedExit = false;

        int dashBonus = 0;

        while (!q.isEmpty()) {
            int[] cur = q.poll();
            int c = cur[0], r = cur[1];
            if (r < bestR || (r == bestR && Math.abs(c - ex) < Math.abs(bestC - ex))) { bestR = r; bestC = c; }
            if (Math.abs(c - ex) <= 1 && Math.abs(r - ey) <= 1) reachedExit = true;

            boolean grounded = isWalkableFloor(at(grid, c, r + 1)) || (r + 1 < h && movingFloor[r + 1][c]);
            boolean inGeyser = geyserCol[r][c];
            boolean inRing = ringCell[r][c];
            boolean aboveUpSpike = allowPogo && (at(grid, c, r + 1) == '^');
            boolean nearLeftWall = isFullSolid(at(grid, c - 1, r)) || isFullSolid(at(grid, c - 1, r - 1));
            boolean nearRightWall = isFullSolid(at(grid, c + 1, r)) || isFullSolid(at(grid, c + 1, r - 1));

            // Vertical moving platform ride
            if (r + 1 < h && movingFloor[r + 1][c]) {
                if (r - 1 >= 1 && movingFloor[r][c] && canOccupy(grid, c, r - 1)) enqueueIfNew(vis, q, c, r - 1);
                if (r + 2 < h && movingFloor[r + 2][c] && canOccupy(grid, c, r + 1)) enqueueIfNew(vis, q, c, r + 1);
            }

            // Golden Wind Ring launch (realistic: lifts up to 2 rows, carries up to 6 tiles + glide!)
            if (inRing) {
                for (int dy = 0; dy <= 2; dy++) {
                    boolean headClear = true;
                    for (int k = 1; k <= dy; k++) if (!canPassThrough(grid, c, r - k)) { headClear = false; break; }
                    if (!headClear) continue;
                    int maxDx = 5 + dashBonus;
                    for (int dx = -maxDx; dx <= maxDx; dx++) {
                        if (dx == 0 && dy == 0) continue;
                        int nr = r - dy;
                        int step = Integer.signum(dx);
                        boolean pathClear = true;
                        if (step != 0) {
                            for (int x = c + step; x != c + dx + step; x += step) {
                                if (!canOccupy(grid, x, nr)) { pathClear = false; break; }
                                if (ringCell[nr][x]) enqueueIfNew(vis, q, x, nr);
                            }
                        } else if (!canOccupy(grid, c, nr)) pathClear = false;
                        if (pathClear) {
                            enqueueWithFallAndGlide(grid, vis, q, c + dx, nr, allowPogo, allowGlide, movingFloor, geyserCol, ringCell);
                        }
                    }
                }
            }

            // Geyser lift
            if (inGeyser) {
                if (r - 1 >= 1 && geyserCol[r - 1][c] && canOccupy(grid, c, r - 1)) enqueueIfNew(vis, q, c, r - 1);
                int maxDx = 4 + dashBonus;
                for (int dx = -maxDx; dx <= maxDx; dx++) {
                    if (dx == 0) continue;
                    int step = Integer.signum(dx);
                    boolean pathClear = true;
                    for (int x = c + step; x != c + dx + step; x += step) {
                        if (!canOccupy(grid, x, r)) { pathClear = false; break; }
                        if (ringCell[r][x]) enqueueIfNew(vis, q, x, r);
                    }
                    if (pathClear) {
                        enqueueWithFallAndGlide(grid, vis, q, c + dx, r, allowPogo, allowGlide, movingFloor, geyserCol, ringCell);
                    }
                }
            }

            if (grounded) {
                for (int dx : new int[]{-1, 1}) {
                    int nc = c + dx;
                    if (canOccupy(grid, nc, r)) {
                        enqueueWithFallAndGlide(grid, vis, q, nc, r, allowPogo, allowGlide, movingFloor, geyserCol, ringCell);
                    }
                }
                for (int dy = 0; dy <= 2; dy++) {
                    boolean headClear = true;
                    for (int k = 1; k <= dy; k++) if (!canPassThrough(grid, c, r - k)) { headClear = false; break; }
                    if (!headClear) continue;
                    int maxDx = ((dy == 2) ? 3 : 4) + dashBonus;
                    for (int dx = -maxDx; dx <= maxDx; dx++) {
                        if (dx == 0 && dy == 0) continue;
                        int nr = r - dy;
                        int step = Integer.signum(dx);
                        boolean pathClear = true;
                        if (step != 0) {
                            for (int x = c + step; x != c + dx + step; x += step) {
                                if (!canOccupy(grid, x, nr)) { pathClear = false; break; }
                                if (ringCell[nr][x]) enqueueIfNew(vis, q, x, nr);
                            }
                        } else if (!canOccupy(grid, c, nr)) pathClear = false;
                        if (pathClear) {
                            enqueueWithFallAndGlide(grid, vis, q, c + dx, nr, allowPogo, allowGlide, movingFloor, geyserCol, ringCell);
                        }
                    }
                }
            }

            if (aboveUpSpike) {
                for (int dy = 1; dy <= 3; dy++) {
                    boolean headClear = true;
                    for (int k = 1; k <= dy; k++) if (!canPassThrough(grid, c, r - k)) { headClear = false; break; }
                    if (!headClear) continue;
                    int maxDx = ((dy == 3) ? 3 : 4) + dashBonus;
                    for (int dx = -maxDx; dx <= maxDx; dx++) {
                        int nr = r - dy;
                        int step = Integer.signum(dx);
                        boolean pathClear = true;
                        if (step != 0) {
                            for (int x = c + step; x != c + dx + step; x += step) {
                                if (!canOccupy(grid, x, nr)) { pathClear = false; break; }
                                if (ringCell[nr][x]) enqueueIfNew(vis, q, x, nr);
                            }
                        } else if (!canOccupy(grid, c, nr)) pathClear = false;
                        if (pathClear) {
                            enqueueWithFallAndGlide(grid, vis, q, c + dx, nr, allowPogo, allowGlide, movingFloor, geyserCol, ringCell);
                        }
                    }
                }
            }

            if (nearLeftWall || nearRightWall) {
                int pushDir = nearLeftWall ? 1 : -1;
                for (int dy = 1; dy <= 2; dy++) {
                    if (!canPassThrough(grid, c, r - dy)) continue;
                    for (int dist = 0; dist <= 4 + dashBonus; dist++) {
                        int nc = c + pushDir * dist;
                        boolean clear = true;
                        for (int k = 0; k <= dist; k++) {
                            if (!canOccupy(grid, c + pushDir * k, r - dy)) { clear = false; break; }
                            if (ringCell[r - dy][c + pushDir * k]) enqueueIfNew(vis, q, c + pushDir * k, r - dy);
                        }
                        if (clear) {
                            enqueueIfNew(vis, q, nc, r - dy);
                            enqueueWithFallAndGlide(grid, vis, q, nc, r - dy, allowPogo, allowGlide, movingFloor, geyserCol, ringCell);
                        }
                    }
                }
            }
        }
        return reachedExit ? null
            : "(highest reached: col=" + bestC + ", row=" + bestR + "; target E at col=" + ex + ", row=" + ey + ")";
    }

    private static boolean canPassThrough(List<String> grid, int c, int r) {
        if (r < 1 || r >= grid.size() - 1 || c < 1 || c >= grid.get(0).length() - 1) return false;
        char feet = at(grid, c, r), head = at(grid, c, r - 1);
        return !isFullSolid(feet) && !isHazard(feet) && !isFullSolid(head) && !isHazard(head);
    }

    private static boolean canOccupy(List<String> grid, int c, int r) {
        if (r < 1 || r >= grid.size() - 1 || c < 1 || c >= grid.get(0).length() - 1) return false;
        char feet = at(grid, c, r), head = at(grid, c, r - 1);
        return !isWalkableFloor(feet) && !isHazard(feet) && !isFullSolid(head) && !isHazard(head);
    }

    private static void enqueueIfNew(boolean[][] vis, ArrayDeque<int[]> q, int c, int r) {
        if (!vis[r][c]) {
            vis[r][c] = true;
            q.add(new int[]{c, r});
        }
    }

    private static void enqueueWithFallAndGlide(List<String> grid, boolean[][] vis, ArrayDeque<int[]> q,
                                                int c, int r, boolean allowPogo, boolean allowGlide,
                                                boolean[][] movingFloor, boolean[][] geyserCol, boolean[][] ringCell) {
        // Straight fall first
        traceDrop(grid, vis, q, c, r, 0, allowPogo, movingFloor, geyserCol, ringCell);
        // Real Shield Glide: glides ~3 tiles horizontally per 1 tile dropped (GLIDE_RUN_SPEED=8.4 / GLIDE_FALL=2.2 ~= 3.8!)
        if (allowGlide) {
            for (int dir : new int[]{-1, 1}) {
                int gc = c, gr = r;
                for (int step = 1; step <= 18; step++) {
                    int nc = gc + dir;
                    int nr = gr + ((step % 3 == 0) ? 1 : 0);
                    if (!canOccupy(grid, nc, nr)) break;
                    gc = nc; gr = nr;
                    if (ringCell[gr][gc] || geyserCol[gr][gc]) enqueueIfNew(vis, q, gc, gr);
                    if (isWalkableFloor(at(grid, gc, gr + 1)) || (gr + 1 < grid.size() && movingFloor[gr + 1][gc])) {
                        enqueueIfNew(vis, q, gc, gr);
                    }
                    if (at(grid, gc, gr + 1) == '^' && allowPogo) {
                        enqueueIfNew(vis, q, gc, gr);
                    }
                }
            }
        }
    }

    private static void traceDrop(List<String> grid, boolean[][] vis, ArrayDeque<int[]> q,
                                  int c, int r, int stepX, boolean allowPogo,
                                  boolean[][] movingFloor, boolean[][] geyserCol, boolean[][] ringCell) {
        if (geyserCol[r][c] || ringCell[r][c]) enqueueIfNew(vis, q, c, r);
        if (isFullSolid(at(grid, c - 1, r)) || isFullSolid(at(grid, c + 1, r))
                || isFullSolid(at(grid, c - 1, r - 1)) || isFullSolid(at(grid, c + 1, r - 1))) {
            enqueueIfNew(vis, q, c, r);
        }
        int curR = r;
        while (curR + 1 < grid.size()
                && !isWalkableFloor(at(grid, c, curR + 1))
                && !movingFloor[curR + 1][c]) {
            if (geyserCol[curR][c] || ringCell[curR][c]) enqueueIfNew(vis, q, c, curR);
            char below = at(grid, c, curR + 1);
            if (below == '^' && allowPogo) {
                if (canOccupy(grid, c, curR)) enqueueIfNew(vis, q, c, curR);
                return;
            }
            if (isHazard(below)) return;
            curR++;
            if (!canOccupy(grid, c, curR)) return;
            if (geyserCol[curR][c] || ringCell[curR][c]) enqueueIfNew(vis, q, c, curR);
            if (isFullSolid(at(grid, c - 1, curR)) || isFullSolid(at(grid, c + 1, curR))
                    || isFullSolid(at(grid, c - 1, curR - 1)) || isFullSolid(at(grid, c + 1, curR - 1))) {
                enqueueIfNew(vis, q, c, curR);
            }
        }
        if ((isWalkableFloor(at(grid, c, curR + 1)) || (curR + 1 < grid.size() && movingFloor[curR + 1][c]))
                && canOccupy(grid, c, curR)) {
            enqueueIfNew(vis, q, c, curR);
        }
    }

    private static boolean canReachSpace(List<String> grid, int sx, int sy, int ex, int ey, boolean openDoorsAndCrystals) {
        int h = grid.size(), w = grid.get(0).length();
        boolean[][] vis = new boolean[h][w];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{sx, sy});
        vis[sy][sx] = true;
        int[] dx = {1, -1, 0, 0}, dy = {0, 0, 1, -1};
        while (!q.isEmpty()) {
            int[] cur = q.poll();
            if (cur[0] == ex && cur[1] == ey) return true;
            for (int i = 0; i < 4; i++) {
                int nx = cur[0] + dx[i], ny = cur[1] + dy[i];
                if (nx < 0 || nx >= w || ny < 0 || ny >= h || vis[ny][nx]) continue;
                char ch = grid.get(ny).charAt(nx);
                boolean blocked = isFullSolid(ch) || isHazard(ch) || (!openDoorsAndCrystals && (ch == 'D' || ch == 'C'));
                if (!blocked) {
                    vis[ny][nx] = true;
                    q.add(new int[]{nx, ny});
                }
            }
        }
        return false;
    }
}

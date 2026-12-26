package com.shieldpath.world;

import com.shieldpath.assets.Assets;

/**
 * Immutable parsed representation of a single level room loaded from JSON.
 * Uses a human-readable ASCII grid where row 0 is the TOP of the level,
 * converted to Box2D Y-up coordinates during world creation.
 */
public class LevelData {
    public String id;
    public String name;
    public String location;
    public Assets.Biome biome = Assets.Biome.FOREST;
    public String hint;
    public String[] grid;
    public int width;
    public int height;
    // Reserved for future optional "challenge coin" system
    public boolean hasCoinSlot;

    public char tileAt(int gx, int gy) {
        // gy = 0 is bottom row (Box2D Y-up), grid[0] is top row
        if (gx < 0 || gx >= width || gy < 0 || gy >= height) return '#';
        int row = height - 1 - gy;
        String line = grid[row];
        if (gx >= line.length()) return '.';
        return line.charAt(gx);
    }

    public boolean isSolidTerrain(int gx, int gy) {
        char ch = tileAt(gx, gy);
        return ch == '#' || ch == 'S' || ch == '=';
    }
}

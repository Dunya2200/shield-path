package com.shieldpath.world;

import com.badlogic.gdx.utils.Array;

/**
 * Validates level data on load to catch broken spawns, missing exits,
 * locked doors without target buttons, or malformed rows.
 */
public class LevelValidator {
    public static Array<String> validate(LevelData data) {
        Array<String> warnings = new Array<>();
        if (data.grid == null || data.height == 0 || data.width == 0) {
            warnings.add("Empty level grid in " + data.id);
            return warnings;
        }
        int spawns = 0;
        int exits = 0;
        int doors = 0;
        int targets = 0;
        int archers = 0;
        int boulders = 0;
        int bosses = 0;

        for (int y = 0; y < data.height; y++) {
            for (int x = 0; x < data.width; x++) {
                char c = data.tileAt(x, y);
                if (c == 'P') spawns++;
                else if (c == 'E') exits++;
                else if (c == 'D') doors++;
                else if (c == 'T') targets++;
                else if (c == 'A' || c == 'a') archers++;
                else if (c == 'O' || c == 'o') boulders++;
                else if (c == 'K') bosses++;
            }
        }
        if (spawns != 1) warnings.add(data.id + ": expected 1 spawn 'P', found " + spawns);
        if (exits < 1) warnings.add(data.id + ": missing exit gate 'E'");
        if (doors > 0 && targets == 0 && bosses == 0) warnings.add(data.id + ": door 'D' has no target button 'T'");
        if (targets > 0 && archers == 0 && boulders == 0 && bosses == 0) {
            warnings.add(data.id + ": target button 'T' has no archer or boulder spawner to parry from");
        }
        return warnings;
    }
}

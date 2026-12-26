package com.shieldpath.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.shieldpath.assets.Assets;

/**
 * Loads level JSON files from assets/levels/ and validates them.
 * Supports hot-reloading directly from disk during PC testing (F3).
 */
public class LevelLoader {
    private static final JsonReader JSON = new JsonReader();

    public static LevelData load(String relativePath) {
        FileHandle fh = Gdx.files.internal(relativePath);
        JsonValue root = JSON.parse(fh);

        LevelData data = new LevelData();
        data.id = root.getString("id", relativePath);
        data.name = root.getString("name", data.id);
        data.location = root.getString("location", "Солнечная опушка");
        String defaultBiome = data.id.startsWith("loc5_") ? "tower"
                            : (data.id.startsWith("loc4_") ? "wind"
                            : (data.id.startsWith("loc3_") ? "falls"
                            : (data.id.startsWith("loc2_") ? "quarry" : "forest")));
        String biomeStr = root.getString("biome", defaultBiome);
        if ("tower".equalsIgnoreCase(biomeStr)) {
            data.biome = Assets.Biome.TOWER;
        } else if ("wind".equalsIgnoreCase(biomeStr)) {
            data.biome = Assets.Biome.WIND;
        } else if ("falls".equalsIgnoreCase(biomeStr)) {
            data.biome = Assets.Biome.FALLS;
        } else if ("quarry".equalsIgnoreCase(biomeStr)) {
            data.biome = Assets.Biome.QUARRY;
        } else {
            data.biome = Assets.Biome.FOREST;
        }
        data.hint = root.getString("hint", "");
        data.hasCoinSlot = root.getBoolean("hasCoinSlot", false);

        JsonValue rows = root.get("grid");
        int h = rows.size;
        int maxW = 0;
        data.grid = new String[h];
        for (int i = 0; i < h; i++) {
            String line = rows.getString(i);
            data.grid[i] = line;
            if (line.length() > maxW) maxW = line.length();
        }
        data.width = maxW;
        data.height = h;

        Array<String> warnings = LevelValidator.validate(data);
        for (String w : warnings) {
            Gdx.app.error("LevelValidator", w);
        }
        return data;
    }
}

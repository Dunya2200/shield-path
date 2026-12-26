package com.shieldpath.data;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/**
 * Persistent save store backed by LibGDX Preferences (works on PC and Android).
 * Tracks unlocked levels, cleared flags, cumulative stats, sound preference,
 * seen story dialogues, and reserved per-level coin hooks for future milestones.
 */
public class SaveManager {
    private static final String PREFS_NAME = "shield_path_save_v1";

    private final Preferences prefs;

    public SaveManager() {
        this(PREFS_NAME);
    }

    public SaveManager(String prefsName) {
        this.prefs = Gdx.app.getPreferences(prefsName);
    }

    public void clearAll() {
        prefs.clear();
        prefs.flush();
    }

    public int getUnlockedLevelIndex() {
        return Math.max(0, prefs.getInteger("unlocked_level", 0));
    }

    public boolean isLevelUnlocked(int index) {
        return index <= getUnlockedLevelIndex();
    }

    public boolean isLevelCleared(String levelId) {
        return prefs.getBoolean("cleared_" + levelId, false);
    }

    public void markLevelCleared(String levelId, int index, int totalLevels) {
        prefs.putBoolean("cleared_" + levelId, true);
        int nextUnlock = Math.min(totalLevels - 1, Math.max(getUnlockedLevelIndex(), index + 1));
        prefs.putInteger("unlocked_level", nextUnlock);
        prefs.flush();
    }

    public void unlockAllForTesting(int totalLevels) {
        prefs.putInteger("unlocked_level", Math.max(0, totalLevels - 1));
        prefs.flush();
    }

    public int getClearedCount(String[] levelIds) {
        int count = 0;
        for (String id : levelIds) {
            if (isLevelCleared(id)) count++;
        }
        return count;
    }

    public int getResumeLevelIndex(int totalLevels) {
        return Math.min(Math.max(0, getUnlockedLevelIndex()), Math.max(0, totalLevels - 1));
    }

    // Reserved hook for future optional challenge coin system
    public boolean hasCoin(String levelId) {
        return prefs.getBoolean("coin_" + levelId, false);
    }

    public void setCoin(String levelId, boolean collected) {
        prefs.putBoolean("coin_" + levelId, collected);
        prefs.flush();
    }

    // Cumulative stats
    public int getTotalParries() {
        return prefs.getInteger("total_parries", 0);
    }

    public void addParry() {
        prefs.putInteger("total_parries", getTotalParries() + 1);
        prefs.flush();
    }

    public int getTotalDeaths() {
        return prefs.getInteger("total_deaths", 0);
    }

    public void addDeath() {
        prefs.putInteger("total_deaths", getTotalDeaths() + 1);
        prefs.flush();
    }

    // Story dialogue flags
    public boolean hasSeenStory(String storyKey) {
        return prefs.getBoolean("story_" + storyKey, false);
    }

    public void markStorySeen(String storyKey) {
        prefs.putBoolean("story_" + storyKey, true);
        prefs.flush();
    }

    // Audio toggle
    public boolean isSoundEnabled() {
        return prefs.getBoolean("sound_enabled", true);
    }

    public void setSoundEnabled(boolean enabled) {
        prefs.putBoolean("sound_enabled", enabled);
        prefs.flush();
    }

    public boolean hasAnyProgress() {
        return getUnlockedLevelIndex() > 0 || getTotalParries() > 0 || getTotalDeaths() > 0;
    }

    // Customizable touch button layout (edge-anchored position + size scale)
    public boolean hasTouchLayout() {
        return prefs.getBoolean("touch_layout_custom_v4", false);
    }

    public boolean getTouchAnchorRight(String key, boolean def) {
        return prefs.getBoolean("touch4_" + key + "_ar", def);
    }

    public float getTouchOffsetX(String key, float def) {
        return prefs.getFloat("touch4_" + key + "_ox", def);
    }

    public float getTouchBottomY(String key, float def) {
        return prefs.getFloat("touch4_" + key + "_by", def);
    }

    public float getTouchScale(String key, float def) {
        return prefs.getFloat("touch4_" + key + "_sc", def);
    }

    public void putTouchSlot(String key, boolean anchorRight, float offsetX, float bottomY, float scale) {
        prefs.putBoolean("touch4_" + key + "_ar", anchorRight);
        prefs.putFloat("touch4_" + key + "_ox", offsetX);
        prefs.putFloat("touch4_" + key + "_by", bottomY);
        prefs.putFloat("touch4_" + key + "_sc", scale);
    }

    public void commitTouchLayout() {
        prefs.putBoolean("touch_layout_custom_v4", true);
        prefs.flush();
    }

    public void resetTouchLayout() {
        prefs.putBoolean("touch_layout_custom_v4", false);
        prefs.flush();
    }

    public String getTouchMoveStyle() {
        return prefs.getString("touch_move_style_v3", "BUTTONS");
    }

    public void setTouchMoveStyle(String style) {
        prefs.putString("touch_move_style_v3", style);
        prefs.flush();
    }
}

package com.amensjobs.minigame;

import java.util.ArrayList;
import java.util.List;

public class TreeLocationsRegistry {

    private static final List<TreeLocation> LOCATIONS = new ArrayList<TreeLocation>();

    public static void clear() {
        LOCATIONS.clear();
    }

    public static void add(TreeLocation loc) {
        LOCATIONS.add(loc);
    }

    public static List<TreeLocation> getAll() {
        return LOCATIONS;
    }

    public static List<TreeLocation> getByLevel(int level) {
        List<TreeLocation> out = new ArrayList<TreeLocation>();
        for (TreeLocation loc : LOCATIONS) {
            if (loc.getLevel() == level) {
                out.add(loc);
            }
        }
        return out;
    }

    public static TreeLocation getByIndex(int index) {
        if (index < 0 || index >= LOCATIONS.size()) return null;
        return LOCATIONS.get(index);
    }

    public static boolean removeByIndex(int index) {
        if (index < 0 || index >= LOCATIONS.size()) return false;
        LOCATIONS.remove(index);
        return true;
    }

    public static int size() {
        return LOCATIONS.size();
    }

    public static String[] toConfigArray() {
        String[] out = new String[LOCATIONS.size()];
        for (int i = 0; i < LOCATIONS.size(); i++) {
            out[i] = LOCATIONS.get(i)
                .toConfigString();
        }
        return out;
    }

    public static void loadFromConfigArray(String[] arr) {
        clear();
        if (arr == null) return;
        for (String raw : arr) {
            TreeLocation loc = TreeLocation.fromConfigString(raw);
            if (loc != null) {
                add(loc);
            }
        }
    }
}

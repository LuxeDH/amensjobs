package com.amensjobs.minigame;

import java.util.ArrayList;
import java.util.List;

public class OreLocationsRegistry {

    private static final List<OreLocation> LOCATIONS = new ArrayList<OreLocation>();

    public static void clear() {
        LOCATIONS.clear();
    }

    public static void add(OreLocation loc) {
        LOCATIONS.add(loc);
    }

    public static List<OreLocation> getAll() {
        return LOCATIONS;
    }

    public static List<OreLocation> getByLevel(int level) {
        List<OreLocation> out = new ArrayList<OreLocation>();
        for (OreLocation loc : LOCATIONS) {
            if (loc.getLevel() == level) {
                out.add(loc);
            }
        }
        return out;
    }

    public static OreLocation getByIndex(int index) {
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
            OreLocation loc = OreLocation.fromConfigString(raw);
            if (loc != null) {
                add(loc);
            }
        }
    }
}

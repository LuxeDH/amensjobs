package com.amensjobs.minigame;

public class TreeLocation {

    private final int x;
    private final int y;
    private final int z;
    private final int level;

    public TreeLocation(int x, int y, int z, int level) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.level = level;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getZ() {
        return z;
    }

    public int getLevel() {
        return level;
    }

    public String toConfigString() {
        return x + "," + y + "," + z + "," + level;
    }

    public static TreeLocation fromConfigString(String raw) {
        if (raw == null) return null;
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) return null;
        try {
            String[] parts = trimmed.split(",");
            if (parts.length != 4) return null;
            int x = Integer.parseInt(parts[0].trim());
            int y = Integer.parseInt(parts[1].trim());
            int z = Integer.parseInt(parts[2].trim());
            int level = Integer.parseInt(parts[3].trim());
            if (level < 0 || level > 2) return null;
            return new TreeLocation(x, y, z, level);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}

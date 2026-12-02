package com.amensjobs.minigame;

public class OreStructure {

    private final double originX;
    private final double originY;
    private final double originZ;
    private final int totalTargets;
    private final int gridSize;
    private final double microSize;
    private final boolean[][][] broken;
    private final int level;

    private int hitCount;
    private boolean active;

    public OreStructure(double originX, double originY, double originZ, int durability, int level) {
        this.originX = originX;
        this.originY = originY;
        this.originZ = originZ;
        this.totalTargets = durability;
        this.hitCount = 0;
        this.level = level;
        this.active = false;

        this.gridSize = (int) Math.round(Math.cbrt(durability));
        this.microSize = 1.0D / gridSize;
        this.broken = new boolean[gridSize][gridSize][gridSize];
    }

    public boolean breakMicroblock(int x, int y, int z) {
        if (!active) return false;
        if (x < 0 || x >= gridSize) return false;
        if (y < 0 || y >= gridSize) return false;
        if (z < 0 || z >= gridSize) return false;
        if (broken[x][y][z]) return false;

        broken[x][y][z] = true;
        hitCount++;
        return true;
    }

    public boolean isBroken(int x, int y, int z) {
        if (x < 0 || x >= gridSize) return true;
        if (y < 0 || y >= gridSize) return true;
        if (z < 0 || z >= gridSize) return true;
        return broken[x][y][z];
    }

    public void restore() {
        for (int x = 0; x < gridSize; x++) {
            for (int y = 0; y < gridSize; y++) {
                for (int z = 0; z < gridSize; z++) {
                    broken[x][y][z] = false;
                }
            }
        }
        hitCount = 0;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    /**
     * Напрямую выставляет состояние одного микроблока - для клиентского зеркала сессии,
     * которое получает готовое состояние решётки с сервера вместо того чтобы ломать блоки
     * самостоятельно через {@link #breakMicroblock}.
     */
    public void setClientBrokenState(int x, int y, int z, boolean value) {
        if (x < 0 || x >= gridSize || y < 0 || y >= gridSize || z < 0 || z >= gridSize) {
            return;
        }
        broken[x][y][z] = value;
    }

    public void setClientHitCount(int hits) {
        this.hitCount = hits;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isComplete() {
        return hitCount >= totalTargets;
    }

    public float getProgress() {
        if (totalTargets <= 0) return 0.0F;
        return (float) hitCount / (float) totalTargets;
    }

    public boolean[][][] getBroken() {
        return broken;
    }

    public int getGridSize() {
        return gridSize;
    }

    public double getMicroSize() {
        return microSize;
    }

    public double getOriginX() {
        return originX;
    }

    public double getOriginY() {
        return originY;
    }

    public double getOriginZ() {
        return originZ;
    }

    public int getTotalTargets() {
        return totalTargets;
    }

    public int getHitCount() {
        return hitCount;
    }

    public int getLevel() {
        return level;
    }

    public double getOreRadius() {
        return 0.5D;
    }
}

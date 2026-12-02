package com.amensjobs.minigame;

public class TargetCube {

    private final double relX;
    private final double relY;
    private final double relZ;
    private final double size;

    public TargetCube(double relX, double relY, double relZ, double size) {
        this.relX = relX;
        this.relY = relY;
        this.relZ = relZ;
        this.size = size;
    }

    public double getRelX() {
        return relX;
    }

    public double getRelY() {
        return relY;
    }

    public double getRelZ() {
        return relZ;
    }

    public double getSize() {
        return size;
    }

    public double getWorldX(double originX) {
        return originX + relX - size / 2.0D;
    }

    public double getWorldY(double originY) {
        return originY + relY;
    }

    public double getWorldZ(double originZ) {
        return originZ + relZ - size / 2.0D;
    }

    public double getCenterX(double originX) {
        return originX + relX;
    }

    public double getCenterY(double originY) {
        return originY + relY + size / 2.0D;
    }

    public double getCenterZ(double originZ) {
        return originZ + relZ;
    }
}

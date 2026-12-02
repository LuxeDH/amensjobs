package com.amensjobs.client;

public class ClientCubicsCache {

    private static int totalCubics;
    private static int lumberjackEarnings;
    private static int minerEarnings;

    public static void update(int total, int lumberjack, int miner) {
        totalCubics = total;
        lumberjackEarnings = lumberjack;
        minerEarnings = miner;
    }

    public static int getTotalCubics() {
        return totalCubics;
    }

    public static int getLumberjackEarnings() {
        return lumberjackEarnings;
    }

    public static int getMinerEarnings() {
        return minerEarnings;
    }
}

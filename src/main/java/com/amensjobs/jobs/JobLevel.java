package com.amensjobs.jobs;

public class JobLevel {

    private final int level;
    private int durability;
    private int cubicsReward;
    private final String displayName;
    private final int blockColor;

    public JobLevel(int level, int durability, int cubicsReward, String displayName, int blockColor) {
        this.level = level;
        this.durability = durability;
        this.cubicsReward = cubicsReward;
        this.displayName = displayName;
        this.blockColor = blockColor;
    }

    public int getLevel() {
        return level;
    }

    public int getDurability() {
        return durability;
    }

    public int getCubicsReward() {
        return cubicsReward;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getBlockColor() {
        return blockColor;
    }

    public void setDurability(int durability) {
        this.durability = durability;
    }

    public void setCubicsReward(int cubicsReward) {
        this.cubicsReward = cubicsReward;
    }

    // ============ Лесоруб ============
    public static final JobLevel LUMBERJACK_LEVEL_0 = new JobLevel(0, 20, 10, "Обычное дерево", 0xFF228B22);

    public static final JobLevel LUMBERJACK_LEVEL_1 = new JobLevel(1, 35, 18, "Крепкое дерево", 0xFF8B4513);

    public static final JobLevel LUMBERJACK_LEVEL_2 = new JobLevel(2, 45, 25, "Древнее дерево", 0xFFD2691E);

    // ============ Шахтёр ============
    public static final JobLevel MINER_LEVEL_0 = new JobLevel(0, 343, 30, "Обычная руда", 0xFF4169E1);

    public static final JobLevel MINER_LEVEL_1 = new JobLevel(1, 720, 60, "Богатая руда", 0xFF8B0000);

    public static final JobLevel MINER_LEVEL_2 = new JobLevel(2, 2197, 100, "Древняя руда", 0xFF4B0082);

    public static JobLevel getLumberjackLevel(int level) {
        switch (level) {
            case 0:
                return LUMBERJACK_LEVEL_0;
            case 1:
                return LUMBERJACK_LEVEL_1;
            case 2:
                return LUMBERJACK_LEVEL_2;
            default:
                return LUMBERJACK_LEVEL_0;
        }
    }

    public static JobLevel getMinerLevel(int level) {
        switch (level) {
            case 0:
                return MINER_LEVEL_0;
            case 1:
                return MINER_LEVEL_1;
            case 2:
                return MINER_LEVEL_2;
            default:
                return MINER_LEVEL_0;
        }
    }

    public static JobLevel getLumberjackByDurability(int durability) {
        if (durability <= LUMBERJACK_LEVEL_0.getDurability()) {
            return LUMBERJACK_LEVEL_0;
        }
        if (durability <= LUMBERJACK_LEVEL_1.getDurability()) {
            return LUMBERJACK_LEVEL_1;
        }
        return LUMBERJACK_LEVEL_2;
    }

    public static JobLevel getMinerByDurability(int durability) {
        if (durability <= MINER_LEVEL_0.getDurability()) {
            return MINER_LEVEL_0;
        }
        if (durability <= MINER_LEVEL_1.getDurability()) {
            return MINER_LEVEL_1;
        }
        return MINER_LEVEL_2;
    }
}

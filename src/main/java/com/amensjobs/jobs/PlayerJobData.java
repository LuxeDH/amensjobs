package com.amensjobs.jobs;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;

/**
 * Данные игрока по профессиям.
 *
 * <p>
 * Единственный поддерживаемый канал персистентности - NBT через
 * {@link com.amensjobs.storage.PlayerStorage} ({@code IExtendedEntityProperties}), который
 * сохраняется автоматически вместе с игроком (player.dat). Отдельный JSON-путь сохранения
 * ранее существовал параллельно и не вызывался нигде в коде - был удалён, чтобы исключить
 * рассинхронизацию данных между двумя форматами хранения.
 * </p>
 */
public class PlayerJobData {

    private final UUID playerUUID;
    private String playerName;

    private JobQuest activeQuest;

    private int lumberjackEarnings;
    private int minerEarnings;
    private int totalCubics;

    public PlayerJobData(UUID uuid, String name) {
        this.playerUUID = uuid;
        this.playerName = name;
        this.lumberjackEarnings = 0;
        this.minerEarnings = 0;
        this.totalCubics = 0;
    }

    public boolean hasActiveQuest() {
        return activeQuest != null && activeQuest.isActive();
    }

    public void startQuest(JobType type, int requiredProgress) {
        this.activeQuest = new JobQuest(type, requiredProgress);
    }

    public void startShift(JobType type) {
        this.activeQuest = new JobQuest(type, 1);
    }

    public int completeQuest() {
        if (activeQuest == null) {
            return 0;
        }

        int reward = calculateReward(activeQuest.getJobType(), activeQuest.getRequiredProgress());
        addCubics(activeQuest.getJobType(), reward);
        this.activeQuest = null;
        return reward;
    }

    public boolean addCubics(JobType type, int amount) {
        if (amount <= 0) {
            return false;
        }

        boolean unlockedMinerNow = false;

        if (type == JobType.LUMBERJACK) {
            int before = lumberjackEarnings;
            lumberjackEarnings += amount;
            int threshold = com.amensjobs.config.AmensJobsConfig.minerUnlockThreshold;
            if (before < threshold && lumberjackEarnings >= threshold) {
                unlockedMinerNow = true;
            }
        } else if (type == JobType.MINER) {
            minerEarnings += amount;
        }

        totalCubics += amount;
        return unlockedMinerNow;
    }

    public void cancelQuest() {
        this.activeQuest = null;
    }

    public boolean canUnlockMiner() {
        return lumberjackEarnings >= com.amensjobs.config.AmensJobsConfig.minerUnlockThreshold;
    }

    public void addProgress(int amount) {
        if (activeQuest != null && activeQuest.isActive()) {
            activeQuest.addProgress(amount);
        }
    }

    private int calculateReward(JobType type, int requiredProgress) {
        switch (type) {
            case LUMBERJACK:
                if (requiredProgress <= JobLevel.LUMBERJACK_LEVEL_0.getDurability()) {
                    return JobLevel.LUMBERJACK_LEVEL_0.getCubicsReward();
                }
                if (requiredProgress <= JobLevel.LUMBERJACK_LEVEL_1.getDurability()) {
                    return JobLevel.LUMBERJACK_LEVEL_1.getCubicsReward();
                }
                return JobLevel.LUMBERJACK_LEVEL_2.getCubicsReward();
            case MINER:
                if (requiredProgress <= JobLevel.MINER_LEVEL_0.getDurability()) {
                    return JobLevel.MINER_LEVEL_0.getCubicsReward();
                }
                if (requiredProgress <= JobLevel.MINER_LEVEL_1.getDurability()) {
                    return JobLevel.MINER_LEVEL_1.getCubicsReward();
                }
                return JobLevel.MINER_LEVEL_2.getCubicsReward();
            default:
                return 5;
        }
    }

    public NBTTagCompound writeToNBT() {
        NBTTagCompound jobTag = new NBTTagCompound();

        jobTag.setInteger("totalCubics", totalCubics);
        jobTag.setInteger("lumberjackEarnings", lumberjackEarnings);
        jobTag.setInteger("minerEarnings", minerEarnings);
        jobTag.setString("playerName", playerName == null ? "" : playerName);

        if (activeQuest != null) {
            NBTTagCompound questTag = new NBTTagCompound();
            questTag.setString(
                "type",
                activeQuest.getJobType()
                    .name());
            questTag.setInteger("progress", activeQuest.getProgress());
            questTag.setInteger("required", activeQuest.getRequiredProgress());
            questTag.setBoolean("active", activeQuest.isActive());
            jobTag.setTag("activeQuest", questTag);
        }

        return jobTag;
    }

    public static PlayerJobData readFromNBT(NBTTagCompound jobTag, UUID uuid, String name) {
        PlayerJobData jobData = new PlayerJobData(uuid, name);

        if (jobTag.hasKey("playerName")) {
            String storedName = jobTag.getString("playerName");
            if (storedName != null && !storedName.isEmpty()) {
                jobData.setPlayerName(storedName);
            }
        }

        jobData.setTotalCubics(jobTag.getInteger("totalCubics"));
        jobData.setLumberjackEarnings(jobTag.getInteger("lumberjackEarnings"));
        jobData.setMinerEarnings(jobTag.getInteger("minerEarnings"));

        if (jobTag.hasKey("activeQuest")) {
            NBTTagCompound questTag = jobTag.getCompoundTag("activeQuest");

            try {
                JobType type = JobType.valueOf(questTag.getString("type"));
                int progress = questTag.getInteger("progress");
                int required = questTag.getInteger("required");

                JobQuest quest = new JobQuest(type, required);
                quest.addProgress(progress);
                jobData.setActiveQuest(quest);
            } catch (IllegalArgumentException e) {
                // Некорректный тип задания - пропускаем
            }
        }

        return jobData;
    }

    public JobQuest getActiveQuest() {
        return activeQuest;
    }

    public int getTotalCubics() {
        return totalCubics;
    }

    public int getLumberjackEarnings() {
        return lumberjackEarnings;
    }

    public int getMinerEarnings() {
        return minerEarnings;
    }

    public UUID getPlayerUUID() {
        return playerUUID;
    }

    public String getPlayerName() {
        return playerName;
    }

    public void setPlayerName(String name) {
        this.playerName = name;
    }

    public void setTotalCubics(int val) {
        this.totalCubics = val;
    }

    public void setLumberjackEarnings(int val) {
        this.lumberjackEarnings = val;
    }

    public void setMinerEarnings(int val) {
        this.minerEarnings = val;
    }

    public void setActiveQuest(JobQuest quest) {
        this.activeQuest = quest;
    }

    public boolean spendCubics(int amount) {
        if (amount <= 0) {
            return false;
        }
        if (totalCubics < amount) {
            return false;
        }
        totalCubics -= amount;
        return true;
    }
}

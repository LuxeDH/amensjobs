package com.amensjobs.jobs;

/**
 * Представляет активное задание у NPC.
 * Содержит тип работы, прогресс и состояние.
 */
public class JobQuest {

    private final JobType jobType;
    private int progress; // Текущий прогресс (например, сколько кубиков сломал)
    private int requiredProgress; // Сколько нужно для завершения
    private boolean active;
    private long startTime;

    public JobQuest(JobType jobType, int requiredProgress) {
        this.jobType = jobType;
        this.requiredProgress = requiredProgress;
        this.progress = 0;
        this.active = true;
        this.startTime = System.currentTimeMillis();
    }

    public void addProgress(int amount) {
        if (active) {
            progress += amount;
            if (progress >= requiredProgress) {
                progress = requiredProgress;
                active = false;
            }
        }
    }

    public float getProgressPercent() {
        if (requiredProgress <= 0) return 0;
        return (float) progress / (float) requiredProgress;
    }

    public boolean isComplete() {
        return !active && progress >= requiredProgress;
    }

    public boolean isActive() {
        return active;
    }

    public JobType getJobType() {
        return jobType;
    }

    public int getProgress() {
        return progress;
    }

    public int getRequiredProgress() {
        return requiredProgress;
    }
}

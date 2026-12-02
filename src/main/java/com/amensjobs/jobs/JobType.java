package com.amensjobs.jobs;

public enum JobType {

    LUMBERJACK("Лесоруб"),
    MINER("Шахтёр");

    private final String name;

    JobType(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }
}

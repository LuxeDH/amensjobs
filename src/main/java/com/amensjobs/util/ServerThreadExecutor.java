package com.amensjobs.util;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.amensjobs.AmensJobs;

/**
 * IMessageHandler.onMessage для Side.SERVER пакетов вызывается FML прямо в netty
 * (channelRead0), а не на главном серверном треде. Любая логика, которая трогает
 * инвентарь/PlayerJobData/JobSession, должна попадать сюда через {@link #schedule},
 * а не выполняться напрямую в обработчике пакета.
 */
public class ServerThreadExecutor {

    private static final Queue<Runnable> TASKS = new ConcurrentLinkedQueue<Runnable>();

    private ServerThreadExecutor() {}

    public static void schedule(Runnable task) {
        TASKS.add(task);
    }

    public static void runScheduledTasks() {
        Runnable task;
        while ((task = TASKS.poll()) != null) {
            try {
                task.run();
            } catch (Exception e) {
                AmensJobs.LOG.error("[AmensJobs] Ошибка в отложенной серверной задаче", e);
            }
        }
    }
}

package com.amensjobs.minigame;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import com.amensjobs.jobs.JobType;

public class SessionManager {

    // ConcurrentHashMap: сессии читаются/изменяются как из server tick потока (updateAnimation),
    // так и из netty потоков обработки пакетов (HitPacket и т.п.).
    private static final Map<UUID, JobSession> activeSessions = new ConcurrentHashMap<UUID, JobSession>();

    /**
     * Длительность невидимости в тиках - выставляется с большим запасом (~14 часов), потому
     * что заранее не известно, сколько продлится смена. Реальное снятие эффекта происходит
     * явно в {@link #endSession(EntityPlayer)}, а не по истечении времени - большая
     * длительность тут просто подстраховка, а не расчёт "сколько должна идти смена".
     */
    private static final int INVISIBILITY_DURATION_TICKS = 999999;

    public static JobSession startSession(EntityPlayer player, JobType type, int durability) {
        int x = (int) player.posX;
        int y = (int) player.posY;
        int z = (int) player.posZ;

        JobSession session = new JobSession(type, durability, x, y, z, player.dimension, player.getUniqueID());
        activeSessions.put(player.getUniqueID(), session);

        // Невидимость на время смены - чтобы игроки не мешали друг другу физическим
        // присутствием рядом со своими (у каждого приватными) деревьями/рудой. Амбиентность
        // выключена (false) - это не эффект окружения вроде маячка, обычный статус-эффект.
        player.addPotionEffect(new PotionEffect(Potion.invisibility.id, INVISIBILITY_DURATION_TICKS, 0, false));

        return session;
    }

    public static JobSession getSession(EntityPlayer player) {
        return activeSessions.get(player.getUniqueID());
    }

    public static JobSession getSession(UUID uuid) {
        return activeSessions.get(uuid);
    }

    public static void endSession(EntityPlayer player) {
        JobSession session = activeSessions.remove(player.getUniqueID());
        if (session != null) {
            session.finish();
        }

        // Подстраховка: снимает любые блокировки локаций этого игрока, даже если по
        // какой-то причине точечный unlock внутри JobSession.finish() что-то пропустил.
        LocationLockRegistry.unlockAllForPlayer(player.getUniqueID());

        player.removePotionEffect(Potion.invisibility.id);
    }

    public static void endSession(UUID uuid) {
        JobSession session = activeSessions.remove(uuid);
        if (session != null) {
            session.finish();
        }
        LocationLockRegistry.unlockAllForPlayer(uuid);
    }

    public static boolean hasSession(EntityPlayer player) {
        return activeSessions.containsKey(player.getUniqueID());
    }

    public static void clearAll() {
        for (JobSession session : activeSessions.values()) {
            session.finish();
        }
        activeSessions.clear();
    }

    /**
     * Возвращает список всех активных сессий (для серверного тика).
     * ConcurrentHashMap безопасен для конкурентного чтения без внешней синхронизации.
     */
    public static List<JobSession> getAllSessions() {
        return new ArrayList<JobSession>(activeSessions.values());
    }
}

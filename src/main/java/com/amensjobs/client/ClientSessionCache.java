package com.amensjobs.client;

import com.amensjobs.jobs.JobType;
import com.amensjobs.minigame.JobSession;
import com.amensjobs.network.SyncTargetPacket;

/**
 * Клиентское зеркало текущей рабочей сессии игрока. В отличие от
 * {@link com.amensjobs.minigame.SessionManager}, который живёт только на сервере (на
 * выделенном сервере клиентская сторона видит отдельную, всегда пустую карту сессий - два
 * разных процесса Java с несвязанной статической памятью), это состояние наполняется
 * исключительно через {@link SyncTargetPacket}, присланный сервером.
 *
 * <p>
 * Все клиентские классы (оверлей прогресса, рендер цели, обработчик клика, блокировщик
 * взаимодействия с блоками) должны брать текущую сессию отсюда - через
 * {@link #getSession()} - а не через {@code SessionManager.getSession(player)}.
 * </p>
 */
public final class ClientSessionCache {

    private static JobSession mirror;

    private ClientSessionCache() {}

    public static void applySync(SyncTargetPacket p) {
        if (!p.isActive()) {
            mirror = null;
            return;
        }

        JobType type = p.getJobTypeOrdinal() == 0 ? JobType.LUMBERJACK : JobType.MINER;
        if (mirror == null || mirror.getJobType() != type) {
            mirror = new JobSession(type);
        }

        boolean[] broken = unpackBits(p.getOreBrokenPacked(), p.getOreGridSize());

        mirror.applyClientSync(
            true,
            p.isBossObjective(),
            p.getLevelNumber(),
            p.getCompletedObjectives(),
            p.getCubicsEarned(),
            p.getLastReward(),
            p.isAnimationActive(),
            p.getAnimationStartTime(),
            p.getOriginX(),
            p.getOriginY(),
            p.getOriginZ(),
            p.getDurability(),
            p.getHitCount(),
            p.getTargetIndex(),
            p.getOreGridSize(),
            broken);
    }

    private static boolean[] unpackBits(byte[] packed, int gridSize) {
        int total = gridSize * gridSize * gridSize;
        boolean[] result = new boolean[Math.max(total, 0)];
        for (int i = 0; i < total; i++) {
            int byteIndex = i / 8;
            int bitIndex = i % 8;
            if (byteIndex < packed.length) {
                result[i] = (packed[byteIndex] & (1 << bitIndex)) != 0;
            }
        }
        return result;
    }

    /**
     * Текущая (единственная возможная - сервер не даёт вести две смены сразу) активная
     * сессия игрока, или {@code null}, если сейчас смены нет.
     */
    public static JobSession getSession() {
        return mirror;
    }

    public static void clear() {
        mirror = null;
    }
}

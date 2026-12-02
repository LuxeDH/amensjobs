package com.amensjobs.minigame;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Блокировки физических локаций деревьев/руды за конкретным игроком. Рендер и коллизия у
 * каждого игрока строятся из его собственной, отдельно синхронизированной копии сессии
 * (см. {@link JobSession}/{@code ClientSessionCache}), поэтому технически ничего не
 * сломается, если двое игроков получат одну и ту же точку - но выглядеть и ощущаться это
 * будет странно (два "своих" дерева в одном месте, чужой игрок физически стоит там, где
 * "должно" быть моё). Этот реестр не даёт такому случиться: перед тем как назначить
 * дерево/руду, {@link JobSession} проверяет точку здесь и пропускает уже занятые чужой
 * активной сессией.
 */
public final class LocationLockRegistry {

    // ConcurrentHashMap: читается/пишется и из серверного тика, и из netty-потоков обработки пакетов.
    private static final Map<String, UUID> locks = new ConcurrentHashMap<String, UUID>();

    private LocationLockRegistry() {}

    private static String key(String type, int level, int x, int y, int z) {
        return type + ":" + level + ":" + x + ":" + y + ":" + z;
    }

    /** true, если точка свободна или уже занята этим же игроком (переистует свою же блокировку). */
    public static boolean isAvailable(String type, int level, int x, int y, int z, UUID player) {
        UUID holder = locks.get(key(type, level, x, y, z));
        return holder == null || holder.equals(player);
    }

    public static void lock(String type, int level, int x, int y, int z, UUID player) {
        locks.put(key(type, level, x, y, z), player);
    }

    public static void unlock(String type, int level, int x, int y, int z) {
        locks.remove(key(type, level, x, y, z));
    }

    /**
     * Снимает все блокировки конкретного игрока - подстраховка на конец сессии (обрыв связи,
     * смерть, админ-команда), чтобы точка гарантированно не осталась "залипшей" занятой
     * навсегда, даже если по какой-то причине точечный unlock в {@link JobSession} не сработал.
     */
    public static void unlockAllForPlayer(UUID player) {
        Iterator<Map.Entry<String, UUID>> it = locks.entrySet()
            .iterator();
        while (it.hasNext()) {
            Map.Entry<String, UUID> entry = it.next();
            if (entry.getValue()
                .equals(player)) {
                it.remove();
            }
        }
    }
}

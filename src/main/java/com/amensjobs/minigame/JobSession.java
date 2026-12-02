package com.amensjobs.minigame;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import com.amensjobs.config.AmensJobsConfig;
import com.amensjobs.jobs.JobLevel;
import com.amensjobs.jobs.JobType;

public class JobSession {

    public enum HitResult {
        MISS,
        MICROBLOCK_HIT,
        OBJECTIVE_COMPLETE
    }

    private static final long ANIMATION_DURATION_MS = 3000L;

    /**
     * Минимальный интервал между засчитанными ударами (защита от спама пакетами / макросов).
     * Реальный игрок физически не может кликать чаще, чем позволяет клиентский тик, поэтому
     * значение ниже длины тика (50мс) безопасно для честных игроков, но режет читы.
     */
    private static final long MIN_HIT_INTERVAL_MS = 100L;

    /**
     * Максимальная дистанция (в блоках) от игрока до цели, на которой удар засчитывается.
     * Даёт запас на задержку сети и движение, но не позволяет "бить" удалённые структуры.
     */
    private static final double MAX_HIT_REACH = 6.0D;
    private static final double MAX_HIT_REACH_SQ = MAX_HIT_REACH * MAX_HIT_REACH;

    private final JobType jobType;
    private final int originX;
    private final int originY;
    private final int originZ;
    private final int dimensionId;
    private final Random random = new Random();

    /**
     * UUID игрока-владельца сессии - нужен только для {@link LocationLockRegistry}
     * (какими локациями сейчас владеет именно эта сессия). У клиентского зеркала сессии
     * (см. конструктор {@link #JobSession(JobType)}) всегда {@code null} - блокировки
     * локаций это чисто серверная забота, клиент только отображает уже готовое решение.
     */
    private final UUID playerUUID;

    private long lastHitTimestamp = 0L;

    private TreeStructure currentTree;
    private JobLevel currentLevel;

    private final List<OreStructure> ores = new ArrayList<OreStructure>();
    private int activeOreIndex = -1;

    private int cubicsEarned;
    private int completedObjectives;
    private int lastReward;
    private boolean active;

    /**
     * Ровно один раз за смену (при её старте) с небольшой вероятностью выпадает "боссовая"
     * цель - первое дерево/жила смены получает сильно повышенную прочность и награду.
     * После завершения именно этой цели флаг сбрасывается, и дальнейшие цели в той же смене
     * идут в обычном режиме - боссовая цель это разовое событие на смену, а не постоянный режим.
     */
    private boolean bossObjective;

    /**
     * Фиксирует, была ли ПОСЛЕДНЯЯ завершённая цель боссовой - в отличие от
     * {@link #bossObjective}, который сбрасывается сразу же после завершения. Нужно тем, кто
     * обрабатывает результат удара уже постфактум (звуки, частицы) и должен знать, что именно
     * произошло, хотя внутреннее состояние сессии к этому моменту уже переключилось на обычный
     * режим.
     */
    private boolean lastCompletionWasBoss;

    // Поля анимации
    private boolean animationActive;
    private long animationStartTime;
    private double animationTreeOriginX;
    private double animationTreeOriginY;
    private double animationTreeOriginZ;
    private int animationTreeLevel;

    public JobSession(JobType jobType, int firstDurability, int originX, int originY, int originZ, int dimensionId,
        UUID playerUUID) {
        this.jobType = jobType;
        this.originX = originX;
        this.originY = originY;
        this.originZ = originZ;
        this.dimensionId = dimensionId;
        this.playerUUID = playerUUID;
        this.cubicsEarned = 0;
        this.completedObjectives = 0;
        this.lastReward = 0;
        this.active = true;
        this.animationActive = false;
        this.bossObjective = random.nextDouble() < AmensJobsConfig.bossChance;

        if (jobType == JobType.LUMBERJACK) {
            this.currentLevel = JobLevel.getLumberjackByDurability(firstDurability);
            spawnTree();
        } else {
            this.currentLevel = JobLevel.getMinerByDurability(firstDurability);
            buildOreList();
        }
    }

    /**
     * Создаёт "пустое" зеркало сессии для клиента - без побочных эффектов обычного
     * конструктора (никакого обращения к реестрам локаций, никакого спавна дерева/руды,
     * никакого boss-ролла). Наполняется исключительно через {@link #applyClientSync},
     * данные для которого приходят от сервера по сети.
     *
     * <p>
     * Существование этого конструктора - прямое следствие того, что раньше клиентский код
     * пытался читать {@link SessionManager} напрямую, ожидая найти там ту же сессию, что
     * создана на сервере. На выделённом сервере это два разных процесса Java с несвязанной
     * статической памятью, так что клиентская сторона всегда видела пустую карту. Теперь
     * клиент держит свою собственную сессию-зеркало, наполняемую по сети, а не пытается
     * дотянуться до серверной.
     * </p>
     */
    public JobSession(JobType jobType) {
        this.jobType = jobType;
        this.originX = 0;
        this.originY = 0;
        this.originZ = 0;
        this.dimensionId = 0;
        this.playerUUID = null;
        this.active = false;
        this.currentLevel = jobType == JobType.LUMBERJACK ? JobLevel.getLumberjackLevel(0) : JobLevel.getMinerLevel(0);
    }

    /**
     * Применяет состояние, присланное сервером (см. {@code SyncTargetPacket}), к этому
     * клиентскому зеркалу. Дерево/руда пересоздаются заново только если сменились origin
     * или прочность (новая цель) - в остальных случаях просто обновляется прогресс на уже
     * существующем объекте, чтобы не плодить мусор на каждый тик синхронизации.
     */
    public void applyClientSync(boolean active, boolean bossObjective, int levelNumber, int completedObjectives,
        int cubicsEarned, int lastReward, boolean animationActive, long animationStartTime, double structOriginX,
        double structOriginY, double structOriginZ, int structDurability, int hitCount, int targetIndex,
        int oreGridSize, boolean[] oreBroken) {

        this.active = active;
        this.bossObjective = bossObjective;
        this.completedObjectives = completedObjectives;
        this.cubicsEarned = cubicsEarned;
        this.lastReward = lastReward;
        this.animationActive = animationActive;
        this.animationStartTime = animationStartTime;
        this.currentLevel = jobType == JobType.LUMBERJACK ? JobLevel.getLumberjackLevel(levelNumber)
            : JobLevel.getMinerLevel(levelNumber);

        if (!active) {
            currentTree = null;
            ores.clear();
            activeOreIndex = -1;
            return;
        }

        if (jobType == JobType.LUMBERJACK) {
            if (currentTree == null || currentTree.getOriginX() != structOriginX
                || currentTree.getOriginY() != structOriginY
                || currentTree.getOriginZ() != structOriginZ
                || currentTree.getTotalTargets() != structDurability) {
                currentTree = new TreeStructure(structOriginX, structOriginY, structOriginZ, structDurability);
            }
            currentTree.setClientTarget(targetIndex, hitCount);

            if (animationActive) {
                this.animationTreeOriginX = structOriginX;
                this.animationTreeOriginY = structOriginY;
                this.animationTreeOriginZ = structOriginZ;
                this.animationTreeLevel = levelNumber;
            }
        } else {
            OreStructure ore = getActiveOre();
            if (ore == null || ore.getOriginX() != structOriginX
                || ore.getOriginY() != structOriginY
                || ore.getOriginZ() != structOriginZ
                || ore.getTotalTargets() != structDurability) {
                ore = new OreStructure(structOriginX, structOriginY, structOriginZ, structDurability, levelNumber);
                ore.setActive(true);
                ores.clear();
                ores.add(ore);
                activeOreIndex = 0;
            }

            ore.setClientHitCount(hitCount);
            if (oreBroken != null) {
                int n = ore.getGridSize();
                int idx = 0;
                for (int x = 0; x < n; x++) {
                    for (int y = 0; y < n; y++) {
                        for (int z = 0; z < n; z++) {
                            if (idx < oreBroken.length) {
                                ore.setClientBrokenState(x, y, z, oreBroken[idx]);
                            }
                            idx++;
                        }
                    }
                }
            }
        }
    }

    private void spawnTree() {
        // Освобождаем предыдущую точку (если это не первый вызов) - иначе она осталась бы
        // залипшей занятой этим игроком навсегда, хотя он уже переходит к следующему дереву.
        if (currentTree != null) {
            LocationLockRegistry.unlock(
                "tree",
                currentLevel.getLevel(),
                (int) currentTree.getOriginX(),
                (int) currentTree.getOriginY(),
                (int) currentTree.getOriginZ());
        }

        int level = currentLevel.getLevel();
        List<TreeLocation> locations = TreeLocationsRegistry.getByLevel(level);
        // Боссовая цель использует тот же пул локаций, что и выбранный игроком уровень -
        // отдельно настраивать точки для неё не нужно, меняется только прочность/награда.
        int durability = bossObjective ? AmensJobsConfig.lumberjackBossDurability : currentLevel.getDurability();

        if (locations.isEmpty()) {
            // Если нет мест для этого уровня – используем случайное место (старое поведение).
            // Блокировать тут особо нечего - точка каждый раз новая случайная, пересечение
            // маловероятно, а без реальных локаций иначе и не сделать.
            int offsetX = random.nextInt(11) - 5;
            int offsetZ = random.nextInt(11) - 5;
            double sx = originX + offsetX + 0.5D;
            double sy = originY + 0.1D;
            double sz = originZ + offsetZ + 0.5D;
            currentTree = new TreeStructure(sx, sy, sz, durability);
            return;
        }

        // Оставляем только точки, не занятые чужой активной сессией
        List<TreeLocation> available = new ArrayList<TreeLocation>();
        for (TreeLocation loc : locations) {
            if (LocationLockRegistry.isAvailable("tree", level, loc.getX(), loc.getY(), loc.getZ(), playerUUID)) {
                available.add(loc);
            }
        }

        // Все точки заняты другими игроками одновременно - крайний случай (например,
        // конкурентов больше, чем настроено локаций). Откатываемся на полный список, чтобы
        // игрок вообще получил дерево, ценой редкого визуального пересечения с чужим.
        TreeLocation loc = available.isEmpty() ? locations.get(random.nextInt(locations.size()))
            : available.get(random.nextInt(available.size()));

        double sx = loc.getX() + 0.5D;
        double sy = loc.getY() + 0.1D;
        double sz = loc.getZ() + 0.5D;
        currentTree = new TreeStructure(sx, sy, sz, durability);
        LocationLockRegistry.lock("tree", level, loc.getX(), loc.getY(), loc.getZ(), playerUUID);
    }

    private void buildOreList() {
        // Освобождаем точку текущей активной руды (если есть) до пересборки списка - иначе
        // при переходе с боссовой руды на обычный список эта точка осталась бы залипшей.
        OreStructure prevActive = getActiveOre();
        if (prevActive != null) {
            LocationLockRegistry.unlock(
                "ore",
                currentLevel.getLevel(),
                (int) prevActive.getOriginX(),
                (int) prevActive.getOriginY(),
                (int) prevActive.getOriginZ());
        }

        ores.clear();
        activeOreIndex = -1;

        List<OreLocation> all = OreLocationsRegistry.getByLevel(currentLevel.getLevel());
        if (all.isEmpty()) {
            pickActiveOre();
            return;
        }

        if (bossObjective) {
            // Боссовая жила - одна усиленная структура вместо полного списка, из того же пула
            // локаций выбранного уровня. Как только она добыта, onOreObjectiveComplete()
            // пересоберёт список уже в обычном режиме.
            OreLocation loc = all.get(random.nextInt(all.size()));
            OreStructure ore = new OreStructure(
                loc.getX(),
                loc.getY(),
                loc.getZ(),
                AmensJobsConfig.minerBossDurability,
                currentLevel.getLevel());
            ores.add(ore);
        } else {
            for (OreLocation loc : all) {
                OreStructure ore = new OreStructure(
                    loc.getX(),
                    loc.getY(),
                    loc.getZ(),
                    currentLevel.getDurability(),
                    currentLevel.getLevel());
                ores.add(ore);
            }
        }

        pickActiveOre();
    }

    private void pickActiveOre() {
        // Освобождаем предыдущую активную точку (переход к следующей руде в том же списке -
        // не путать с buildOreList(), который освобождает точку ДО пересборки списка).
        if (activeOreIndex >= 0 && activeOreIndex < ores.size()) {
            OreStructure prev = ores.get(activeOreIndex);
            LocationLockRegistry.unlock(
                "ore",
                currentLevel.getLevel(),
                (int) prev.getOriginX(),
                (int) prev.getOriginY(),
                (int) prev.getOriginZ());
        }

        for (OreStructure ore : ores) {
            ore.setActive(false);
        }

        if (ores.isEmpty()) {
            activeOreIndex = -1;
            return;
        }

        // Живая проверка занятости на момент выбора (а не на момент построения списка в
        // buildOreList()) - список мог "устареть", если кто-то другой занял точку уже после
        // того, как список был построен, но до того, как мы дошли до ротации на неё.
        List<Integer> available = new ArrayList<Integer>();
        for (int i = 0; i < ores.size(); i++) {
            OreStructure o = ores.get(i);
            if (LocationLockRegistry.isAvailable(
                "ore",
                currentLevel.getLevel(),
                (int) o.getOriginX(),
                (int) o.getOriginY(),
                (int) o.getOriginZ(),
                playerUUID)) {
                available.add(i);
            }
        }

        // Все точки заняты другими игроками одновременно - крайний случай, откатываемся на
        // случайную из полного списка ценой редкого визуального пересечения.
        activeOreIndex = available.isEmpty() ? random.nextInt(ores.size())
            : available.get(random.nextInt(available.size()));

        OreStructure chosen = ores.get(activeOreIndex);
        chosen.setActive(true);
        LocationLockRegistry.lock(
            "ore",
            currentLevel.getLevel(),
            (int) chosen.getOriginX(),
            (int) chosen.getOriginY(),
            (int) chosen.getOriginZ(),
            playerUUID);
    }

    public void startAnimation() {
        if (jobType != JobType.LUMBERJACK || currentTree == null) {
            return;
        }
        this.animationActive = true;
        this.animationStartTime = System.currentTimeMillis();
        this.animationTreeOriginX = currentTree.getOriginX();
        this.animationTreeOriginY = currentTree.getOriginY();
        this.animationTreeOriginZ = currentTree.getOriginZ();
        this.animationTreeLevel = currentLevel.getLevel();
    }

    public void updateAnimation() {
        if (!animationActive) {
            return;
        }
        if (System.currentTimeMillis() - animationStartTime >= ANIMATION_DURATION_MS) {
            animationActive = false;
            int nextLevelNum = randomLevel();
            currentLevel = JobLevel.getLumberjackLevel(nextLevelNum);
            spawnTree();
        }
    }

    public float getAnimationProgress() {
        if (!animationActive) {
            return 0.0F;
        }
        long elapsed = System.currentTimeMillis() - animationStartTime;
        float progress = (float) elapsed / (float) ANIMATION_DURATION_MS;
        return Math.min(progress, 1.0F);
    }

    public boolean isAnimationActive() {
        return animationActive;
    }

    public long getAnimationStartTime() {
        return animationStartTime;
    }

    public TreeStructure getAnimationTree() {
        if (!animationActive) {
            return null;
        }
        return currentTree;
    }

    public double getAnimationOriginX() {
        return animationTreeOriginX;
    }

    public double getAnimationOriginY() {
        return animationTreeOriginY;
    }

    public double getAnimationOriginZ() {
        return animationTreeOriginZ;
    }

    public int getAnimationLevel() {
        return animationTreeLevel;
    }

    /**
     * Обрабатывает попытку удара по текущей цели дерева.
     * Все проверки анти-чита (измерение, дистанция, частота) выполняются здесь, на сервере,
     * независимо от координат клика, присланных клиентом.
     *
     * @param playerDimension измерение, в котором физически находится игрок
     * @param playerX         реальная X-координата игрока (не из пакета)
     * @param playerY         реальная Y-координата игрока (не из пакета)
     * @param playerZ         реальная Z-координата игрока (не из пакета)
     */
    public HitResult onTargetHit(int playerDimension, double playerX, double playerY, double playerZ) {
        if (!active || animationActive) {
            return HitResult.MISS;
        }

        if (jobType != JobType.LUMBERJACK || currentTree == null) {
            return HitResult.MISS;
        }

        TargetCube target = currentTree.getCurrentTarget();
        if (target == null) {
            return HitResult.MISS;
        }

        double tx = target.getCenterX(currentTree.getOriginX());
        double ty = target.getCenterY(currentTree.getOriginY());
        double tz = target.getCenterZ(currentTree.getOriginZ());

        if (!canRegisterHit(playerDimension, playerX, playerY, playerZ, tx, ty, tz)) {
            return HitResult.MISS;
        }

        boolean complete = currentTree.hitCurrentTarget();

        if (complete) {
            return onTreeObjectiveComplete();
        }

        return HitResult.MICROBLOCK_HIT;
    }

    /**
     * Проверяет, что удар допустим: правильное измерение, игрок не дальше {@link #MAX_HIT_REACH}
     * от цели и не чаще {@link #MIN_HIT_INTERVAL_MS} с прошлого засчитанного удара.
     * Обновляет метку времени последнего удара при успехе.
     */
    private boolean canRegisterHit(int playerDimension, double playerX, double playerY, double playerZ, double targetX,
        double targetY, double targetZ) {
        if (playerDimension != dimensionId) {
            return false;
        }

        long now = System.currentTimeMillis();
        if (now - lastHitTimestamp < MIN_HIT_INTERVAL_MS) {
            return false;
        }

        double dx = playerX - targetX;
        double dy = playerY - targetY;
        double dz = playerZ - targetZ;
        double distSq = dx * dx + dy * dy + dz * dz;
        if (distSq > MAX_HIT_REACH_SQ) {
            return false;
        }

        lastHitTimestamp = now;
        return true;
    }

    private HitResult onTreeObjectiveComplete() {
        completedObjectives++;
        lastCompletionWasBoss = bossObjective;
        lastReward = bossObjective ? AmensJobsConfig.lumberjackBossReward : currentLevel.getCubicsReward();
        cubicsEarned += lastReward;

        // Боссовая цель разовая на смену - как только она добыта, дальше идёт обычная
        // случайная прогрессия уровней, как и раньше.
        bossObjective = false;

        startAnimation();
        return HitResult.OBJECTIVE_COMPLETE;
    }

    private HitResult onOreObjectiveComplete() {
        completedObjectives++;
        lastCompletionWasBoss = bossObjective;
        lastReward = bossObjective ? AmensJobsConfig.minerBossReward : currentLevel.getCubicsReward();
        cubicsEarned += lastReward;

        if (bossObjective) {
            // Боссовая жила разовая на смену - пересобираем список уже в обычном режиме.
            bossObjective = false;
            buildOreList();
        } else {
            for (OreStructure ore : ores) {
                ore.restore();
            }
            pickActiveOre();
        }

        return HitResult.OBJECTIVE_COMPLETE;
    }

    private int randomLevel() {
        double value = random.nextDouble();
        if (value < 0.5D) return 0;
        if (value < 0.8D) return 1;
        return 2;
    }

    public float getOverallProgress() {
        if (jobType == JobType.LUMBERJACK && currentTree != null) {
            return currentTree.getProgress();
        }
        OreStructure activeOre = getActiveOre();
        if (activeOre != null) {
            return activeOre.getProgress();
        }
        return 0.0F;
    }

    public int getTotalHits() {
        if (jobType == JobType.LUMBERJACK && currentTree != null) {
            return currentTree.getHitCount();
        }
        OreStructure activeOre = getActiveOre();
        if (activeOre != null) {
            return activeOre.getHitCount();
        }
        return 0;
    }

    public int getTotalDurability() {
        if (bossObjective) {
            return jobType == JobType.LUMBERJACK ? AmensJobsConfig.lumberjackBossDurability
                : AmensJobsConfig.minerBossDurability;
        }
        return currentLevel.getDurability();
    }

    public boolean isBossObjective() {
        return bossObjective;
    }

    public boolean isLastCompletionBoss() {
        return lastCompletionWasBoss;
    }

    public TargetCube getCurrentTargetCube() {
        if (jobType == JobType.LUMBERJACK && currentTree != null) {
            return currentTree.getCurrentTarget();
        }
        return null;
    }

    public double getStructureOriginX() {
        if (currentTree != null) return currentTree.getOriginX();
        OreStructure activeOre = getActiveOre();
        if (activeOre != null) return activeOre.getOriginX();
        return originX;
    }

    public double getStructureOriginY() {
        if (currentTree != null) return currentTree.getOriginY();
        OreStructure activeOre = getActiveOre();
        if (activeOre != null) return activeOre.getOriginY();
        return originY;
    }

    public double getStructureOriginZ() {
        if (currentTree != null) return currentTree.getOriginZ();
        OreStructure activeOre = getActiveOre();
        if (activeOre != null) return activeOre.getOriginZ();
        return originZ;
    }

    public TreeStructure getCurrentTree() {
        return currentTree;
    }

    public OreStructure getCurrentOre() {
        return getActiveOre();
    }

    public OreStructure getActiveOre() {
        if (activeOreIndex < 0 || activeOreIndex >= ores.size()) return null;
        return ores.get(activeOreIndex);
    }

    public List<OreStructure> getAllOres() {
        return ores;
    }

    public void finish() {
        if (currentTree != null) {
            LocationLockRegistry.unlock(
                "tree",
                currentLevel.getLevel(),
                (int) currentTree.getOriginX(),
                (int) currentTree.getOriginY(),
                (int) currentTree.getOriginZ());
        }
        OreStructure activeOre = getActiveOre();
        if (activeOre != null) {
            LocationLockRegistry.unlock(
                "ore",
                currentLevel.getLevel(),
                (int) activeOre.getOriginX(),
                (int) activeOre.getOriginY(),
                (int) activeOre.getOriginZ());
        }

        active = false;
        animationActive = false;
        currentTree = null;
        ores.clear();
        activeOreIndex = -1;
    }

    public boolean isActive() {
        return active;
    }

    public JobType getJobType() {
        return jobType;
    }

    public int getCubicsEarned() {
        return cubicsEarned;
    }

    public int getTreesCompleted() {
        return completedObjectives;
    }

    public int getLastReward() {
        return lastReward;
    }

    public int getCurrentLevelNumber() {
        return currentLevel.getLevel();
    }

    public JobLevel getCurrentLevel() {
        return currentLevel;
    }

    public int getOriginX() {
        return originX;
    }

    public int getOriginY() {
        return originY;
    }

    public int getOriginZ() {
        return originZ;
    }

    /**
     * Обрабатывает попытку разбить микроблок активной руды.
     * Все проверки анти-чита (измерение, дистанция, частота) выполняются здесь, на сервере,
     * независимо от координат микроблока, присланных клиентом.
     *
     * @param playerDimension измерение, в котором физически находится игрок
     * @param playerX         реальная X-координата игрока (не из пакета)
     * @param playerY         реальная Y-координата игрока (не из пакета)
     * @param playerZ         реальная Z-координата игрока (не из пакета)
     */
    public HitResult onOreMicroHit(int gridX, int gridY, int gridZ, int playerDimension, double playerX, double playerY,
        double playerZ) {
        if (!active) return HitResult.MISS;

        OreStructure activeOre = getActiveOre();
        if (activeOre == null) return HitResult.MISS;

        // Приблизительный мировой центр всей структуры руды (куб 1x1x1) - достаточно точно
        // для проверки досягаемости, реальная позиция микроблока не нужна для анти-чита.
        double oreX = activeOre.getOriginX() + 0.5D;
        double oreY = activeOre.getOriginY() + 0.5D;
        double oreZ = activeOre.getOriginZ() + 0.5D;

        if (!canRegisterHit(playerDimension, playerX, playerY, playerZ, oreX, oreY, oreZ)) {
            return HitResult.MISS;
        }

        boolean broken = activeOre.breakMicroblock(gridX, gridY, gridZ);
        if (!broken) {
            return HitResult.MISS;
        }

        if (activeOre.isComplete()) {
            return onOreObjectiveComplete();
        }

        return HitResult.MICROBLOCK_HIT;
    }
}

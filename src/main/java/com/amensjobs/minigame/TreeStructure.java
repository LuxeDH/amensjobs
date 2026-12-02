package com.amensjobs.minigame;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class TreeStructure {

    private final double originX;
    private final double originY;
    private final double originZ;
    private final int totalTargets;
    private final List<double[]> blockCenters;
    private final List<Boolean> isTrunkBlock;
    private final Random random = new Random();

    // Фиксированные размеры
    private static final double TRUNK_HEIGHT = 9.0D;
    private static final double TRUNK_RADIUS = 1.0D;
    private static final double CROWN_RADIUS = 3.0D;
    private static final double CROWN_HEIGHT = 5.0D;
    private static final double BLOCK_SIZE = 0.5D;
    private static final double TRUNK_ANGLE_STEP = 30.0D; // 12 блоков на окружность, достаточно зазоров

    private static final double TARGET_MIN_Y = 0.5D;
    private static final double TARGET_MAX_Y = 4.5D;

    private TargetCube currentTarget;
    private int hitCount;
    private int currentTargetIndex;

    public TreeStructure(double originX, double originY, double originZ, int durability) {
        this.originX = originX;
        this.originY = originY;
        this.originZ = originZ;
        this.totalTargets = durability;
        this.blockCenters = new ArrayList<double[]>();
        this.isTrunkBlock = new ArrayList<Boolean>();
        this.hitCount = 0;
        this.currentTargetIndex = -1;

        generateTrunk();
        generateCrown();
        pickNextTarget();
    }

    private void generateTrunk() {
        double half = BLOCK_SIZE / 2.0D;
        int segments = (int) Math.ceil(TRUNK_HEIGHT / BLOCK_SIZE);
        int angles = (int) (360.0D / TRUNK_ANGLE_STEP);

        for (int seg = 0; seg < segments; seg++) {
            double y = seg * BLOCK_SIZE + half;
            if (y > TRUNK_HEIGHT) break;

            for (int a = 0; a < angles; a++) {
                double rad = Math.toRadians(a * TRUNK_ANGLE_STEP);
                double x = Math.cos(rad) * TRUNK_RADIUS;
                double z = Math.sin(rad) * TRUNK_RADIUS;
                blockCenters.add(new double[] { x, y, z });
                isTrunkBlock.add(true);
            }
        }
    }

    private void generateCrown() {
        double half = BLOCK_SIZE / 2.0D;
        double step = BLOCK_SIZE;

        double cx = 0.0D;
        double cy = TRUNK_HEIGHT;
        double cz = 0.0D;

        double rx = CROWN_RADIUS;
        double ry = CROWN_HEIGHT;
        double rz = CROWN_RADIUS;

        for (double x = -rx; x <= rx + half; x += step) {
            for (double y = -ry; y <= ry + half; y += step) {
                for (double z = -rz; z <= rz + half; z += step) {
                    double dx = x / rx;
                    double dy = y / ry;
                    double dz = z / rz;
                    if (dx * dx + dy * dy + dz * dz <= 1.0D) {
                        blockCenters.add(new double[] { cx + x, cy + y, cz + z });
                        isTrunkBlock.add(false);
                    }
                }
            }
        }
    }

    public TargetCube pickNextTarget() {
        if (hitCount >= totalTargets) {
            currentTarget = null;
            currentTargetIndex = -1;
            return null;
        }

        List<Integer> candidates = new ArrayList<Integer>();
        for (int i = 0; i < blockCenters.size(); i++) {
            double[] c = blockCenters.get(i);
            if (isTrunkBlock.get(i) && c[1] >= TARGET_MIN_Y && c[1] <= TARGET_MAX_Y && isSurfaceBlock(i)) {
                candidates.add(i);
            }
        }

        if (candidates.isEmpty()) {
            // Fallback: любой блок ствола в допустимом диапазоне
            for (int i = 0; i < blockCenters.size(); i++) {
                double[] c = blockCenters.get(i);
                if (isTrunkBlock.get(i) && c[1] >= TARGET_MIN_Y && c[1] <= TARGET_MAX_Y) {
                    candidates.add(i);
                    break;
                }
            }
        }

        if (candidates.isEmpty()) {
            // Ещё fallback: любой блок ствола
            for (int i = 0; i < blockCenters.size(); i++) {
                if (isTrunkBlock.get(i)) {
                    candidates.add(i);
                    break;
                }
            }
        }

        if (candidates.isEmpty()) {
            currentTargetIndex = random.nextInt(blockCenters.size());
        } else {
            currentTargetIndex = candidates.get(random.nextInt(candidates.size()));
        }

        double[] center = blockCenters.get(currentTargetIndex);
        // TargetCube хранит координаты ЦЕНТРА блока (так их трактуют getCenterX/Y/Z
        // и рендерер) - раньше здесь заранее вычитался half, из-за чего центр превращался
        // в угол, а потребители координат (которые сами ничего не вычитают) получали точку,
        // смещённую на четверть блока от настоящего центра.
        currentTarget = new TargetCube(center[0], center[1], center[2], BLOCK_SIZE);

        return currentTarget;
    }

    private boolean isSurfaceBlock(int index) {
        double[] c = blockCenters.get(index);
        double half = BLOCK_SIZE / 2.0D + 0.01D;

        // Проверяем наличие пустого пространства по всем 6 направлениям
        double[][] offsets = { { half, 0, 0 }, { -half, 0, 0 }, { 0, half, 0 }, { 0, -half, 0 }, { 0, 0, half },
            { 0, 0, -half } };

        for (double[] off : offsets) {
            double nx = c[0] + off[0];
            double ny = c[1] + off[1];
            double nz = c[2] + off[2];

            if (!hasBlockAt(nx, ny, nz)) {
                return true;
            }
        }
        return false;
    }

    private boolean hasBlockAt(double x, double y, double z) {
        double threshold = BLOCK_SIZE * 0.4D; // чуть больше для надёжности
        for (double[] b : blockCenters) {
            if (Math.abs(b[0] - x) < threshold && Math.abs(b[1] - y) < threshold && Math.abs(b[2] - z) < threshold) {
                return true;
            }
        }
        return false;
    }

    public boolean hitCurrentTarget() {
        if (currentTarget == null) {
            return false;
        }

        hitCount++;

        if (hitCount >= totalTargets) {
            currentTarget = null;
            currentTargetIndex = -1;
            return true;
        }

        pickNextTarget();
        return false;
    }

    public boolean isComplete() {
        return hitCount >= totalTargets;
    }

    /**
     * Устанавливает текущую цель по индексу блока напрямую, без обращения к {@link #random}.
     * Используется клиентским зеркалом сессии: индекс цели выбирает сервер (через свой
     * {@link #random}), и клиент должен отразить именно его выбор, а не сделать свой
     * собственный случайный выбор, который не совпадёт с тем, что реально активно на сервере.
     */
    public void setClientTarget(int index, int hits) {
        this.hitCount = hits;
        if (index < 0 || index >= blockCenters.size()) {
            currentTarget = null;
            currentTargetIndex = -1;
            return;
        }
        currentTargetIndex = index;
        double[] center = blockCenters.get(index);
        currentTarget = new TargetCube(center[0], center[1], center[2], BLOCK_SIZE);
    }

    public int getCurrentTargetIndex() {
        return currentTargetIndex;
    }

    public float getProgress() {
        if (totalTargets <= 0) {
            return 0.0F;
        }
        return (float) hitCount / (float) totalTargets;
    }

    public TargetCube getCurrentTarget() {
        return currentTarget;
    }

    public double getOriginX() {
        return originX;
    }

    public double getOriginY() {
        return originY;
    }

    public double getOriginZ() {
        return originZ;
    }

    public int getTotalTargets() {
        return totalTargets;
    }

    public int getHitCount() {
        return hitCount;
    }

    public double getTrunkHeight() {
        return TRUNK_HEIGHT;
    }

    public double getTrunkRadius() {
        return TRUNK_RADIUS;
    }

    public double getCrownRadius() {
        return CROWN_RADIUS;
    }

    public double getCrownHeight() {
        return CROWN_HEIGHT;
    }

    public double getTotalHeight() {
        return TRUNK_HEIGHT + CROWN_HEIGHT;
    }

    public List<double[]> getBlockCenters() {
        return blockCenters;
    }

    public List<Boolean> getIsTrunkBlock() {
        return isTrunkBlock;
    }

    public static double getBlockSize() {
        return BLOCK_SIZE;
    }
}

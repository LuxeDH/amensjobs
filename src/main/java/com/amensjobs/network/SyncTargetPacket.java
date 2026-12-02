package com.amensjobs.network;

import net.minecraft.client.Minecraft;

import com.amensjobs.client.ClientSessionCache;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/**
 * Сервер -> клиент: полный слепок видимого состояния текущей рабочей сессии игрока (тип
 * работы, boss-флаг, прогресс, позиция/прочность активного дерева/руды, состояние решётки
 * микроблоков руды). Рассылается периодически с серверного тика игрокам с активной
 * сессией, плюс один раз при её завершении - см.
 * {@link com.amensjobs.events.JobEventHandler#onServerTick}.
 *
 * <p>
 * До появления этого пакета клиентские классы (оверлей прогресса, рендер цели, обработчик
 * клика, блокировщик взаимодействия с блоками) читали состояние сессии напрямую из
 * {@code SessionManager} - подход, который работает только в одиночной игре (сервер и
 * клиент делят один процесс Java, а значит и одну и ту же статическую карту сессий) и
 * полностью ломается на выделенном сервере, где клиентский {@code SessionManager} - это
 * отдельная, всегда пустая карта в другом процессе.
 * </p>
 */
public class SyncTargetPacket implements IMessage {

    private int jobTypeOrdinal;
    private boolean active;
    private boolean bossObjective;
    private int levelNumber;
    private int completedObjectives;
    private int cubicsEarned;
    private int lastReward;
    private boolean animationActive;
    private long animationStartTime;
    private double originX;
    private double originY;
    private double originZ;
    private int durability;
    private int hitCount;
    private int targetIndex;
    private int oreGridSize;
    private byte[] oreBrokenPacked = new byte[0];

    public SyncTargetPacket() {}

    /** Полное активное состояние. */
    public SyncTargetPacket(int jobTypeOrdinal, boolean bossObjective, int levelNumber, int completedObjectives,
        int cubicsEarned, int lastReward, boolean animationActive, long animationStartTime, double originX,
        double originY, double originZ, int durability, int hitCount, int targetIndex, int oreGridSize,
        byte[] oreBrokenPacked) {
        this.jobTypeOrdinal = jobTypeOrdinal;
        this.active = true;
        this.bossObjective = bossObjective;
        this.levelNumber = levelNumber;
        this.completedObjectives = completedObjectives;
        this.cubicsEarned = cubicsEarned;
        this.lastReward = lastReward;
        this.animationActive = animationActive;
        this.animationStartTime = animationStartTime;
        this.originX = originX;
        this.originY = originY;
        this.originZ = originZ;
        this.durability = durability;
        this.hitCount = hitCount;
        this.targetIndex = targetIndex;
        this.oreGridSize = oreGridSize;
        this.oreBrokenPacked = oreBrokenPacked != null ? oreBrokenPacked : new byte[0];
    }

    /** Конструктор для "сессия неактивна/закончена" - разом очищает клиентское зеркало. */
    public static SyncTargetPacket inactive() {
        SyncTargetPacket p = new SyncTargetPacket();
        p.active = false;
        return p;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        active = buf.readBoolean();
        if (!active) {
            return;
        }
        jobTypeOrdinal = buf.readByte();
        bossObjective = buf.readBoolean();
        levelNumber = buf.readInt();
        completedObjectives = buf.readInt();
        cubicsEarned = buf.readInt();
        lastReward = buf.readInt();
        animationActive = buf.readBoolean();
        animationStartTime = buf.readLong();
        originX = buf.readDouble();
        originY = buf.readDouble();
        originZ = buf.readDouble();
        durability = buf.readInt();
        hitCount = buf.readInt();
        targetIndex = buf.readInt();
        oreGridSize = buf.readInt();
        int packedLen = buf.readInt();
        oreBrokenPacked = new byte[packedLen];
        if (packedLen > 0) {
            buf.readBytes(oreBrokenPacked);
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBoolean(active);
        if (!active) {
            return;
        }
        buf.writeByte(jobTypeOrdinal);
        buf.writeBoolean(bossObjective);
        buf.writeInt(levelNumber);
        buf.writeInt(completedObjectives);
        buf.writeInt(cubicsEarned);
        buf.writeInt(lastReward);
        buf.writeBoolean(animationActive);
        buf.writeLong(animationStartTime);
        buf.writeDouble(originX);
        buf.writeDouble(originY);
        buf.writeDouble(originZ);
        buf.writeInt(durability);
        buf.writeInt(hitCount);
        buf.writeInt(targetIndex);
        buf.writeInt(oreGridSize);
        buf.writeInt(oreBrokenPacked.length);
        if (oreBrokenPacked.length > 0) {
            buf.writeBytes(oreBrokenPacked);
        }
    }

    public int getJobTypeOrdinal() {
        return jobTypeOrdinal;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isBossObjective() {
        return bossObjective;
    }

    public int getLevelNumber() {
        return levelNumber;
    }

    public int getCompletedObjectives() {
        return completedObjectives;
    }

    public int getCubicsEarned() {
        return cubicsEarned;
    }

    public int getLastReward() {
        return lastReward;
    }

    public boolean isAnimationActive() {
        return animationActive;
    }

    public long getAnimationStartTime() {
        return animationStartTime;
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

    public int getDurability() {
        return durability;
    }

    public int getHitCount() {
        return hitCount;
    }

    public int getTargetIndex() {
        return targetIndex;
    }

    public int getOreGridSize() {
        return oreGridSize;
    }

    public byte[] getOreBrokenPacked() {
        return oreBrokenPacked;
    }

    public static class Handler implements IMessageHandler<SyncTargetPacket, IMessage> {

        @Override
        public IMessage onMessage(final SyncTargetPacket message, MessageContext ctx) {
            Minecraft.getMinecraft()
                .func_152344_a(new Runnable() {

                    @Override
                    public void run() {
                        ClientSessionCache.applySync(message);
                    }
                });
            return null;
        }
    }
}

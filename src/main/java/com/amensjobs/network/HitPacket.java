package com.amensjobs.network;

import net.minecraft.entity.player.EntityPlayer;

import com.amensjobs.events.JobEventHandler;
import com.amensjobs.util.ServerThreadExecutor;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class HitPacket implements IMessage {

    public static final int MODE_TREE = 0;
    public static final int MODE_ORE = 1;

    private int mode;

    private double x;
    private double y;
    private double z;

    private int gridX;
    private int gridY;
    private int gridZ;

    public HitPacket() {}

    public static HitPacket forTree(double x, double y, double z) {
        HitPacket p = new HitPacket();
        p.mode = MODE_TREE;
        p.x = x;
        p.y = y;
        p.z = z;
        return p;
    }

    public static HitPacket forOre(int gridX, int gridY, int gridZ) {
        HitPacket p = new HitPacket();
        p.mode = MODE_ORE;
        p.gridX = gridX;
        p.gridY = gridY;
        p.gridZ = gridZ;
        return p;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        mode = buf.readInt();
        if (mode == MODE_TREE) {
            x = buf.readDouble();
            y = buf.readDouble();
            z = buf.readDouble();
        } else {
            gridX = buf.readInt();
            gridY = buf.readInt();
            gridZ = buf.readInt();
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(mode);
        if (mode == MODE_TREE) {
            buf.writeDouble(x);
            buf.writeDouble(y);
            buf.writeDouble(z);
        } else {
            buf.writeInt(gridX);
            buf.writeInt(gridY);
            buf.writeInt(gridZ);
        }
    }

    public static class Handler implements IMessageHandler<HitPacket, IMessage> {

        @Override
        public IMessage onMessage(final HitPacket message, MessageContext ctx) {
            final EntityPlayer player = ctx.getServerHandler().playerEntity;
            if (player == null) {
                return null;
            }

            ServerThreadExecutor.schedule(new Runnable() {

                @Override
                public void run() {
                    if (message.mode == MODE_TREE) {
                        JobEventHandler.handleTreeHitOnServer(player, message.x, message.y, message.z);
                    } else {
                        JobEventHandler.handleOreHitOnServer(player, message.gridX, message.gridY, message.gridZ);
                    }
                }
            });
            return null;
        }
    }
}

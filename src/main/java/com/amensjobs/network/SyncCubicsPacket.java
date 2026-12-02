package com.amensjobs.network;

import com.amensjobs.client.ClientCubicsCache;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class SyncCubicsPacket implements IMessage {

    private int totalCubics;
    private int lumberjackEarnings;
    private int minerEarnings;

    public SyncCubicsPacket() {}

    public SyncCubicsPacket(int totalCubics, int lumberjackEarnings, int minerEarnings) {
        this.totalCubics = totalCubics;
        this.lumberjackEarnings = lumberjackEarnings;
        this.minerEarnings = minerEarnings;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        totalCubics = buf.readInt();
        lumberjackEarnings = buf.readInt();
        minerEarnings = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(totalCubics);
        buf.writeInt(lumberjackEarnings);
        buf.writeInt(minerEarnings);
    }

    public static class Handler implements IMessageHandler<SyncCubicsPacket, IMessage> {

        @Override
        public IMessage onMessage(SyncCubicsPacket message, MessageContext ctx) {
            ClientCubicsCache.update(message.totalCubics, message.lumberjackEarnings, message.minerEarnings);
            return null;
        }
    }
}

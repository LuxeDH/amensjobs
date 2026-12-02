package com.amensjobs.network;

import net.minecraft.entity.player.EntityPlayer;

import com.amensjobs.entity.EntityLumberjack;
import com.amensjobs.entity.EntityMiner;
import com.amensjobs.util.ServerThreadExecutor;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class AcceptShiftPacket implements IMessage {

    private int jobType;
    private int level;

    public AcceptShiftPacket() {}

    public AcceptShiftPacket(int jobType, int level) {
        this.jobType = jobType;
        this.level = level;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        jobType = buf.readInt();
        level = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(jobType);
        buf.writeInt(level);
    }

    public static class Handler implements IMessageHandler<AcceptShiftPacket, IMessage> {

        @Override
        public IMessage onMessage(final AcceptShiftPacket message, MessageContext ctx) {
            final EntityPlayer player = ctx.getServerHandler().playerEntity;
            if (player == null) {
                return null;
            }

            ServerThreadExecutor.schedule(new Runnable() {

                @Override
                public void run() {
                    if (message.jobType == OpenDialogPacket.JOB_LUMBERJACK) {
                        EntityLumberjack.handleLevelChoice(player, message.level);
                    } else if (message.jobType == OpenDialogPacket.JOB_MINER) {
                        EntityMiner.handleLevelChoice(player, message.level);
                    }
                }
            });
            return null;
        }
    }
}

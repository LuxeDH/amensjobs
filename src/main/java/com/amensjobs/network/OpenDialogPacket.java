package com.amensjobs.network;

import com.amensjobs.AmensJobs;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class OpenDialogPacket implements IMessage {

    public static final int JOB_LUMBERJACK = 0;
    public static final int JOB_MINER = 1;

    private int jobType;

    public OpenDialogPacket() {}

    public OpenDialogPacket(int jobType) {
        this.jobType = jobType;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        jobType = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(jobType);
    }

    public int getJobType() {
        return jobType;
    }

    public static class Handler implements IMessageHandler<OpenDialogPacket, IMessage> {

        @Override
        public IMessage onMessage(OpenDialogPacket message, MessageContext ctx) {
            AmensJobs.proxy.openNpcDialog(message.getJobType());
            return null;
        }
    }
}

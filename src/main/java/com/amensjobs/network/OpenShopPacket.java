package com.amensjobs.network;

import com.amensjobs.AmensJobs;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class OpenShopPacket implements IMessage {

    public OpenShopPacket() {}

    @Override
    public void fromBytes(ByteBuf buf) {}

    @Override
    public void toBytes(ByteBuf buf) {}

    public static class Handler implements IMessageHandler<OpenShopPacket, IMessage> {

        @Override
        public IMessage onMessage(OpenShopPacket message, MessageContext ctx) {
            AmensJobs.proxy.openShop();
            return null;
        }
    }
}

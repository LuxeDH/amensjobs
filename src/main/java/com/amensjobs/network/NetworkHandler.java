package com.amensjobs.network;

import net.minecraft.world.World;

import com.amensjobs.AmensJobs;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;

public class NetworkHandler {

    public static SimpleNetworkWrapper INSTANCE;
    private static int id = 0;

    public static void init() {
        INSTANCE = new SimpleNetworkWrapper(AmensJobs.MODID);

        INSTANCE.registerMessage(HitPacket.Handler.class, HitPacket.class, id++, Side.SERVER);
        INSTANCE.registerMessage(OpenDialogPacket.Handler.class, OpenDialogPacket.class, id++, Side.CLIENT);
        INSTANCE.registerMessage(AcceptShiftPacket.Handler.class, AcceptShiftPacket.class, id++, Side.SERVER);
        INSTANCE.registerMessage(OpenShopPacket.Handler.class, OpenShopPacket.class, id++, Side.CLIENT);
        INSTANCE.registerMessage(BuyItemPacket.Handler.class, BuyItemPacket.class, id++, Side.SERVER);
        INSTANCE.registerMessage(SyncCubicsPacket.Handler.class, SyncCubicsPacket.class, id++, Side.CLIENT);
        INSTANCE.registerMessage(SyncTargetPacket.Handler.class, SyncTargetPacket.class, id++, Side.CLIENT);
    }

    /**
     * Утилитный метод для отправки пакета всем игрокам в радиусе.
     */
    public static void sendToAllAround(IMessage message, World world, double x, double y, double z, double range) {
        INSTANCE.sendToAllAround(message, new NetworkRegistry.TargetPoint(world.provider.dimensionId, x, y, z, range));
    }
}

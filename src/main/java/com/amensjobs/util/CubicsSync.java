package com.amensjobs.util;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;

import com.amensjobs.jobs.PlayerJobData;
import com.amensjobs.network.NetworkHandler;
import com.amensjobs.network.SyncCubicsPacket;
import com.amensjobs.storage.PlayerStorage;

public final class CubicsSync {

    private CubicsSync() {}

    public static void sync(EntityPlayer player) {
        if (!(player instanceof EntityPlayerMP)) {
            return;
        }

        PlayerStorage storage = PlayerStorage.getOrCreate(player);
        PlayerJobData data = storage.getJobData(player);

        NetworkHandler.INSTANCE.sendTo(
            new SyncCubicsPacket(data.getTotalCubics(), data.getLumberjackEarnings(), data.getMinerEarnings()),
            (EntityPlayerMP) player);
    }
}

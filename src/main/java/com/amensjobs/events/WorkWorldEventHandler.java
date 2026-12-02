package com.amensjobs.events;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;

import com.amensjobs.work.WorkWorldManager;

import cpw.mods.fml.common.eventhandler.Event.Result;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public class WorkWorldEventHandler {

    @SubscribeEvent
    public void onLivingSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (event.entity == null) return;
        if (event.entity.worldObj == null) return;
        if (event.entity.worldObj.provider.dimensionId != WorkWorldManager.getWorkDimension()) return;

        // Запрещаем спавн любых существ, кроме игроков
        if (!(event.entity instanceof EntityPlayer)) {
            event.setResult(Result.DENY);
        }
    }

    @SubscribeEvent
    public void onLivingSpawnSpecial(LivingSpawnEvent.SpecialSpawn event) {
        if (event.entity == null) return;
        if (event.entity.worldObj == null) return;
        if (event.entity.worldObj.provider.dimensionId != WorkWorldManager.getWorkDimension()) return;

        // Запрещаем спавн любых существ, кроме игроков
        if (!(event.entity instanceof EntityPlayer)) {
            event.setCanceled(true);
        }
    }
}

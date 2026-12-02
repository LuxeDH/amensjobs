package com.amensjobs.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderLivingEvent;

import com.amensjobs.work.WorkWorldManager;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public class WorkWorldClientHandler {

    @SubscribeEvent
    public void onRenderLiving(RenderLivingEvent.Pre event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return;
        if (mc.thePlayer.dimension != WorkWorldManager.getWorkDimension()) return;
        if (event.entity == mc.thePlayer) return;
        if (event.entity instanceof EntityPlayer) {
            event.setCanceled(true); // не рендерить других игроков
        }
    }
}

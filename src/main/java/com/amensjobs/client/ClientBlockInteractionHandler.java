package com.amensjobs.client;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import com.amensjobs.minigame.JobSession;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public class ClientBlockInteractionHandler {

    @SubscribeEvent
    public void onPlayerInteract(PlayerInteractEvent event) {
        EntityPlayer player = event.entityPlayer;
        if (player == null) return;
        if (!player.worldObj.isRemote) return;

        // Если игрок в активной сессии – отменяем все клики по блокам
        JobSession session = ClientSessionCache.getSession();
        if (session != null && session.isActive()) {
            if (event.action == PlayerInteractEvent.Action.LEFT_CLICK_BLOCK
                || event.action == PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) {
                event.setCanceled(true);
            }
        }
    }
}

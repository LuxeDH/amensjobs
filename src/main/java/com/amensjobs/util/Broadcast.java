package com.amensjobs.util;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.StatCollector;

public class Broadcast {

    private Broadcast() {}

    /**
     * Рассылает всем игрокам на сервере сообщение о том, что у указанного игрока началась
     * боссовая цель (усиленное дерево/жила). Видно всем, а не только самому игроку - это
     * редкое событие, и остальным должно быть интересно узнать, что оно произошло.
     *
     * @param player  игрок, у которого выпала боссовая цель
     * @param langKey ключ локализации, принимающий один параметр форматирования - имя игрока
     */
    public static void bossObjectiveStarted(EntityPlayer player, String langKey) {
        String message = StatCollector.translateToLocalFormatted(langKey, player.getCommandSenderName());

        MinecraftServer server = MinecraftServer.getServer();
        if (server != null && server.getConfigurationManager() != null) {
            server.getConfigurationManager()
                .sendChatMsg(new ChatComponentText(message));
        }
    }
}

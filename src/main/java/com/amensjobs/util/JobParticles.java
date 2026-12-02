package com.amensjobs.util;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import com.amensjobs.config.AmensJobsConfig;

/**
 * Спавн частиц вокруг боссовых целей. Работает только на сервере: у {@code World} метод
 * spawnParticle на клиенте ничего не делает (партиклы клиента не создают сетевой пакет и
 * никому кроме себя не видны), а нужный серверный метод рассылки частиц всем игрокам рядом
 * ({@code WorldServer.func_147487_a}) даже в "stable" MCP-маппингах для 1.7.10 не получил
 * человекочитаемого имени и остался обфусцированным.
 */
public final class JobParticles {

    private JobParticles() {}

    /**
     * Золотая аура вокруг активной боссовой цели - несколько частиц "reddust", перекрашенных
     * в золотой цвет. Offset-параметры у reddust с count=0 интерпретируются игрой как RGB, а
     * не как скорость/разброс - стандартный приём для цветной пыли в 1.7.10.
     */
    public static void spawnBossAura(World world, double x, double y, double z) {
        if (world == null || world.isRemote || !(world instanceof WorldServer) || !AmensJobsConfig.soundsEnabled) {
            return;
        }

        WorldServer server = (WorldServer) world;
        for (int i = 0; i < 3; i++) {
            double ox = (world.rand.nextDouble() - 0.5D) * 1.6D;
            double oy = world.rand.nextDouble() * 1.6D;
            double oz = (world.rand.nextDouble() - 0.5D) * 1.6D;
            // count=0 -> reddust трактует offset как RGB (золотой: 1.0/0.84/0.0), а не разброс
            server.func_147487_a("reddust", x + ox, y + oy, z + oz, 0, 1.0D, 0.84D, 0.0D, 1.0D);
        }
    }

    /**
     * Праздничный залп частиц при добыче/срубе боссовой цели - виден всем игрокам рядом.
     */
    public static void spawnBossCelebration(EntityPlayer player) {
        if (player == null || player.worldObj == null
            || player.worldObj.isRemote
            || !(player.worldObj instanceof WorldServer)
            || !AmensJobsConfig.soundsEnabled) {
            return;
        }

        WorldServer server = (WorldServer) player.worldObj;

        server.func_147487_a("happyVillager", player.posX, player.posY + 1.0D, player.posZ, 25, 0.7D, 0.7D, 0.7D, 0.3D);

        for (int i = 0; i < 12; i++) {
            double ox = (player.worldObj.rand.nextDouble() - 0.5D) * 2.0D;
            double oy = player.worldObj.rand.nextDouble() * 2.0D;
            double oz = (player.worldObj.rand.nextDouble() - 0.5D) * 2.0D;
            server.func_147487_a(
                "reddust",
                player.posX + ox,
                player.posY + 1.0D + oy,
                player.posZ + oz,
                0,
                1.0D,
                0.84D,
                0.0D,
                1.0D);
        }
    }
}

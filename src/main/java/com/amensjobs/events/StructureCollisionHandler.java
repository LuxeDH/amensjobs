package com.amensjobs.events;

import net.minecraft.entity.player.EntityPlayer;

import com.amensjobs.client.ClientSessionCache;
import com.amensjobs.minigame.JobSession;
import com.amensjobs.minigame.OreStructure;
import com.amensjobs.minigame.SessionManager;
import com.amensjobs.minigame.TreeStructure;
import com.amensjobs.util.JobParticles;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

public class StructureCollisionHandler {

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        EntityPlayer player = event.player;
        if (player == null) return;

        // На клиенте читаем клиентское зеркало сессии (ClientSessionCache) - серверный
        // SessionManager для клиента на выделенном сервере всегда пуст (другой процесс
        // Java, несвязанная статика). Без этого выталкивание "работало" только на
        // сервере, а игрок на своём экране всё равно проваливался внутрь дерева/руды,
        // потому что движение в первую очередь считает клиент, а не сервер.
        JobSession session = player.worldObj.isRemote ? ClientSessionCache.getSession()
            : SessionManager.getSession(player);
        if (session == null || !session.isActive()) return;

        if (session.getCurrentTree() != null) {
            pushOutOfTree(player, session.getCurrentTree());
        }

        if (session.getCurrentOre() != null) {
            pushOutOfOre(player, session.getCurrentOre());
        }

        // Золотая аура вокруг активной боссовой цели - раз в 10 тиков (0.5с), чтобы не
        // спамить сетевыми пакетами частиц на каждый тик.
        if (session.isBossObjective() && player.worldObj.getTotalWorldTime() % 10 == 0) {
            TreeStructure tree = session.getCurrentTree();
            OreStructure ore = session.getCurrentOre();

            if (tree != null) {
                JobParticles.spawnBossAura(
                    player.worldObj,
                    tree.getOriginX(),
                    tree.getOriginY() + tree.getTotalHeight() / 2.0D,
                    tree.getOriginZ());
            } else if (ore != null) {
                JobParticles.spawnBossAura(
                    player.worldObj,
                    ore.getOriginX() + 0.5D,
                    ore.getOriginY() + 0.5D,
                    ore.getOriginZ() + 0.5D);
            }
        }
    }

    private void pushOutOfTree(EntityPlayer player, TreeStructure tree) {
        double ox = tree.getOriginX();
        double oy = tree.getOriginY();
        double oz = tree.getOriginZ();
        double tr = tree.getTrunkRadius();
        double th = tree.getTrunkHeight();

        // Только ствол (крона выше, туда обычно не залезть)
        if (player.posY < oy - 0.5D || player.posY > oy + th + 0.5D) return;

        double dx = player.posX - ox;
        double dz = player.posZ - oz;
        double dist = Math.sqrt(dx * dx + dz * dz);
        double minDist = tr + 0.4D; // радиус игрока ~0.3

        if (dist < minDist && dist > 0.001D) {
            double push = (minDist - dist) / dist;
            double newX = player.posX + dx * push;
            double newZ = player.posZ + dz * push;
            player.setPosition(newX, player.posY, newZ);
            player.motionX = 0;
            player.motionZ = 0;
        } else if (dist <= 0.001D) {
            // Игрок прямо в центре — выталкиваем в случайную сторону
            player.setPosition(player.posX + minDist, player.posY, player.posZ);
        }
    }

    private void pushOutOfOre(EntityPlayer player, OreStructure ore) {
        double ox = ore.getOriginX();
        double oy = ore.getOriginY();
        double oz = ore.getOriginZ();

        // Блок 1x1x1
        if (player.posX < ox - 0.3D || player.posX > ox + 1.3D) return;
        if (player.posY < oy - 0.3D || player.posY > oy + 1.3D) return;
        if (player.posZ < oz - 0.3D || player.posZ > oz + 1.3D) return;

        double dxMin = ox - player.posX;
        double dxMax = (ox + 1.0D) - player.posX;
        double dzMin = oz - player.posZ;
        double dzMax = (oz + 1.0D) - player.posZ;

        double absDxMin = Math.abs(dxMin);
        double absDxMax = Math.abs(dxMax);
        double absDzMin = Math.abs(dzMin);
        double absDzMax = Math.abs(dzMax);

        double minAbs = Math.min(Math.min(absDxMin, absDxMax), Math.min(absDzMin, absDzMax));

        if (minAbs == absDxMin) {
            player.setPosition(ox - 0.4D, player.posY, player.posZ);
            player.motionX = 0;
        } else if (minAbs == absDxMax) {
            player.setPosition(ox + 1.4D, player.posY, player.posZ);
            player.motionX = 0;
        } else if (minAbs == absDzMin) {
            player.setPosition(player.posX, player.posY, oz - 0.4D);
            player.motionZ = 0;
        } else {
            player.setPosition(player.posX, player.posY, oz + 1.4D);
            player.motionZ = 0;
        }
    }
}

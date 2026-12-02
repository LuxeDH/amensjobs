package com.amensjobs.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;

import org.lwjgl.input.Mouse;

import com.amensjobs.items.ItemLumberjackAxe;
import com.amensjobs.items.ItemMinerPickaxe;
import com.amensjobs.minigame.JobSession;
import com.amensjobs.minigame.OreStructure;
import com.amensjobs.minigame.TargetCube;
import com.amensjobs.minigame.TreeStructure;
import com.amensjobs.network.HitPacket;
import com.amensjobs.network.NetworkHandler;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

public class ClientMouseHandler {

    private long lastClickTime = 0;

    /**
     * Раньше здесь был поллинг {@code Mouse.isButtonDown(0)} раз в тик (раз в ~50мс) с ручным
     * edge-detection через {@code wasPressed}. У этого было два независимых источника
     * "задвоенного" клика:
     * <p>
     * 1) Пока открыт GUI-экран, метод выходил раньше, чем успевал обновить {@code wasPressed} -
     * если экран открывался/закрывался, пока кнопка мыши физически была зажата, при закрытии
     * это читалось как НОВОЕ нажатие, хотя кнопка не отпускалась.
     * <p>
     * 2) Снимок состояния раз в тик грубее реального железного события мыши - у части мышей
     * (изношенные микрику) один физический клик иногда физически даёт два очень быстрых
     * press-события, разброс между которыми при быстром клике может попасть за пределы окна
     * дебаунса.
     * <p>
     * Теперь вместо снимка состояния каждый тик полностью вычитывается нативная очередь событий
     * LWJGL ({@link Mouse#next()}) - это даёт точные дискретные press-события вместо тикового
     * семплинга, и очередь дренится независимо от того, открыт GUI или нет, так что она не может
     * "протечь" накопленными событиями в следующий тик.
     */
    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        boolean pressedThisTick = false;
        while (Mouse.next()) {
            if (Mouse.getEventButton() == 0 && Mouse.getEventButtonState()) {
                pressedThisTick = true;
            }
        }

        if (!pressedThisTick) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.thePlayer;
        if (player == null) return;
        if (mc.currentScreen != null) return;

        long now = System.currentTimeMillis();
        if (now - lastClickTime > 150) {
            handleClick(player);
            lastClickTime = now;
        }
    }

    private void handleClick(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (held == null) return;

        boolean isJobTool = held.getItem() instanceof ItemLumberjackAxe || held.getItem() instanceof ItemMinerPickaxe;
        if (!isJobTool) return;

        JobSession session = ClientSessionCache.getSession();
        if (session == null || !session.isActive()) return;

        float partial = 1.0F;

        double ex = player.prevPosX + (player.posX - player.prevPosX) * partial;
        double ey = player.prevPosY + (player.posY - player.prevPosY) * partial + player.getEyeHeight();
        double ez = player.prevPosZ + (player.posZ - player.prevPosZ) * partial;

        Vec3 eyePos = Vec3.createVectorHelper(ex, ey, ez);
        Vec3 lookVec = player.getLook(partial);

        if (isInsideStructure(eyePos, session)) {
            return;
        }

        if (session.getCurrentOre() != null) {
            handleOreClick(session, eyePos, lookVec);
            return;
        }

        if (session.getCurrentTree() != null) {
            handleTreeClick(session, eyePos, lookVec);
        }
    }

    private void handleTreeClick(JobSession session, Vec3 eyePos, Vec3 lookVec) {
        TargetCube target = session.getCurrentTargetCube();
        if (target == null) return;

        double ox = session.getStructureOriginX();
        double oy = session.getStructureOriginY();
        double oz = session.getStructureOriginZ();

        double tx = target.getCenterX(ox);
        double ty = target.getCenterY(oy);
        double tz = target.getCenterZ(oz);
        double size = target.getSize();

        double tCube = rayIntersectsCubeT(eyePos, lookVec, tx, ty, tz, size + 0.3D, 8.0D);
        if (tCube < 0) return;

        double tStructure = rayIntersectsTreeT(eyePos, lookVec, session, 8.0D);
        if (tStructure > 0 && tStructure < tCube - 0.1D) {
            return;
        }

        NetworkHandler.INSTANCE.sendToServer(HitPacket.forTree(tx, ty, tz));
    }

    /**
     * Идём DDA по микроблочной решётке и ищем первый несломанный микроблок.
     */
    private void handleOreClick(JobSession session, Vec3 eyePos, Vec3 lookVec) {
        OreStructure ore = session.getCurrentOre();
        double ox = ore.getOriginX();
        double oy = ore.getOriginY();
        double oz = ore.getOriginZ();
        int n = ore.getGridSize();
        double micro = ore.getMicroSize();
        double maxDist = 8.0D;

        double tEnter = rayIntersectsAABB(eyePos, lookVec, ox, oy, oz, ox + 1.0D, oy + 1.0D, oz + 1.0D, maxDist);
        if (tEnter < 0) {
            return;
        }

        double epsilon = 1e-4;
        double startT = Math.max(tEnter + epsilon, 0.0D);

        double px = eyePos.xCoord + lookVec.xCoord * startT;
        double py = eyePos.yCoord + lookVec.yCoord * startT;
        double pz = eyePos.zCoord + lookVec.zCoord * startT;

        double localX = (px - ox) / micro;
        double localY = (py - oy) / micro;
        double localZ = (pz - oz) / micro;

        int gx = clampGrid((int) Math.floor(localX), n);
        int gy = clampGrid((int) Math.floor(localY), n);
        int gz = clampGrid((int) Math.floor(localZ), n);

        int stepX = lookVec.xCoord > 0 ? 1 : (lookVec.xCoord < 0 ? -1 : 0);
        int stepY = lookVec.yCoord > 0 ? 1 : (lookVec.yCoord < 0 ? -1 : 0);
        int stepZ = lookVec.zCoord > 0 ? 1 : (lookVec.zCoord < 0 ? -1 : 0);

        double tDeltaX = stepX != 0 ? Math.abs(micro / lookVec.xCoord) : Double.POSITIVE_INFINITY;
        double tDeltaY = stepY != 0 ? Math.abs(micro / lookVec.yCoord) : Double.POSITIVE_INFINITY;
        double tDeltaZ = stepZ != 0 ? Math.abs(micro / lookVec.zCoord) : Double.POSITIVE_INFINITY;

        double nextBoundaryX = ox + (gx + (stepX > 0 ? 1 : 0)) * micro;
        double nextBoundaryY = oy + (gy + (stepY > 0 ? 1 : 0)) * micro;
        double nextBoundaryZ = oz + (gz + (stepZ > 0 ? 1 : 0)) * micro;

        double tMaxX = stepX != 0 ? (nextBoundaryX - eyePos.xCoord) / lookVec.xCoord : Double.POSITIVE_INFINITY;
        double tMaxY = stepY != 0 ? (nextBoundaryY - eyePos.yCoord) / lookVec.yCoord : Double.POSITIVE_INFINITY;
        double tMaxZ = stepZ != 0 ? (nextBoundaryZ - eyePos.zCoord) / lookVec.zCoord : Double.POSITIVE_INFINITY;

        for (int i = 0; i < n * 3 + 5; i++) {
            if (gx < 0 || gx >= n || gy < 0 || gy >= n || gz < 0 || gz >= n) {
                return;
            }

            if (!ore.isBroken(gx, gy, gz)) {
                NetworkHandler.INSTANCE.sendToServer(HitPacket.forOre(gx, gy, gz));
                return;
            }

            if (tMaxX < tMaxY) {
                if (tMaxX < tMaxZ) {
                    gx += stepX;
                    tMaxX += tDeltaX;
                } else {
                    gz += stepZ;
                    tMaxZ += tDeltaZ;
                }
            } else {
                if (tMaxY < tMaxZ) {
                    gy += stepY;
                    tMaxY += tDeltaY;
                } else {
                    gz += stepZ;
                    tMaxZ += tDeltaZ;
                }
            }
        }
    }

    private int clampGrid(int v, int n) {
        if (v < 0) return 0;
        if (v >= n) return n - 1;
        return v;
    }

    private boolean isInsideStructure(Vec3 point, JobSession session) {
        if (session.getCurrentTree() != null) {
            TreeStructure tree = session.getCurrentTree();
            double ox = tree.getOriginX();
            double oy = tree.getOriginY();
            double oz = tree.getOriginZ();
            double tr = tree.getTrunkRadius();
            double th = tree.getTrunkHeight();
            double cr = tree.getCrownRadius();
            double ch = tree.getCrownHeight();

            if (point.xCoord >= ox - tr && point.xCoord <= ox + tr
                && point.yCoord >= oy
                && point.yCoord <= oy + th
                && point.zCoord >= oz - tr
                && point.zCoord <= oz + tr) {
                return true;
            }

            if (point.xCoord >= ox - cr && point.xCoord <= ox + cr
                && point.yCoord >= oy + th
                && point.yCoord <= oy + th + ch
                && point.zCoord >= oz - cr
                && point.zCoord <= oz + cr) {
                return true;
            }
        }

        if (session.getCurrentOre() != null) {
            OreStructure ore = session.getCurrentOre();
            double ox = ore.getOriginX();
            double oy = ore.getOriginY();
            double oz = ore.getOriginZ();

            if (point.xCoord >= ox && point.xCoord <= ox + 1.0D
                && point.yCoord >= oy
                && point.yCoord <= oy + 1.0D
                && point.zCoord >= oz
                && point.zCoord <= oz + 1.0D) {
                return true;
            }
        }

        return false;
    }

    private double rayIntersectsCubeT(Vec3 origin, Vec3 dir, double cx, double cy, double cz, double size,
        double maxDist) {
        double half = size / 2.0D;
        return rayIntersectsAABB(
            origin,
            dir,
            cx - half,
            cy - half,
            cz - half,
            cx + half,
            cy + half,
            cz + half,
            maxDist);
    }

    private double rayIntersectsTreeT(Vec3 origin, Vec3 dir, JobSession session, double maxDist) {
        double best = -1;

        if (session.getCurrentTree() != null) {
            TreeStructure tree = session.getCurrentTree();
            double ox = tree.getOriginX();
            double oy = tree.getOriginY();
            double oz = tree.getOriginZ();
            double tr = tree.getTrunkRadius();
            double th = tree.getTrunkHeight();
            double cr = tree.getCrownRadius();
            double ch = tree.getCrownHeight();

            double t1 = rayIntersectsAABB(origin, dir, ox - tr, oy, oz - tr, ox + tr, oy + th, oz + tr, maxDist);
            if (t1 > 0.001D && (best < 0 || t1 < best)) best = t1;

            double t2 = rayIntersectsAABB(
                origin,
                dir,
                ox - cr,
                oy + th,
                oz - cr,
                ox + cr,
                oy + th + ch,
                oz + cr,
                maxDist);
            if (t2 > 0.001D && (best < 0 || t2 < best)) best = t2;
        }

        return best;
    }

    private double rayIntersectsAABB(Vec3 origin, Vec3 dir, double minX, double minY, double minZ, double maxX,
        double maxY, double maxZ, double maxDist) {

        double[] o = { origin.xCoord, origin.yCoord, origin.zCoord };
        double[] d = { dir.xCoord, dir.yCoord, dir.zCoord };
        double[] aMin = { minX, minY, minZ };
        double[] aMax = { maxX, maxY, maxZ };

        double tmin = 0.0D;
        double tmax = maxDist;

        for (int i = 0; i < 3; i++) {
            if (Math.abs(d[i]) < 1e-8) {
                if (o[i] < aMin[i] || o[i] > aMax[i]) return -1;
            } else {
                double t1 = (aMin[i] - o[i]) / d[i];
                double t2 = (aMax[i] - o[i]) / d[i];
                if (t1 > t2) {
                    double tmp = t1;
                    t1 = t2;
                    t2 = tmp;
                }
                if (t1 > tmin) tmin = t1;
                if (t2 < tmax) tmax = t2;
                if (tmin > tmax) return -1;
            }
        }

        return tmin;
    }
}

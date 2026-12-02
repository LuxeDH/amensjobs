package com.amensjobs.client;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.IIcon;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.opengl.GL11;

import com.amensjobs.minigame.JobSession;
import com.amensjobs.minigame.OreStructure;
import com.amensjobs.minigame.TargetCube;
import com.amensjobs.minigame.TreeStructure;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public class TargetBlockRenderer {

    // Текстуры для дерева
    private static final Block TRUNK_BLOCK = Blocks.log;
    private static final Block LEAVES_BLOCK = Blocks.leaves;

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.thePlayer;
        if (player == null) return;

        JobSession session = ClientSessionCache.getSession();
        if (session == null || !session.isActive()) return;

        double px = player.lastTickPosX + (player.posX - player.lastTickPosX) * event.partialTicks;
        double py = player.lastTickPosY + (player.posY - player.lastTickPosY) * event.partialTicks;
        double pz = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * event.partialTicks;

        // Анимация
        if (session.isAnimationActive()) {
            renderTreeAnimation(session, px, py, pz);
            return;
        }

        // Руда
        if (!session.getAllOres()
            .isEmpty()) {
            renderAllOres(session, px, py, pz);
            return;
        }

        // Дерево
        TreeStructure tree = session.getCurrentTree();
        if (tree != null) {
            renderTreeAsBlocks(tree, session, px, py, pz);
        }
    }

    /**
     * Рендеринг дерева с текстурами (ствол - древесина, крона - листва)
     */
    private void renderTreeAsBlocks(TreeStructure tree, JobSession session, double px, double py, double pz) {
        double ox = tree.getOriginX() - px;
        double oy = tree.getOriginY() - py;
        double oz = tree.getOriginZ() - pz;

        List<double[]> centers = tree.getBlockCenters();
        List<Boolean> isTrunk = tree.getIsTrunkBlock();

        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(TextureMap.locationBlocksTexture);

        GL11.glPushMatrix();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

        double half = TreeStructure.getBlockSize() / 2.0D;

        // Получаем иконки для блоков
        IIcon trunkIcon = TRUNK_BLOCK.getIcon(0, 0); // сторона ствола
        IIcon leavesIcon = LEAVES_BLOCK.getIcon(0, 0); // листва

        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        for (int i = 0; i < centers.size(); i++) {
            double[] c = centers.get(i);
            boolean trunk = isTrunk.get(i);

            double x1 = ox + c[0] - half;
            double y1 = oy + c[1] - half;
            double z1 = oz + c[2] - half;
            double x2 = x1 + TreeStructure.getBlockSize();
            double y2 = y1 + TreeStructure.getBlockSize();
            double z2 = z1 + TreeStructure.getBlockSize();

            IIcon icon = trunk ? trunkIcon : leavesIcon;
            renderTexturedBox(t, x1, y1, z1, x2, y2, z2, icon);
        }

        t.draw();

        GL11.glPopMatrix();

        // Рендерим цель поверх дерева
        renderTarget(session, px, py, pz);
    }

    /**
     * Рендеринг текстурированного куба (6 граней с иконкой)
     */
    private void renderTexturedBox(Tessellator t, double x1, double y1, double z1, double x2, double y2, double z2,
        IIcon icon) {
        double uMin = icon.getMinU();
        double uMax = icon.getMaxU();
        double vMin = icon.getMinV();
        double vMax = icon.getMaxV();

        // Нижняя грань
        t.addVertexWithUV(x1, y1, z1, uMin, vMax);
        t.addVertexWithUV(x2, y1, z1, uMax, vMax);
        t.addVertexWithUV(x2, y1, z2, uMax, vMin);
        t.addVertexWithUV(x1, y1, z2, uMin, vMin);

        // Верхняя
        t.addVertexWithUV(x1, y2, z1, uMin, vMax);
        t.addVertexWithUV(x1, y2, z2, uMin, vMin);
        t.addVertexWithUV(x2, y2, z2, uMax, vMin);
        t.addVertexWithUV(x2, y2, z1, uMax, vMax);

        // Передняя
        t.addVertexWithUV(x1, y1, z1, uMin, vMax);
        t.addVertexWithUV(x1, y2, z1, uMin, vMin);
        t.addVertexWithUV(x2, y2, z1, uMax, vMin);
        t.addVertexWithUV(x2, y1, z1, uMax, vMax);

        // Задняя
        t.addVertexWithUV(x1, y1, z2, uMin, vMax);
        t.addVertexWithUV(x2, y1, z2, uMax, vMax);
        t.addVertexWithUV(x2, y2, z2, uMax, vMin);
        t.addVertexWithUV(x1, y2, z2, uMin, vMin);

        // Левая
        t.addVertexWithUV(x1, y1, z1, uMin, vMax);
        t.addVertexWithUV(x1, y1, z2, uMax, vMax);
        t.addVertexWithUV(x1, y2, z2, uMax, vMin);
        t.addVertexWithUV(x1, y2, z1, uMin, vMin);

        // Правая
        t.addVertexWithUV(x2, y1, z1, uMin, vMax);
        t.addVertexWithUV(x2, y2, z1, uMin, vMin);
        t.addVertexWithUV(x2, y2, z2, uMax, vMin);
        t.addVertexWithUV(x2, y1, z2, uMax, vMax);
    }

    /**
     * Рендеринг целевого кубика (ярко-жёлтый с пульсацией) поверх всего.
     */
    private void renderTarget(JobSession session, double px, double py, double pz) {
        TargetCube target = session.getCurrentTargetCube();
        if (target == null) return;

        TreeStructure tree = session.getCurrentTree();
        if (tree == null) return;

        double ox = tree.getOriginX() - px;
        double oy = tree.getOriginY() - py;
        double oz = tree.getOriginZ() - pz;

        double half = TreeStructure.getBlockSize() / 2.0D;

        double tx = ox + target.getRelX() - half;
        double ty = oy + target.getRelY() - half;
        double tz = oz + target.getRelZ() - half;
        double size = TreeStructure.getBlockSize();

        float pulse = (float) (Math.sin(System.currentTimeMillis() / 200.0D) * 0.2F + 0.8F);

        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_DEPTH_TEST); // <-- добавляем отключение теста глубины

        // Заливка
        GL11.glColor4f(1.0F * pulse, 1.0F * pulse, 0.0F, 0.85F);
        renderBox(tx, ty, tz, tx + size, ty + size, tz + size);

        // Обводка
        GL11.glColor4f(1.0F, 1.0F, 0.0F, 1.0F);
        GL11.glLineWidth(3.0F);
        renderBoxOutline(tx, ty, tz, tx + size, ty + size, tz + size);

        GL11.glEnable(GL11.GL_DEPTH_TEST); // <-- включаем обратно
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glPopMatrix();
    }

    /**
     * Анимация падения дерева (также с текстурами)
     */
    private void renderTreeAnimation(JobSession session, double px, double py, double pz) {
        TreeStructure tree = session.getAnimationTree();
        if (tree == null) return;

        float progress = session.getAnimationProgress();
        if (progress >= 1.0F) return;

        double ox = session.getAnimationOriginX() - px;
        double oy = session.getAnimationOriginY() - py;
        double oz = session.getAnimationOriginZ() - pz;

        List<double[]> centers = tree.getBlockCenters();
        List<Boolean> isTrunk = tree.getIsTrunkBlock();

        double totalHeight = tree.getTotalHeight();
        double cutY = totalHeight * progress;

        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(TextureMap.locationBlocksTexture);

        GL11.glPushMatrix();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

        double half = TreeStructure.getBlockSize() / 2.0D;
        IIcon trunkIcon = TRUNK_BLOCK.getIcon(0, 0);
        IIcon leavesIcon = LEAVES_BLOCK.getIcon(0, 0);

        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        for (int i = 0; i < centers.size(); i++) {
            double[] c = centers.get(i);
            if (c[1] < cutY) continue;

            boolean trunk = isTrunk.get(i);
            float fade = 1.0F - (float) ((c[1] - cutY) / (totalHeight - cutY));
            if (fade < 0.05F) continue;

            double x1 = ox + c[0] - half;
            double y1 = oy + c[1] - half;
            double z1 = oz + c[2] - half;
            double x2 = x1 + TreeStructure.getBlockSize();
            double y2 = y1 + TreeStructure.getBlockSize();
            double z2 = z1 + TreeStructure.getBlockSize();

            IIcon icon = trunk ? trunkIcon : leavesIcon;
            // Рисуем с прозрачностью
            GL11.glColor4f(1.0F, 1.0F, 1.0F, fade);
            renderTexturedBox(t, x1, y1, z1, x2, y2, z2, icon);
        }

        t.draw();

        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glPopMatrix();
    }

    // Остальные методы (для руды) без изменений

    private void renderAllOres(JobSession session, double px, double py, double pz) {
        List<OreStructure> all = session.getAllOres();
        OreStructure active = session.getActiveOre();

        for (OreStructure ore : all) {
            boolean isActive = (ore == active);
            renderOreBlock(ore, px, py, pz, isActive);
        }
    }

    private void renderOreBlock(OreStructure ore, double px, double py, double pz, boolean isActive) {
        IIcon icon = getOreIcon(ore.getLevel());
        if (icon == null) return;

        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(TextureMap.locationBlocksTexture);

        GL11.glPushMatrix();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

        double ox = ore.getOriginX() - px;
        double oy = ore.getOriginY() - py;
        double oz = ore.getOriginZ() - pz;

        int n = ore.getGridSize();
        double m = ore.getMicroSize();
        boolean[][][] broken = ore.getBroken();

        double uMin = icon.getMinU();
        double uMax = icon.getMaxU();
        double vMin = icon.getMinV();
        double vMax = icon.getMaxV();
        double du = (uMax - uMin) / n;
        double dv = (vMax - vMin) / n;

        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();

        for (int x = 0; x < n; x++) {
            for (int y = 0; y < n; y++) {
                for (int z = 0; z < n; z++) {
                    if (broken[x][y][z]) continue;

                    double x1 = ox + x * m;
                    double y1 = oy + y * m;
                    double z1 = oz + z * m;
                    double x2 = x1 + m;
                    double y2 = y1 + m;
                    double z2 = z1 + m;

                    // Грани (код из твоего старого файла)
                    if (z == 0 || broken[x][y][z - 1]) {
                        double u1 = uMin + x * du;
                        double u2 = u1 + du;
                        double v1 = vMin + (n - 1 - y) * dv;
                        double v2 = v1 + dv;
                        t.addVertexWithUV(x1, y1, z1, u1, v2);
                        t.addVertexWithUV(x1, y2, z1, u1, v1);
                        t.addVertexWithUV(x2, y2, z1, u2, v1);
                        t.addVertexWithUV(x2, y1, z1, u2, v2);
                    }
                    if (z == n - 1 || broken[x][y][z + 1]) {
                        double u1 = uMin + x * du;
                        double u2 = u1 + du;
                        double v1 = vMin + (n - 1 - y) * dv;
                        double v2 = v1 + dv;
                        t.addVertexWithUV(x2, y1, z2, u1, v2);
                        t.addVertexWithUV(x2, y2, z2, u1, v1);
                        t.addVertexWithUV(x1, y2, z2, u2, v1);
                        t.addVertexWithUV(x1, y1, z2, u2, v2);
                    }
                    if (x == 0 || broken[x - 1][y][z]) {
                        double u1 = uMin + z * du;
                        double u2 = u1 + du;
                        double v1 = vMin + (n - 1 - y) * dv;
                        double v2 = v1 + dv;
                        t.addVertexWithUV(x1, y1, z2, u1, v2);
                        t.addVertexWithUV(x1, y2, z2, u1, v1);
                        t.addVertexWithUV(x1, y2, z1, u2, v1);
                        t.addVertexWithUV(x1, y1, z1, u2, v2);
                    }
                    if (x == n - 1 || broken[x + 1][y][z]) {
                        double u1 = uMin + z * du;
                        double u2 = u1 + du;
                        double v1 = vMin + (n - 1 - y) * dv;
                        double v2 = v1 + dv;
                        t.addVertexWithUV(x2, y1, z1, u1, v2);
                        t.addVertexWithUV(x2, y2, z1, u1, v1);
                        t.addVertexWithUV(x2, y2, z2, u2, v1);
                        t.addVertexWithUV(x2, y1, z2, u2, v2);
                    }
                    if (y == 0 || broken[x][y - 1][z]) {
                        double u1 = uMin + x * du;
                        double u2 = u1 + du;
                        double v1 = vMin + z * dv;
                        double v2 = v1 + dv;
                        t.addVertexWithUV(x1, y1, z1, u1, v1);
                        t.addVertexWithUV(x2, y1, z1, u2, v1);
                        t.addVertexWithUV(x2, y1, z2, u2, v2);
                        t.addVertexWithUV(x1, y1, z2, u1, v2);
                    }
                    if (y == n - 1 || broken[x][y + 1][z]) {
                        double u1 = uMin + x * du;
                        double u2 = u1 + du;
                        double v1 = vMin + z * dv;
                        double v2 = v1 + dv;
                        t.addVertexWithUV(x1, y2, z1, u1, v1);
                        t.addVertexWithUV(x1, y2, z2, u1, v2);
                        t.addVertexWithUV(x2, y2, z2, u2, v2);
                        t.addVertexWithUV(x2, y2, z1, u2, v1);
                    }
                }
            }
        }

        t.draw();

        GL11.glPopMatrix();

        if (isActive) {
            renderActiveOreHighlight(ore, px, py, pz);
        }
    }

    private void renderActiveOreHighlight(OreStructure ore, double px, double py, double pz) {
        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDepthMask(false); // чтобы обводка была поверх

        double ox = ore.getOriginX() - px;
        double oy = ore.getOriginY() - py;
        double oz = ore.getOriginZ() - pz;

        float pulse = (float) (Math.sin(System.currentTimeMillis() / 250.0D) * 0.3F + 0.7F);

        // Только обводка, без заливки
        GL11.glColor4f(1.0F, 1.0F, 0.0F, pulse);
        GL11.glLineWidth(4.0F); // чуть толще для заметности
        renderBoxOutline(ox, oy, oz, ox + 1.0D, oy + 1.0D, oz + 1.0D);

        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glPopMatrix();
    }

    private IIcon getOreIcon(int level) {
        Block block;
        switch (level) {
            case 1:
                block = Blocks.gold_ore;
                break;
            case 2:
                block = Blocks.diamond_ore;
                break;
            default:
                block = Blocks.iron_ore;
                break;
        }
        return block.getBlockTextureFromSide(2);
    }

    private void renderBox(double x1, double y1, double z1, double x2, double y2, double z2) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.addVertex(x1, y1, z1);
        t.addVertex(x2, y1, z1);
        t.addVertex(x2, y1, z2);
        t.addVertex(x1, y1, z2);
        t.addVertex(x1, y2, z1);
        t.addVertex(x1, y2, z2);
        t.addVertex(x2, y2, z2);
        t.addVertex(x2, y2, z1);
        t.addVertex(x1, y1, z1);
        t.addVertex(x1, y2, z1);
        t.addVertex(x2, y2, z1);
        t.addVertex(x2, y1, z1);
        t.addVertex(x1, y1, z2);
        t.addVertex(x2, y1, z2);
        t.addVertex(x2, y2, z2);
        t.addVertex(x1, y2, z2);
        t.addVertex(x1, y1, z1);
        t.addVertex(x1, y1, z2);
        t.addVertex(x1, y2, z2);
        t.addVertex(x1, y2, z1);
        t.addVertex(x2, y1, z1);
        t.addVertex(x2, y2, z1);
        t.addVertex(x2, y2, z2);
        t.addVertex(x2, y1, z2);
        t.draw();
    }

    private void renderBoxOutline(double x1, double y1, double z1, double x2, double y2, double z2) {
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_LINES);
        t.addVertex(x1, y1, z1);
        t.addVertex(x2, y1, z1);
        t.addVertex(x2, y1, z1);
        t.addVertex(x2, y1, z2);
        t.addVertex(x2, y1, z2);
        t.addVertex(x1, y1, z2);
        t.addVertex(x1, y1, z2);
        t.addVertex(x1, y1, z1);
        t.addVertex(x1, y2, z1);
        t.addVertex(x2, y2, z1);
        t.addVertex(x2, y2, z1);
        t.addVertex(x2, y2, z2);
        t.addVertex(x2, y2, z2);
        t.addVertex(x1, y2, z2);
        t.addVertex(x1, y2, z2);
        t.addVertex(x1, y2, z1);
        t.addVertex(x1, y1, z1);
        t.addVertex(x1, y2, z1);
        t.addVertex(x2, y1, z1);
        t.addVertex(x2, y2, z1);
        t.addVertex(x2, y1, z2);
        t.addVertex(x2, y2, z2);
        t.addVertex(x1, y1, z2);
        t.addVertex(x1, y2, z2);
        t.draw();
    }
}

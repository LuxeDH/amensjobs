package com.amensjobs.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.StatCollector;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

import org.lwjgl.opengl.GL11;

import com.amensjobs.minigame.JobSession;
import com.amensjobs.minigame.TargetCube;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public class GuiJobOverlay extends Gui {

    private final Minecraft mc;

    private long lastCompleteTime = 0;
    private int lastCompletedCount = 0;
    private JobSession lastSeenSession = null;

    public GuiJobOverlay() {
        this.mc = Minecraft.getMinecraft();
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }

        EntityPlayer player = mc.thePlayer;
        if (player == null) {
            return;
        }

        JobSession session = ClientSessionCache.getSession();
        if (session == null || !session.isActive()) {
            return;
        }

        ScaledResolution res = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
        int screenWidth = res.getScaledWidth();
        FontRenderer font = mc.fontRenderer;

        GL11.glPushMatrix();
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        drawProgressBar(session, font, screenWidth);
        drawEarningsPanel(session, font);
        drawTargetInfo(session, font, player);
        drawCompletionFlash(session, font, screenWidth);

        GL11.glDisable(GL11.GL_BLEND);
        GL11.glPopMatrix();
    }

    private void drawProgressBar(JobSession session, FontRenderer font, int screenWidth) {
        int barWidth = 220;
        int barHeight = 14;
        int barX = (screenWidth - barWidth) / 2;
        int barY = 25;

        float progress = session.getOverallProgress();
        int filledWidth = (int) (barWidth * progress);

        boolean isLumberjack = session.getJobType()
            .name()
            .equals("LUMBERJACK");

        // Тень под баром
        drawRect(barX - 2, barY - 2, barX + barWidth + 2, barY + barHeight + 2, 0x60000000);

        // Рамка
        drawRect(barX - 1, barY - 1, barX + barWidth + 1, barY + barHeight + 1, 0xFF222222);

        // Фон бара
        drawRect(barX, barY, barX + barWidth, barY + barHeight, 0xFF444444);

        // Градиентная заливка
        int colorStart;
        int colorEnd;

        int level = session.getCurrentLevelNumber();

        if (isLumberjack) {
            switch (level) {
                case 0:
                    colorStart = 0xFF1B5E20;
                    colorEnd = 0xFF4CAF50;
                    break;
                case 1:
                    colorStart = 0xFF5D4037;
                    colorEnd = 0xFF8D6E63;
                    break;
                case 2:
                    colorStart = 0xFFBF360C;
                    colorEnd = 0xFFFF8A65;
                    break;
                default:
                    colorStart = 0xFF1B5E20;
                    colorEnd = 0xFF4CAF50;
                    break;
            }
        } else {
            switch (level) {
                case 0:
                    colorStart = 0xFF1A237E;
                    colorEnd = 0xFF42A5F5;
                    break;
                case 1:
                    colorStart = 0xFF8B0000;
                    colorEnd = 0xFFFF5252;
                    break;
                case 2:
                    colorStart = 0xFF4B0082;
                    colorEnd = 0xFFBA68C8;
                    break;
                default:
                    colorStart = 0xFF1A237E;
                    colorEnd = 0xFF42A5F5;
                    break;
            }
        }
        drawGradientRect(barX, barY, barX + filledWidth, barY + barHeight, colorStart, colorEnd);

        if (session.isBossObjective()) {
            // Боссовая цель всегда выделяется золотым, независимо от уровня/профессии -
            // так игрок сразу видит редкое событие, даже мельком взглянув на экран.
            colorStart = 0xFFB8860B;
            colorEnd = 0xFFFFD700;
            drawGradientRect(barX, barY, barX + filledWidth, barY + barHeight, colorStart, colorEnd);
        }

        // Блик сверху
        drawRect(barX, barY, barX + filledWidth, barY + 2, 0x40FFFFFF);

        // Текст прогресса внутри бара
        String progressText = session.getTotalHits() + " / " + session.getTotalDurability();
        int textWidth = font.getStringWidth(progressText);
        font.drawStringWithShadow(progressText, barX + (barWidth - textWidth) / 2, barY + 3, 0xFFFFFFFF);

        // Название работы над баром
        int percent = (int) (progress * 100);
        String title;
        if (session.isBossObjective()) {
            String bossLabel = StatCollector.translateToLocal("gui.amensjobs.overlay.boss_label");
            title = "§6★ " + bossLabel + " ★ §f" + percent + "%";
        } else {
            String jobName = StatCollector.translateToLocal(
                isLumberjack ? "gui.amensjobs.overlay.job.lumberjack" : "gui.amensjobs.overlay.job.miner");
            String levelText = StatCollector
                .translateToLocalFormatted("gui.amensjobs.overlay.level", session.getCurrentLevelNumber());
            title = jobName + levelText + " §f" + percent + "%";
        }

        int titleWidth = font.getStringWidth(title);
        font.drawStringWithShadow(title, barX + (barWidth - titleWidth) / 2, barY - 14, 0xFFFFFF);
    }

    private void drawEarningsPanel(JobSession session, FontRenderer font) {
        int panelX = 4;
        int panelY = 50;
        int panelWidth = 130;
        int panelHeight = 52;

        // Фон панели
        drawRect(panelX, panelY, panelX + panelWidth, panelY + panelHeight, 0x80000000);

        // Рамка
        drawRect(panelX, panelY, panelX + panelWidth, panelY + 1, 0xFF666666);
        drawRect(panelX, panelY + panelHeight - 1, panelX + panelWidth, panelY + panelHeight, 0xFF666666);
        drawRect(panelX, panelY, panelX + 1, panelY + panelHeight, 0xFF666666);
        drawRect(panelX + panelWidth - 1, panelY, panelX + panelWidth, panelY + panelHeight, 0xFF666666);

        // Заголовок
        font.drawStringWithShadow(
            StatCollector.translateToLocal("gui.amensjobs.overlay.shift_title"),
            panelX + 4,
            panelY + 4,
            0xFFFFFF);

        // Заработок
        font.drawStringWithShadow(
            StatCollector.translateToLocal("gui.amensjobs.overlay.earned_label"),
            panelX + 4,
            panelY + 17,
            0xFFFFFF);

        font.drawStringWithShadow(
            StatCollector.translateToLocalFormatted("gui.amensjobs.overlay.earned_value", session.getCubicsEarned()),
            panelX + 4,
            panelY + 28,
            0xFFFFFF);

        // Завершено целей
        boolean isLumberjack = session.getJobType()
            .name()
            .equals("LUMBERJACK");

        font.drawStringWithShadow(
            StatCollector.translateToLocalFormatted(
                isLumberjack ? "gui.amensjobs.overlay.completed_trees" : "gui.amensjobs.overlay.completed_ores",
                session.getTreesCompleted()),
            panelX + 4,
            panelY + 39,
            0xFFFFFF);
    }

    private void drawTargetInfo(JobSession session, FontRenderer font, EntityPlayer player) {
        TargetCube target = session.getCurrentTargetCube();
        if (target == null) {
            return;
        }

        int panelX = 4;
        int panelY = 106;
        int panelWidth = 130;
        int panelHeight = 30;

        drawRect(panelX, panelY, panelX + panelWidth, panelY + panelHeight, 0x60000000);

        double tx = target.getCenterX(session.getStructureOriginX());
        double ty = target.getCenterY(session.getStructureOriginY());
        double tz = target.getCenterZ(session.getStructureOriginZ());

        double dist = player.getDistance(tx, ty, tz);

        String distColor;
        if (dist < 5.0D) {
            distColor = "§a";
        } else if (dist < 15.0D) {
            distColor = "§e";
        } else {
            distColor = "§c";
        }

        font.drawStringWithShadow(
            StatCollector
                .translateToLocalFormatted("gui.amensjobs.overlay.target_coords", (int) tx, (int) ty, (int) tz),
            panelX + 4,
            panelY + 4,
            0xFFFFFF);

        font.drawStringWithShadow(
            StatCollector.translateToLocalFormatted(
                "gui.amensjobs.overlay.target_distance",
                distColor + String.format("%.1f", dist)),
            panelX + 4,
            panelY + 16,
            0xFFFFFF);
    }

    private void drawCompletionFlash(JobSession session, FontRenderer font, int screenWidth) {
        // Каждая новая смена - это новый объект JobSession, и его счётчик завершений
        // стартует с нуля. lastCompletedCount же раньше жил на весь игровой сеанс и не
        // сбрасывался, поэтому вспышка о награде переставала появляться, как только новая
        // смена не успевала "нагнать" число завершений из предыдущей. Сравниваем по identity
        // объекта сессии и сбрасываем базу при её смене.
        if (session != lastSeenSession) {
            lastSeenSession = session;
            lastCompletedCount = session.getTreesCompleted();
        }

        int currentCompleted = session.getTreesCompleted();

        if (currentCompleted > lastCompletedCount) {
            lastCompletedCount = currentCompleted;
            lastCompleteTime = System.currentTimeMillis();
        }

        long elapsed = System.currentTimeMillis() - lastCompleteTime;

        if (elapsed < 2000L) {
            float alpha = 1.0F - (elapsed / 2000.0F);
            int alphaInt = (int) (alpha * 255);
            if (alphaInt < 0) {
                alphaInt = 0;
            }
            if (alphaInt > 255) {
                alphaInt = 255;
            }

            int color = (alphaInt << 24) | 0xFFD700;

            String flashText = StatCollector
                .translateToLocalFormatted("gui.amensjobs.overlay.flash_reward", session.getLastReward());
            int textWidth = font.getStringWidth(flashText);

            float scale = 1.5F;
            int textX = (int) ((screenWidth - textWidth * scale) / 2);
            int textY = 45;

            GL11.glPushMatrix();
            GL11.glTranslatef(textX, textY, 0);
            GL11.glScalef(scale, scale, 1.0F);

            font.drawStringWithShadow(flashText, 0, 0, color);

            GL11.glPopMatrix();
        }
    }
}

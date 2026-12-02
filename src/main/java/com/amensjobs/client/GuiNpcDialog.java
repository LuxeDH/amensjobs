package com.amensjobs.client;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

import org.lwjgl.opengl.GL11;

import com.amensjobs.AmensJobs;
import com.amensjobs.network.AcceptShiftPacket;
import com.amensjobs.network.NetworkHandler;
import com.amensjobs.network.OpenDialogPacket;

public class GuiNpcDialog extends GuiScreen {

    private static final ResourceLocation PORTRAIT_LUMBERJACK = new ResourceLocation(
        AmensJobs.MODID,
        "textures/gui/portrait_lumberjack.png");
    private static final ResourceLocation PORTRAIT_MINER = new ResourceLocation(
        AmensJobs.MODID,
        "textures/gui/portrait_miner.png");

    private static final int PORTRAIT_SIZE = 120;
    private static final int PADDING = 20;
    private static final int GAP = 24;
    private static final int BUTTON_W = 220;
    private static final int BUTTON_H = 22;
    private static final int BUTTON_GAP = 6;

    private static final int GUI_WIDTH = PADDING + PORTRAIT_SIZE + GAP + BUTTON_W + PADDING;
    private static final int GUI_HEIGHT = PADDING + PORTRAIT_SIZE + PADDING + 48;

    private final int jobType;
    private final String npcName;
    private final String greeting;

    public GuiNpcDialog(int jobType) {
        this.jobType = jobType;
        if (jobType == OpenDialogPacket.JOB_LUMBERJACK) {
            this.npcName = "Кузьма";
            this.greeting = StatCollector.translateToLocal("gui.amensjobs.dialog.greeting.lumberjack");
        } else {
            this.npcName = "Дарья";
            this.greeting = StatCollector.translateToLocal("gui.amensjobs.dialog.greeting.miner");
        }
    }

    @Override
    public void initGui() {
        this.buttonList.clear();

        int guiX = (this.width - GUI_WIDTH) / 2;
        int guiY = (this.height - GUI_HEIGHT) / 2;

        int buttonX = guiX + PADDING + PORTRAIT_SIZE + GAP;
        int buttonY = guiY + PADDING + 38;

        this.buttonList.add(
            new GuiButton(
                0,
                buttonX,
                buttonY,
                BUTTON_W,
                BUTTON_H,
                StatCollector.translateToLocal("gui.amensjobs.dialog.level.easy")));
        this.buttonList.add(
            new GuiButton(
                1,
                buttonX,
                buttonY + (BUTTON_H + BUTTON_GAP),
                BUTTON_W,
                BUTTON_H,
                StatCollector.translateToLocal("gui.amensjobs.dialog.level.medium")));
        this.buttonList.add(
            new GuiButton(
                2,
                buttonX,
                buttonY + (BUTTON_H + BUTTON_GAP) * 2,
                BUTTON_W,
                BUTTON_H,
                StatCollector.translateToLocal("gui.amensjobs.dialog.level.hard")));
        this.buttonList.add(
            new GuiButton(
                3,
                buttonX,
                buttonY + (BUTTON_H + BUTTON_GAP) * 3,
                BUTTON_W,
                BUTTON_H,
                StatCollector.translateToLocal("gui.amensjobs.dialog.level.random")));
        this.buttonList.add(
            new GuiButton(
                99,
                buttonX,
                buttonY + (BUTTON_H + BUTTON_GAP) * 4 + 6,
                BUTTON_W,
                BUTTON_H,
                StatCollector.translateToLocal("gui.amensjobs.dialog.cancel")));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 99) {
            this.mc.displayGuiScreen(null);
            return;
        }

        int level = button.id;
        if (level == 3) {
            level = -1;
        }

        NetworkHandler.INSTANCE.sendToServer(new AcceptShiftPacket(jobType, level));
        this.mc.displayGuiScreen(null);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();

        int guiX = (this.width - GUI_WIDTH) / 2;
        int guiY = (this.height - GUI_HEIGHT) / 2;

        drawPanel(guiX, guiY, GUI_WIDTH, GUI_HEIGHT);

        ResourceLocation portrait = (jobType == OpenDialogPacket.JOB_LUMBERJACK) ? PORTRAIT_LUMBERJACK : PORTRAIT_MINER;

        int portraitX = guiX + PADDING;
        int portraitY = guiY + PADDING;

        drawPortraitFrame(portraitX - 3, portraitY - 3, PORTRAIT_SIZE + 6, PORTRAIT_SIZE + 6);

        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager()
            .bindTexture(portrait);
        drawModalRectWithCustomSizedTexture(
            portraitX,
            portraitY,
            0,
            0,
            PORTRAIT_SIZE,
            PORTRAIT_SIZE,
            PORTRAIT_SIZE,
            PORTRAIT_SIZE);

        FontRenderer fr = this.fontRendererObj;

        String title;
        if (jobType == OpenDialogPacket.JOB_LUMBERJACK) {
            title = StatCollector.translateToLocalFormatted("gui.amensjobs.dialog.title.lumberjack", npcName);
        } else {
            title = StatCollector.translateToLocalFormatted("gui.amensjobs.dialog.title.miner", npcName);
        }

        int textX = guiX + PADDING + PORTRAIT_SIZE + GAP;
        int textY = guiY + PADDING;

        fr.drawStringWithShadow(title, textX, textY, 0xFFFFFF);
        fr.drawStringWithShadow("§7" + greeting, textX, textY + 14, 0xAAAAAA);

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void drawPanel(int x, int y, int w, int h) {
        int bg = 0xF01A1A1F;
        int border = 0xFF6A4A28;
        int borderLight = 0xFFB68A4E;

        drawRect(x, y, x + w, y + h, bg);

        drawRect(x, y, x + w, y + 1, borderLight);
        drawRect(x, y + h - 1, x + w, y + h, border);
        drawRect(x, y, x + 1, y + h, borderLight);
        drawRect(x + w - 1, y, x + w, y + h, border);

        drawRect(x + 2, y + 2, x + w - 2, y + 3, 0xFF2A2A30);
        drawRect(x + 2, y + h - 3, x + w - 2, y + h - 2, 0xFF2A2A30);
    }

    private void drawPortraitFrame(int x, int y, int w, int h) {
        drawRect(x, y, x + w, y + h, 0xFF8B6A3E);
        drawRect(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF1A1A1F);
    }

    private void drawModalRectWithCustomSizedTexture(int x, int y, float u, float v, int width, int height,
        int textureWidth, int textureHeight) {
        float f = 1.0F / textureWidth;
        float f1 = 1.0F / textureHeight;
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.addVertexWithUV(x, y + height, 0.0D, u * f, (v + height) * f1);
        tessellator.addVertexWithUV(x + width, y + height, 0.0D, (u + width) * f, (v + height) * f1);
        tessellator.addVertexWithUV(x + width, y, 0.0D, (u + width) * f, v * f1);
        tessellator.addVertexWithUV(x, y, 0.0D, u * f, v * f1);
        tessellator.draw();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
